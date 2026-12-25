package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.model.ArenaObstacle
import com.example.game.model.BulletPhysicsType
import com.example.game.model.ChallengeMutator
import com.example.game.model.EnemyKind
import com.example.game.model.GunSkinSpec
import com.example.game.model.PlayerSkinSpec
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.SkinCatalog
import com.example.game.model.StageSpec
import com.example.game.model.WeaponSpec
import com.example.game.model.WeaponUpgradeLevels

data class MissionLaunchConfig(
    val missionKey: String,
    val stageId: Int?,
    val challengeId: String?,
    val stageSpec: StageSpec,
    val enemyHpMultiplier: Float = 1.0f,
    val enemySpeedMultiplier: Float = 1.0f,
    val mutators: Set<ChallengeMutator> = emptySet(),
    val isFirstStageClear: Boolean = false,
    val customPlayerSpawn: Pair<Float, Float>? = null,
    val customEnemySpawns: List<Pair<Float, Float>> = emptyList(),
    val infiniteEnemyPool: Set<EnemyKind> = emptySet(),
    val infiniteBaseCount: Int = 9
)

data class LanPlayerRewardEntry(
    val playerId: String,
    val displayName: String,
    val username: String,
    val kills: Int,
    val score: Int,
    val earnedCoins: Int,
    val earnedGems: Int,
    val alive: Boolean
)

data class CombatPlayerRenderState(
    val playerId: String,
    val displayName: String,
    val username: String,
    val x: Float,
    val y: Float,
    val aimAngle: Float,
    val hp: Float,
    val maxHp: Float,
    val stamina: Float,
    val isDashing: Boolean,
    val invulnTimer: Float,
    val overdriveActive: Boolean,
    val overdriveRemainingSec: Float,
    val overdriveCooldownRemainingSec: Float,
    val overdriveUnlocked: Boolean = false,
    val driveCharges: Int = 0,
    val ammoInMag: Int,
    val magCapacity: Int,
    val isReloading: Boolean,
    val reloadProgress: Float,
    val weapon: WeaponSpec,
    val playerSkin: PlayerSkinSpec,
    val gunSkin: GunSkinSpec,
    val kills: Int,
    val score: Int,
    val alive: Boolean
)

data class CombatResult(
    val victory: Boolean,
    val stageId: Int?,
    val challengeId: String?,
    val wavesCleared: Int,
    val totalWaves: Int,
    val kills: Int,
    val score: Int,
    val pickupCoins: Int,
    val pickupGems: Int,
    val completionCoins: Int,
    val completionGems: Int,
    val stars: Int,
    val isInfiniteMode: Boolean = false,
    val lanScoreboard: List<LanPlayerRewardEntry> = emptyList()
) {
    val totalCoins: Int get() = pickupCoins + completionCoins
    val totalGems: Int get() = pickupGems + completionGems
}

data class ActiveBullet(
    val id: Long,
    var x: Float,
    var y: Float,
    var prevX: Float,
    var prevY: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val damage: Float,
    val color: Color,
    val physicsType: BulletPhysicsType,
    val drag: Float,
    var pierceLeft: Int,
    var bounceLeft: Int,
    val splashRadius: Float,
    val knockback: Float,
    val waveAmplitude: Float,
    val waveFrequency: Float,
    val wavePhase: Float,
    var age: Float = 0f,
    val maxLifetime: Float = 2.6f,
    val fromEnemy: Boolean = false,
    val ownerPlayerId: String = "local",
    val isInvisible: Boolean = false,
    val electronicWaveAngle: Float = 0f,
    val specialSkillFactor: Float = 1f,
    val hitEnemyIds: MutableSet<Long> = mutableSetOf()
)

data class ActiveEnemy(
    val id: Long,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Float,
    val maxHp: Float,
    val speed: Float,
    val radius: Float,
    val contactDamage: Float,
    val coinDrop: Int,
    val gemChance: Float,
    val color: Color,
    var attackCooldown: Float = 1.2f,
    var hitFlashTimer: Float = 0f,
    var lastHitByPlayerId: String = "local",
    var drainDps: Float = 0f,
    var drainTimer: Float = 0f,
    var swallowedTimer: Float = 0f,
    var ejectVx: Float = 0f,
    var ejectVy: Float = 0f,
    val massWeight: Float = when (kind) {
        EnemyKind.SWARMER -> 0.6f
        EnemyKind.BOMBER -> 0.9f
        EnemyKind.GRUNT -> 1.0f
        EnemyKind.RANGER -> 1.0f
        EnemyKind.SHIELD_BRUTE -> 2.1f
        EnemyKind.WHITE_HOLE -> 2.8f
        EnemyKind.APEX_BOSS -> 3.4f
    }
)

enum class PickupKind {
    COIN,
    GEM,
    MEDKIT
}

data class ActivePickup(
    val id: Long,
    val kind: PickupKind,
    var x: Float,
    var y: Float,
    val value: Int,
    var age: Float = 0f
)

data class ParticleFx(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class ShockwaveFx(
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class FloatingTextFx(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float
)

data class CombatRenderState(
    val frameTick: Long = 0L,
    val playerX: Float,
    val playerY: Float,
    val playerRadius: Float,
    val playerAimAngle: Float,
    val playerHp: Float,
    val playerMaxHp: Float,
    val playerStamina: Float,
    val playerMaxStamina: Float,
    val boostCost: Float,
    val isDashing: Boolean,
    val invulnTimer: Float,
    val ammoInMag: Int,
    val magCapacity: Int,
    val isReloading: Boolean,
    val reloadProgress: Float,
    val recoilBloomDegrees: Float,
    val currentWave: Int,
    val totalWaves: Int,
    val remainingWaveEnemies: Int,
    val kills: Int,
    val score: Int,
    val collectedCoins: Int,
    val collectedGems: Int,
    val waveBannerText: String?,
    val weapon: WeaponSpec,
    val weaponLevels: WeaponUpgradeLevels,
    val playerUpgrades: PlayerUpgradeState,
    val obstacles: List<ArenaObstacle>,
    val arenaColor: Color,
    val bullets: List<ActiveBullet>,
    val enemies: List<ActiveEnemy>,
    val pickups: List<ActivePickup>,
    val particles: List<ParticleFx>,
    val shockwaves: List<ShockwaveFx>,
    val floatingTexts: List<FloatingTextFx>,
    val boostsRemainingStamina: Float = playerStamina,
    val overdriveActive: Boolean = false,
    val overdriveRemainingSec: Float = 0f,
    val overdriveCooldownRemainingSec: Float = 0f,
    val overdriveCooldownTotalSec: Float = 2.5f,
    val overdriveUnlocked: Boolean = false,
    val driveCharges: Int = 0,
    val nanoRegenPerSec: Float = 0.8f,
    val critChance: Float = 0.06f,
    val playerSkin: PlayerSkinSpec = SkinCatalog.defaultPlayerSkin,
    val gunSkin: GunSkinSpec = SkinCatalog.defaultGunSkin,
    val screenShake: Float,
    val isFinished: Boolean,
    val result: CombatResult?,
    val isInfiniteMode: Boolean = false,
    val localPlayerId: String = "local",
    val remotePlayers: List<CombatPlayerRenderState> = emptyList()
)

enum class CombatSoundEvent {
    SHOT_LIGHT,
    SHOT_HEAVY,
    SHOT_ENERGY,
    RELOAD,
    BOOST,
    OVERDRIVE,
    ENEMY_HIT,
    ENEMY_KILL,
    EXPLOSION,
    COIN_PICKUP,
    GEM_PICKUP,
    MEDKIT_PICKUP,
    PLAYER_HIT,
    WAVE_CLEAR,
    VICTORY,
    DEFEAT
}

