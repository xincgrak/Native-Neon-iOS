package com.example.lan

import androidx.compose.ui.graphics.Color
import com.example.data.GameProfileSnapshot
import com.example.data.PlayerIdentityProfile
import com.example.game.engine.ActiveBullet
import com.example.game.engine.ActiveEnemy
import com.example.game.engine.ActivePickup
import com.example.game.engine.CombatPlayerRenderState
import com.example.game.engine.CombatRenderState
import com.example.game.engine.CombatResult
import com.example.game.engine.FloatingTextFx
import com.example.game.engine.LanPlayerRewardEntry
import com.example.game.engine.MissionLaunchConfig
import com.example.game.engine.ParticleFx
import com.example.game.engine.PickupKind
import com.example.game.engine.ShockwaveFx
import com.example.game.model.ArenaObstacle
import com.example.game.model.BulletPhysicsType
import com.example.game.model.ChallengeMutator
import com.example.game.model.CustomChallengeConfig
import com.example.game.model.CustomRoomSpec
import com.example.game.model.EnemyKind
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.PresetChallengeSpec
import com.example.game.model.SkinCatalog
import com.example.game.model.StageCatalog
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponUpgradeLevels
import com.example.ui.theme.NeonCyan
import org.json.JSONArray
import org.json.JSONObject

const val LAN_MAX_PLAYERS = 4
const val LAN_SERVICE_TYPE = "_neonstriker._tcp."

enum class LanRole {
    NONE,
    HOST,
    CLIENT
}

enum class LanMissionKind {
    PRESET_CHALLENGE,
    CUSTOM_CHALLENGE,
    CUSTOM_ROOM
}

data class LanMissionDescriptor(
    val kind: LanMissionKind,
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val accentColorArgb: Long,
    val presetChallengeId: String? = null,
    val customChallenge: CustomChallengeConfig? = null,
    val customRoomEncoded: String? = null,
    val isInfiniteWaves: Boolean = false
) {
    fun toLaunchConfig(): MissionLaunchConfig {
        return when (kind) {
            LanMissionKind.PRESET_CHALLENGE -> {
                val ch = StageCatalog.presetChallenges.firstOrNull { it.id == presetChallengeId }
                    ?: StageCatalog.presetChallenges.first()
                val stageSpec = StageCatalog.buildMissionFromCustom(
                    title = ch.title,
                    subtitle = ch.subtitle,
                    hpMult = ch.enemyHpMultiplier,
                    speedMult = ch.enemySpeedMultiplier,
                    waveCount = ch.waveCount,
                    mutators = ch.mutators,
                    coinReward = ch.coinBounty,
                    gemReward = ch.gemBounty,
                    themeColor = ch.accentColor
                )
                MissionLaunchConfig(
                    missionKey = "lan_${ch.id}",
                    stageId = null,
                    challengeId = ch.id,
                    stageSpec = stageSpec,
                    enemyHpMultiplier = ch.enemyHpMultiplier,
                    enemySpeedMultiplier = ch.enemySpeedMultiplier,
                    mutators = ch.mutators
                )
            }
            LanMissionKind.CUSTOM_CHALLENGE -> {
                val cfg = customChallenge ?: CustomChallengeConfig()
                val stageSpec = StageCatalog.buildMissionFromCustom(
                    title = "LAN Custom Trial",
                    subtitle = "${cfg.waveCount} waves • ${"%.2f".format(cfg.enemyHpScale)}x HP • ${"%.2f".format(cfg.enemySpeedScale)}x Speed",
                    hpMult = cfg.enemyHpScale,
                    speedMult = cfg.enemySpeedScale,
                    waveCount = cfg.waveCount,
                    mutators = cfg.mutators,
                    coinReward = cfg.estimatedCoins,
                    gemReward = cfg.estimatedGems,
                    themeColor = NeonCyan
                )
                MissionLaunchConfig(
                    missionKey = "lan_custom_challenge",
                    stageId = null,
                    challengeId = "custom_challenge",
                    stageSpec = stageSpec,
                    enemyHpMultiplier = cfg.enemyHpScale,
                    enemySpeedMultiplier = cfg.enemySpeedScale,
                    mutators = cfg.mutators
                )
            }
            LanMissionKind.CUSTOM_ROOM -> {
                val room = customRoomEncoded?.let { CustomRoomSpec.decode(it) } ?: CustomRoomSpec()
                val stageSpec = room.toStageSpec()
                MissionLaunchConfig(
                    missionKey = "lan_room_${room.id}",
                    stageId = null,
                    challengeId = "custom_room",
                    stageSpec = stageSpec,
                    enemyHpMultiplier = room.enemyHpScale,
                    enemySpeedMultiplier = room.enemySpeedScale,
                    mutators = room.mutators,
                    customPlayerSpawn = room.playerSpawnWorld,
                    customEnemySpawns = room.enemyPortalWorlds,
                    infiniteEnemyPool = room.enabledEnemies,
                    infiniteBaseCount = room.enemiesPerWave
                )
            }
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("kind", kind.name)
        put("title", title)
        put("subtitle", subtitle)
        put("categoryLabel", categoryLabel)
        put("accentColorArgb", accentColorArgb)
        put("presetChallengeId", presetChallengeId ?: "")
        customChallenge?.let { ch ->
            put(
                "customChallenge",
                JSONObject().apply {
                    put("hp", ch.enemyHpScale.toDouble())
                    put("speed", ch.enemySpeedScale.toDouble())
                    put("waves", ch.waveCount)
                    put("mutators", JSONArray(ch.mutators.map { it.name }))
                }
            )
        }
        put("customRoomEncoded", customRoomEncoded ?: "")
        put("isInfiniteWaves", isInfiniteWaves)
    }

    companion object {
        fun fromPresetChallenge(ch: PresetChallengeSpec): LanMissionDescriptor = LanMissionDescriptor(
            kind = LanMissionKind.PRESET_CHALLENGE,
            title = ch.title,
            subtitle = ch.subtitle,
            categoryLabel = "Challenge",
            accentColorArgb = ch.accentColor.value.toLong(),
            presetChallengeId = ch.id,
            isInfiniteWaves = false
        )

        fun fromCustomChallenge(cfg: CustomChallengeConfig): LanMissionDescriptor = LanMissionDescriptor(
            kind = LanMissionKind.CUSTOM_CHALLENGE,
            title = "Custom Trial (${cfg.waveCount}W)",
            subtitle = "${"%.2f".format(cfg.enemyHpScale)}x HP • ${"%.2f".format(cfg.enemySpeedScale)}x Speed",
            categoryLabel = "Challenge",
            accentColorArgb = NeonCyan.value.toLong(),
            customChallenge = cfg,
            isInfiniteWaves = false
        )

        fun fromCustomRoom(room: CustomRoomSpec): LanMissionDescriptor = LanMissionDescriptor(
            kind = LanMissionKind.CUSTOM_ROOM,
            title = room.name,
            subtitle = if (room.isInfiniteWaves) "∞ Endless Custom Stage" else "${room.waveCount} Waves Custom Stage",
            categoryLabel = "Custom Stage",
            accentColorArgb = room.themePreset.color.value.toLong(),
            customRoomEncoded = room.encode(),
            isInfiniteWaves = room.isInfiniteWaves
        )

        fun fromJson(obj: JSONObject): LanMissionDescriptor {
            val kind = LanMissionKind.entries.firstOrNull { it.name == obj.optString("kind") }
                ?: LanMissionKind.CUSTOM_ROOM
            val chObj = obj.optJSONObject("customChallenge")
            val customCh = chObj?.let {
                val mutsArr = it.optJSONArray("mutators")
                val muts = buildSet {
                    if (mutsArr != null) {
                        for (i in 0 until mutsArr.length()) {
                            ChallengeMutator.entries.firstOrNull { m -> m.name == mutsArr.optString(i) }?.let { add(it) }
                        }
                    }
                }
                CustomChallengeConfig(
                    enemyHpScale = it.optDouble("hp", 1.25).toFloat(),
                    enemySpeedScale = it.optDouble("speed", 1.1).toFloat(),
                    waveCount = it.optInt("waves", 5),
                    mutators = muts
                )
            }
            return LanMissionDescriptor(
                kind = kind,
                title = obj.optString("title", "LAN Operation"),
                subtitle = obj.optString("subtitle", ""),
                categoryLabel = obj.optString("categoryLabel", "Custom Stage"),
                accentColorArgb = obj.optLong("accentColorArgb", NeonCyan.value.toLong()),
                presetChallengeId = obj.optString("presetChallengeId").takeIf { it.isNotBlank() },
                customChallenge = customCh,
                customRoomEncoded = obj.optString("customRoomEncoded").takeIf { it.isNotBlank() },
                isInfiniteWaves = obj.optBoolean("isInfiniteWaves", false)
            )
        }
    }
}

data class LanChatMessage(
    val id: String,
    val senderId: String,
    val senderDisplayName: String,
    val senderIdCode: String,
    val text: String,
    val timestampMs: Long
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("sid", senderId)
        put("dn", senderDisplayName)
        put("idc", senderIdCode)
        put("txt", text)
        put("ts", timestampMs)
    }

    companion object {
        fun fromJson(obj: JSONObject): LanChatMessage = LanChatMessage(
            id = obj.optString("id"),
            senderId = obj.optString("sid"),
            senderDisplayName = obj.optString("dn", "Striker"),
            senderIdCode = PlayerIdentityProfile.sanitizeIdCode(obj.optString("idc", "100")),
            text = obj.optString("txt").take(160),
            timestampMs = obj.optLong("ts", System.currentTimeMillis())
        )
    }
}

data class LanPlayerLoadout(
    val playerId: String,
    val displayName: String,
    val username: String,
    val idCode: String = "100",
    val weaponId: String,
    val playerSkinId: String,
    val gunSkinId: String,
    val playerUpgrades: PlayerUpgradeState,
    val weaponLevels: WeaponUpgradeLevels,
    val isHost: Boolean = false
) {
    val identityKey: String
        get() = "${username.trim().lowercase()}#${PlayerIdentityProfile.sanitizeIdCode(idCode)}"

    fun toJson(): JSONObject = JSONObject().apply {
        put("playerId", playerId)
        put("displayName", displayName)
        put("username", username)
        put("idc", PlayerIdentityProfile.sanitizeIdCode(idCode))
        put("weaponId", weaponId)
        put("playerSkinId", playerSkinId)
        put("gunSkinId", gunSkinId)
        put("isHost", isHost)
        put("hpLv", playerUpgrades.healthLevel)
        put("spdLv", playerUpgrades.speedLevel)
        put("stmLv", playerUpgrades.staminaRecoveryLevel)
        put("bstLv", playerUpgrades.boostLevel)
        put("magLv", playerUpgrades.fieldMagnetLevel)
        put("ovdLv", playerUpgrades.overdriveLevel)
        put("ovdU", playerUpgrades.overdriveUnlocked)
        put("drvC", playerUpgrades.driveCharges)
        put("regLv", playerUpgrades.nanoRegenLevel)
        put("crtLv", playerUpgrades.critModuleLevel)
        put("armLv", playerUpgrades.armorPlatingLevel)
        put("kinLv", playerUpgrades.kineticSurgeLevel)
        put("evaLv", playerUpgrades.phaseEvasionLevel)
        put("slvLv", playerUpgrades.salvageScannerLevel)
        put("cdmLv", playerUpgrades.cooldownMatrixLevel)
        put("wFr", weaponLevels.fireRateLevel)
        put("wMg", weaponLevels.magSizeLevel)
        put("wDm", weaponLevels.damageLevel)
        put("wRl", weaponLevels.reloadSpeedLevel)
        put("wRc", weaponLevels.recoilControlLevel)
        put("wVl", weaponLevels.bulletVelocityLevel)
        put("wAs", weaponLevels.armorShredLevel)
        put("wCa", weaponLevels.critAmplifierLevel)
        put("wEc", weaponLevels.elementalChargeLevel)
        put("wTl", weaponLevels.targetLockLevel)
        put("wSs", weaponLevels.specialSkillLevel)
    }

    companion object {
        fun fromSnapshot(
            playerId: String,
            identity: PlayerIdentityProfile,
            snapshot: GameProfileSnapshot,
            isHost: Boolean
        ): LanPlayerLoadout {
            val weaponId = snapshot.selectedWeaponId
            return LanPlayerLoadout(
                playerId = playerId,
                displayName = identity.displayName.ifBlank { "Striker" },
                username = identity.username.ifBlank { "striker01" },
                idCode = PlayerIdentityProfile.sanitizeIdCode(identity.idCode),
                weaponId = weaponId,
                playerSkinId = snapshot.selectedPlayerSkinId,
                gunSkinId = snapshot.skinIdForWeapon(weaponId),
                playerUpgrades = snapshot.playerStats,
                weaponLevels = snapshot.levelsForWeapon(weaponId),
                isHost = isHost
            )
        }

        fun fromJson(obj: JSONObject): LanPlayerLoadout {
            val weaponId = obj.optString("weaponId", "pulse_pistol")
            val maxP = PlayerUpgradeState.MAX_LEVEL
            val maxW = WeaponUpgradeLevels.MAX_STAT_LEVEL
            return LanPlayerLoadout(
                playerId = obj.optString("playerId"),
                displayName = obj.optString("displayName", "Striker"),
                username = obj.optString("username", "striker01"),
                idCode = PlayerIdentityProfile.sanitizeIdCode(obj.optString("idc", "100")),
                weaponId = weaponId,
                playerSkinId = obj.optString("playerSkinId", SkinCatalog.DEFAULT_PLAYER_SKIN_ID),
                gunSkinId = obj.optString("gunSkinId", SkinCatalog.DEFAULT_GUN_SKIN_ID),
                isHost = obj.optBoolean("isHost", false),
                playerUpgrades = PlayerUpgradeState(
                    healthLevel = obj.optInt("hpLv", 1).coerceIn(1, maxP),
                    speedLevel = obj.optInt("spdLv", 1).coerceIn(1, maxP),
                    staminaRecoveryLevel = obj.optInt("stmLv", 1).coerceIn(1, maxP),
                    boostLevel = obj.optInt("bstLv", 1).coerceIn(1, maxP),
                    fieldMagnetLevel = obj.optInt("magLv", 1).coerceIn(1, maxP),
                    overdriveLevel = obj.optInt("ovdLv", 1).coerceIn(1, maxP),
                    nanoRegenLevel = obj.optInt("regLv", 1).coerceIn(1, maxP),
                    critModuleLevel = obj.optInt("crtLv", 1).coerceIn(1, maxP),
                    armorPlatingLevel = obj.optInt("armLv", 1).coerceIn(1, maxP),
                    kineticSurgeLevel = obj.optInt("kinLv", 1).coerceIn(1, maxP),
                    phaseEvasionLevel = obj.optInt("evaLv", 1).coerceIn(1, maxP),
                    salvageScannerLevel = obj.optInt("slvLv", 1).coerceIn(1, maxP),
                    cooldownMatrixLevel = obj.optInt("cdmLv", 1).coerceIn(1, maxP),
                    overdriveUnlocked = obj.optBoolean("ovdU", false),
                    driveCharges = obj.optInt("drvC", 0).coerceAtLeast(0)
                ),
                weaponLevels = WeaponUpgradeLevels(
                    weaponId = weaponId,
                    unlocked = true,
                    fireRateLevel = obj.optInt("wFr", 1).coerceIn(1, maxW),
                    magSizeLevel = obj.optInt("wMg", 1).coerceIn(1, maxW),
                    damageLevel = obj.optInt("wDm", 1).coerceIn(1, maxW),
                    reloadSpeedLevel = obj.optInt("wRl", 1).coerceIn(1, maxW),
                    recoilControlLevel = obj.optInt("wRc", 1).coerceIn(1, maxW),
                    bulletVelocityLevel = obj.optInt("wVl", 1).coerceIn(1, maxW),
                    armorShredLevel = obj.optInt("wAs", 1).coerceIn(1, maxW),
                    critAmplifierLevel = obj.optInt("wCa", 1).coerceIn(1, maxW),
                    elementalChargeLevel = obj.optInt("wEc", 1).coerceIn(1, maxW),
                    targetLockLevel = obj.optInt("wTl", 1).coerceIn(1, maxW),
                    specialSkillLevel = obj.optInt("wSs", 1).coerceIn(1, maxW)
                )
            )
        }
    }
}

data class LanDiscoveredRoom(
    val serviceName: String,
    val hostAddress: String,
    val port: Int,
    val hostDisplayName: String,
    val hostUsername: String,
    val hostIdCode: String = "100",
    val missionTitle: String,
    val missionCategory: String,
    val playerCount: Int,
    val maxPlayers: Int = LAN_MAX_PLAYERS,
    val isInfiniteWaves: Boolean = false
)

data class LanLobbyUiState(
    val role: LanRole = LanRole.NONE,
    val localPlayerId: String = "",
    val hostAddress: String = "",
    val port: Int = 0,
    val sharedKey: String = "",
    val mission: LanMissionDescriptor? = null,
    val players: List<LanPlayerLoadout> = emptyList(),
    val chatMessages: List<LanChatMessage> = emptyList(),
    val isConnecting: Boolean = false,
    val statusText: String = "",
    val errorText: String? = null,
    val canRetry: Boolean = false
)

data class LanCombatInput(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val aimX: Float = 0f,
    val aimY: Float = 0f,
    val isFiring: Boolean = false,
    val dashRequested: Boolean = false,
    val reloadRequested: Boolean = false,
    val overdriveRequested: Boolean = false
) {
    fun sanitized(): LanCombatInput = copy(
        moveX = if (moveX.isFinite()) moveX.coerceIn(-1.5f, 1.5f) else 0f,
        moveY = if (moveY.isFinite()) moveY.coerceIn(-1.5f, 1.5f) else 0f,
        aimX = if (aimX.isFinite()) aimX.coerceIn(-1.5f, 1.5f) else 0f,
        aimY = if (aimY.isFinite()) aimY.coerceIn(-1.5f, 1.5f) else 0f
    )

    fun toJson(): JSONObject {
        val safe = sanitized()
        return JSONObject().apply {
            put("mx", safe.moveX.toDouble())
            put("my", safe.moveY.toDouble())
            put("ax", safe.aimX.toDouble())
            put("ay", safe.aimY.toDouble())
            put("f", safe.isFiring)
            if (safe.dashRequested) put("d", true)
            if (safe.reloadRequested) put("r", true)
            if (safe.overdriveRequested) put("o", true)
        }
    }

    companion object {
        fun fromJson(obj: JSONObject): LanCombatInput = LanCombatInput(
            moveX = obj.optDouble("mx", 0.0).toFloat(),
            moveY = obj.optDouble("my", 0.0).toFloat(),
            aimX = obj.optDouble("ax", 0.0).toFloat(),
            aimY = obj.optDouble("ay", 0.0).toFloat(),
            isFiring = obj.optBoolean("f", false),
            dashRequested = obj.optBoolean("d", false),
            reloadRequested = obj.optBoolean("r", false),
            overdriveRequested = obj.optBoolean("o", false)
        ).sanitized()
    }
}

object LanRewardFormula {
    /**
     * Shared fair reward formula applied identically for every player in LAN co-op:
     * all players use the exact same clear share + gem rule, while their individual score
     * and kills directly determine their earned coin income.
     */
    fun computePlayerCoins(
        victory: Boolean,
        wavesCleared: Int,
        baseStageCoins: Int,
        playerKills: Int,
        playerScore: Int
    ): Int {
        val clearShare = if (victory) {
            (baseStageCoins * 0.45f).toInt().coerceAtLeast(35)
        } else {
            wavesCleared * 20
        }
        val killIncome = playerKills * 12
        val scoreIncome = (playerScore / 18).coerceAtLeast(0)
        return (clearShare + killIncome + scoreIncome).coerceAtLeast(if (playerKills > 0) 10 else 0)
    }

    fun computePlayerGems(
        victory: Boolean,
        wavesCleared: Int,
        isInfiniteMode: Boolean,
        baseStageGems: Int
    ): Int {
        return when {
            victory -> baseStageGems.coerceAtLeast(1)
            isInfiniteMode -> (wavesCleared / 3).coerceAtLeast(if (wavesCleared >= 2) 1 else 0)
            else -> 0
        }
    }
}

object LanStateSerializer {
    fun encodeState(state: CombatRenderState): JSONObject {
        val playersArr = JSONArray()
        state.remotePlayers.forEach { p ->
            playersArr.put(
                JSONObject().apply {
                    put("id", p.playerId)
                    put("n", p.displayName)
                    put("u", p.username)
                    put("x", p.x.toDouble())
                    put("y", p.y.toDouble())
                    put("a", p.aimAngle.toDouble())
                    put("hp", p.hp.toDouble())
                    put("mhp", p.maxHp.toDouble())
                    put("stm", p.stamina.toDouble())
                    put("dash", p.isDashing)
                    put("inv", p.invulnTimer.toDouble())
                    put("ovd", p.overdriveActive)
                    put("ovdR", p.overdriveRemainingSec.toDouble())
                    put("ovdC", p.overdriveCooldownRemainingSec.toDouble())
                    put("ovdU", p.overdriveUnlocked)
                    put("drvC", p.driveCharges)
                    put("am", p.ammoInMag)
                    put("mc", p.magCapacity)
                    put("rld", p.isReloading)
                    put("rldP", p.reloadProgress.toDouble())
                    put("wid", p.weapon.id)
                    put("ps", p.playerSkin.id)
                    put("gs", p.gunSkin.id)
                    put("k", p.kills)
                    put("s", p.score)
                    put("al", p.alive)
                }
            )
        }

        val enemiesArr = JSONArray()
        state.enemies.forEach { e ->
            enemiesArr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("k", e.kind.name)
                    put("x", e.x.toDouble())
                    put("y", e.y.toDouble())
                    put("hp", e.hp.toDouble())
                    put("mhp", e.maxHp.toDouble())
                    put("hf", e.hitFlashTimer.toDouble())
                }
            )
        }

        val bulletsArr = JSONArray()
        state.bullets.take(120).forEach { b ->
            bulletsArr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("x", b.x.toDouble())
                    put("y", b.y.toDouble())
                    put("px", b.prevX.toDouble())
                    put("py", b.prevY.toDouble())
                    put("vx", b.vx.toDouble())
                    put("vy", b.vy.toDouble())
                    put("r", b.radius.toDouble())
                    put("c", b.color.value.toLong())
                    put("pt", b.physicsType.name)
                    put("fe", b.fromEnemy)
                    if (b.isInvisible) put("invb", true)
                    if (b.electronicWaveAngle != 0f) put("ewa", b.electronicWaveAngle.toDouble())
                }
            )
        }

        val pickupsArr = JSONArray()
        state.pickups.take(80).forEach { pk ->
            pickupsArr.put(
                JSONObject().apply {
                    put("id", pk.id)
                    put("k", pk.kind.name)
                    put("x", pk.x.toDouble())
                    put("y", pk.y.toDouble())
                    put("v", pk.value)
                }
            )
        }

        val root = JSONObject().apply {
            put("type", "STATE")
            put("t", state.frameTick)
            put("cw", state.currentWave)
            put("tw", state.totalWaves)
            put("inf", state.isInfiniteMode)
            put("rem", state.remainingWaveEnemies)
            put("c", state.collectedCoins)
            put("g", state.collectedGems)
            put("wb", state.waveBannerText ?: "")
            put("ac", state.arenaColor.value.toLong())
            put("fin", state.isFinished)
            put("players", playersArr)
            put("enemies", enemiesArr)
            put("bullets", bulletsArr)
            put("pickups", pickupsArr)
        }

        state.result?.let { res ->
            val sbArr = JSONArray()
            res.lanScoreboard.forEach { entry ->
                sbArr.put(
                    JSONObject().apply {
                        put("id", entry.playerId)
                        put("n", entry.displayName)
                        put("u", entry.username)
                        put("k", entry.kills)
                        put("s", entry.score)
                        put("ec", entry.earnedCoins)
                        put("eg", entry.earnedGems)
                        put("al", entry.alive)
                    }
                )
            }
            root.put(
                "res",
                JSONObject().apply {
                    put("vic", res.victory)
                    put("wc", res.wavesCleared)
                    put("tw", res.totalWaves)
                    put("inf", res.isInfiniteMode)
                    put("k", res.kills)
                    put("s", res.score)
                    put("pc", res.pickupCoins)
                    put("pg", res.pickupGems)
                    put("cc", res.completionCoins)
                    put("cg", res.completionGems)
                    put("st", res.stars)
                    put("sb", sbArr)
                }
            )
        }
        return root
    }

    fun decodeState(
        obj: JSONObject,
        localPlayerId: String,
        obstacles: List<ArenaObstacle>,
        fallbackWeaponId: String
    ): CombatRenderState {
        val playersArr = obj.optJSONArray("players") ?: JSONArray()
        val squad = mutableListOf<CombatPlayerRenderState>()
        for (i in 0 until playersArr.length()) {
            val p = playersArr.optJSONObject(i) ?: continue
            val wSpec = WeaponCatalog.byId(p.optString("wid", fallbackWeaponId))
            val pSkin = SkinCatalog.playerSkinById(p.optString("ps", SkinCatalog.DEFAULT_PLAYER_SKIN_ID))
            val gSkin = SkinCatalog.gunSkinById(p.optString("gs", SkinCatalog.DEFAULT_GUN_SKIN_ID))
            squad.add(
                CombatPlayerRenderState(
                    playerId = p.optString("id"),
                    displayName = p.optString("n", "Striker"),
                    username = p.optString("u", "striker"),
                    x = p.optDouble("x", 800.0).toFloat(),
                    y = p.optDouble("y", 600.0).toFloat(),
                    aimAngle = p.optDouble("a", 0.0).toFloat(),
                    hp = p.optDouble("hp", 100.0).toFloat(),
                    maxHp = p.optDouble("mhp", 100.0).toFloat(),
                    stamina = p.optDouble("stm", 100.0).toFloat(),
                    isDashing = p.optBoolean("dash", false),
                    invulnTimer = p.optDouble("inv", 0.0).toFloat(),
                    overdriveActive = p.optBoolean("ovd", false),
                    overdriveRemainingSec = p.optDouble("ovdR", 0.0).toFloat(),
                    overdriveCooldownRemainingSec = p.optDouble("ovdC", 0.0).toFloat(),
                    overdriveUnlocked = p.optBoolean("ovdU", false),
                    driveCharges = p.optInt("drvC", 0).coerceAtLeast(0),
                    ammoInMag = p.optInt("am", wSpec.baseMagSize),
                    magCapacity = p.optInt("mc", wSpec.baseMagSize),
                    isReloading = p.optBoolean("rld", false),
                    reloadProgress = p.optDouble("rldP", 1.0).toFloat(),
                    weapon = wSpec,
                    playerSkin = pSkin,
                    gunSkin = gSkin,
                    kills = p.optInt("k", 0),
                    score = p.optInt("s", 0),
                    alive = p.optBoolean("al", true)
                )
            )
        }

        val local = squad.firstOrNull { it.playerId == localPlayerId } ?: squad.firstOrNull()
        val enemiesArr = obj.optJSONArray("enemies") ?: JSONArray()
        val enemies = mutableListOf<ActiveEnemy>()
        for (i in 0 until enemiesArr.length()) {
            val e = enemiesArr.optJSONObject(i) ?: continue
            val kind = EnemyKind.entries.firstOrNull { it.name == e.optString("k") } ?: EnemyKind.GRUNT
            enemies.add(
                ActiveEnemy(
                    id = e.optLong("id", i.toLong()),
                    kind = kind,
                    x = e.optDouble("x", 0.0).toFloat(),
                    y = e.optDouble("y", 0.0).toFloat(),
                    hp = e.optDouble("hp", kind.baseHp.toDouble()).toFloat(),
                    maxHp = e.optDouble("mhp", kind.baseHp.toDouble()).toFloat(),
                    speed = kind.speed,
                    radius = kind.radius,
                    contactDamage = kind.contactDamage,
                    coinDrop = kind.coinDrop,
                    gemChance = kind.gemChance,
                    color = kind.color,
                    hitFlashTimer = e.optDouble("hf", 0.0).toFloat()
                )
            )
        }

        val bulletsArr = obj.optJSONArray("bullets") ?: JSONArray()
        val bullets = mutableListOf<ActiveBullet>()
        for (i in 0 until bulletsArr.length()) {
            val b = bulletsArr.optJSONObject(i) ?: continue
            val pt = BulletPhysicsType.entries.firstOrNull { it.name == b.optString("pt") }
                ?: BulletPhysicsType.STANDARD
            bullets.add(
                ActiveBullet(
                    id = b.optLong("id", i.toLong()),
                    x = b.optDouble("x", 0.0).toFloat(),
                    y = b.optDouble("y", 0.0).toFloat(),
                    prevX = b.optDouble("px", 0.0).toFloat(),
                    prevY = b.optDouble("py", 0.0).toFloat(),
                    vx = b.optDouble("vx", 0.0).toFloat(),
                    vy = b.optDouble("vy", 0.0).toFloat(),
                    radius = b.optDouble("r", 6.0).toFloat(),
                    damage = 0f,
                    color = Color(b.optLong("c", NeonCyan.value.toLong()).toULong()),
                    physicsType = pt,
                    drag = 0f,
                    pierceLeft = 0,
                    bounceLeft = 0,
                    splashRadius = 0f,
                    knockback = 0f,
                    waveAmplitude = 0f,
                    waveFrequency = 0f,
                    wavePhase = 0f,
                    fromEnemy = b.optBoolean("fe", false),
                    isInvisible = b.optBoolean("invb", false),
                    electronicWaveAngle = b.optDouble("ewa", 0.0).toFloat()
                )
            )
        }

        val pickupsArr = obj.optJSONArray("pickups") ?: JSONArray()
        val pickups = mutableListOf<ActivePickup>()
        for (i in 0 until pickupsArr.length()) {
            val pk = pickupsArr.optJSONObject(i) ?: continue
            val kind = PickupKind.entries.firstOrNull { it.name == pk.optString("k") } ?: PickupKind.COIN
            pickups.add(
                ActivePickup(
                    id = pk.optLong("id", i.toLong()),
                    kind = kind,
                    x = pk.optDouble("x", 0.0).toFloat(),
                    y = pk.optDouble("y", 0.0).toFloat(),
                    value = pk.optInt("v", 1)
                )
            )
        }

        val resObj = obj.optJSONObject("res")
        val decodedResult = resObj?.let { r ->
            val sbArr = r.optJSONArray("sb") ?: JSONArray()
            val scoreboard = mutableListOf<LanPlayerRewardEntry>()
            for (i in 0 until sbArr.length()) {
                val se = sbArr.optJSONObject(i) ?: continue
                scoreboard.add(
                    LanPlayerRewardEntry(
                        playerId = se.optString("id"),
                        displayName = se.optString("n", "Striker"),
                        username = se.optString("u", "striker"),
                        kills = se.optInt("k", 0),
                        score = se.optInt("s", 0),
                        earnedCoins = se.optInt("ec", 0),
                        earnedGems = se.optInt("eg", 0),
                        alive = se.optBoolean("al", true)
                    )
                )
            }
            val myReward = scoreboard.firstOrNull { it.playerId == localPlayerId }
            CombatResult(
                victory = r.optBoolean("vic", false),
                stageId = null,
                challengeId = "lan_coop",
                wavesCleared = r.optInt("wc", 0),
                totalWaves = r.optInt("tw", 1),
                kills = myReward?.kills ?: r.optInt("k", 0),
                score = myReward?.score ?: r.optInt("s", 0),
                pickupCoins = myReward?.earnedCoins ?: r.optInt("pc", 0),
                pickupGems = myReward?.earnedGems ?: r.optInt("pg", 0),
                completionCoins = if (myReward != null) 0 else r.optInt("cc", 0),
                completionGems = if (myReward != null) 0 else r.optInt("cg", 0),
                stars = r.optInt("st", 0),
                isInfiniteMode = r.optBoolean("inf", false),
                lanScoreboard = scoreboard
            )
        }

        val weaponSpec = local?.weapon ?: WeaponCatalog.byId(fallbackWeaponId)
        val arenaColor = Color(obj.optLong("ac", NeonCyan.value.toLong()).toULong())

        return CombatRenderState(
            frameTick = obj.optLong("t", 0L),
            playerX = local?.x ?: 800f,
            playerY = local?.y ?: 600f,
            playerRadius = 20f,
            playerAimAngle = local?.aimAngle ?: 0f,
            playerHp = local?.hp ?: 100f,
            playerMaxHp = local?.maxHp ?: 100f,
            playerStamina = local?.stamina ?: 100f,
            playerMaxStamina = PlayerUpgradeState.MAX_STAMINA,
            boostCost = 24f,
            isDashing = local?.isDashing ?: false,
            invulnTimer = local?.invulnTimer ?: 0f,
            ammoInMag = local?.ammoInMag ?: weaponSpec.baseMagSize,
            magCapacity = local?.magCapacity ?: weaponSpec.baseMagSize,
            isReloading = local?.isReloading ?: false,
            reloadProgress = local?.reloadProgress ?: 1f,
            recoilBloomDegrees = weaponSpec.spreadDegrees,
            currentWave = obj.optInt("cw", 1),
            totalWaves = obj.optInt("tw", 1),
            isInfiniteMode = obj.optBoolean("inf", false),
            remainingWaveEnemies = obj.optInt("rem", 0),
            kills = local?.kills ?: 0,
            score = local?.score ?: 0,
            collectedCoins = obj.optInt("c", 0),
            collectedGems = obj.optInt("g", 0),
            waveBannerText = obj.optString("wb").takeIf { it.isNotBlank() },
            weapon = weaponSpec,
            weaponLevels = WeaponUpgradeLevels(weaponSpec.id, unlocked = true),
            playerUpgrades = PlayerUpgradeState(),
            obstacles = obstacles,
            arenaColor = arenaColor,
            bullets = bullets,
            enemies = enemies,
            pickups = pickups,
            particles = emptyList<ParticleFx>(),
            shockwaves = emptyList<ShockwaveFx>(),
            floatingTexts = emptyList<FloatingTextFx>(),
            overdriveActive = local?.overdriveActive ?: false,
            overdriveRemainingSec = local?.overdriveRemainingSec ?: 0f,
            overdriveCooldownRemainingSec = local?.overdriveCooldownRemainingSec ?: 0f,
            overdriveCooldownTotalSec = PlayerUpgradeState.DRIVE_MODE_POST_USE_COOLDOWN_SEC,
            overdriveUnlocked = local?.overdriveUnlocked ?: false,
            driveCharges = local?.driveCharges ?: 0,
            playerSkin = local?.playerSkin ?: SkinCatalog.defaultPlayerSkin,
            gunSkin = local?.gunSkin ?: SkinCatalog.defaultGunSkin,
            screenShake = 0f,
            isFinished = obj.optBoolean("fin", false),
            result = decodedResult,
            localPlayerId = localPlayerId,
            remotePlayers = squad
        )
    }
}
