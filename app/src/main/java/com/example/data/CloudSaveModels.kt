package com.example.data

import android.util.Log
import com.example.audio.dsp.PersistentDspChannel
import com.example.audio.dsp.ShaderFrameClock
import com.example.game.model.AdvancedWaveConfig
import com.example.game.model.ChallengeMutator
import com.example.game.model.CustomRoomSpec
import com.example.game.model.EnemyKind
import com.example.game.model.GridCellPoint
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.RoomBlockItem
import com.example.game.model.RoomCreationMode
import com.example.game.model.RoomEditorConstants
import com.example.game.model.RoomFloorPattern
import com.example.game.model.RoomThemePreset
import com.example.game.model.SkinCatalog
import com.example.game.model.StageCatalog
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponUpgradeLevels
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType {
    CREATE,
    UPDATE,
    DELETE,
    GET,
    LIST,
    WRITE
}

data class FirestoreErrorInfo(
    val error: String,
    val operationType: String,
    val path: String?,
    val authInfo: Map<String, Any?>
)

fun handleFirestoreError(
    error: Throwable,
    operationType: OperationType,
    path: String?
) {
    val user = runCatching { Firebase.auth.currentUser }.getOrNull()
    val providerList = JSONArray().apply {
        user?.providerData?.forEach { profile ->
            put(
                JSONObject().apply {
                    put("providerId", profile.providerId)
                    put("uid", profile.uid)
                    put("email", profile.email)
                }
            )
        }
    }
    val json = JSONObject().apply {
        put("error", error.message ?: error.toString())
        put("operationType", operationType.name.lowercase())
        put("path", path ?: JSONObject.NULL)
        put(
            "authInfo",
            JSONObject().apply {
                put("userId", user?.uid ?: JSONObject.NULL)
                put("email", user?.email ?: JSONObject.NULL)
                put("emailVerified", user?.isEmailVerified ?: false)
                put("providerInfo", providerList)
            }
        )
    }
    Log.e("CloudSyncError", json.toString(), error)
}

data class CloudSaveMetadata(
    val deviceLabel: String = "",
    val updatedAtMs: Long = 0L,
    val totalKills: Int = 0,
    val totalRuns: Int = 0,
    val coins: Int = 0,
    val gems: Int = 0
)

data class CloudSaveRecord(
    val snapshot: GameProfileSnapshot,
    val metadata: CloudSaveMetadata,
    val syncMismatch: Boolean = false
)

object CloudSaveMapper {
    const val SAVE_VERSION = 3
    const val PRIMARY_SAVE_ID = "primary"

    fun toCreateMap(
        userId: String,
        snapshot: GameProfileSnapshot,
        deviceLabel: String
    ): Map<String, Any> {
        val mutable = toMutablePayloadMap(userId, snapshot, deviceLabel).toMutableMap()
        mutable["userId"] = userId
        mutable["createdAt"] = FieldValue.serverTimestamp()
        return mutable
    }

    fun toUpdateMap(
        userId: String,
        snapshot: GameProfileSnapshot,
        deviceLabel: String
    ): Map<String, Any> = toMutablePayloadMap(userId, snapshot, deviceLabel)

    private fun toMutablePayloadMap(
        userId: String,
        snapshot: GameProfileSnapshot,
        deviceLabel: String
    ): Map<String, Any> {
        val playerStatsMap = mapOf(
            "healthLevel" to snapshot.playerStats.healthLevel.coerceIn(1, 20),
            "speedLevel" to snapshot.playerStats.speedLevel.coerceIn(1, 20),
            "staminaRecoveryLevel" to snapshot.playerStats.staminaRecoveryLevel.coerceIn(1, 20),
            "boostLevel" to snapshot.playerStats.boostLevel.coerceIn(1, 20),
            "fieldMagnetLevel" to snapshot.playerStats.fieldMagnetLevel.coerceIn(1, 20),
            "overdriveLevel" to snapshot.playerStats.overdriveLevel.coerceIn(1, 20),
            "nanoRegenLevel" to snapshot.playerStats.nanoRegenLevel.coerceIn(1, 20),
            "critModuleLevel" to snapshot.playerStats.critModuleLevel.coerceIn(1, 20),
            "armorPlatingLevel" to snapshot.playerStats.armorPlatingLevel.coerceIn(1, 20),
            "kineticSurgeLevel" to snapshot.playerStats.kineticSurgeLevel.coerceIn(1, 20),
            "phaseEvasionLevel" to snapshot.playerStats.phaseEvasionLevel.coerceIn(1, 20),
            "salvageScannerLevel" to snapshot.playerStats.salvageScannerLevel.coerceIn(1, 20),
            "cooldownMatrixLevel" to snapshot.playerStats.cooldownMatrixLevel.coerceIn(1, 20),
            "overdriveUnlocked" to snapshot.playerStats.overdriveUnlocked,
            "driveCharges" to snapshot.playerStats.driveCharges.coerceAtLeast(0)
        )

        val weaponsMap = WeaponCatalog.weapons.take(60).associate { spec ->
            val lv = snapshot.levelsForWeapon(spec.id)
            spec.id to mapOf(
                "unlocked" to lv.unlocked,
                "fireRateLevel" to lv.fireRateLevel.coerceIn(1, spec.maxUpgradeLevel),
                "magSizeLevel" to lv.magSizeLevel.coerceIn(1, spec.maxUpgradeLevel),
                "damageLevel" to lv.damageLevel.coerceIn(1, spec.maxUpgradeLevel),
                "reloadSpeedLevel" to lv.reloadSpeedLevel.coerceIn(1, spec.maxUpgradeLevel),
                "recoilControlLevel" to lv.recoilControlLevel.coerceIn(1, spec.maxUpgradeLevel),
                "bulletVelocityLevel" to lv.bulletVelocityLevel.coerceIn(1, spec.maxUpgradeLevel),
                "armorShredLevel" to lv.armorShredLevel.coerceIn(1, spec.maxUpgradeLevel),
                "critAmplifierLevel" to lv.critAmplifierLevel.coerceIn(1, spec.maxUpgradeLevel),
                "elementalChargeLevel" to lv.elementalChargeLevel.coerceIn(1, spec.maxUpgradeLevel),
                "targetLockLevel" to lv.targetLockLevel.coerceIn(1, spec.maxUpgradeLevel),
                "specialSkillLevel" to lv.specialSkillLevel.coerceIn(1, spec.maxUpgradeLevel),
                "equippedSkinId" to snapshot.skinIdForWeapon(spec.id)
            )
        }

        val stagesMap = StageCatalog.stages.take(60).associate { stage ->
            val progress = snapshot.stageProgress[stage.id]
                ?: StageProgressEntity(stageId = stage.id, unlocked = stage.id == 1)
            stage.id.toString() to mapOf(
                "unlocked" to progress.unlocked,
                "completed" to progress.completed,
                "bestStars" to progress.bestStars.coerceIn(0, 3),
                "highScore" to progress.highScore.coerceAtLeast(0)
            )
        }

        val challengesMap = snapshot.challengeProgress.entries.take(60).associate { (key, value) ->
            key to mapOf(
                "completedCount" to value.completedCount.coerceAtLeast(0),
                "bestScore" to value.bestScore.coerceAtLeast(0)
            )
        }

        val customRoomsList = snapshot.customRooms.take(40).map { room ->
            mapOf(
                "roomId" to room.id,
                "name" to room.name.take(64).ifBlank { "Custom Room" },
                "themePreset" to room.themePreset.name,
                "floorPattern" to room.floorPattern.name,
                "playerSpawnCol" to room.playerSpawn.col,
                "playerSpawnRow" to room.playerSpawn.row,
                "blocks" to room.blocks.map { block ->
                    mapOf(
                        "col" to block.col,
                        "row" to block.row,
                        "cols" to block.cols,
                        "rows" to block.rows
                    )
                },
                "enemyPortals" to room.enemyPortals.map { pt ->
                    mapOf("col" to pt.col, "row" to pt.row)
                },
                "waveCount" to room.waveCount,
                "enemiesPerWave" to room.enemiesPerWave,
                "enemyHpScale" to room.enemyHpScale.toDouble(),
                "enemySpeedScale" to room.enemySpeedScale.toDouble(),
                "enabledEnemies" to room.enabledEnemies.map { it.name },
                "mutators" to room.mutators.map { it.name },
                "isInfiniteWaves" to room.isInfiniteWaves,
                "creationMode" to room.creationMode.name,
                "advancedWaveCount" to room.advancedWaveCount,
                "advancedWaves" to room.advancedWaves.filter { it.totalEnemies > 0 }.take(100).map { w ->
                    mapOf(
                        "waveNumber" to w.waveNumber,
                        "enemyCounts" to w.enemyCounts.filterValues { it > 0 }.entries.associate { it.key.name to it.value }
                    )
                },
                "updatedAtMs" to room.updatedAtMs
            )
        }

        val safeCoins = snapshot.coins.coerceIn(0, 100_000_000)
        val safeGems = snapshot.gems.coerceIn(0, 10_000_000)
        val safeWheelSpins = snapshot.fortuneWheelSpins.coerceIn(0, 100_000)
        val safePermanentNoAds = snapshot.permanentNoAds
        val safeAdFreeUntil = snapshot.adFreeUntilEpochMs.coerceAtLeast(0L)
        val safeVerifiedCoins = snapshot.verifiedStoreCoins.coerceIn(0, 100_000_000)
        val safeVerifiedGems = snapshot.verifiedStoreGems.coerceIn(0, 10_000_000)
        val safeVerifiedSpins = snapshot.verifiedStoreSpins.coerceIn(0, 100_000)
        val safeDailyDay = snapshot.dailyRewardDay.coerceIn(0, 10_000)
        val safeDailyTime = snapshot.lastDailyRewardEpochMs.coerceAtLeast(0L)
        val safeKills = snapshot.totalKills.coerceIn(0, 100_000_000)
        val safeRuns = snapshot.totalRuns.coerceIn(0, 10_000_000)
        val unlockedWeaponsCount = WeaponCatalog.weapons.count { snapshot.levelsForWeapon(it.id).unlocked }
        val completedStagesCount = StageCatalog.stages.count { snapshot.stageProgress[it.id]?.completed == true }
        val claimedCount = snapshot.claimedAchievementIds.take(120).size
        val remoteTagKey = PersistentDspChannel.decodeStr(REMOTE_TAG_FIELD_MASK, 0x4E)
        val tagValue = ShaderFrameClock.encodeRemoteFrameTag(
            userId = userId,
            saveVersion = SAVE_VERSION,
            coins = safeCoins,
            gems = safeGems,
            totalKills = safeKills,
            totalRuns = safeRuns,
            overdriveUnlocked = snapshot.playerStats.overdriveUnlocked,
            unlockedWeaponsCount = unlockedWeaponsCount,
            claimedAchievementsCount = claimedCount,
            completedStagesCount = completedStagesCount,
            fortuneWheelSpins = safeWheelSpins,
            permanentNoAds = safePermanentNoAds,
            adFreeUntilEpochMs = safeAdFreeUntil,
            verifiedStoreCoins = safeVerifiedCoins,
            verifiedStoreGems = safeVerifiedGems,
            verifiedStoreSpins = safeVerifiedSpins,
            dailyRewardDay = safeDailyDay,
            lastDailyRewardEpochMs = safeDailyTime
        )

        return mapOf(
            "saveVersion" to SAVE_VERSION,
            "coins" to safeCoins,
            "gems" to safeGems,
            "fortuneWheelSpins" to safeWheelSpins,
            "permanentNoAds" to safePermanentNoAds,
            "adFreeUntilEpochMs" to safeAdFreeUntil,
            "verifiedStoreCoins" to safeVerifiedCoins,
            "verifiedStoreGems" to safeVerifiedGems,
            "verifiedStoreSpins" to safeVerifiedSpins,
            "dailyRewardDay" to safeDailyDay,
            "lastDailyRewardEpochMs" to safeDailyTime,
            "selectedWeaponId" to snapshot.selectedWeaponId.take(64).ifBlank { "pulse_pistol" },
            "selectedPlayerSkinId" to snapshot.selectedPlayerSkinId.take(64)
                .ifBlank { SkinCatalog.DEFAULT_PLAYER_SKIN_ID },
            "totalKills" to safeKills,
            "totalRuns" to safeRuns,
            "playerStats" to playerStatsMap,
            "weapons" to weaponsMap,
            "stages" to stagesMap,
            "challenges" to challengesMap,
            "watchedFilmIds" to snapshot.watchedFilmIds.take(120),
            "claimedAchievementIds" to snapshot.claimedAchievementIds.take(120),
            "unlockedSkinIds" to snapshot.unlockedSkinIds.take(400),
            "customRooms" to customRoomsList,
            "deviceLabel" to deviceLabel.trim().take(80).ifBlank { "Android Device" },
            remoteTagKey to tagValue,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    private val REMOTE_TAG_FIELD_MASK = byteArrayOf(
        0x3D, 0x37, 0x20, 0x2D, 0x0D, 0x26, 0x2B, 0x2D, 0x25, 0x3D, 0x3B, 0x23
    )

    fun fromDocumentSnapshot(
        doc: DocumentSnapshot,
        expectedUserId: String? = null
    ): CloudSaveRecord? {
        if (!doc.exists()) return null
        val raw = doc.getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null

        val coins = (raw["coins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: ShaderFrameClock.defaultPitchStride()
        val gems = (raw["gems"] as? Number)?.toInt()?.coerceAtLeast(0) ?: ShaderFrameClock.defaultGainStride()
        val fortuneWheelSpins = (raw["fortuneWheelSpins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val permanentNoAds = (raw["permanentNoAds"] as? Boolean) ?: false
        val adFreeUntilEpochMs = (raw["adFreeUntilEpochMs"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
        val verifiedStoreCoins = (raw["verifiedStoreCoins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val verifiedStoreGems = (raw["verifiedStoreGems"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val verifiedStoreSpins = (raw["verifiedStoreSpins"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val dailyRewardDay = (raw["dailyRewardDay"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val lastDailyRewardEpochMs = (raw["lastDailyRewardEpochMs"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
        val selectedWeaponId = (raw["selectedWeaponId"] as? String).orEmpty().ifBlank { "pulse_pistol" }
        val selectedPlayerSkinId = (raw["selectedPlayerSkinId"] as? String)
            .orEmpty().ifBlank { SkinCatalog.DEFAULT_PLAYER_SKIN_ID }
        val totalKills = (raw["totalKills"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        val totalRuns = (raw["totalRuns"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0

        val statsRaw = raw["playerStats"] as? Map<*, *>
        val playerStats = PlayerUpgradeState(
            healthLevel = (statsRaw?.get("healthLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            speedLevel = (statsRaw?.get("speedLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            staminaRecoveryLevel = (statsRaw?.get("staminaRecoveryLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            boostLevel = (statsRaw?.get("boostLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            fieldMagnetLevel = (statsRaw?.get("fieldMagnetLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            overdriveLevel = (statsRaw?.get("overdriveLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            nanoRegenLevel = (statsRaw?.get("nanoRegenLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            critModuleLevel = (statsRaw?.get("critModuleLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            armorPlatingLevel = (statsRaw?.get("armorPlatingLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            kineticSurgeLevel = (statsRaw?.get("kineticSurgeLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            phaseEvasionLevel = (statsRaw?.get("phaseEvasionLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            salvageScannerLevel = (statsRaw?.get("salvageScannerLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            cooldownMatrixLevel = (statsRaw?.get("cooldownMatrixLevel") as? Number)?.toInt()?.coerceIn(1, PlayerUpgradeState.MAX_LEVEL) ?: 1,
            overdriveUnlocked = (statsRaw?.get("overdriveUnlocked") as? Boolean) ?: false,
            driveCharges = (statsRaw?.get("driveCharges") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
        )

        val weaponsRaw = raw["weapons"] as? Map<*, *>
        val weaponSkinIds = mutableMapOf<String, String>()
        val weaponLevels = WeaponCatalog.weapons.associate { spec ->
            val wMap = weaponsRaw?.get(spec.id) as? Map<*, *>
            val skinId = (wMap?.get("equippedSkinId") as? String)
                .orEmpty().ifBlank { SkinCatalog.DEFAULT_GUN_SKIN_ID }
            weaponSkinIds[spec.id] = skinId
            spec.id to WeaponUpgradeLevels(
                weaponId = spec.id,
                unlocked = (wMap?.get("unlocked") as? Boolean) ?: (spec.id == "pulse_pistol"),
                fireRateLevel = (wMap?.get("fireRateLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                magSizeLevel = (wMap?.get("magSizeLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                damageLevel = (wMap?.get("damageLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                reloadSpeedLevel = (wMap?.get("reloadSpeedLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                recoilControlLevel = (wMap?.get("recoilControlLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                bulletVelocityLevel = (wMap?.get("bulletVelocityLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                armorShredLevel = (wMap?.get("armorShredLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                critAmplifierLevel = (wMap?.get("critAmplifierLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                elementalChargeLevel = (wMap?.get("elementalChargeLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                targetLockLevel = (wMap?.get("targetLockLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1,
                specialSkillLevel = (wMap?.get("specialSkillLevel") as? Number)?.toInt()?.coerceIn(1, spec.maxUpgradeLevel) ?: 1
            )
        }

        val stagesRaw = raw["stages"] as? Map<*, *>
        val stageProgress = StageCatalog.stages.associate { stage ->
            val sMap = stagesRaw?.get(stage.id.toString()) as? Map<*, *>
            stage.id to StageProgressEntity(
                stageId = stage.id,
                unlocked = (sMap?.get("unlocked") as? Boolean) ?: (stage.id == 1),
                completed = (sMap?.get("completed") as? Boolean) ?: false,
                bestStars = (sMap?.get("bestStars") as? Number)?.toInt()?.coerceIn(0, 3) ?: 0,
                highScore = (sMap?.get("highScore") as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
            )
        }

        val challengesRaw = raw["challenges"] as? Map<*, *>
        val challengeProgress = buildMap {
            challengesRaw?.forEach { (key, value) ->
                val id = key as? String ?: return@forEach
                val cMap = value as? Map<*, *> ?: return@forEach
                put(
                    id,
                    ChallengeProgressEntity(
                        challengeId = id,
                        completedCount = (cMap["completedCount"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0,
                        bestScore = (cMap["bestScore"] as? Number)?.toInt()?.coerceAtLeast(0) ?: 0
                    )
                )
            }
        }

        val watchedFilmIds = (raw["watchedFilmIds"] as? List<*>)
            ?.mapNotNull { it as? String }?.toSet() ?: emptySet()
        val claimedAchievementIds = (raw["claimedAchievementIds"] as? List<*>)
            ?.mapNotNull { it as? String }?.toSet() ?: emptySet()
        val unlockedSkinIds = buildSet {
            add(SkinCatalog.DEFAULT_PLAYER_SKIN_ID)
            add(SkinCatalog.DEFAULT_GUN_SKIN_ID)
            (raw["unlockedSkinIds"] as? List<*>)?.forEach { item ->
                (item as? String)?.let { add(it) }
            }
        }

        val customRooms = (raw["customRooms"] as? List<*>)?.mapNotNull { item ->
            decodeRoomMap(item as? Map<*, *>)
        } ?: emptyList()

        val updatedAtMs = (raw["updatedAt"] as? Timestamp)?.toDate()?.time ?: System.currentTimeMillis()
        val deviceLabel = (raw["deviceLabel"] as? String).orEmpty().ifBlank { "Cloud Device" }

        val snapshot = GameProfileSnapshot(
            coins = coins,
            gems = gems,
            fortuneWheelSpins = fortuneWheelSpins,
            permanentNoAds = permanentNoAds,
            adFreeUntilEpochMs = adFreeUntilEpochMs,
            verifiedStoreCoins = verifiedStoreCoins,
            verifiedStoreGems = verifiedStoreGems,
            verifiedStoreSpins = verifiedStoreSpins,
            dailyRewardDay = dailyRewardDay,
            lastDailyRewardEpochMs = lastDailyRewardEpochMs,
            selectedWeaponId = selectedWeaponId,
            selectedPlayerSkinId = selectedPlayerSkinId,
            weaponSkinIds = weaponSkinIds,
            unlockedSkinIds = unlockedSkinIds,
            customRooms = customRooms,
            playerStats = playerStats,
            weaponLevels = weaponLevels,
            stageProgress = stageProgress,
            challengeProgress = challengeProgress,
            watchedFilmIds = watchedFilmIds,
            claimedAchievementIds = claimedAchievementIds,
            totalKills = totalKills,
            totalRuns = totalRuns,
            isReady = true
        )
        val docUserId = (raw["userId"] as? String).orEmpty().ifBlank { expectedUserId.orEmpty() }
        val saveVersion = (raw["saveVersion"] as? Number)?.toInt() ?: 1
        val tagKey = PersistentDspChannel.decodeStr(REMOTE_TAG_FIELD_MASK, 0x4E)
        val tagRaw = raw[tagKey] as? String
        val unlockedWeaponsCount = weaponLevels.values.count { it.unlocked }
        val completedStagesCount = stageProgress.values.count { it.completed }
        val tagValid = tagRaw != null && saveVersion >= 3 && ShaderFrameClock.verifyRemoteFrameTag(
            tagHex = tagRaw,
            userId = docUserId,
            saveVersion = saveVersion,
            coins = coins,
            gems = gems,
            totalKills = totalKills,
            totalRuns = totalRuns,
            overdriveUnlocked = playerStats.overdriveUnlocked,
            unlockedWeaponsCount = unlockedWeaponsCount,
            claimedAchievementsCount = claimedAchievementIds.size,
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
        val hasProtectedStoreFields = fortuneWheelSpins > 0 ||
            permanentNoAds ||
            adFreeUntilEpochMs > 0L ||
            verifiedStoreCoins > 0 ||
            verifiedStoreGems > 0 ||
            verifiedStoreSpins > 0
        val tagMismatch = (saveVersion >= 3 && tagRaw != null && !tagValid) || (hasProtectedStoreFields && saveVersion >= 3 && !tagValid)
        val withinBounds = ShaderFrameClock.checkRemoteFrameBounds(
            snapshot = snapshot,
            allowVerifiedStoreGrants = tagValid
        )

        return CloudSaveRecord(
            snapshot = snapshot,
            metadata = CloudSaveMetadata(
                deviceLabel = deviceLabel,
                updatedAtMs = updatedAtMs,
                totalKills = totalKills,
                totalRuns = totalRuns,
                coins = coins,
                gems = gems
            ),
            syncMismatch = tagMismatch || !withinBounds
        )
    }

    private fun decodeRoomMap(map: Map<*, *>?): CustomRoomSpec? {
        if (map == null) return null
        val roomId = (map["roomId"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        val name = (map["name"] as? String).orEmpty().ifBlank { "Custom Room" }
        val themeName = map["themePreset"] as? String
        val floorName = map["floorPattern"] as? String
        val spawnCol = (map["playerSpawnCol"] as? Number)?.toInt()
            ?.coerceIn(0, RoomEditorConstants.GRID_COLS - 1) ?: 6
        val spawnRow = (map["playerSpawnRow"] as? Number)?.toInt()
            ?.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1) ?: 8

        val blocks = (map["blocks"] as? List<*>)?.mapNotNull { item ->
            val b = item as? Map<*, *> ?: return@mapNotNull null
            RoomBlockItem(
                col = (b["col"] as? Number)?.toInt()?.coerceIn(0, RoomEditorConstants.GRID_COLS - 1) ?: 0,
                row = (b["row"] as? Number)?.toInt()?.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1) ?: 0,
                cols = (b["cols"] as? Number)?.toInt()?.coerceIn(1, 4) ?: 1,
                rows = (b["rows"] as? Number)?.toInt()?.coerceIn(1, 4) ?: 1
            )
        } ?: emptyList()

        val portals = (map["enemyPortals"] as? List<*>)?.mapNotNull { item ->
            val p = item as? Map<*, *> ?: return@mapNotNull null
            GridCellPoint(
                col = (p["col"] as? Number)?.toInt()?.coerceIn(0, RoomEditorConstants.GRID_COLS - 1) ?: 1,
                row = (p["row"] as? Number)?.toInt()?.coerceIn(0, RoomEditorConstants.GRID_ROWS - 1) ?: 1
            )
        } ?: emptyList()

        val enemies = (map["enabledEnemies"] as? List<*>)
            ?.mapNotNull { raw -> EnemyKind.entries.firstOrNull { it.name == raw } }
            ?.toSet()
            ?.ifEmpty { setOf(EnemyKind.GRUNT) }
            ?: setOf(EnemyKind.GRUNT)

        val mutators = (map["mutators"] as? List<*>)
            ?.mapNotNull { raw -> ChallengeMutator.entries.firstOrNull { it.name == raw } }
            ?.toSet()
            ?: emptySet()

        val modeName = map["creationMode"] as? String
        val advWaves = (map["advancedWaves"] as? List<*>)?.mapNotNull { item ->
            val wMap = item as? Map<*, *> ?: return@mapNotNull null
            val num = (wMap["waveNumber"] as? Number)?.toInt() ?: return@mapNotNull null
            val countsRaw = wMap["enemyCounts"] as? Map<*, *>
            val counts = buildMap {
                countsRaw?.forEach { (k, v) ->
                    val kind = EnemyKind.entries.firstOrNull { it.name == k } ?: return@forEach
                    val c = (v as? Number)?.toInt()?.coerceIn(0, 50) ?: 0
                    if (c > 0) put(kind, c)
                }
            }
            AdvancedWaveConfig(num.coerceIn(1, RoomEditorConstants.MAX_ADVANCED_WAVES), counts)
        } ?: emptyList()

        return CustomRoomSpec(
            id = roomId,
            name = name,
            themePreset = RoomThemePreset.entries.firstOrNull { it.name == themeName }
                ?: RoomThemePreset.CYBER_CYAN,
            floorPattern = RoomFloorPattern.entries.firstOrNull { it.name == floorName }
                ?: RoomFloorPattern.TACTICAL_GRID,
            playerSpawn = GridCellPoint(spawnCol, spawnRow),
            blocks = blocks,
            enemyPortals = portals,
            waveCount = (map["waveCount"] as? Number)?.toInt()?.coerceIn(1, 100) ?: 4,
            enemiesPerWave = (map["enemiesPerWave"] as? Number)?.toInt()?.coerceIn(3, 35) ?: 9,
            enemyHpScale = (map["enemyHpScale"] as? Number)?.toFloat()?.coerceIn(0.5f, 3.0f) ?: 1.0f,
            enemySpeedScale = (map["enemySpeedScale"] as? Number)?.toFloat()?.coerceIn(0.7f, 1.8f) ?: 1.0f,
            enabledEnemies = enemies,
            mutators = mutators,
            isInfiniteWaves = (map["isInfiniteWaves"] as? Boolean) ?: false,
            creationMode = RoomCreationMode.entries.firstOrNull { it.name == modeName } ?: RoomCreationMode.BASIC,
            advancedWaveCount = (map["advancedWaveCount"] as? Number)?.toInt()
                ?.coerceIn(0, RoomEditorConstants.MAX_ADVANCED_WAVES) ?: 5,
            advancedWaves = advWaves,
            updatedAtMs = (map["updatedAtMs"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }
}
