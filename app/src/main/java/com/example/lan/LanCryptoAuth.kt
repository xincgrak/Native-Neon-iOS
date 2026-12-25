package com.example.lan

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic shared-key authentication for Hosted LAN rooms.
 *
 * Uses a 256-bit random shared key generated per hosted room and an
 * HMAC-SHA256 challenge-response handshake so the raw key is never
 * broadcast in discovery beacons or transmitted over the network on join.
 */
object LanCryptoAuth {
    const val KEY_BYTES = 32
    const val NONCE_BYTES = 32
    const val PROOF_BYTES = 32
    const val ALGORITHM_LABEL = "HMAC-SHA256"

    private const val HMAC_ALGORITHM = "HmacSHA256"
    private const val HEX_CHARS = "0123456789abcdef"
    private val secureRandom = SecureRandom()

    fun generateSharedKey(): String {
        val bytes = ByteArray(KEY_BYTES)
        secureRandom.nextBytes(bytes)
        return formatKey(bytesToHex(bytes))
    }

    fun generateChallengeNonce(): String {
        val bytes = ByteArray(NONCE_BYTES)
        secureRandom.nextBytes(bytes)
        return bytesToHex(bytes)
    }

    fun formatKey(rawHex: String): String {
        val clean = normalizeKey(rawHex)
        if (clean.length != KEY_BYTES * 2) return rawHex.trim()
        return clean.uppercase().chunked(8).joinToString("-")
    }

    fun normalizeKey(rawInput: String): String =
        rawInput.filter { !it.isWhitespace() && it != '-' }.lowercase()

    fun decodeKeyBytes(rawKey: String): ByteArray? {
        val clean = normalizeKey(rawKey)
        if (clean.length != KEY_BYTES * 2) return null
        return hexToBytes(clean)
    }

    fun isValidKeyFormat(rawKey: String): Boolean = decodeKeyBytes(rawKey) != null

    fun isValidNonceFormat(nonceHex: String): Boolean {
        val clean = nonceHex.trim().lowercase()
        return clean.length == NONCE_BYTES * 2 && hexToBytes(clean) != null
    }

    fun computeProof(
        keyBytes: ByteArray,
        challengeNonceHex: String,
        username: String,
        idCode: String
    ): String {
        val payload = "${challengeNonceHex.trim().lowercase()}|${username.trim().lowercase()}|${idCode.trim()}"
        val mac = Mac.getInstance(HMAC_ALGORITHM)
        mac.init(SecretKeySpec(keyBytes, HMAC_ALGORITHM))
        return bytesToHex(mac.doFinal(payload.toByteArray(Charsets.UTF_8)))
    }

    fun verifyProof(
        keyBytes: ByteArray,
        challengeNonceHex: String,
        username: String,
        idCode: String,
        candidateProofHex: String
    ): Boolean {
        if (keyBytes.size != KEY_BYTES) return false
        if (!isValidNonceFormat(challengeNonceHex)) return false
        val candidateBytes = hexToBytes(candidateProofHex.trim().lowercase()) ?: return false
        if (candidateBytes.size != PROOF_BYTES) return false

        val expectedHex = computeProof(keyBytes, challengeNonceHex, username, idCode)
        val expectedBytes = hexToBytes(expectedHex) ?: return false
        return MessageDigest.isEqual(expectedBytes, candidateBytes)
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = Character.digit(hex[i * 2], 16)
            val lo = Character.digit(hex[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }
}
