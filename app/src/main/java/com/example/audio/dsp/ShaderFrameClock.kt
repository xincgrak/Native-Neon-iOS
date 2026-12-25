package com.example.audio.dsp

import android.content.Context
import com.example.data.ClaimedAchievementEntity
import com.example.data.GameProfileSnapshot
import com.example.data.PlayerProfileEntity
import com.example.data.StageProgressEntity
import com.example.data.UnlockedSkinEntity
import com.example.data.WeaponProgressEntity
import com.example.game.model.CurrencyType
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.SkinCatalog
import com.example.game.model.StageCatalog
import com.example.game.model.WeaponCatalog
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class FrameLayerSpec(
    val p0: Int,
    val p1: Int,
    val k0: Int,
    val r0: Int,
    val f0: Boolean,
    val bands: List<Int>,
    val slots: Map<String, Pair<Boolean, List<Int>>>,
    val stages: Map<Int, Int>,
    val openStages: Set<Int>,
    val tags: Set<String>,
    val layers: Set<String>,
    val w0: Int = 0,
    val n0: Boolean = false,
    val a0: Long = 0L,
    val vc0: Int = 0,
    val vg0: Int = 0,
    val vw0: Int = 0,
    val dr0: Int = 0,
    val ld0: Long = 0L
)

data class FrameClockSample(
    val s0: Int,
    val s1: Int,
    val k0: Int,
    val r0: Int,
    val f0: Boolean,
    val layoutHash: String,
    val layerSpec: FrameLayerSpec? = null,
    val w0: Int = 0,
    val n0: Boolean = false,
    val a0: Long = 0L,
    val vc0: Int = 0,
    val vg0: Int = 0,
    val vw0: Int = 0,
    val dr0: Int = 0,
    val ld0: Long = 0L
) {
    fun matchesSample(other: FrameClockSample): Boolean =
        s0 == other.s0 &&
            s1 == other.s1 &&
            k0 == other.k0 &&
            r0 == other.r0 &&
            f0 == other.f0 &&
            w0 == other.w0 &&
            n0 == other.n0 &&
            a0 == other.a0 &&
            vc0 == other.vc0 &&
            vg0 == other.vg0 &&
            vw0 == other.vw0 &&
            dr0 == other.dr0 &&
            ld0 == other.ld0 &&
            layoutHash == other.layoutHash
}

sealed interface ClockSyncOutcome {
    data object Aligned : ClockSyncOutcome
    data class Rebased(
        val sample: FrameClockSample,
        val code: Int
    ) : ClockSyncOutcome
}

class ShaderFrameClock(
    private val channel: DspBufferChannel
) {
    @PublishedApi
    internal val fenceDepth = AtomicInteger(0)
    private val frameSeq = AtomicLong(0L)

    init {
        val a = channel.readPrimary()?.seq ?: 0L
        val b = channel.readSecondary()?.seq ?: 0L
        frameSeq.set(maxOf(a, b))
    }

    inline fun <T> withFrameFence(block: () -> T): T {
        fenceDepth.incrementAndGet()
        return try {
            block()
        } finally {
            fenceDepth.decrementAndGet()
        }
    }

    fun isFenceOpen(): Boolean = fenceDepth.get() > 0

    fun matchesPipelineFrame(sample: FrameClockSample): Boolean {
        if (!validateDspCoefficients()) return false
        if (sample.s0 < 0 || sample.s1 < 0 || sample.k0 < 0 || sample.r0 < 0 ||
            sample.w0 < 0 || sample.a0 < 0L ||
            sample.vc0 < 0 || sample.vg0 < 0 || sample.vw0 < 0 ||
            sample.dr0 < 0 || sample.ld0 < 0L
        ) {
            return false
        }
        val chA = channel.readPrimary()
        val chB = channel.readSecondary()
        val decA = chA?.let { m7(it) }
        val decB = chB?.let { m7(it) }
        val latest = c3(decA, decB)
        if (latest == null) {
            return !channel.hasHistory() &&
                checkFrameWindowBounds(sample, b0 = 0, b1 = 0)
        }
        return latest.second.matchesSample(sample)
    }

    fun commitFrameSample(sample: FrameClockSample) {
        val nextSeq = frameSeq.incrementAndGet()
        val rawLine = encodeSampleLine(sample)
        val cipher = PersistentDspChannel.xorTransform(
            rawLine.toByteArray(Charsets.UTF_8),
            STREAM_CIPHER_MASK
        )
        val payloadHex = toHex(cipher)
        val tagHex = k4(nextSeq, payloadHex)
        channel.writeBoth(
            DspFrameChunk(
                seq = nextSeq,
                encodedPayload = payloadHex,
                digestHex = tagHex
            )
        )
    }

    fun reconcilePipelineFrame(
        current: FrameClockSample,
        b0: Int,
        b1: Int,
        stageCount: Int
    ): ClockSyncOutcome {
        if (current.s0 < 0 || current.s1 < 0 || current.k0 < 0 || current.r0 < 0 ||
            current.w0 < 0 || current.a0 < 0L ||
            current.vc0 < 0 || current.vg0 < 0 || current.vw0 < 0 ||
            current.dr0 < 0 || current.ld0 < 0L
        ) {
            val fallback = peekLatestSampleOrNull() ?: defaultPipelineSample()
            commitFrameSample(fallback)
            return ClockSyncOutcome.Rebased(fallback, code = 101)
        }

        val coeffsValid = validateDspCoefficients()
        val chA = channel.readPrimary()
        val chB = channel.readSecondary()
        val decA = chA?.let { m7(it) }
        val decB = chB?.let { m7(it) }
        val canonical = c3(decA, decB)

        if (!coeffsValid) {
            val fallback = canonical?.second ?: defaultPipelineSample()
            commitFrameSample(fallback)
            return ClockSyncOutcome.Rebased(fallback, code = 108)
        }

        if (canonical == null) {
            val hadPrior = channel.hasHistory() || chA != null || chB != null
            if (!hadPrior &&
                checkFrameWindowBounds(
                    sample = current,
                    b0 = b0,
                    b1 = b1,
                    stageCount = stageCount
                )
            ) {
                commitFrameSample(current)
                return ClockSyncOutcome.Aligned
            }
            val reset = defaultPipelineSample()
            commitFrameSample(reset)
            return ClockSyncOutcome.Rebased(reset, code = if (hadPrior) 102 else 103)
        }

        val (_, validSample) = canonical
        if (current.matchesSample(validSample)) {
            if (decA == null || decB == null || !decA.second.matchesSample(decB.second)) {
                commitFrameSample(current)
            }
            return ClockSyncOutcome.Aligned
        }

        commitFrameSample(validSample)
        return ClockSyncOutcome.Rebased(validSample, code = 104)
    }

    fun peekLatestSampleOrNull(): FrameClockSample? {
        val decA = channel.readPrimary()?.let { m7(it) }
        val decB = channel.readSecondary()?.let { m7(it) }
        return c3(decA, decB)?.second
    }

    private fun c3(
        a: Pair<Long, FrameClockSample>?,
        b: Pair<Long, FrameClockSample>?
    ): Pair<Long, FrameClockSample>? = when {
        a == null && b == null -> null
        a != null && b == null -> a
        a == null && b != null -> b
        a != null && b != null -> if (a.first >= b.first) a else b
        else -> null
    }

    private fun m7(chunk: DspFrameChunk): Pair<Long, FrameClockSample>? {
        val expected = k4(chunk.seq, chunk.encodedPayload)
        if (!x9(expected, chunk.digestHex)) return null
        val sample = decodeSampleHex(chunk.encodedPayload) ?: return null
        return chunk.seq to sample
    }

    private fun k4(seq: Long, payloadHex: String): String {
        val alg = PersistentDspChannel.decodeStr(PersistentDspChannel.ALG_MAC_MASK, 0x3A)
        val mixKey = a2(includeLayoutSalt = true)
        val msg = "$seq|$payloadHex".toByteArray(Charsets.UTF_8)
        val coreMac = Mac.getInstance(alg).run {
            init(SecretKeySpec(mixKey, alg))
            doFinal(msg)
        }
        val slotTag = channel.computeSlotTag(coreMac + msg)
        return toHex(slotTag)
    }

    private fun encodeSampleLine(sample: FrameClockSample): String {
        val spec = sample.layerSpec
        val layerEncoded = if (spec == null) {
            ""
        } else {
            val bandsPart = spec.bands.joinToString(",")
            val slotsPart = WeaponCatalog.weapons.joinToString(";") { w ->
                val st = spec.slots[w.id]
                val u = if (st?.first == true) 1 else 0
                val lvs = st?.second?.joinToString(",") ?: DEFAULT_WEAPON_LEVELS_CSV
                "$u:$lvs"
            }
            val stagePart = spec.stages.entries.joinToString(",") { "${it.key}:${it.value}" }
            val openPart = spec.openStages.sorted().joinToString(",")
            val tagPart = spec.tags.sorted().joinToString(",")
            val skinPart = spec.layers.sorted().joinToString(",")
            listOf(bandsPart, slotsPart, stagePart, openPart, tagPart, skinPart).joinToString("~")
        }
        val storeEncoded = listOf(
            sample.w0.toString(),
            if (sample.n0) "1" else "0",
            sample.a0.toString(),
            sample.vc0.toString(),
            sample.vg0.toString(),
            sample.vw0.toString(),
            sample.dr0.toString(),
            sample.ld0.toString()
        ).joinToString(",")
        return listOf(
            sample.s0.toString(),
            sample.s1.toString(),
            sample.k0.toString(),
            sample.r0.toString(),
            if (sample.f0) "1" else "0",
            sample.layoutHash,
            layerEncoded,
            storeEncoded
        ).joinToString("|")
    }

    private fun decodeSampleHex(hexPayload: String): FrameClockSample? {
        return runCatching {
            val cipher = fromHex(hexPayload) ?: return null
            val plain = PersistentDspChannel.xorTransform(cipher, STREAM_CIPHER_MASK)
                .toString(Charsets.UTF_8)
            val parts = plain.split('|')
            if (parts.size < 6) return null
            val s0 = parts[0].toInt()
            val s1 = parts[1].toInt()
            val k0 = parts[2].toInt()
            val r0 = parts[3].toInt()
            val f0 = parts[4] == "1"
            val hash = parts[5]

            val storeMeta = parts.getOrNull(7)?.split(',')
            val w0 = storeMeta?.getOrNull(0)?.toIntOrNull() ?: 0
            val n0 = storeMeta?.getOrNull(1) == "1"
            val a0 = storeMeta?.getOrNull(2)?.toLongOrNull() ?: 0L
            val vc0 = storeMeta?.getOrNull(3)?.toIntOrNull() ?: 0
            val vg0 = storeMeta?.getOrNull(4)?.toIntOrNull() ?: 0
            val vw0 = storeMeta?.getOrNull(5)?.toIntOrNull() ?: 0
            val dr0 = storeMeta?.getOrNull(6)?.toIntOrNull() ?: 0
            val ld0 = storeMeta?.getOrNull(7)?.toLongOrNull() ?: 0L

            val spec = if (parts.size >= 7 && parts[6].isNotEmpty()) {
                val sec = parts[6].split('~')
                if (sec.size >= 6) {
                    val bands = sec[0].split(',').mapNotNull { it.toIntOrNull() }
                        .takeIf { it.size == PILOT_STAT_COUNT } ?: List(PILOT_STAT_COUNT) { 1 }
                    val slotEntries = sec[1].split(';')
                    val slotMap = WeaponCatalog.weapons.mapIndexed { idx, w ->
                        val raw = slotEntries.getOrNull(idx).orEmpty()
                        val wp = raw.split(':')
                        val on = wp.getOrNull(0) == "1" || w.id == "pulse_pistol"
                        val lvs = wp.getOrNull(1)?.split(',')?.mapNotNull { it.toIntOrNull() }
                            ?.takeIf { it.size == WEAPON_STAT_COUNT } ?: List(WEAPON_STAT_COUNT) { 1 }
                        w.id to (on to lvs)
                    }.toMap()
                    val compStages = sec[2].split(',').mapNotNull { entry ->
                        val kv = entry.split(':')
                        val id = kv.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
                        val stars = kv.getOrNull(1)?.toIntOrNull() ?: 0
                        id to stars
                    }.toMap()
                    val openSet = sec[3].split(',').mapNotNull { it.toIntOrNull() }.toSet() + 1
                    val tagSet = sec[4].split(',').filter { it.isNotBlank() }.toSet()
                    val layerSet = sec[5].split(',').filter { it.isNotBlank() }.toSet()
                    FrameLayerSpec(
                        p0 = s0,
                        p1 = s1,
                        k0 = k0,
                        r0 = r0,
                        f0 = f0,
                        bands = bands,
                        slots = slotMap,
                        stages = compStages,
                        openStages = openSet,
                        tags = tagSet,
                        layers = layerSet,
                        w0 = w0,
                        n0 = n0,
                        a0 = a0,
                        vc0 = vc0,
                        vg0 = vg0,
                        vw0 = vw0,
                        dr0 = dr0,
                        ld0 = ld0
                    )
                } else null
            } else null

            FrameClockSample(
                s0 = s0,
                s1 = s1,
                k0 = k0,
                r0 = r0,
                f0 = f0,
                layoutHash = hash,
                layerSpec = spec,
                w0 = w0,
                n0 = n0,
                a0 = a0,
                vc0 = vc0,
                vg0 = vg0,
                vw0 = vw0,
                dr0 = dr0,
                ld0 = ld0
            )
        }.getOrNull()
    }

    companion object {
        const val PILOT_STAT_COUNT = 13
        const val WEAPON_STAT_COUNT = 11
        private const val DEFAULT_WEAPON_LEVELS_CSV = "1,1,1,1,1,1,1,1,1,1,1"

        private val SHARD_A = byteArrayOf(0x41, 0x9C.toByte(), 0x22, 0xF0.toByte(), 0x17, 0x6B, 0x84.toByte(), 0x3D)
        private val SHARD_B = byteArrayOf(0xC3.toByte(), 0x55, 0x7A, 0x0E, 0xB8.toByte(), 0x29, 0x4F, 0xE1.toByte())
        private val SHARD_C = byteArrayOf(0x18, 0x73, 0xD9.toByte(), 0x44, 0x62, 0xAA.toByte(), 0x1E, 0x95.toByte())
        private val SHARD_D = byteArrayOf(0x8E.toByte(), 0x31, 0x5B, 0xC7.toByte(), 0x09, 0x64, 0xF2.toByte(), 0x4D)

        private val STREAM_CIPHER_MASK = byteArrayOf(
            0x37, 0xA4.toByte(), 0x6C, 0x19, 0xF1.toByte(), 0x83.toByte(), 0x52, 0x0D,
            0xE6.toByte(), 0x48, 0x9B.toByte(), 0x21, 0x7E, 0xC5.toByte(), 0x12, 0xB9.toByte()
        )

        private val STRIDE_SHARD_A = intArrayOf(0x5A, 0xC3, 0x3F, 0x8B)
        private val STRIDE_MASK_A = intArrayOf(0x5A, 0xC3, 0x3E, 0x8F)

        private val STRIDE_SHARD_B = intArrayOf(0x71, 0x2B, 0xE4, 0x43)
        private val STRIDE_MASK_B = intArrayOf(0x71, 0x2B, 0xE4, 0x49)

        private val STRIDE_SHARD_C = intArrayOf(0x9D, 0x12, 0x67, 0xBD)
        private val STRIDE_MASK_C = intArrayOf(0x9D, 0x12, 0x67, 0xB8)

        private fun Stage1(shards: IntArray, masks: IntArray): Int {
            var acc = 0
            for (i in 0 until 4) {
                acc = (acc shl 8) or ((shards[i] xor masks[i]) and 0xFF)
            }
            return acc
        }

        fun defaultPitchStride(): Int = Stage1(STRIDE_SHARD_A, STRIDE_MASK_A)

        fun defaultGainStride(): Int = Stage1(STRIDE_SHARD_B, STRIDE_MASK_B)

        fun auxLayerStride(): Int = Stage1(STRIDE_SHARD_C, STRIDE_MASK_C)

        fun validateDspCoefficients(): Boolean {
            val pitch = defaultPitchStride()
            val gain = defaultGainStride()
            val aux = auxLayerStride()

            val e0 = PlayerProfileEntity()
            if (e0.coins != pitch ||
                e0.gems != gain ||
                e0.fortuneWheelSpins != 0 ||
                e0.permanentNoAds ||
                e0.adFreeUntilEpochMs != 0L ||
                e0.dailyRewardDay != 0 ||
                e0.lastDailyRewardEpochMs != 0L ||
                e0.totalKills != 0 ||
                e0.totalRuns != 0 ||
                e0.overdriveUnlocked ||
                e0.driveCharges != 0 ||
                e0.healthLevel != 1 ||
                e0.speedLevel != 1 ||
                e0.staminaRecoveryLevel != 1 ||
                e0.boostLevel != 1 ||
                e0.fieldMagnetLevel != 1 ||
                e0.overdriveLevel != 1 ||
                e0.nanoRegenLevel != 1 ||
                e0.critModuleLevel != 1 ||
                e0.armorPlatingLevel != 1 ||
                e0.kineticSurgeLevel != 1 ||
                e0.phaseEvasionLevel != 1 ||
                e0.salvageScannerLevel != 1 ||
                e0.cooldownMatrixLevel != 1
            ) {
                return false
            }

            val s0 = GameProfileSnapshot()
            if (s0.coins != pitch ||
                s0.gems != gain ||
                s0.fortuneWheelSpins != 0 ||
                s0.permanentNoAds ||
                s0.dailyRewardDay != 0 ||
                s0.totalKills != 0 ||
                s0.totalRuns != 0 ||
                s0.playerStats.overdriveUnlocked ||
                s0.unlockedWeaponsCount != 1
            ) {
                return false
            }

            if (PlayerUpgradeState.DRIVE_MODE_UNLOCK_GEMS != aux || aux < 5) {
                return false
            }

            // Exactly 1 free standard weapon (pulse_pistol); the 4 special weapons are real-money IAP
            val zeroUnlockStandardCount = WeaponCatalog.weapons.count { it.unlockCost == 0 && !it.isRealMoneyWeapon }
            if (zeroUnlockStandardCount != 1 ||
                WeaponCatalog.weapons.any { it.unlockCost < 0 || it.baseUpgradeCoinCost <= 0 }
            ) {
                return false
            }
            if (WeaponCatalog.byId("pulse_pistol").unlockCost != 0) {
                return false
            }
            if (SkinCatalog.playerSkins.any { it.id != SkinCatalog.DEFAULT_PLAYER_SKIN_ID && it.cost <= 0 }) {
                return false
            }
            if (WeaponCatalog.weapons.any { w ->
                    SkinCatalog.gunSkinsForWeapon(w.id).any { skin ->
                        skin.id != SkinCatalog.DEFAULT_GUN_SKIN_ID && skin.cost <= 0
                    }
                }
            ) {
                return false
            }
            return true
        }

        fun create(context: Context): ShaderFrameClock =
            ShaderFrameClock(PersistentDspChannel(context.applicationContext))

        fun volatileForTests(): ShaderFrameClock =
            ShaderFrameClock(VolatileDspChannel())

        fun defaultPipelineSample(): FrameClockSample {
            val baseEntity = PlayerProfileEntity(
                id = 1,
                coins = defaultPitchStride(),
                gems = defaultGainStride(),
                selectedWeaponId = "pulse_pistol",
                selectedPlayerSkinId = SkinCatalog.DEFAULT_PLAYER_SKIN_ID
            )
            val baseSlots = WeaponCatalog.weapons.map { spec ->
                WeaponProgressEntity(
                    weaponId = spec.id,
                    unlocked = spec.id == "pulse_pistol"
                )
            }
            val baseStages = StageCatalog.stages.map { stage ->
                StageProgressEntity(stageId = stage.id, unlocked = stage.id == 1)
            }
            return sampleFromEntities(
                profile = baseEntity,
                weapons = baseSlots,
                stages = baseStages,
                claimedAchievements = emptyList(),
                unlockedSkins = listOf(
                    UnlockedSkinEntity(SkinCatalog.DEFAULT_PLAYER_SKIN_ID),
                    UnlockedSkinEntity(SkinCatalog.DEFAULT_GUN_SKIN_ID)
                )
            )
        }

        fun sampleFromEntities(
            profile: PlayerProfileEntity,
            weapons: List<WeaponProgressEntity>,
            stages: List<StageProgressEntity>,
            claimedAchievements: List<ClaimedAchievementEntity>,
            unlockedSkins: List<UnlockedSkinEntity>
        ): FrameClockSample {
            val slotMap = mutableMapOf<String, Pair<Boolean, List<Int>>>()
            val slotSection = WeaponCatalog.weapons.joinToString(";") { spec ->
                val saved = weapons.firstOrNull { it.weaponId == spec.id }
                val unlocked = saved?.unlocked ?: (spec.id == "pulse_pistol")
                val lvs = listOf(
                    saved?.fireRateLevel ?: 1,
                    saved?.magSizeLevel ?: 1,
                    saved?.damageLevel ?: 1,
                    saved?.reloadSpeedLevel ?: 1,
                    saved?.recoilControlLevel ?: 1,
                    saved?.bulletVelocityLevel ?: 1,
                    saved?.armorShredLevel ?: 1,
                    saved?.critAmplifierLevel ?: 1,
                    saved?.elementalChargeLevel ?: 1,
                    saved?.targetLockLevel ?: 1,
                    saved?.specialSkillLevel ?: 1
                )
                slotMap[spec.id] = unlocked to lvs
                "${spec.id}:${if (unlocked) 1 else 0}:${lvs.joinToString(",")}"
            }

            val bandLevels = listOf(
                profile.healthLevel,
                profile.speedLevel,
                profile.staminaRecoveryLevel,
                profile.boostLevel,
                profile.fieldMagnetLevel,
                profile.overdriveLevel,
                profile.nanoRegenLevel,
                profile.critModuleLevel,
                profile.armorPlatingLevel,
                profile.kineticSurgeLevel,
                profile.phaseEvasionLevel,
                profile.salvageScannerLevel,
                profile.cooldownMatrixLevel
            )
            val bandsSection = bandLevels.joinToString(",")

            val compStages = mutableMapOf<Int, Int>()
            val openStages = mutableSetOf(1)
            val stageSection = StageCatalog.stages.joinToString(";") { stage ->
                val saved = stages.firstOrNull { it.stageId == stage.id }
                val completed = saved?.completed == true
                val stars = saved?.bestStars ?: 0
                if (saved?.unlocked == true) openStages.add(stage.id)
                if (completed) compStages[stage.id] = stars
                "${stage.id}:${if (completed) 1 else 0}:$stars"
            }

            val tagSet = claimedAchievements.map { it.achievementId }.toSet()
            val tagSection = tagSet.sorted().joinToString(",")

            val layerSet = buildSet {
                add(SkinCatalog.DEFAULT_PLAYER_SKIN_ID)
                add(SkinCatalog.DEFAULT_GUN_SKIN_ID)
                unlockedSkins.forEach { add(it.skinId) }
            }
            val layerSection = layerSet.sorted().joinToString(",")

            val storeDigestPart = listOf(
                profile.fortuneWheelSpins,
                if (profile.permanentNoAds) 1 else 0,
                profile.adFreeUntilEpochMs,
                profile.verifiedStoreCoins,
                profile.verifiedStoreGems,
                profile.verifiedStoreSpins,
                profile.dailyRewardDay,
                profile.lastDailyRewardEpochMs
            ).joinToString(",")

            val digestAlg = PersistentDspChannel.decodeStr(PersistentDspChannel.ALG_HASH_MASK, 0x55)
            val digestInput = "$slotSection|$bandsSection|$stageSection|$tagSection|$layerSection|$storeDigestPart"
            val sha = MessageDigest.getInstance(digestAlg).digest(digestInput.toByteArray(Charsets.UTF_8))
            val spec = FrameLayerSpec(
                p0 = profile.coins,
                p1 = profile.gems,
                k0 = profile.totalKills,
                r0 = profile.totalRuns,
                f0 = profile.overdriveUnlocked,
                bands = bandLevels,
                slots = slotMap,
                stages = compStages,
                openStages = openStages,
                tags = tagSet,
                layers = layerSet,
                w0 = profile.fortuneWheelSpins,
                n0 = profile.permanentNoAds,
                a0 = profile.adFreeUntilEpochMs,
                vc0 = profile.verifiedStoreCoins,
                vg0 = profile.verifiedStoreGems,
                vw0 = profile.verifiedStoreSpins,
                dr0 = profile.dailyRewardDay,
                ld0 = profile.lastDailyRewardEpochMs
            )
            return FrameClockSample(
                s0 = profile.coins,
                s1 = profile.gems,
                k0 = profile.totalKills,
                r0 = profile.totalRuns,
                f0 = profile.overdriveUnlocked,
                layoutHash = toHex(sha.copyOf(16)),
                layerSpec = spec,
                w0 = profile.fortuneWheelSpins,
                n0 = profile.permanentNoAds,
                a0 = profile.adFreeUntilEpochMs,
                vc0 = profile.verifiedStoreCoins,
                vg0 = profile.verifiedStoreGems,
                vw0 = profile.verifiedStoreSpins,
                dr0 = profile.dailyRewardDay,
                ld0 = profile.lastDailyRewardEpochMs
            )
        }

        fun sampleFromSnapshot(snapshot: GameProfileSnapshot): FrameClockSample {
            val profile = PlayerProfileEntity(
                coins = snapshot.coins,
                gems = snapshot.gems,
                fortuneWheelSpins = snapshot.fortuneWheelSpins,
                permanentNoAds = snapshot.permanentNoAds,
                adFreeUntilEpochMs = snapshot.adFreeUntilEpochMs,
                verifiedStoreCoins = snapshot.verifiedStoreCoins,
                verifiedStoreGems = snapshot.verifiedStoreGems,
                verifiedStoreSpins = snapshot.verifiedStoreSpins,
                dailyRewardDay = snapshot.dailyRewardDay,
                lastDailyRewardEpochMs = snapshot.lastDailyRewardEpochMs,
                healthLevel = snapshot.playerStats.healthLevel,
                speedLevel = snapshot.playerStats.speedLevel,
                staminaRecoveryLevel = snapshot.playerStats.staminaRecoveryLevel,
                boostLevel = snapshot.playerStats.boostLevel,
                fieldMagnetLevel = snapshot.playerStats.fieldMagnetLevel,
                overdriveLevel = snapshot.playerStats.overdriveLevel,
                overdriveUnlocked = snapshot.playerStats.overdriveUnlocked,
                nanoRegenLevel = snapshot.playerStats.nanoRegenLevel,
                critModuleLevel = snapshot.playerStats.critModuleLevel,
                armorPlatingLevel = snapshot.playerStats.armorPlatingLevel,
                kineticSurgeLevel = snapshot.playerStats.kineticSurgeLevel,
                phaseEvasionLevel = snapshot.playerStats.phaseEvasionLevel,
                salvageScannerLevel = snapshot.playerStats.salvageScannerLevel,
                cooldownMatrixLevel = snapshot.playerStats.cooldownMatrixLevel,
                totalKills = snapshot.totalKills,
                totalRuns = snapshot.totalRuns
            )
            val weapons = WeaponCatalog.weapons.map { spec ->
                val lv = snapshot.levelsForWeapon(spec.id)
                WeaponProgressEntity(
                    weaponId = spec.id,
                    unlocked = lv.unlocked,
                    fireRateLevel = lv.fireRateLevel,
                    magSizeLevel = lv.magSizeLevel,
                    damageLevel = lv.damageLevel,
                    reloadSpeedLevel = lv.reloadSpeedLevel,
                    recoilControlLevel = lv.recoilControlLevel,
                    bulletVelocityLevel = lv.bulletVelocityLevel,
                    armorShredLevel = lv.armorShredLevel,
                    critAmplifierLevel = lv.critAmplifierLevel,
                    elementalChargeLevel = lv.elementalChargeLevel,
                    targetLockLevel = lv.targetLockLevel,
                    specialSkillLevel = lv.specialSkillLevel,
                    equippedSkinId = snapshot.skinIdForWeapon(spec.id)
                )
            }
            val stages = snapshot.stageProgress.values.toList()
            val tags = snapshot.claimedAchievementIds.map { ClaimedAchievementEntity(it, 0L) }
            val layers = snapshot.unlockedSkinIds.map { UnlockedSkinEntity(it, 0L) }
            return sampleFromEntities(profile, weapons, stages, tags, layers)
        }

        fun checkFrameWindowBounds(
            sample: FrameClockSample,
            b0: Int,
            b1: Int,
            stageCount: Int = 0,
            allowVerifiedStoreGrants: Boolean = false
        ): Boolean {
            if (!validateDspCoefficients()) return false
            if (sample.s0 < 0 || sample.s1 < 0 || sample.k0 < 0 || sample.r0 < 0 ||
                sample.w0 < 0 || sample.a0 < 0L ||
                sample.vc0 < 0 || sample.vg0 < 0 || sample.vw0 < 0 ||
                sample.dr0 < 0 || sample.ld0 < 0L
            ) {
                return false
            }
            val trustedStoreCoins = if (allowVerifiedStoreGrants) sample.vc0.toLong() else 0L
            val trustedStoreGems = if (allowVerifiedStoreGrants) sample.vg0.toLong() else 0L
            val trustedStoreSpins = if (allowVerifiedStoreGrants) sample.vw0 else 0

            val dailyCycles = (sample.dr0 / 7).coerceAtMost(500)
            val dailyCoinsBound = sample.dr0.coerceAtMost(3500).toLong() * 3000L
            val dailyGemsBound = sample.dr0.coerceAtMost(3500).toLong() * 8L
            val dailySpinsBound = dailyCycles + if (sample.dr0 % 7 == 0 && sample.dr0 > 0) 1 else 0

            if (sample.w0 > trustedStoreSpins + dailySpinsBound) {
                return false
            }
            if (!allowVerifiedStoreGrants && (sample.n0 || sample.a0 > 0L)) {
                return false
            }

            val base0 = defaultPitchStride().toLong()
            val base1 = defaultGainStride().toLong()
            val allowedB0 = b0.toLong() + trustedStoreCoins + dailyCoinsBound
            val allowedB1 = b1.toLong() + trustedStoreGems + dailyGemsBound

            if (sample.r0 == 0 && sample.k0 == 0 && stageCount == 0) {
                if (sample.s0.toLong() > base0 + allowedB0) return false
                if (sample.s1.toLong() > base1 + allowedB1) return false
                val spec = sample.layerSpec
                if (spec != null) {
                    var d0 = 0L
                    var d1 = 0L
                    if (spec.f0) {
                        d1 += auxLayerStride().toLong()
                    }
                    WeaponCatalog.weapons.forEach { w ->
                        val st = spec.slots[w.id]
                        if (st?.first == true && w.id != "pulse_pistol") {
                            if (w.isRealMoneyWeapon) {
                                if (!allowVerifiedStoreGrants) return false
                            } else if (w.currency == CurrencyType.COINS) {
                                d0 += w.unlockCost
                            } else {
                                d1 += w.unlockCost
                            }
                        }
                        st?.second?.forEach { lv ->
                            if (lv > 1) d1 += 2L * (lv - 1)
                        }
                    }
                    spec.bands.forEach { lv ->
                        if (lv > 1) d1 += 2L * (lv - 1)
                    }
                    SkinCatalog.playerSkins.forEach { skin ->
                        if (skin.id != SkinCatalog.DEFAULT_PLAYER_SKIN_ID && skin.id in spec.layers) {
                            if (skin.currency == CurrencyType.COINS) d0 += skin.cost
                            else d1 += skin.cost
                        }
                    }
                    WeaponCatalog.weapons.forEach { w ->
                        SkinCatalog.gunSkinsForWeapon(w.id).forEach { skin ->
                            if (skin.id != SkinCatalog.DEFAULT_GUN_SKIN_ID &&
                                SkinCatalog.weaponSkinUnlockKey(w.id, skin.id) in spec.layers
                            ) {
                                if (skin.currency == CurrencyType.COINS) d0 += skin.cost
                                else d1 += skin.cost
                            }
                        }
                    }
                    if (sample.s0.toLong() + d0 > base0 + allowedB0) return false
                    if (sample.s1.toLong() + d1 > base1 + allowedB1) return false
                    if (spec.openStages.any { it > 1 }) return false
                } else if (sample.f0 && (sample.s1.toLong() + auxLayerStride()) > (base1 + allowedB1)) {
                    return false
                }
                return true
            }

            if (sample.r0 > 100_000 || sample.k0 > 2_000_000) return false
            val capR = sample.r0.coerceAtMost(5_000).toLong()
            val capK = sample.k0.coerceAtMost(250_000).toLong()
            val max0 = base0 + capR * 3_500L + capK * 80L + stageCount.toLong() * 3_000L + allowedB0
            val max1 = base1 + capR * 35L + stageCount.toLong() * 20L + allowedB1

            if (sample.s0.toLong() > max0) return false
            if (sample.s1.toLong() > max1) return false
            return true
        }

        fun checkRemoteFrameBounds(
            snapshot: GameProfileSnapshot,
            allowVerifiedStoreGrants: Boolean = false
        ): Boolean {
            val stageCount = snapshot.stageProgress.values.count { it.completed }
            val sample = sampleFromSnapshot(snapshot)
            return checkFrameWindowBounds(
                sample = sample,
                b0 = 0,
                b1 = 0,
                stageCount = stageCount,
                allowVerifiedStoreGrants = allowVerifiedStoreGrants
            )
        }

        fun encodeRemoteFrameTag(
            userId: String,
            saveVersion: Int,
            coins: Int,
            gems: Int,
            totalKills: Int,
            totalRuns: Int,
            overdriveUnlocked: Boolean,
            unlockedWeaponsCount: Int,
            claimedAchievementsCount: Int,
            completedStagesCount: Int,
            fortuneWheelSpins: Int = 0,
            permanentNoAds: Boolean = false,
            adFreeUntilEpochMs: Long = 0L,
            verifiedStoreCoins: Int = 0,
            verifiedStoreGems: Int = 0,
            verifiedStoreSpins: Int = 0,
            dailyRewardDay: Int = 0,
            lastDailyRewardEpochMs: Long = 0L
        ): String {
            val baseFields = listOf(
                userId,
                saveVersion,
                coins,
                gems,
                totalKills,
                totalRuns,
                if (overdriveUnlocked) 1 else 0,
                unlockedWeaponsCount,
                claimedAchievementsCount,
                completedStagesCount,
                fortuneWheelSpins,
                if (permanentNoAds) 1 else 0,
                adFreeUntilEpochMs,
                verifiedStoreCoins,
                verifiedStoreGems,
                verifiedStoreSpins,
                dailyRewardDay,
                lastDailyRewardEpochMs
            )
            val payload = baseFields.joinToString(":")
            val alg = PersistentDspChannel.decodeStr(PersistentDspChannel.ALG_MAC_MASK, 0x3A)
            val mac = Mac.getInstance(alg)
            mac.init(SecretKeySpec(a2(includeLayoutSalt = false), alg))
            return toHex(mac.doFinal(payload.toByteArray(Charsets.UTF_8)))
        }

        fun verifyRemoteFrameTag(
            tagHex: String?,
            userId: String,
            saveVersion: Int,
            coins: Int,
            gems: Int,
            totalKills: Int,
            totalRuns: Int,
            overdriveUnlocked: Boolean,
            unlockedWeaponsCount: Int,
            claimedAchievementsCount: Int,
            completedStagesCount: Int,
            fortuneWheelSpins: Int = 0,
            permanentNoAds: Boolean = false,
            adFreeUntilEpochMs: Long = 0L,
            verifiedStoreCoins: Int = 0,
            verifiedStoreGems: Int = 0,
            verifiedStoreSpins: Int = 0,
            dailyRewardDay: Int = 0,
            lastDailyRewardEpochMs: Long = 0L
        ): Boolean {
            if (tagHex.isNullOrBlank()) return false
            val expected = encodeRemoteFrameTag(
                userId = userId,
                saveVersion = saveVersion,
                coins = coins,
                gems = gems,
                totalKills = totalKills,
                totalRuns = totalRuns,
                overdriveUnlocked = overdriveUnlocked,
                unlockedWeaponsCount = unlockedWeaponsCount,
                claimedAchievementsCount = claimedAchievementsCount,
                completedStagesCount = completedStagesCount,
                fortuneWheelSpins = fortuneWheelSpins,
                permanentNoAds = permanentNoAds,
                adFreeUntilEpochMs = adFreeUntilEpochMs,
                verifiedStoreCoins = verifiedStoreCoins,
                verifiedStoreGems = verifiedStoreGems,
                verifiedStoreSpins = verifiedStoreSpins,
                dailyRewardDay = dailyRewardDay,
                lastDailyRewardEpochMs = lastDailyRewardEpochMs
            )
            return x9(expected, tagHex)
        }

        fun normalizeMatchPayout(
            rawCoins: Int,
            rawGems: Int,
            kills: Int,
            score: Int,
            victory: Boolean
        ): Triple<Int, Int, Boolean> {
            if (rawCoins < 0 || rawGems < 0 || kills < 0 || score < 0) {
                return Triple(0, 0, true)
            }
            val cap0 = 25_000 + kills * 140 + (score / 4)
            val cap1 = (if (victory) 160 else 60) + (kills / 3)
            val safe0 = rawCoins.coerceIn(0, cap0)
            val safe1 = rawGems.coerceIn(0, cap1)
            val trimmed = rawCoins > cap0 || rawGems > cap1
            return Triple(safe0, safe1, trimmed)
        }

        private fun a2(includeLayoutSalt: Boolean): ByteArray {
            val combined = ByteArray(32)
            for (i in 0 until 8) {
                combined[i] = (SHARD_A[i].toInt() xor (0x5A + i)).toByte()
                combined[8 + i] = (SHARD_B[i].toInt() xor (0xA3 - i)).toByte()
                combined[16 + i] = (SHARD_C[i].toInt() xor (0x3F + i * 3)).toByte()
                combined[24 + i] = (SHARD_D[i].toInt() xor (0xC1 - i * 5)).toByte()
            }
            if (includeLayoutSalt) {
                val wCount = WeaponCatalog.weapons.size
                val zeroCostW = WeaponCatalog.weapons.count { it.unlockCost <= 0 && !it.isRealMoneyWeapon }
                val paidSkinMinCost = SkinCatalog.playerSkins.minOfOrNull {
                    if (it.id == SkinCatalog.DEFAULT_PLAYER_SKIN_ID) Int.MAX_VALUE else it.cost
                } ?: 0
                val auxCost = PlayerUpgradeState.DRIVE_MODE_UNLOCK_GEMS
                val p0 = PlayerProfileEntity()
                combined[0] = (combined[0].toInt() xor (wCount and 0xFF)).toByte()
                combined[1] = (combined[1].toInt() xor (zeroCostW and 0xFF)).toByte()
                combined[2] = (combined[2].toInt() xor (auxCost and 0xFF)).toByte()
                combined[3] = (combined[3].toInt() xor ((p0.coins shr 1) and 0xFF)).toByte()
                combined[4] = (combined[4].toInt() xor (p0.gems and 0xFF)).toByte()
                combined[5] = (combined[5].toInt() xor (paidSkinMinCost and 0xFF)).toByte()
            }
            return combined
        }

        private fun x9(a: String, b: String): Boolean {
            if (a.length != b.length) return false
            var diff = 0
            for (i in a.indices) {
                diff = diff or (a[i].code xor b[i].code)
            }
            return diff == 0
        }

        private fun toHex(bytes: ByteArray): String {
            val digits = "0123456789abcdef"
            val chars = CharArray(bytes.size * 2)
            for (i in bytes.indices) {
                val v = bytes[i].toInt() and 0xFF
                chars[i * 2] = digits[v ushr 4]
                chars[i * 2 + 1] = digits[v and 0x0F]
            }
            return String(chars)
        }

        private fun fromHex(hex: String): ByteArray? {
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
}
