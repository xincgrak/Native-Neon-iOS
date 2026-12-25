package com.example.data

import com.example.audio.dsp.ClockSyncOutcome
import com.example.audio.dsp.FrameClockSample
import com.example.audio.dsp.FrameLayerSpec
import com.example.audio.dsp.ShaderFrameClock
import com.example.game.model.AdSuppressionPolicy
import com.example.game.model.AdSuppressionStatus
import com.example.game.model.CurrencyType
import com.example.game.model.CustomRoomSpec
import com.example.game.model.DailyRewardCatalog
import com.example.game.model.DailyRewardSpec
import com.example.game.model.FortuneWheelCatalog
import com.example.game.model.FortuneWheelOutcome
import com.example.game.model.GunSkinSpec
import com.example.game.model.PlayerStatType
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.RewardedAdTarget
import com.example.game.model.RoomTemplatePreset
import com.example.game.model.ShopProductSpec
import com.example.game.model.SkinCatalog
import com.example.game.model.StageCatalog
import com.example.game.model.UpgradeStatType
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponCategory
import com.example.game.model.WeaponUpgradeLevels
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface IapGrantResult {
    data class Granted(
        val product: ShopProductSpec,
        val quantity: Int,
        val summary: String
    ) : IapGrantResult
    data object AlreadyProcessed : IapGrantResult
    data object AlreadyEntitled : IapGrantResult
    data class Rejected(val reason: String) : IapGrantResult
}

sealed interface AdRewardGrantResult {
    data class Granted(
        val coinsGranted: Int,
        val gemsGranted: Int
    ) : AdRewardGrantResult
    data class BlockedAdsDisabled(val status: AdSuppressionStatus) : AdRewardGrantResult
    data class Rejected(val reason: String) : AdRewardGrantResult
}

sealed interface FortuneWheelSpinResult {
    data class Spun(
        val outcome: FortuneWheelOutcome,
        val spinsRemaining: Int
    ) : FortuneWheelSpinResult
    data object NoSpinsRemaining : FortuneWheelSpinResult
    data class Rejected(val reason: String) : FortuneWheelSpinResult
}

sealed interface DailyRewardClaimResult {
    data class Claimed(val reward: DailyRewardSpec) : DailyRewardClaimResult
    data class CooldownActive(val remainingMs: Long) : DailyRewardClaimResult
    data class Rejected(val reason: String) : DailyRewardClaimResult
}

data class GameProfileSnapshot(
    val coins: Int = 260,
    val gems: Int = 10,
    val fortuneWheelSpins: Int = 0,
    val permanentNoAds: Boolean = false,
    val adFreeUntilEpochMs: Long = 0L,
    val verifiedStoreCoins: Int = 0,
    val verifiedStoreGems: Int = 0,
    val verifiedStoreSpins: Int = 0,
    val dailyRewardDay: Int = 0,
    val lastDailyRewardEpochMs: Long = 0L,
    val selectedWeaponId: String = "pulse_pistol",
    val selectedPlayerSkinId: String = SkinCatalog.DEFAULT_PLAYER_SKIN_ID,
    val weaponSkinIds: Map<String, String> = emptyMap(),
    val unlockedSkinIds: Set<String> = setOf(
        SkinCatalog.DEFAULT_PLAYER_SKIN_ID,
        SkinCatalog.DEFAULT_GUN_SKIN_ID
    ),
    val customRooms: List<CustomRoomSpec> = emptyList(),
    val playerStats: PlayerUpgradeState = PlayerUpgradeState(),
    val weaponLevels: Map<String, WeaponUpgradeLevels> = emptyMap(),
    val stageProgress: Map<Int, StageProgressEntity> = emptyMap(),
    val challengeProgress: Map<String, ChallengeProgressEntity> = emptyMap(),
    val watchedFilmIds: Set<String> = emptySet(),
    val claimedAchievementIds: Set<String> = emptySet(),
    val totalKills: Int = 0,
    val totalRuns: Int = 0,
    val isReady: Boolean = false
) {
    fun adStatusAt(nowEpochMs: Long = System.currentTimeMillis()): AdSuppressionStatus =
        AdSuppressionPolicy.evaluate(permanentNoAds, adFreeUntilEpochMs, nowEpochMs)

    fun areAdsDisabledAt(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        AdSuppressionPolicy.areAdsDisabled(permanentNoAds, adFreeUntilEpochMs, nowEpochMs)

    val nextDailyRewardDay: Int
        get() = (dailyRewardDay % DailyRewardCatalog.CYCLE_DAYS) + 1

    fun canClaimDailyRewardAt(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        lastDailyRewardEpochMs <= 0L || (nowEpochMs - lastDailyRewardEpochMs) >= DAILY_REWARD_COOLDOWN_MS

    fun dailyRewardRemainingMsAt(nowEpochMs: Long = System.currentTimeMillis()): Long =
        if (lastDailyRewardEpochMs <= 0L) 0L
        else (DAILY_REWARD_COOLDOWN_MS - (nowEpochMs - lastDailyRewardEpochMs)).coerceAtLeast(0L)

    val operativeRankTitle: String
        get() = when {
            totalKills >= 2500 -> "IMMORTAL TITAN"
            totalKills >= 1200 -> "OMEGA COMMANDER"
            totalKills >= 500 -> "VOID VANGUARD"
            totalKills >= 180 -> "SHADOW HUNTER"
            totalKills >= 60 -> "NEON OPERATIVE"
            else -> "CADET"
        }

    val completedStoryStagesCount: Int
        get() = stageProgress.values.count { it.completed }

    val isLanUnlocked: Boolean
        get() = completedStoryStagesCount >= LAN_REQUIRED_STORY_STAGES

    companion object {
        const val LAN_REQUIRED_STORY_STAGES = 5
        const val DAILY_REWARD_COOLDOWN_MS: Long = 20L * 60L * 60L * 1000L // 20h window
    }

    val unlockedWeaponsCount: Int
        get() = WeaponCatalog.weapons.count { levelsForWeapon(it.id).unlocked }

    fun unlockedCountForCategory(category: WeaponCategory): Int =
        WeaponCatalog.weapons.count { it.category == category && levelsForWeapon(it.id).unlocked }

    val totalWeaponStatUpgradesPurchased: Int
        get() = WeaponCatalog.weapons.sumOf { spec ->
            val lv = levelsForWeapon(spec.id)
            (lv.fireRateLevel - 1) +
                (lv.magSizeLevel - 1) +
                (lv.damageLevel - 1) +
                (lv.reloadSpeedLevel - 1) +
                (lv.recoilControlLevel - 1) +
                (lv.bulletVelocityLevel - 1) +
                (lv.armorShredLevel - 1) +
                (lv.critAmplifierLevel - 1) +
                (lv.elementalChargeLevel - 1) +
                (lv.targetLockLevel - 1) +
                (lv.specialSkillLevel - 1)
        }

    val totalMaxedWeaponStats: Int
        get() = WeaponCatalog.weapons.sumOf { levelsForWeapon(it.id).maxedStatCount }

    val fullyUpgradedWeaponsCount: Int
        get() = WeaponCatalog.weapons.count { levelsForWeapon(it.id).isFullyUpgraded }

    val totalCampaignStars: Int
        get() = stageProgress.values.sumOf { it.bestStars }

    val totalChallengesCleared: Int
        get() = challengeProgress.values.sumOf { it.completedCount }

    fun levelsForWeapon(weaponId: String): WeaponUpgradeLevels =
        weaponLevels[weaponId] ?: WeaponUpgradeLevels(
            weaponId = weaponId,
            unlocked = weaponId == "pulse_pistol"
        )

    fun skinIdForWeapon(weaponId: String): String =
        weaponSkinIds[weaponId] ?: SkinCatalog.DEFAULT_GUN_SKIN_ID

    fun isGunSkinUnlocked(weaponId: String, skin: GunSkinSpec): Boolean =
        skin.id == SkinCatalog.DEFAULT_GUN_SKIN_ID ||
            SkinCatalog.weaponSkinUnlockKey(weaponId, skin.id) in unlockedSkinIds
}

class GameRepository(
    private val dao: GameDao,
    private val frameClock: ShaderFrameClock = ShaderFrameClock.volatileForTests(),
    private val onSyncMismatch: ((Int) -> Unit)? = null
) {
    private val mutationLock = Mutex()

    private val baseFlow = combine(
        dao.observeProfile(),
        dao.observeWeapons(),
        dao.observeStages(),
        dao.observeChallenges(),
        dao.observeWatchedFilms()
    ) { profile, weapons, stages, challenges, watchedFilms ->
        val p = profile ?: PlayerProfileEntity(
            coins = ShaderFrameClock.defaultPitchStride(),
            gems = ShaderFrameClock.defaultGainStride()
        )
        val weaponMap = WeaponCatalog.weapons.associate { spec ->
            val saved = weapons.firstOrNull { it.weaponId == spec.id }
            spec.id to WeaponUpgradeLevels(
                weaponId = spec.id,
                unlocked = saved?.unlocked ?: (spec.id == "pulse_pistol"),
                fireRateLevel = saved?.fireRateLevel ?: 1,
                magSizeLevel = saved?.magSizeLevel ?: 1,
                damageLevel = saved?.damageLevel ?: 1,
                reloadSpeedLevel = saved?.reloadSpeedLevel ?: 1,
                recoilControlLevel = saved?.recoilControlLevel ?: 1,
                bulletVelocityLevel = saved?.bulletVelocityLevel ?: 1,
                armorShredLevel = saved?.armorShredLevel ?: 1,
                critAmplifierLevel = saved?.critAmplifierLevel ?: 1,
                elementalChargeLevel = saved?.elementalChargeLevel ?: 1,
                targetLockLevel = saved?.targetLockLevel ?: 1,
                specialSkillLevel = saved?.specialSkillLevel ?: 1
            )
        }
        val weaponSkinMap = weapons.associate { it.weaponId to it.equippedSkinId }
        val stageMap = StageCatalog.stages.associate { stage ->
            val saved = stages.firstOrNull { it.stageId == stage.id }
            stage.id to (saved ?: StageProgressEntity(
                stageId = stage.id,
                unlocked = stage.id == 1
            ))
        }
        val challengeMap = challenges.associateBy { it.challengeId }
        val watchedSet = watchedFilms.map { it.filmId }.toSet()

        GameProfileSnapshot(
            coins = p.coins,
            gems = p.gems,
            fortuneWheelSpins = p.fortuneWheelSpins,
            permanentNoAds = p.permanentNoAds,
            adFreeUntilEpochMs = p.adFreeUntilEpochMs,
            verifiedStoreCoins = p.verifiedStoreCoins,
            verifiedStoreGems = p.verifiedStoreGems,
            verifiedStoreSpins = p.verifiedStoreSpins,
            dailyRewardDay = p.dailyRewardDay,
            lastDailyRewardEpochMs = p.lastDailyRewardEpochMs,
            selectedWeaponId = p.selectedWeaponId,
            selectedPlayerSkinId = p.selectedPlayerSkinId,
            weaponSkinIds = weaponSkinMap,
            playerStats = PlayerUpgradeState(
                healthLevel = p.healthLevel,
                speedLevel = p.speedLevel,
                staminaRecoveryLevel = p.staminaRecoveryLevel,
                boostLevel = p.boostLevel,
                fieldMagnetLevel = p.fieldMagnetLevel,
                overdriveLevel = p.overdriveLevel,
                nanoRegenLevel = p.nanoRegenLevel,
                critModuleLevel = p.critModuleLevel,
                armorPlatingLevel = p.armorPlatingLevel,
                kineticSurgeLevel = p.kineticSurgeLevel,
                phaseEvasionLevel = p.phaseEvasionLevel,
                salvageScannerLevel = p.salvageScannerLevel,
                cooldownMatrixLevel = p.cooldownMatrixLevel,
                overdriveUnlocked = p.overdriveUnlocked,
                driveCharges = p.driveCharges
            ),
            weaponLevels = weaponMap,
            stageProgress = stageMap,
            challengeProgress = challengeMap,
            watchedFilmIds = watchedSet,
            totalKills = p.totalKills,
            totalRuns = p.totalRuns,
            isReady = profile != null
        )
    }

    val processedPurchases: Flow<List<ProcessedPurchaseEntity>> = dao.observeProcessedPurchases()

    val profileSnapshot: Flow<GameProfileSnapshot> = combine(
        baseFlow,
        dao.observeClaimedAchievements(),
        dao.observeUnlockedSkins(),
        dao.observeCustomRooms()
    ) { snapshot, claimed, unlockedSkins, customRooms ->
        val skinSet = buildSet {
            add(SkinCatalog.DEFAULT_PLAYER_SKIN_ID)
            add(SkinCatalog.DEFAULT_GUN_SKIN_ID)
            unlockedSkins.forEach { add(it.skinId) }
        }
        val decodedRooms = customRooms.mapNotNull { CustomRoomSpec.decode(it.jsonPayload) }
        val assembled = snapshot.copy(
            claimedAchievementIds = claimed.map { it.achievementId }.toSet(),
            unlockedSkinIds = skinSet,
            customRooms = decodedRooms
        )
        if (assembled.isReady && !frameClock.isFenceOpen()) {
            val sample = ShaderFrameClock.sampleFromSnapshot(assembled)
            if (!frameClock.matchesPipelineFrame(sample)) {
                val safeSample = frameClock.peekLatestSampleOrNull() ?: ShaderFrameClock.defaultPipelineSample()
                onSyncMismatch?.invoke(105)
                applyFallbackSample(assembled, safeSample)
            } else {
                assembled
            }
        } else {
            assembled
        }
    }

    private fun applyFallbackSample(
        snapshot: GameProfileSnapshot,
        safePoint: FrameClockSample
    ): GameProfileSnapshot {
        val rec = safePoint.layerSpec
        if (rec == null) {
            return snapshot.copy(
                coins = safePoint.s0.coerceAtLeast(0),
                gems = safePoint.s1.coerceAtLeast(0),
                fortuneWheelSpins = safePoint.w0.coerceAtLeast(0),
                permanentNoAds = safePoint.n0,
                adFreeUntilEpochMs = safePoint.a0.coerceAtLeast(0L),
                verifiedStoreCoins = safePoint.vc0.coerceAtLeast(0),
                verifiedStoreGems = safePoint.vg0.coerceAtLeast(0),
                verifiedStoreSpins = safePoint.vw0.coerceAtLeast(0),
                dailyRewardDay = safePoint.dr0.coerceAtLeast(0),
                lastDailyRewardEpochMs = safePoint.ld0.coerceAtLeast(0L),
                totalKills = safePoint.k0.coerceAtLeast(0),
                totalRuns = safePoint.r0.coerceAtLeast(0),
                playerStats = snapshot.playerStats.copy(overdriveUnlocked = safePoint.f0)
            )
        }
        val safeStats = PlayerUpgradeState(
            healthLevel = rec.bands.getOrElse(0) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            speedLevel = rec.bands.getOrElse(1) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            staminaRecoveryLevel = rec.bands.getOrElse(2) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            boostLevel = rec.bands.getOrElse(3) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            fieldMagnetLevel = rec.bands.getOrElse(4) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            overdriveLevel = rec.bands.getOrElse(5) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            nanoRegenLevel = rec.bands.getOrElse(6) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            critModuleLevel = rec.bands.getOrElse(7) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            armorPlatingLevel = rec.bands.getOrElse(8) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            kineticSurgeLevel = rec.bands.getOrElse(9) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            phaseEvasionLevel = rec.bands.getOrElse(10) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            salvageScannerLevel = rec.bands.getOrElse(11) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            cooldownMatrixLevel = rec.bands.getOrElse(12) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
            overdriveUnlocked = rec.f0,
            driveCharges = snapshot.playerStats.driveCharges.coerceAtLeast(0)
        )
        val safeWeapons = WeaponCatalog.weapons.associate { spec ->
            val saved = rec.slots[spec.id]
            val unlocked = saved?.first ?: (spec.id == "pulse_pistol")
            val lvs = saved?.second
            spec.id to WeaponUpgradeLevels(
                weaponId = spec.id,
                unlocked = unlocked,
                fireRateLevel = lvs?.getOrElse(0) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                magSizeLevel = lvs?.getOrElse(1) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                damageLevel = lvs?.getOrElse(2) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                reloadSpeedLevel = lvs?.getOrElse(3) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                recoilControlLevel = lvs?.getOrElse(4) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                bulletVelocityLevel = lvs?.getOrElse(5) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                armorShredLevel = lvs?.getOrElse(6) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                critAmplifierLevel = lvs?.getOrElse(7) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                elementalChargeLevel = lvs?.getOrElse(8) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                targetLockLevel = lvs?.getOrElse(9) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                specialSkillLevel = lvs?.getOrElse(10) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1
            )
        }
        val safeStages = StageCatalog.stages.associate { stage ->
            val cur = snapshot.stageProgress[stage.id]
            val completed = stage.id in rec.stages
            val unlocked = stage.id in rec.openStages || stage.id == 1
            stage.id to StageProgressEntity(
                stageId = stage.id,
                unlocked = unlocked,
                completed = completed,
                bestStars = rec.stages[stage.id] ?: 0,
                highScore = cur?.highScore ?: 0
            )
        }
        return snapshot.copy(
            coins = rec.p0.coerceAtLeast(0),
            gems = rec.p1.coerceAtLeast(0),
            fortuneWheelSpins = rec.w0.coerceAtLeast(0),
            permanentNoAds = rec.n0,
            adFreeUntilEpochMs = rec.a0.coerceAtLeast(0L),
            verifiedStoreCoins = rec.vc0.coerceAtLeast(0),
            verifiedStoreGems = rec.vg0.coerceAtLeast(0),
            verifiedStoreSpins = rec.vw0.coerceAtLeast(0),
            dailyRewardDay = rec.dr0.coerceAtLeast(0),
            lastDailyRewardEpochMs = rec.ld0.coerceAtLeast(0L),
            totalKills = rec.k0.coerceAtLeast(0),
            totalRuns = rec.r0.coerceAtLeast(0),
            playerStats = safeStats,
            weaponLevels = safeWeapons,
            stageProgress = safeStages,
            claimedAchievementIds = rec.tags,
            unlockedSkinIds = rec.layers
        )
    }

    private suspend fun sampleCurrentDbLocked(): FrameClockSample {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val weapons = dao.getWeaponsOnce()
        val stages = dao.getStagesOnce()
        val claimed = dao.getClaimedAchievementsOnce()
        val skins = dao.getUnlockedSkinsOnce()
        return ShaderFrameClock.sampleFromEntities(profile, weapons, stages, claimed, skins)
    }

    private suspend fun commitCurrentDbLocked() {
        val sample = sampleCurrentDbLocked()
        frameClock.commitFrameSample(sample)
    }

    private suspend fun applyBaselineToDbLocked(restored: FrameClockSample) {
        val rec: FrameLayerSpec? = restored.layerSpec
        val currentProfile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val currentWeapons = dao.getWeaponsOnce()
        val currentStages = dao.getStagesOnce()

        frameClock.withFrameFence {
            if (rec == null) {
                dao.upsertProfile(
                    currentProfile.copy(
                        coins = restored.s0.coerceAtLeast(0),
                        gems = restored.s1.coerceAtLeast(0),
                        fortuneWheelSpins = restored.w0.coerceAtLeast(0),
                        permanentNoAds = restored.n0,
                        adFreeUntilEpochMs = restored.a0.coerceAtLeast(0L),
                        verifiedStoreCoins = restored.vc0.coerceAtLeast(0),
                        verifiedStoreGems = restored.vg0.coerceAtLeast(0),
                        verifiedStoreSpins = restored.vw0.coerceAtLeast(0),
                        dailyRewardDay = restored.dr0.coerceAtLeast(0),
                        lastDailyRewardEpochMs = restored.ld0.coerceAtLeast(0L),
                        totalKills = restored.k0.coerceAtLeast(0),
                        totalRuns = restored.r0.coerceAtLeast(0),
                        overdriveUnlocked = restored.f0
                    )
                )
            } else {
                val safeWeapons = WeaponCatalog.weapons.map { spec ->
                    val st = rec.slots[spec.id]
                    val existing = currentWeapons.firstOrNull { it.weaponId == spec.id }
                    val lvs = st?.second
                    val unlocked = st?.first ?: (spec.id == "pulse_pistol")
                    val validSkin = existing?.equippedSkinId?.takeIf { sid ->
                        val specSkin = SkinCatalog.gunSkinForWeapon(spec.id, sid)
                        specSkin != null && (specSkin.id == SkinCatalog.DEFAULT_GUN_SKIN_ID || SkinCatalog.weaponSkinUnlockKey(spec.id, sid) in rec.layers)
                    } ?: SkinCatalog.DEFAULT_GUN_SKIN_ID
                    WeaponProgressEntity(
                        weaponId = spec.id,
                        unlocked = unlocked,
                        fireRateLevel = lvs?.getOrElse(0) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        magSizeLevel = lvs?.getOrElse(1) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        damageLevel = lvs?.getOrElse(2) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        reloadSpeedLevel = lvs?.getOrElse(3) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        recoilControlLevel = lvs?.getOrElse(4) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        bulletVelocityLevel = lvs?.getOrElse(5) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        armorShredLevel = lvs?.getOrElse(6) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        critAmplifierLevel = lvs?.getOrElse(7) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        elementalChargeLevel = lvs?.getOrElse(8) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        targetLockLevel = lvs?.getOrElse(9) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        specialSkillLevel = lvs?.getOrElse(10) { 1 }?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                        equippedSkinId = validSkin
                    )
                }
                val validSelectedWeapon = currentProfile.selectedWeaponId.takeIf { wid ->
                    safeWeapons.any { it.weaponId == wid && it.unlocked }
                } ?: "pulse_pistol"
                val validSelectedPlayerSkin = currentProfile.selectedPlayerSkinId.takeIf { sid ->
                    sid == SkinCatalog.DEFAULT_PLAYER_SKIN_ID || sid in rec.layers
                } ?: SkinCatalog.DEFAULT_PLAYER_SKIN_ID

                dao.upsertProfile(
                    currentProfile.copy(
                        coins = rec.p0.coerceAtLeast(0),
                        gems = rec.p1.coerceAtLeast(0),
                        fortuneWheelSpins = rec.w0.coerceAtLeast(0),
                        permanentNoAds = rec.n0,
                        adFreeUntilEpochMs = rec.a0.coerceAtLeast(0L),
                        verifiedStoreCoins = rec.vc0.coerceAtLeast(0),
                        verifiedStoreGems = rec.vg0.coerceAtLeast(0),
                        verifiedStoreSpins = rec.vw0.coerceAtLeast(0),
                        dailyRewardDay = rec.dr0.coerceAtLeast(0),
                        lastDailyRewardEpochMs = rec.ld0.coerceAtLeast(0L),
                        selectedWeaponId = validSelectedWeapon,
                        selectedPlayerSkinId = validSelectedPlayerSkin,
                        healthLevel = rec.bands.getOrElse(0) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        speedLevel = rec.bands.getOrElse(1) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        staminaRecoveryLevel = rec.bands.getOrElse(2) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        boostLevel = rec.bands.getOrElse(3) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        fieldMagnetLevel = rec.bands.getOrElse(4) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        overdriveLevel = rec.bands.getOrElse(5) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        overdriveUnlocked = rec.f0,
                        nanoRegenLevel = rec.bands.getOrElse(6) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        critModuleLevel = rec.bands.getOrElse(7) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        armorPlatingLevel = rec.bands.getOrElse(8) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        kineticSurgeLevel = rec.bands.getOrElse(9) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        phaseEvasionLevel = rec.bands.getOrElse(10) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        salvageScannerLevel = rec.bands.getOrElse(11) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        cooldownMatrixLevel = rec.bands.getOrElse(12) { 1 }.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                        totalKills = rec.k0.coerceAtLeast(0),
                        totalRuns = rec.r0.coerceAtLeast(0)
                    )
                )
                dao.clearWeapons()
                dao.upsertWeapons(safeWeapons)

                val safeStages = StageCatalog.stages.map { stage ->
                    val existing = currentStages.firstOrNull { it.stageId == stage.id }
                    val completed = stage.id in rec.stages
                    val unlocked = stage.id in rec.openStages || stage.id == 1
                    StageProgressEntity(
                        stageId = stage.id,
                        unlocked = unlocked,
                        completed = completed,
                        bestStars = rec.stages[stage.id] ?: 0,
                        highScore = existing?.highScore ?: 0
                    )
                }
                dao.clearStages()
                dao.upsertStages(safeStages)

                dao.clearClaimedAchievements()
                if (rec.tags.isNotEmpty()) {
                    dao.upsertClaimedAchievements(
                        rec.tags.map { ClaimedAchievementEntity(achievementId = it) }
                    )
                }

                dao.clearUnlockedSkins()
                val safeSkins = buildSet {
                    add(SkinCatalog.DEFAULT_PLAYER_SKIN_ID)
                    add(SkinCatalog.DEFAULT_GUN_SKIN_ID)
                    addAll(rec.layers)
                }
                dao.upsertUnlockedSkins(safeSkins.map { UnlockedSkinEntity(skinId = it) })
            }
        }
        commitCurrentDbLocked()
    }

    private suspend fun reconcilePipelineLocked(): Boolean {
        val profile = dao.getProfileOnce() ?: return true
        val weapons = dao.getWeaponsOnce()
        val stages = dao.getStagesOnce()
        val claimed = dao.getClaimedAchievementsOnce()
        val skins = dao.getUnlockedSkinsOnce()
        val currentSample = ShaderFrameClock.sampleFromEntities(profile, weapons, stages, claimed, skins)

        val completedStagesCount = stages.count { it.completed }

        return when (
            val outcome = frameClock.reconcilePipelineFrame(
                current = currentSample,
                b0 = 0,
                b1 = 0,
                stageCount = completedStagesCount
            )
        ) {
            ClockSyncOutcome.Aligned -> true
            is ClockSyncOutcome.Rebased -> {
                applyBaselineToDbLocked(outcome.sample)
                onSyncMismatch?.invoke(outcome.code)
                false
            }
        }
    }

    suspend fun reconcileClockNow(): Boolean = mutationLock.withLock {
        reconcilePipelineLocked()
    }

    suspend fun ensureSeeded() {
        mutationLock.withLock {
            seedLocked()
        }
    }

    private suspend fun seedLocked() {
        val isFirstInit = dao.getProfileOnce() == null
        val coeffsOk = ShaderFrameClock.validateDspCoefficients()
        frameClock.withFrameFence {
            if (isFirstInit) {
                dao.upsertProfile(
                    PlayerProfileEntity(
                        id = 1,
                        coins = ShaderFrameClock.defaultPitchStride(),
                        gems = ShaderFrameClock.defaultGainStride(),
                        selectedWeaponId = "pulse_pistol",
                        selectedPlayerSkinId = SkinCatalog.DEFAULT_PLAYER_SKIN_ID
                    )
                )
                val starterRoom = CustomRoomSpec.fromTemplate(
                    id = "room_starter_1",
                    name = "Vanguard Sandbox",
                    preset = RoomTemplatePreset.FOUR_CORNERS
                )
                dao.upsertCustomRoom(
                    CustomRoomEntity(
                        roomId = starterRoom.id,
                        name = starterRoom.name,
                        jsonPayload = starterRoom.encode(),
                        updatedAtMs = starterRoom.updatedAtMs
                    )
                )
            }
            val initialWeapons = WeaponCatalog.weapons.map { spec ->
                WeaponProgressEntity(
                    weaponId = spec.id,
                    unlocked = spec.id == "pulse_pistol"
                )
            }
            dao.insertWeaponsIfAbsent(initialWeapons)

            val initialStages = StageCatalog.stages.map { stage ->
                StageProgressEntity(
                    stageId = stage.id,
                    unlocked = stage.id == 1
                )
            }
            dao.insertStagesIfAbsent(initialStages)

            dao.insertUnlockedSkinsIfAbsent(
                listOf(
                    UnlockedSkinEntity(SkinCatalog.DEFAULT_PLAYER_SKIN_ID),
                    UnlockedSkinEntity(SkinCatalog.DEFAULT_GUN_SKIN_ID)
                )
            )
        }
        if (isFirstInit) {
            val baseline = ShaderFrameClock.defaultPipelineSample()
            val seededSample = sampleCurrentDbLocked()
            if (!coeffsOk || !seededSample.matchesSample(baseline)) {
                applyBaselineToDbLocked(baseline)
                onSyncMismatch?.invoke(108)
            } else {
                frameClock.commitFrameSample(seededSample)
            }
        } else {
            reconcilePipelineLocked()
        }
    }

    /** Clears only local device data and reseeds a fresh baseline (#26). Does not touch Cloud Save. */
    suspend fun clearAllLocalData() = mutationLock.withLock {
        frameClock.withFrameFence {
            dao.clearAllLocalData()
            seedLocked()
            commitCurrentDbLocked()
        }
    }

    suspend fun selectWeapon(weaponId: String): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val weapon = dao.getWeaponOnce(weaponId) ?: return@withLock false
        if (!weapon.unlocked) return@withLock false
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        frameClock.withFrameFence {
            dao.upsertProfile(profile.copy(selectedWeaponId = weaponId))
        }
        true
    }

    suspend fun unlockWeapon(weaponId: String): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val spec = WeaponCatalog.byId(weaponId)
        if (spec.isRealMoneyWeapon) {
            return@withLock false
        }
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val existing = dao.getWeaponOnce(weaponId) ?: WeaponProgressEntity(weaponId, unlocked = false)
        if (existing.unlocked) return@withLock true
        if (spec.id != "pulse_pistol" && spec.unlockCost <= 0) {
            onSyncMismatch?.invoke(109)
            return@withLock false
        }

        val canAfford = when (spec.currency) {
            CurrencyType.COINS -> profile.coins >= spec.unlockCost
            CurrencyType.GEMS -> profile.gems >= spec.unlockCost
        }
        if (!canAfford) return@withLock false

        val updatedProfile = when (spec.currency) {
            CurrencyType.COINS -> profile.copy(
                coins = profile.coins - spec.unlockCost,
                selectedWeaponId = weaponId
            )
            CurrencyType.GEMS -> profile.copy(
                gems = profile.gems - spec.unlockCost,
                selectedWeaponId = weaponId
            )
        }
        frameClock.withFrameFence {
            dao.upsertProfile(updatedProfile)
            dao.upsertWeapon(existing.copy(unlocked = true))
            commitCurrentDbLocked()
        }
        true
    }

    /** Per-weapon stat upgrade: first 5 slots (Lv 1->6) use Coins, last 5 slots (Lv 6->11) use Gems. */
    suspend fun upgradeWeaponStat(weaponId: String, stat: UpgradeStatType): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val profile = dao.getProfileOnce() ?: return@withLock false
        val spec = WeaponCatalog.byId(weaponId)
        val weaponEntity = dao.getWeaponOnce(weaponId)
            ?: WeaponProgressEntity(weaponId = weaponId, unlocked = spec.id == "pulse_pistol")
        if (!weaponEntity.unlocked) return@withLock false

        val currentLevel = when (stat) {
            UpgradeStatType.FIRE_RATE -> weaponEntity.fireRateLevel
            UpgradeStatType.MAGAZINE_SIZE -> weaponEntity.magSizeLevel
            UpgradeStatType.DAMAGE -> weaponEntity.damageLevel
            UpgradeStatType.RELOAD_SPEED -> weaponEntity.reloadSpeedLevel
            UpgradeStatType.RECOIL_CONTROL -> weaponEntity.recoilControlLevel
            UpgradeStatType.BULLET_VELOCITY -> weaponEntity.bulletVelocityLevel
            UpgradeStatType.ARMOR_SHRED -> weaponEntity.armorShredLevel
            UpgradeStatType.CRIT_AMPLIFIER -> weaponEntity.critAmplifierLevel
            UpgradeStatType.ELEMENTAL_CHARGE -> weaponEntity.elementalChargeLevel
            UpgradeStatType.TARGET_LOCK -> weaponEntity.targetLockLevel
            UpgradeStatType.SPECIAL_SKILL -> weaponEntity.specialSkillLevel
        }
        if (currentLevel >= spec.maxUpgradeLevel) return@withLock false

        val costSpec = spec.upgradeCostSpec(stat, currentLevel)
        if (costSpec.amount <= 0) {
            onSyncMismatch?.invoke(109)
            return@withLock false
        }
        val nextProfile = when (costSpec.currency) {
            CurrencyType.COINS -> {
                if (profile.coins < costSpec.amount) return@withLock false
                profile.copy(coins = profile.coins - costSpec.amount)
            }
            CurrencyType.GEMS -> {
                if (profile.gems < costSpec.amount) return@withLock false
                profile.copy(gems = profile.gems - costSpec.amount)
            }
        }

        val updatedWeapon = when (stat) {
            UpgradeStatType.FIRE_RATE -> weaponEntity.copy(fireRateLevel = currentLevel + 1)
            UpgradeStatType.MAGAZINE_SIZE -> weaponEntity.copy(magSizeLevel = currentLevel + 1)
            UpgradeStatType.DAMAGE -> weaponEntity.copy(damageLevel = currentLevel + 1)
            UpgradeStatType.RELOAD_SPEED -> weaponEntity.copy(reloadSpeedLevel = currentLevel + 1)
            UpgradeStatType.RECOIL_CONTROL -> weaponEntity.copy(recoilControlLevel = currentLevel + 1)
            UpgradeStatType.BULLET_VELOCITY -> weaponEntity.copy(bulletVelocityLevel = currentLevel + 1)
            UpgradeStatType.ARMOR_SHRED -> weaponEntity.copy(armorShredLevel = currentLevel + 1)
            UpgradeStatType.CRIT_AMPLIFIER -> weaponEntity.copy(critAmplifierLevel = currentLevel + 1)
            UpgradeStatType.ELEMENTAL_CHARGE -> weaponEntity.copy(elementalChargeLevel = currentLevel + 1)
            UpgradeStatType.TARGET_LOCK -> weaponEntity.copy(targetLockLevel = currentLevel + 1)
            UpgradeStatType.SPECIAL_SKILL -> weaponEntity.copy(specialSkillLevel = currentLevel + 1)
        }
        frameClock.withFrameFence {
            dao.upsertProfile(nextProfile)
            dao.upsertWeapon(updatedWeapon)
            commitCurrentDbLocked()
        }
        true
    }

    /** Purchase 1 consumable Drive Mode charge for 50 Gems (no auto-recharge; 5s duration; 2.5s post-use wait). */
    suspend fun buyDriveModeCharge(): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val cost = PlayerUpgradeState.DRIVE_MODE_CHARGE_GEMS
        if (profile.gems < cost) return@withLock false
        frameClock.withFrameFence {
            dao.upsertProfile(
                profile.copy(
                    gems = profile.gems - cost,
                    driveCharges = profile.driveCharges + 1
                )
            )
            commitCurrentDbLocked()
        }
        true
    }

    /** Consume 1 stored Drive Mode charge when activated in combat. */
    suspend fun consumeDriveModeCharge(): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val profile = dao.getProfileOnce() ?: return@withLock false
        if (profile.driveCharges <= 0) return@withLock false
        frameClock.withFrameFence {
            dao.upsertProfile(profile.copy(driveCharges = (profile.driveCharges - 1).coerceAtLeast(0)))
            commitCurrentDbLocked()
        }
        true
    }

    /** Pilot upgrade: first 5 slots (Lv 1->6) use Coins, last 5 slots (Lv 6->11) use Gems. */
    suspend fun upgradePlayerStat(stat: PlayerStatType): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val profile = dao.getProfileOnce() ?: return@withLock false
        val state = PlayerUpgradeState(
            healthLevel = profile.healthLevel,
            speedLevel = profile.speedLevel,
            staminaRecoveryLevel = profile.staminaRecoveryLevel,
            boostLevel = profile.boostLevel,
            fieldMagnetLevel = profile.fieldMagnetLevel,
            overdriveLevel = profile.overdriveLevel,
            nanoRegenLevel = profile.nanoRegenLevel,
            critModuleLevel = profile.critModuleLevel,
            armorPlatingLevel = profile.armorPlatingLevel,
            kineticSurgeLevel = profile.kineticSurgeLevel,
            phaseEvasionLevel = profile.phaseEvasionLevel,
            salvageScannerLevel = profile.salvageScannerLevel,
            cooldownMatrixLevel = profile.cooldownMatrixLevel,
            overdriveUnlocked = profile.overdriveUnlocked,
            driveCharges = profile.driveCharges
        )
        val currentLevel = state.levelFor(stat)
        if (currentLevel >= PlayerUpgradeState.MAX_LEVEL) return@withLock false

        val costSpec = state.upgradeCostSpecFor(stat)
        if (costSpec.amount <= 0) {
            onSyncMismatch?.invoke(109)
            return@withLock false
        }
        val billedProfile = when (costSpec.currency) {
            CurrencyType.COINS -> {
                if (profile.coins < costSpec.amount) return@withLock false
                profile.copy(coins = profile.coins - costSpec.amount)
            }
            CurrencyType.GEMS -> {
                if (profile.gems < costSpec.amount) return@withLock false
                profile.copy(gems = profile.gems - costSpec.amount)
            }
        }

        val updatedProfile = when (stat) {
            PlayerStatType.MAX_HEALTH -> billedProfile.copy(healthLevel = currentLevel + 1)
            PlayerStatType.MOVE_SPEED -> billedProfile.copy(speedLevel = currentLevel + 1)
            PlayerStatType.STAMINA_RECOVERY -> billedProfile.copy(staminaRecoveryLevel = currentLevel + 1)
            PlayerStatType.BOOST_POWER -> billedProfile.copy(boostLevel = currentLevel + 1)
            PlayerStatType.SHIELD_MAGNET -> billedProfile.copy(fieldMagnetLevel = currentLevel + 1)
            PlayerStatType.NANO_REGEN -> billedProfile.copy(nanoRegenLevel = currentLevel + 1)
            PlayerStatType.CRIT_MODULES -> billedProfile.copy(critModuleLevel = currentLevel + 1)
            PlayerStatType.ARMOR_PLATING -> billedProfile.copy(armorPlatingLevel = currentLevel + 1)
            PlayerStatType.KINETIC_SURGE -> billedProfile.copy(kineticSurgeLevel = currentLevel + 1)
            PlayerStatType.PHASE_EVASION -> billedProfile.copy(phaseEvasionLevel = currentLevel + 1)
            PlayerStatType.SALVAGE_SCANNER -> billedProfile.copy(salvageScannerLevel = currentLevel + 1)
            PlayerStatType.COOLDOWN_MATRIX -> billedProfile.copy(cooldownMatrixLevel = currentLevel + 1)
        }
        frameClock.withFrameFence {
            dao.upsertProfile(updatedProfile)
            commitCurrentDbLocked()
        }
        true
    }

    /** 7-day daily login reward cycle (#2). */
    suspend fun claimDailyReward(
        nowEpochMs: Long = System.currentTimeMillis()
    ): DailyRewardClaimResult = mutationLock.withLock {
        if (!reconcilePipelineLocked()) {
            return@withLock DailyRewardClaimResult.Rejected("Save verification failed.")
        }
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val elapsed = nowEpochMs - profile.lastDailyRewardEpochMs
        if (profile.lastDailyRewardEpochMs > 0L && elapsed < GameProfileSnapshot.DAILY_REWARD_COOLDOWN_MS) {
            return@withLock DailyRewardClaimResult.CooldownActive(
                remainingMs = (GameProfileSnapshot.DAILY_REWARD_COOLDOWN_MS - elapsed).coerceAtLeast(0L)
            )
        }
        val nextDayNum = (profile.dailyRewardDay % DailyRewardCatalog.CYCLE_DAYS) + 1
        val reward = DailyRewardCatalog.forDay(nextDayNum)
        val updatedProfile = profile.copy(
            coins = profile.coins + reward.coins,
            gems = profile.gems + reward.gems,
            fortuneWheelSpins = profile.fortuneWheelSpins + reward.wheelSpins,
            dailyRewardDay = profile.dailyRewardDay + 1,
            lastDailyRewardEpochMs = nowEpochMs
        )
        frameClock.withFrameFence {
            dao.upsertProfile(updatedProfile)
            commitCurrentDbLocked()
        }
        DailyRewardClaimResult.Claimed(reward)
    }

    suspend fun markFilmWatched(filmId: String) {
        dao.markFilmWatched(WatchedFilmEntity(filmId = filmId))
    }

    suspend fun recordMissionOutcome(
        stageId: Int?,
        challengeId: String?,
        victory: Boolean,
        earnedCoins: Int,
        earnedGems: Int,
        kills: Int,
        score: Int,
        stars: Int
    ) = mutationLock.withLock {
        reconcilePipelineLocked()
        val (safeCoins, safeGems, suspicious) = ShaderFrameClock.normalizeMatchPayout(
            rawCoins = earnedCoins,
            rawGems = earnedGems,
            kills = kills,
            score = score,
            victory = victory
        )
        if (suspicious) {
            onSyncMismatch?.invoke(106)
        }
        val finalCoins = if (suspicious) 0 else safeCoins
        val finalGems = if (suspicious) 0 else safeGems
        val safeKills = kills.coerceIn(0, 50_000)

        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        frameClock.withFrameFence {
            dao.upsertProfile(
                profile.copy(
                    coins = profile.coins + finalCoins,
                    gems = profile.gems + finalGems,
                    totalKills = profile.totalKills + safeKills,
                    totalRuns = profile.totalRuns + 1
                )
            )

            if (victory && stageId != null && stageId > 0) {
                val currentStage = dao.getStageOnce(stageId)
                    ?: StageProgressEntity(stageId = stageId, unlocked = true)
                dao.upsertStage(
                    currentStage.copy(
                        unlocked = true,
                        completed = true,
                        bestStars = maxOf(currentStage.bestStars, stars.coerceIn(0, 3)),
                        highScore = maxOf(currentStage.highScore, score.coerceAtLeast(0))
                    )
                )
                val nextStageId = stageId + 1
                if (StageCatalog.stages.any { it.id == nextStageId }) {
                    val nextStage = dao.getStageOnce(nextStageId)
                        ?: StageProgressEntity(stageId = nextStageId, unlocked = true)
                    if (!nextStage.unlocked) {
                        dao.upsertStage(nextStage.copy(unlocked = true))
                    }
                }
            }

            if (victory && challengeId != null) {
                val existing = dao.getChallengeOnce(challengeId)
                    ?: ChallengeProgressEntity(challengeId = challengeId)
                dao.upsertChallenge(
                    existing.copy(
                        completedCount = existing.completedCount + 1,
                        bestScore = maxOf(existing.bestScore, score.coerceAtLeast(0))
                    )
                )
            }
            commitCurrentDbLocked()
        }
    }

    suspend fun unlockPlayerSkin(skinId: String): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val spec = SkinCatalog.playerSkins.firstOrNull { it.id == skinId } ?: return@withLock false
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val isStarter = spec.id == SkinCatalog.DEFAULT_PLAYER_SKIN_ID
        if (!isStarter && spec.cost <= 0) {
            onSyncMismatch?.invoke(109)
            return@withLock false
        }
        val alreadyUnlocked = isStarter || dao.getUnlockedSkinOnce(skinId) != null
        if (alreadyUnlocked) {
            frameClock.withFrameFence {
                dao.upsertProfile(profile.copy(selectedPlayerSkinId = skinId))
            }
            return@withLock true
        }
        val canAfford = when (spec.currency) {
            CurrencyType.COINS -> profile.coins >= spec.cost
            CurrencyType.GEMS -> profile.gems >= spec.cost
        }
        if (!canAfford) return@withLock false
        val updatedProfile = when (spec.currency) {
            CurrencyType.COINS -> profile.copy(
                coins = profile.coins - spec.cost,
                selectedPlayerSkinId = skinId
            )
            CurrencyType.GEMS -> profile.copy(
                gems = profile.gems - spec.cost,
                selectedPlayerSkinId = skinId
            )
        }
        frameClock.withFrameFence {
            dao.upsertProfile(updatedProfile)
            dao.upsertUnlockedSkin(UnlockedSkinEntity(skinId))
            commitCurrentDbLocked()
        }
        true
    }

    suspend fun equipPlayerSkin(skinId: String): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val spec = SkinCatalog.playerSkins.firstOrNull { it.id == skinId } ?: return@withLock false
        val unlocked = spec.id == SkinCatalog.DEFAULT_PLAYER_SKIN_ID || dao.getUnlockedSkinOnce(skinId) != null
        if (!unlocked) return@withLock false
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        frameClock.withFrameFence {
            dao.upsertProfile(profile.copy(selectedPlayerSkinId = skinId))
        }
        true
    }

    suspend fun unlockAndEquipGunSkin(weaponId: String, skinId: String): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val skinSpec = SkinCatalog.gunSkinForWeapon(weaponId, skinId) ?: return@withLock false
        if (skinSpec.weaponId != null && skinSpec.weaponId != weaponId) return@withLock false
        val isStarter = skinSpec.id == SkinCatalog.DEFAULT_GUN_SKIN_ID
        if (!isStarter && skinSpec.cost <= 0) {
            onSyncMismatch?.invoke(109)
            return@withLock false
        }
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val weapon = dao.getWeaponOnce(weaponId)
            ?: WeaponProgressEntity(weaponId = weaponId, unlocked = weaponId == "pulse_pistol")

        val unlockKey = SkinCatalog.weaponSkinUnlockKey(weaponId, skinId)
        val alreadyUnlocked = isStarter || dao.getUnlockedSkinOnce(unlockKey) != null
        if (!alreadyUnlocked) {
            val canAfford = when (skinSpec.currency) {
                CurrencyType.COINS -> profile.coins >= skinSpec.cost
                CurrencyType.GEMS -> profile.gems >= skinSpec.cost
            }
            if (!canAfford) return@withLock false
            val updatedProfile = when (skinSpec.currency) {
                CurrencyType.COINS -> profile.copy(coins = profile.coins - skinSpec.cost)
                CurrencyType.GEMS -> profile.copy(gems = profile.gems - skinSpec.cost)
            }
            frameClock.withFrameFence {
                dao.upsertProfile(updatedProfile)
                dao.upsertUnlockedSkin(UnlockedSkinEntity(unlockKey))
                dao.upsertWeapon(weapon.copy(equippedSkinId = skinId))
                commitCurrentDbLocked()
            }
        } else {
            frameClock.withFrameFence {
                dao.upsertWeapon(weapon.copy(equippedSkinId = skinId))
            }
        }
        true
    }

    suspend fun equipGunSkin(weaponId: String, skinId: String): Boolean = mutationLock.withLock {
        if (!reconcilePipelineLocked()) return@withLock false
        val skinSpec = SkinCatalog.gunSkinForWeapon(weaponId, skinId) ?: return@withLock false
        if (skinSpec.weaponId != null && skinSpec.weaponId != weaponId) return@withLock false
        val unlockKey = SkinCatalog.weaponSkinUnlockKey(weaponId, skinId)
        val unlocked = skinSpec.id == SkinCatalog.DEFAULT_GUN_SKIN_ID || dao.getUnlockedSkinOnce(unlockKey) != null
        if (!unlocked) return@withLock false
        val weapon = dao.getWeaponOnce(weaponId)
            ?: WeaponProgressEntity(weaponId = weaponId, unlocked = weaponId == "pulse_pistol")
        frameClock.withFrameFence {
            dao.upsertWeapon(weapon.copy(equippedSkinId = skinId))
        }
        true
    }

    suspend fun saveCustomRoom(room: CustomRoomSpec) = mutationLock.withLock {
        val updated = room.copy(
            name = room.name.trim().ifEmpty { "Custom Room" },
            updatedAtMs = System.currentTimeMillis()
        )
        dao.upsertCustomRoom(
            CustomRoomEntity(
                roomId = updated.id,
                name = updated.name,
                jsonPayload = updated.encode(),
                updatedAtMs = updated.updatedAtMs
            )
        )
    }

    suspend fun deleteCustomRoom(roomId: String) = mutationLock.withLock {
        dao.deleteCustomRoomById(roomId)
    }

    suspend fun exportCurrentSnapshot(): GameProfileSnapshot = mutationLock.withLock {
        reconcilePipelineLocked()
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val weapons = dao.getWeaponsOnce()
        val stages = dao.getStagesOnce()
        val challenges = dao.getChallengesOnce()
        val watchedFilms = dao.getWatchedFilmsOnce()
        val claimedAchievements = dao.getClaimedAchievementsOnce()
        val unlockedSkins = dao.getUnlockedSkinsOnce()
        val customRooms = dao.getCustomRoomsOnce()

        val weaponMap = WeaponCatalog.weapons.associate { spec ->
            val saved = weapons.firstOrNull { it.weaponId == spec.id }
            spec.id to WeaponUpgradeLevels(
                weaponId = spec.id,
                unlocked = saved?.unlocked ?: (spec.id == "pulse_pistol"),
                fireRateLevel = saved?.fireRateLevel ?: 1,
                magSizeLevel = saved?.magSizeLevel ?: 1,
                damageLevel = saved?.damageLevel ?: 1,
                reloadSpeedLevel = saved?.reloadSpeedLevel ?: 1,
                recoilControlLevel = saved?.recoilControlLevel ?: 1,
                bulletVelocityLevel = saved?.bulletVelocityLevel ?: 1,
                armorShredLevel = saved?.armorShredLevel ?: 1,
                critAmplifierLevel = saved?.critAmplifierLevel ?: 1,
                elementalChargeLevel = saved?.elementalChargeLevel ?: 1,
                targetLockLevel = saved?.targetLockLevel ?: 1,
                specialSkillLevel = saved?.specialSkillLevel ?: 1
            )
        }
        val weaponSkinMap = weapons.associate { it.weaponId to it.equippedSkinId }
        val stageMap = StageCatalog.stages.associate { stage ->
            val saved = stages.firstOrNull { it.stageId == stage.id }
            stage.id to (saved ?: StageProgressEntity(stageId = stage.id, unlocked = stage.id == 1))
        }
        val skinSet = buildSet {
            add(SkinCatalog.DEFAULT_PLAYER_SKIN_ID)
            add(SkinCatalog.DEFAULT_GUN_SKIN_ID)
            unlockedSkins.forEach { add(it.skinId) }
        }

        GameProfileSnapshot(
            coins = profile.coins,
            gems = profile.gems,
            fortuneWheelSpins = profile.fortuneWheelSpins,
            permanentNoAds = profile.permanentNoAds,
            adFreeUntilEpochMs = profile.adFreeUntilEpochMs,
            verifiedStoreCoins = profile.verifiedStoreCoins,
            verifiedStoreGems = profile.verifiedStoreGems,
            verifiedStoreSpins = profile.verifiedStoreSpins,
            dailyRewardDay = profile.dailyRewardDay,
            lastDailyRewardEpochMs = profile.lastDailyRewardEpochMs,
            selectedWeaponId = profile.selectedWeaponId,
            selectedPlayerSkinId = profile.selectedPlayerSkinId,
            weaponSkinIds = weaponSkinMap,
            unlockedSkinIds = skinSet,
            customRooms = customRooms.mapNotNull { CustomRoomSpec.decode(it.jsonPayload) },
            playerStats = PlayerUpgradeState(
                healthLevel = profile.healthLevel,
                speedLevel = profile.speedLevel,
                staminaRecoveryLevel = profile.staminaRecoveryLevel,
                boostLevel = profile.boostLevel,
                fieldMagnetLevel = profile.fieldMagnetLevel,
                overdriveLevel = profile.overdriveLevel,
                nanoRegenLevel = profile.nanoRegenLevel,
                critModuleLevel = profile.critModuleLevel,
                armorPlatingLevel = profile.armorPlatingLevel,
                kineticSurgeLevel = profile.kineticSurgeLevel,
                phaseEvasionLevel = profile.phaseEvasionLevel,
                salvageScannerLevel = profile.salvageScannerLevel,
                cooldownMatrixLevel = profile.cooldownMatrixLevel,
                overdriveUnlocked = profile.overdriveUnlocked,
                driveCharges = profile.driveCharges
            ),
            weaponLevels = weaponMap,
            stageProgress = stageMap,
            challengeProgress = challenges.associateBy { it.challengeId },
            watchedFilmIds = watchedFilms.map { it.filmId }.toSet(),
            claimedAchievementIds = claimedAchievements.map { it.achievementId }.toSet(),
            totalKills = profile.totalKills,
            totalRuns = profile.totalRuns,
            isReady = true
        )
    }

    suspend fun restoreFromSnapshot(
        snapshot: GameProfileSnapshot,
        trustedStoreIntegrity: Boolean = true
    ): Boolean = mutationLock.withLock {
        if (!ShaderFrameClock.checkRemoteFrameBounds(snapshot, allowVerifiedStoreGrants = trustedStoreIntegrity)) {
            onSyncMismatch?.invoke(107)
            return@withLock false
        }
        val validWeaponId = snapshot.selectedWeaponId.takeIf { id ->
            WeaponCatalog.weapons.any { it.id == id }
        } ?: "pulse_pistol"
        val validPlayerSkinId = snapshot.selectedPlayerSkinId.takeIf { id ->
            SkinCatalog.playerSkins.any { it.id == id }
        } ?: SkinCatalog.DEFAULT_PLAYER_SKIN_ID

        val weaponEntities = WeaponCatalog.weapons.map { spec ->
            val levels = snapshot.weaponLevels[spec.id]
            val skinId = snapshot.weaponSkinIds[spec.id]?.takeIf { sid ->
                SkinCatalog.gunSkinForWeapon(spec.id, sid) != null
            } ?: SkinCatalog.DEFAULT_GUN_SKIN_ID
            WeaponProgressEntity(
                weaponId = spec.id,
                unlocked = (levels?.unlocked == true) || spec.id == "pulse_pistol",
                fireRateLevel = (levels?.fireRateLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                magSizeLevel = (levels?.magSizeLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                damageLevel = (levels?.damageLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                reloadSpeedLevel = (levels?.reloadSpeedLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                recoilControlLevel = (levels?.recoilControlLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                bulletVelocityLevel = (levels?.bulletVelocityLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                armorShredLevel = (levels?.armorShredLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                critAmplifierLevel = (levels?.critAmplifierLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                elementalChargeLevel = (levels?.elementalChargeLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                targetLockLevel = (levels?.targetLockLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                specialSkillLevel = (levels?.specialSkillLevel ?: 1).coerceIn(1, spec.maxUpgradeLevel),
                equippedSkinId = skinId
            )
        }

        val stageEntities = StageCatalog.stages.map { stage ->
            val saved = snapshot.stageProgress[stage.id]
            StageProgressEntity(
                stageId = stage.id,
                unlocked = (saved?.unlocked == true) || stage.id == 1,
                completed = saved?.completed == true,
                bestStars = (saved?.bestStars ?: 0).coerceIn(0, 3),
                highScore = (saved?.highScore ?: 0).coerceAtLeast(0)
            )
        }

        val allSkins = buildSet {
            add(SkinCatalog.DEFAULT_PLAYER_SKIN_ID)
            add(SkinCatalog.DEFAULT_GUN_SKIN_ID)
            addAll(snapshot.unlockedSkinIds)
        }

        frameClock.withFrameFence {
            dao.replaceAllSnapshotData(
                profile = PlayerProfileEntity(
                    id = 1,
                    coins = snapshot.coins.coerceAtLeast(0),
                    gems = snapshot.gems.coerceAtLeast(0),
                    fortuneWheelSpins = snapshot.fortuneWheelSpins.coerceAtLeast(0),
                    permanentNoAds = snapshot.permanentNoAds,
                    adFreeUntilEpochMs = snapshot.adFreeUntilEpochMs.coerceAtLeast(0L),
                    verifiedStoreCoins = snapshot.verifiedStoreCoins.coerceAtLeast(0),
                    verifiedStoreGems = snapshot.verifiedStoreGems.coerceAtLeast(0),
                    verifiedStoreSpins = snapshot.verifiedStoreSpins.coerceAtLeast(0),
                    dailyRewardDay = snapshot.dailyRewardDay.coerceAtLeast(0),
                    lastDailyRewardEpochMs = snapshot.lastDailyRewardEpochMs.coerceAtLeast(0L),
                    selectedWeaponId = validWeaponId,
                    selectedPlayerSkinId = validPlayerSkinId,
                    healthLevel = snapshot.playerStats.healthLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    speedLevel = snapshot.playerStats.speedLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    staminaRecoveryLevel = snapshot.playerStats.staminaRecoveryLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    boostLevel = snapshot.playerStats.boostLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    fieldMagnetLevel = snapshot.playerStats.fieldMagnetLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    overdriveLevel = snapshot.playerStats.overdriveLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    overdriveUnlocked = snapshot.playerStats.overdriveUnlocked,
                    nanoRegenLevel = snapshot.playerStats.nanoRegenLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    critModuleLevel = snapshot.playerStats.critModuleLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    armorPlatingLevel = snapshot.playerStats.armorPlatingLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    kineticSurgeLevel = snapshot.playerStats.kineticSurgeLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    phaseEvasionLevel = snapshot.playerStats.phaseEvasionLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    salvageScannerLevel = snapshot.playerStats.salvageScannerLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    cooldownMatrixLevel = snapshot.playerStats.cooldownMatrixLevel.coerceIn(1, PlayerUpgradeState.MAX_LEVEL),
                    driveCharges = snapshot.playerStats.driveCharges.coerceAtLeast(0),
                    totalKills = snapshot.totalKills.coerceAtLeast(0),
                    totalRuns = snapshot.totalRuns.coerceAtLeast(0)
                ),
                weapons = weaponEntities,
                stages = stageEntities,
                challenges = snapshot.challengeProgress.values.toList(),
                watchedFilms = snapshot.watchedFilmIds.map { WatchedFilmEntity(filmId = it) },
                claimedAchievements = snapshot.claimedAchievementIds.map { ClaimedAchievementEntity(achievementId = it) },
                unlockedSkins = allSkins.map { UnlockedSkinEntity(skinId = it) },
                customRooms = snapshot.customRooms.map { room ->
                    CustomRoomEntity(
                        roomId = room.id,
                        name = room.name,
                        jsonPayload = room.encode(),
                        updatedAtMs = room.updatedAtMs
                    )
                }
            )
            commitCurrentDbLocked()
        }
        true
    }

    suspend fun hasProcessedPurchaseToken(purchaseToken: String): Boolean = mutationLock.withLock {
        if (purchaseToken.isBlank()) return@withLock false
        dao.getProcessedPurchaseOnce(purchaseToken) != null
    }

    suspend fun recordVerifiedIapPurchase(
        product: ShopProductSpec,
        purchaseToken: String,
        orderId: String,
        quantity: Int = 1,
        purchaseTimeMs: Long = System.currentTimeMillis(),
        nowEpochMs: Long = System.currentTimeMillis()
    ): IapGrantResult = mutationLock.withLock {
        if (!product.isRealMoneyIap) {
            return@withLock IapGrantResult.Rejected("Ad-reward items cannot be processed through store billing.")
        }
        if (purchaseToken.isBlank()) {
            return@withLock IapGrantResult.Rejected("Missing purchase token.")
        }
        if (!reconcilePipelineLocked()) {
            return@withLock IapGrantResult.Rejected("Save check failed before applying purchase.")
        }
        if (dao.getProcessedPurchaseOnce(purchaseToken) != null) {
            return@withLock IapGrantResult.AlreadyProcessed
        }

        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val effectiveQty = if (product.grantsPermanentNoAds || product.grantedWeaponId != null) 1 else quantity.coerceIn(1, 99)

        if (product.grantsPermanentNoAds && profile.permanentNoAds) {
            dao.insertProcessedPurchaseIfAbsent(
                ProcessedPurchaseEntity(
                    purchaseToken = purchaseToken,
                    orderId = orderId,
                    productId = product.productId,
                    quantity = 1,
                    purchaseTimeMs = purchaseTimeMs,
                    rewardSummary = "Permanent No Ads (Already Active)",
                    processedAtMs = nowEpochMs
                )
            )
            return@withLock IapGrantResult.AlreadyEntitled
        }

        val grantedWeaponId = product.grantedWeaponId
        if (grantedWeaponId != null) {
            val existingWeapon = dao.getWeaponOnce(grantedWeaponId)
                ?: WeaponProgressEntity(weaponId = grantedWeaponId, unlocked = false)
            if (existingWeapon.unlocked) {
                dao.insertProcessedPurchaseIfAbsent(
                    ProcessedPurchaseEntity(
                        purchaseToken = purchaseToken,
                        orderId = orderId,
                        productId = product.productId,
                        quantity = 1,
                        purchaseTimeMs = purchaseTimeMs,
                        rewardSummary = "${product.name} (Already Unlocked)",
                        processedAtMs = nowEpochMs
                    )
                )
                return@withLock IapGrantResult.AlreadyEntitled
            }
        }

        val addCoins = product.coinsGranted * effectiveQty
        val addGems = product.gemsGranted * effectiveQty
        val addSpins = product.wheelSpinsGranted * effectiveQty
        val (nextPermanentNoAds, nextAdFreeUntil) = AdSuppressionPolicy.applyPurchaseAdEntitlement(
            currentPermanentNoAds = profile.permanentNoAds,
            currentAdFreeUntilEpochMs = profile.adFreeUntilEpochMs,
            product = product,
            nowEpochMs = nowEpochMs
        )

        val summary = buildList {
            if (addCoins > 0) add("+$addCoins Coins")
            if (addGems > 0) add("+$addGems Gems")
            if (addSpins > 0) add("+$addSpins Fortune Wheel Spins")
            if (grantedWeaponId != null) add("Unlocked ${product.name}")
            if (product.grantsPermanentNoAds) add("Permanent No Ads")
            else if (product.triggersTempAdSuspension) add("30m Ad Pause")
        }.joinToString(" • ").ifBlank { product.name }

        val inserted = dao.insertProcessedPurchaseIfAbsent(
            ProcessedPurchaseEntity(
                purchaseToken = purchaseToken,
                orderId = orderId,
                productId = product.productId,
                quantity = effectiveQty,
                purchaseTimeMs = purchaseTimeMs,
                rewardSummary = summary,
                processedAtMs = nowEpochMs
            )
        )
        if (inserted == -1L) {
            return@withLock IapGrantResult.AlreadyProcessed
        }

        val updatedProfile = profile.copy(
            coins = profile.coins + addCoins,
            gems = profile.gems + addGems,
            fortuneWheelSpins = profile.fortuneWheelSpins + addSpins,
            permanentNoAds = nextPermanentNoAds,
            adFreeUntilEpochMs = nextAdFreeUntil,
            verifiedStoreCoins = profile.verifiedStoreCoins + addCoins,
            verifiedStoreGems = profile.verifiedStoreGems + addGems,
            verifiedStoreSpins = profile.verifiedStoreSpins + addSpins,
            selectedWeaponId = grantedWeaponId ?: profile.selectedWeaponId
        )
        frameClock.withFrameFence {
            dao.upsertProfile(updatedProfile)
            if (grantedWeaponId != null) {
                val existingWeapon = dao.getWeaponOnce(grantedWeaponId)
                    ?: WeaponProgressEntity(weaponId = grantedWeaponId, unlocked = false)
                dao.upsertWeapon(existingWeapon.copy(unlocked = true))
            }
            commitCurrentDbLocked()
        }
        IapGrantResult.Granted(
            product = product,
            quantity = effectiveQty,
            summary = summary
        )
    }

    suspend fun recordRewardedAdReward(
        target: RewardedAdTarget,
        nowEpochMs: Long = System.currentTimeMillis()
    ): AdRewardGrantResult = mutationLock.withLock {
        if (!reconcilePipelineLocked()) {
            return@withLock AdRewardGrantResult.Rejected("Save check failed.")
        }
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val adStatus = AdSuppressionPolicy.evaluate(
            permanentNoAds = profile.permanentNoAds,
            adFreeUntilEpochMs = profile.adFreeUntilEpochMs,
            nowEpochMs = nowEpochMs
        )
        if (adStatus != AdSuppressionStatus.AdsEnabled) {
            return@withLock AdRewardGrantResult.BlockedAdsDisabled(adStatus)
        }
        val updatedProfile = profile.copy(
            coins = profile.coins + target.coinsReward,
            gems = profile.gems + target.gemsReward,
            verifiedStoreCoins = profile.verifiedStoreCoins + target.coinsReward,
            verifiedStoreGems = profile.verifiedStoreGems + target.gemsReward
        )
        frameClock.withFrameFence {
            dao.upsertProfile(updatedProfile)
            commitCurrentDbLocked()
        }
        AdRewardGrantResult.Granted(
            coinsGranted = target.coinsReward,
            gemsGranted = target.gemsReward
        )
    }

    suspend fun spinFortuneWheel(
        rollSource: () -> Int = {
            FortuneWheelCatalog.rollOutcome().let { picked ->
                var start = 0
                for (entry in FortuneWheelCatalog.outcomes) {
                    if (entry.number == picked.number) break
                    start += entry.weightPermille
                }
                start
            }
        }
    ): FortuneWheelSpinResult = mutationLock.withLock {
        if (!reconcilePipelineLocked()) {
            return@withLock FortuneWheelSpinResult.Rejected("Save check failed.")
        }
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (profile.fortuneWheelSpins <= 0) {
            return@withLock FortuneWheelSpinResult.NoSpinsRemaining
        }
        val outcome = FortuneWheelCatalog.pickOutcomeForPermille(rollSource())
        val nextSpins = (profile.fortuneWheelSpins - 1) + outcome.spinsGranted
        val updatedProfile = profile.copy(
            coins = profile.coins + outcome.coinsGranted,
            gems = profile.gems + outcome.gemsGranted,
            fortuneWheelSpins = nextSpins,
            verifiedStoreCoins = profile.verifiedStoreCoins + outcome.coinsGranted,
            verifiedStoreGems = profile.verifiedStoreGems + outcome.gemsGranted,
            verifiedStoreSpins = profile.verifiedStoreSpins + outcome.spinsGranted
        )
        frameClock.withFrameFence {
            dao.upsertProfile(updatedProfile)
            commitCurrentDbLocked()
        }
        FortuneWheelSpinResult.Spun(
            outcome = outcome,
            spinsRemaining = nextSpins
        )
    }
}
