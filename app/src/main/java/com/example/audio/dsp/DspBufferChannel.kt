package com.example.audio.dsp

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.io.FileOutputStream
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec

data class DspFrameChunk(
    val seq: Long,
    val encodedPayload: String,
    val digestHex: String
)

interface DspBufferChannel {
    fun readPrimary(): DspFrameChunk?
    fun readSecondary(): DspFrameChunk?
    fun writeBoth(frame: DspFrameChunk)
    fun hasHistory(): Boolean
    fun markHistory()
    fun computeSlotTag(data: ByteArray): ByteArray
}

class VolatileDspChannel : DspBufferChannel {
    private var primary: DspFrameChunk? = null
    private var secondary: DspFrameChunk? = null
    private var history: Boolean = false
    private val localSalt = byteArrayOf(
        0x3C.toByte(), 0x71.toByte(), 0xA9.toByte(), 0x14.toByte(),
        0x5E.toByte(), 0xD2.toByte(), 0x87.toByte(), 0x2B.toByte(),
        0xF4.toByte(), 0x63.toByte(), 0x19.toByte(), 0xC8.toByte(),
        0x4A.toByte(), 0x90.toByte(), 0xE1.toByte(), 0x55.toByte()
    )

    override fun readPrimary(): DspFrameChunk? = primary
    override fun readSecondary(): DspFrameChunk? = secondary

    override fun writeBoth(frame: DspFrameChunk) {
        primary = frame
        secondary = frame
        history = true
    }

    override fun hasHistory(): Boolean = history

    override fun markHistory() {
        history = true
    }

    override fun computeSlotTag(data: ByteArray): ByteArray {
        val alg = PersistentDspChannel.decodeStr(PersistentDspChannel.ALG_MAC_MASK, 0x3A)
        val mac = Mac.getInstance(alg)
        mac.init(SecretKeySpec(localSalt, alg))
        return mac.doFinal(data)
    }

    fun dropPrimaryForTest() {
        primary = null
    }

    fun dropSecondaryForTest() {
        secondary = null
    }

    fun dropAllChannelsKeepHistoryForTest() {
        primary = null
        secondary = null
    }
}

internal class PersistentDspChannel(
    private val appContext: Context
) : DspBufferChannel {

    private val prefs by lazy {
        appContext.getSharedPreferences(decodeStr(PREF_NAME_MASK, 0x4B), Context.MODE_PRIVATE)
    }

    private val mirrorFile: File by lazy {
        File(appContext.noBackupFilesDir, decodeStr(MIRROR_FILE_MASK, 0x6D))
    }

    private val markerFile: File by lazy {
        File(appContext.noBackupFilesDir, decodeStr(MARKER_FILE_MASK, 0x2A))
    }

    private val keySeq = decodeStr(KEY_SEQ_MASK, 0x51)
    private val keyPayload = decodeStr(KEY_PAYLOAD_MASK, 0x33)
    private val keyTag = decodeStr(KEY_TAG_MASK, 0x77)
    private val keyInit = decodeStr(KEY_INIT_MASK, 0x1E)

    @Volatile
    private var cachedSlotKey: SecretKey? = null

    override fun readPrimary(): DspFrameChunk? {
        return runCatching {
            val payload = prefs.getString(keyPayload, null) ?: return null
            val tag = prefs.getString(keyTag, null) ?: return null
            val seq = prefs.getLong(keySeq, -1L)
            if (seq < 0L || payload.isBlank() || tag.isBlank()) return null
            DspFrameChunk(seq = seq, encodedPayload = payload, digestHex = tag)
        }.getOrNull()
    }

    override fun readSecondary(): DspFrameChunk? {
        return runCatching {
            if (!mirrorFile.exists()) return null
            val rawBytes = mirrorFile.readBytes()
            if (rawBytes.size < 12) return null
            val decoded = xorTransform(rawBytes, STREAM_MASK)
            val text = decoded.toString(Charsets.UTF_8)
            val parts = text.split('\n')
            if (parts.size < 3) return null
            val seq = parts[0].toLongOrNull() ?: return null
            val payload = parts[1]
            val tag = parts[2]
            if (seq < 0L || payload.isBlank() || tag.isBlank()) return null
            DspFrameChunk(seq = seq, encodedPayload = payload, digestHex = tag)
        }.getOrNull()
    }

    override fun writeBoth(frame: DspFrameChunk) {
        runCatching {
            prefs.edit()
                .putLong(keySeq, frame.seq)
                .putString(keyPayload, frame.encodedPayload)
                .putString(keyTag, frame.digestHex)
                .putBoolean(keyInit, true)
                .commit()
        }
        runCatching {
            mirrorFile.parentFile?.mkdirs()
            val serialized = "${frame.seq}\n${frame.encodedPayload}\n${frame.digestHex}".toByteArray(Charsets.UTF_8)
            val obfuscated = xorTransform(serialized, STREAM_MASK)
            FileOutputStream(mirrorFile, false).use { out ->
                out.write(obfuscated)
                out.fd.sync()
            }
        }
        markHistory()
    }

    override fun hasHistory(): Boolean {
        val prefFlag = runCatching { prefs.getBoolean(keyInit, false) }.getOrDefault(false)
        val fileFlag = runCatching { markerFile.exists() }.getOrDefault(false)
        return prefFlag || fileFlag
    }

    override fun markHistory() {
        runCatching {
            if (!markerFile.exists()) {
                markerFile.parentFile?.mkdirs()
                FileOutputStream(markerFile, false).use { out ->
                    out.write(byteArrayOf(0x4E, 0x53, 0x31, 0x09))
                    out.fd.sync()
                }
            }
        }
    }

    override fun computeSlotTag(data: ByteArray): ByteArray {
        val alg = decodeStr(ALG_MAC_MASK, 0x3A)
        val ksKey = getOrCreateSlotKey()
        if (ksKey != null) {
            val signed = runCatching {
                val mac = Mac.getInstance(alg)
                mac.init(ksKey)
                mac.doFinal(data)
            }.getOrNull()
            if (signed != null) return signed
        }
        val fallbackKey = ("${appContext.packageName}:${android.os.Build.FINGERPRINT}").toByteArray(Charsets.UTF_8)
        val mac = Mac.getInstance(alg)
        mac.init(SecretKeySpec(fallbackKey, alg))
        return mac.doFinal(data)
    }

    private fun getOrCreateSlotKey(): SecretKey? {
        cachedSlotKey?.let { return it }
        return runCatching {
            val ksName = decodeStr(KS_PROVIDER_MASK, 0x63)
            val ks = KeyStore.getInstance(ksName)
            ks.load(null)
            val alias = decodeStr(KS_ALIAS_MASK, 0x5C)
            val existing = ks.getKey(alias, null) as? SecretKey
            if (existing != null) {
                cachedSlotKey = existing
                return@runCatching existing
            }
            val generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
                ksName
            )
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            ).build()
            generator.init(spec)
            val created = generator.generateKey()
            cachedSlotKey = created
            created
        }.getOrNull()
    }

    companion object {
        private val PREF_NAME_MASK = byteArrayOf(0x25, 0x38, 0x14, 0x28, 0x7C, 0x14, 0x26, 0x2E, 0x3F, 0x39, 0x22, 0x28, 0x38)
        private val MIRROR_FILE_MASK = byteArrayOf(0x43, 0x0B, 0x15, 0x0E, 0x0C, 0x0E, 0x05, 0x08, 0x32, 0x5D, 0x15, 0x5E, 0x0F, 0x43, 0x0F, 0x04, 0x03)
        private val MARKER_FILE_MASK = byteArrayOf(0x04, 0x59, 0x42, 0x4B, 0x4E, 0x4F, 0x58, 0x75, 0x46, 0x5F, 0x5E, 0x04, 0x48, 0x43, 0x44)
        private val KS_ALIAS_MASK = byteArrayOf(0x32, 0x2F, 0x03, 0x37, 0x03, 0x3F, 0x3D, 0x30, 0x03, 0x2A, 0x6D)
        private val KS_PROVIDER_MASK = byteArrayOf(0x22, 0x0D, 0x07, 0x11, 0x0C, 0x0A, 0x07, 0x28, 0x06, 0x1A, 0x30, 0x17, 0x0C, 0x11, 0x06)

        internal val ALG_MAC_MASK = byteArrayOf(0x72, 0x57, 0x5B, 0x59, 0x69, 0x72, 0x7B, 0x08, 0x0F, 0x0C)
        internal val ALG_HASH_MASK = byteArrayOf(0x06, 0x1D, 0x14, 0x78, 0x67, 0x60, 0x63)

        private val KEY_SEQ_MASK = byteArrayOf(0x3C, 0x61)
        private val KEY_PAYLOAD_MASK = byteArrayOf(0x5E, 0x02)
        private val KEY_TAG_MASK = byteArrayOf(0x1A, 0x45)
        private val KEY_INIT_MASK = byteArrayOf(0x73, 0x2D)

        private val STREAM_MASK = byteArrayOf(
            0x91.toByte(), 0x2E.toByte(), 0xD4.toByte(), 0x57.toByte(),
            0x0B.toByte(), 0xC6.toByte(), 0x78.toByte(), 0x3A.toByte(),
            0xE2.toByte(), 0x49.toByte(), 0x1F.toByte(), 0xA3.toByte(),
            0x6D.toByte(), 0xB0.toByte(), 0x54.toByte(), 0x8C.toByte()
        )

        internal fun decodeStr(masked: ByteArray, key: Int): String {
            val out = ByteArray(masked.size) { i -> (masked[i].toInt() xor key).toByte() }
            return out.toString(Charsets.UTF_8)
        }

        internal fun xorTransform(input: ByteArray, mask: ByteArray): ByteArray {
            val out = ByteArray(input.size)
            for (i in input.indices) {
                val m = mask[i % mask.size].toInt() xor ((i * 31) and 0xFF)
                out[i] = (input[i].toInt() xor m).toByte()
            }
            return out
        }
    }
}
