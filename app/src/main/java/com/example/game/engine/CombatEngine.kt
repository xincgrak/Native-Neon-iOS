package com.example.game.engine

import androidx.compose.ui.graphics.Color
import com.example.game.model.ArenaObstacle
import com.example.game.model.BulletPhysicsType
import com.example.game.model.ChallengeMutator
import com.example.game.model.EnemyKind
import com.example.game.model.GunSkinSpec
import com.example.game.model.PlayerSkinSpec
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.RecoilPatternType
import com.example.game.model.SkinCatalog
import com.example.game.model.StageCatalog
import com.example.game.model.WaveConfig
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponSpec
import com.example.game.model.WeaponUpgradeLevels
import com.example.lan.LAN_MAX_PLAYERS
import com.example.lan.LanCombatInput
import com.example.lan.LanPlayerLoadout
import com.example.lan.LanRewardFormula
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class CombatEngine(
    private val launch: MissionLaunchConfig,
    private val weapon: WeaponSpec,
    private val weaponLevels: WeaponUpgradeLevels,
    private val playerUpgrades: PlayerUpgradeState,
    private val playerSkin: PlayerSkinSpec = SkinCatalog.defaultPlayerSkin,
    private val gunSkin: GunSkinSpec = SkinCatalog.defaultGunSkin,
    squadParticipants: List<LanPlayerLoadout> = emptyList()
) {
    private val arenaW = StageCatalog.ARENA_WIDTH
    private val arenaH = StageCatalog.ARENA_HEIGHT
    private val obstacles = launch.stageSpec.obstacles
    private val playerRadius = 20f
    private val maxStamina = PlayerUpgradeState.MAX_STAMINA

    private var nextId = 1L
    private fun allocateId(): Long = nextId++

    private class PlayerSlotState(
        val playerId: String,
        val displayName: String,
        val username: String,
        val weapon: WeaponSpec,
        val weaponLevels: WeaponUpgradeLevels,
        val playerUpgrades: PlayerUpgradeState,
        val playerSkin: PlayerSkinSpec,
        val gunSkin: GunSkinSpec,
        val effectiveWeaponAccent: Color,
        val effectiveFireIntervalSec: Float,
        val effectiveMagSize: Int,
        val effectiveDamage: Float,
        val effectiveReloadSec: Float,
        val recoilMultiplier: Float,
        val velocityMultiplier: Float,
        val armorShredBonus: Float,
        val weaponCritBonus: Float,
        val targetLockBonus: Float,
        val specialSkillFactor: Float,
        var x: Float,
        var y: Float,
        var aimAngle: Float = -PI.toFloat() / 2f,
        val maxHp: Float = playerUpgrades.maxHealth,
        var hp: Float = playerUpgrades.maxHealth,
        var stamina: Float = PlayerUpgradeState.MAX_STAMINA,
        var dashTimer: Float = 0f,
        var dashDirX: Float = 0f,
        var dashDirY: Float = -1f,
        var invulnTimer: Float = 0f,
        var overdriveTimer: Float = 0f,
        var overdriveCooldownTimer: Float = 0f,
        var driveCharges: Int = playerUpgrades.driveCharges.coerceAtLeast(0),
        var wasOverdriveActive: Boolean = false,
        var ammo: Int,
        var fireCooldown: Float = 0f,
        var isReloading: Boolean = false,
        var reloadTimer: Float = 0f,
        var consecutiveShots: Int = 0,
        var recoilHeat: Float = 0f,
        var kills: Int = 0,
        var score: Int = 0,
        var alive: Boolean = true
    )

    private val slots: MutableList<PlayerSlotState> = mutableListOf()
    private val isLanSquadMatch: Boolean = squadParticipants.size > 1

    // Wave runtime state
    private var currentWaveIndex = 0 // 0-based wave index (waveNumber = currentWaveIndex + 1)
    private var wavesClearedCount = 0
    private var currentWaveConfig: WaveConfig? = null
    private val spawnQueue = ArrayDeque<EnemyKind>()
    private var spawnTimer = 0.6f
    private var wavePauseTimer = 1.2f
    private var waveBannerText: String? = when {
        launch.stageSpec.isInfiniteWaves -> "ENDLESS WAVE 1 • ∞"
        launch.stageSpec.waves.isEmpty() -> "SECTOR CLEAR"
        else -> "WAVE 1"
    }
    private var waveBannerTimer = 1.6f

    // Shared / Aggregate score & drops
    private var kills = 0
    private var score = 0
    private var pickupCoins = 0
    private var pickupGems = 0
    private var screenShake = 0f

    // Entities
    private val bullets = mutableListOf<ActiveBullet>()
    private val enemies = mutableListOf<ActiveEnemy>()
    private val pickups = mutableListOf<ActivePickup>()
    private val particles = mutableListOf<ParticleFx>()
    private val shockwaves = mutableListOf<ShockwaveFx>()
    private val floatingTexts = mutableListOf<FloatingTextFx>()

    private var finished = false
    private var finalResult: CombatResult? = null
    private var frameTick = 0L
    private val pendingSoundEvents = mutableListOf<CombatSoundEvent>()
    private var pendingDriveConsumed: Int = 0

    fun drainSoundEvents(): List<CombatSoundEvent> {
        if (pendingSoundEvents.isEmpty()) return emptyList()
        val copy = pendingSoundEvents.toList()
        pendingSoundEvents.clear()
        return copy
    }

    fun drainDriveChargesUsed(): Int {
        val count = pendingDriveConsumed
        pendingDriveConsumed = 0
        return count
    }

    fun addDriveCharges(amount: Int, playerId: String = slots.firstOrNull()?.playerId ?: "local") {
        if (amount <= 0) return
        val slot = slots.firstOrNull { it.playerId == playerId } ?: return
        slot.driveCharges = (slot.driveCharges + amount).coerceAtLeast(0)
    }

    init {
        val baseSpawn = launch.customPlayerSpawn ?: (arenaW / 2f to arenaH / 2f)
        val participants = if (squadParticipants.isEmpty()) {
            listOf(
                LanPlayerLoadout(
                    playerId = "local",
                    displayName = "Striker",
                    username = "striker01",
                    weaponId = weapon.id,
                    playerSkinId = playerSkin.id,
                    gunSkinId = gunSkin.id,
                    playerUpgrades = playerUpgrades,
                    weaponLevels = weaponLevels,
                    isHost = true
                )
            )
        } else {
            squadParticipants.take(LAN_MAX_PLAYERS)
        }

        val squadOffsets = listOf(
            0f to 0f,
            52f to 0f,
            -52f to 0f,
            0f to 52f
        )

        participants.forEachIndexed { idx, loadout ->
            val pWeapon = if (squadParticipants.isEmpty()) weapon else WeaponCatalog.byId(loadout.weaponId)
            val pWeaponLevels = if (squadParticipants.isEmpty()) weaponLevels else loadout.weaponLevels
            val pUpgrades = if (squadParticipants.isEmpty()) playerUpgrades else loadout.playerUpgrades
            val pSkin = if (squadParticipants.isEmpty()) playerSkin else SkinCatalog.playerSkinById(loadout.playerSkinId)
            val gSkin = if (squadParticipants.isEmpty()) gunSkin else SkinCatalog.gunSkinById(loadout.gunSkinId)

            val baseInterval = pWeapon.fireIntervalSecAt(pWeaponLevels.fireRateLevel)
            val fireInterval = if (ChallengeMutator.HYPER_FIRE in launch.mutators) baseInterval / 1.45f else baseInterval
            val baseMag = pWeapon.magSizeAt(pWeaponLevels.magSizeLevel)
            val magSize = if (ChallengeMutator.TINY_MAGS in launch.mutators) (baseMag * 0.65f).toInt().coerceAtLeast(2) else baseMag

            val off = if (participants.size == 1) (0f to 0f) else squadOffsets.getOrElse(idx) { 0f to 0f }
            val safeSpawn = resolveCircleArenaAndObstacles(
                baseSpawn.first + off.first,
                baseSpawn.second + off.second,
                playerRadius
            )

            slots.add(
                PlayerSlotState(
                    playerId = loadout.playerId,
                    displayName = loadout.displayName,
                    username = loadout.username,
                    weapon = pWeapon,
                    weaponLevels = pWeaponLevels,
                    playerUpgrades = pUpgrades,
                    playerSkin = pSkin,
                    gunSkin = gSkin,
                    effectiveWeaponAccent = gSkin.effectiveAccent(pWeapon),
                    effectiveFireIntervalSec = fireInterval,
                    effectiveMagSize = magSize,
                    effectiveDamage = (pWeapon.damageAt(pWeaponLevels.damageLevel) + pWeapon.elementalBonusDamageAt(pWeaponLevels.elementalChargeLevel)) * pUpgrades.globalDamageMultiplier,
                    effectiveReloadSec = (pWeapon.reloadSecAt(pWeaponLevels.reloadSpeedLevel) * (1f - pUpgrades.cooldownReduction)).coerceAtLeast(0.22f),
                    recoilMultiplier = (pWeapon.recoilMultiplierAt(pWeaponLevels.recoilControlLevel) * (1f - pWeapon.targetLockBonusAt(pWeaponLevels.targetLockLevel) * 0.4f)).coerceAtLeast(0.25f),
                    velocityMultiplier = pWeapon.velocityMultiplierAt(pWeaponLevels.bulletVelocityLevel),
                    armorShredBonus = pWeapon.armorShredBonusAt(pWeaponLevels.armorShredLevel),
                    weaponCritBonus = pWeapon.critBonusAt(pWeaponLevels.critAmplifierLevel),
                    targetLockBonus = pWeapon.targetLockBonusAt(pWeaponLevels.targetLockLevel),
                    specialSkillFactor = pWeapon.specialSkillFactorAt(pWeaponLevels.specialSkillLevel),
                    x = safeSpawn.first,
                    y = safeSpawn.second,
                    maxHp = pUpgrades.maxHealth,
                    hp = pUpgrades.maxHealth,
                    ammo = magSize
                )
            )
        }

        if (launch.stageSpec.isInfiniteWaves || launch.stageSpec.waves.isNotEmpty()) {
            enqueueWave(0)
        }
    }

    private fun generateEndlessWave(waveNumber: Int): WaveConfig {
        val pool = (launch.infiniteEnemyPool.takeIf { it.isNotEmpty() }
            ?: launch.stageSpec.waves.flatMap { it.spawns.keys }.toSet())
            .ifEmpty { setOf(EnemyKind.SWARMER, EnemyKind.GRUNT, EnemyKind.RANGER) }
            .filter { it != EnemyKind.APEX_BOSS || waveNumber >= 3 }
            .ifEmpty { listOf(EnemyKind.GRUNT, EnemyKind.SWARMER) }

        val squadScale = if (slots.size > 1) 1f + (slots.size - 1) * 0.35f else 1f
        val rawTotal = ((launch.infiniteBaseCount + (waveNumber - 1) * 3) * squadScale).toInt()
        val totalEnemies = rawTotal.coerceIn(6, 48)
        val counts = mutableMapOf<EnemyKind, Int>()
        val poolList = pool.toList()
        repeat(totalEnemies) { i ->
            val kind = poolList[(i + waveNumber) % poolList.size]
            counts[kind] = (counts[kind] ?: 0) + 1
        }
        if (waveNumber % 5 == 0) {
            counts[EnemyKind.APEX_BOSS] = (counts[EnemyKind.APEX_BOSS] ?: 0) + 1
        }
        val interval = (0.76f - (waveNumber - 1) * 0.028f).coerceAtLeast(0.28f)
        return WaveConfig(
            waveNumber = waveNumber,
            spawns = counts,
            spawnIntervalSec = interval
        )
    }

    private fun enqueueWave(index: Int) {
        val wave = if (launch.stageSpec.isInfiniteWaves) {
            generateEndlessWave(index + 1)
        } else {
            if (index >= launch.stageSpec.waves.size) return
            launch.stageSpec.waves[index]
        }
        currentWaveConfig = wave

        val list = mutableListOf<EnemyKind>()
        wave.spawns.forEach { (kind, count) ->
            repeat(count.coerceAtLeast(0)) { list.add(kind) }
        }
        if (list.isEmpty()) {
            list.add(EnemyKind.GRUNT)
        }
        if (!launch.stageSpec.isInfiniteWaves && launch.stageSpec.waves.isEmpty()) {
            return
        }
        list.shuffle()
        spawnQueue.clear()
        list.forEach { spawnQueue.addLast(it) }
        spawnTimer = 0.45f
        waveBannerText = if (launch.stageSpec.isInfiniteWaves) {
            "ENDLESS WAVE ${wave.waveNumber} • ∞"
        } else {
            "WAVE ${wave.waveNumber} / ${launch.stageSpec.waves.size}"
        }
        waveBannerTimer = 1.8f
    }

    fun step(
        dtRaw: Float,
        moveX: Float,
        moveY: Float,
        aimX: Float,
        aimY: Float,
        isFiring: Boolean,
        dashRequested: Boolean,
        reloadRequested: Boolean,
        overdriveRequested: Boolean = false
    ) {
        val primary = slots.firstOrNull() ?: return
        stepSquad(
            dtRaw = dtRaw,
            inputsByPlayerId = mapOf(
                primary.playerId to LanCombatInput(
                    moveX = moveX,
                    moveY = moveY,
                    aimX = aimX,
                    aimY = aimY,
                    isFiring = isFiring,
                    dashRequested = dashRequested,
                    reloadRequested = reloadRequested,
                    overdriveRequested = overdriveRequested
                )
            )
        )
    }

    fun stepSquad(
        dtRaw: Float,
        inputsByPlayerId: Map<String, LanCombatInput>
    ) {
        if (finished) return
        frameTick += 1L
        val safeDtRaw = if (dtRaw.isFinite()) dtRaw else 0.016f
        val dt = safeDtRaw.coerceIn(0.001f, 0.05f)

        screenShake = (screenShake - dt * 26f).coerceAtLeast(0f)
        if (waveBannerTimer > 0f) {
            waveBannerTimer -= dt
            if (waveBannerTimer <= 0f) waveBannerText = null
        }

        slots.forEach { slot ->
            if (slot.invulnTimer > 0f) slot.invulnTimer = (slot.invulnTimer - dt).coerceAtLeast(0f)
            if (slot.overdriveTimer > 0f) {
                slot.overdriveTimer = (slot.overdriveTimer - dt).coerceAtLeast(0f)
                if (slot.overdriveTimer <= 0f && slot.wasOverdriveActive) {
                    slot.wasOverdriveActive = false
                    slot.overdriveCooldownTimer = PlayerUpgradeState.DRIVE_MODE_POST_USE_COOLDOWN_SEC
                }
            } else if (slot.overdriveCooldownTimer > 0f) {
                slot.overdriveCooldownTimer = (slot.overdriveCooldownTimer - dt).coerceAtLeast(0f)
            }

            if (slot.alive && slot.hp > 0f) {
                if (slot.hp < slot.maxHp) {
                    slot.hp = (slot.hp + slot.playerUpgrades.hpRegenPerSec * dt).coerceAtMost(slot.maxHp)
                }
                val rawInput = inputsByPlayerId[slot.playerId] ?: LanCombatInput()
                val input = rawInput.sanitized()
                updatePlayerSlot(slot, dt, input)
                updateWeaponSlot(slot, dt, input.isFiring, input.reloadRequested)
            }
        }

        updateWaves(dt)
        updateBullets(dt)
        updateEnemies(dt)
        updatePickups(dt)
        updateEffects(dt)

        if (slots.none { it.alive } && !finished) {
            finishCombat(victory = false)
        }
    }

    fun extractInfiniteRun() {
        if (finished || !launch.stageSpec.isInfiniteWaves) return
        finishCombat(victory = wavesClearedCount > 0 || kills > 0)
    }

    fun restoreSoloContinuationState(
        waveNumber: Int,
        hp: Float,
        previousKills: Int,
        previousScore: Int,
        coins: Int,
        gems: Int
    ) {
        val targetIndex = if (launch.stageSpec.isInfiniteWaves) {
            (waveNumber - 1).coerceAtLeast(0)
        } else {
            (waveNumber - 1).coerceIn(0, (launch.stageSpec.waves.size - 1).coerceAtLeast(0))
        }
        currentWaveIndex = targetIndex
        wavesClearedCount = targetIndex
        kills = previousKills.coerceAtLeast(0)
        score = previousScore.coerceAtLeast(0)
        pickupCoins = coins.coerceAtLeast(0)
        pickupGems = gems.coerceAtLeast(0)
        slots.firstOrNull()?.let { primary ->
            primary.hp = hp.coerceIn(15f, primary.maxHp)
            primary.kills = kills
            primary.score = score
            primary.invulnTimer = 1.5f
        }
        enemies.clear()
        bullets.clear()
        enqueueWave(targetIndex)
    }

    private fun updatePlayerSlot(
        slot: PlayerSlotState,
        dt: Float,
        input: LanCombatInput
    ) {
        val moveLen = hypot(input.moveX, input.moveY)
        val normMoveX = if (moveLen > 0.05f) input.moveX / moveLen else 0f
        val normMoveY = if (moveLen > 0.05f) input.moveY / moveLen else 0f

        val aimLen = hypot(input.aimX, input.aimY)
        if (aimLen > 0.15f) {
            slot.aimAngle = atan2(input.aimY, input.aimX)
        } else if (moveLen > 0.25f) {
            slot.aimAngle = atan2(normMoveY, normMoveX)
        }

        // Consumable Drive Mode item: 5.0s burst, no recharge, 2.5s cooldown after ending
        if (input.overdriveRequested &&
            slot.driveCharges > 0 &&
            slot.overdriveTimer <= 0f &&
            slot.overdriveCooldownTimer <= 0f
        ) {
            slot.driveCharges -= 1
            slot.overdriveTimer = PlayerUpgradeState.DRIVE_MODE_DURATION_SEC
            slot.wasOverdriveActive = true
            if (slot.playerId == (slots.firstOrNull()?.playerId ?: "local")) {
                pendingDriveConsumed += 1
            }
            slot.isReloading = false
            slot.ammo = slot.effectiveMagSize
            addShockwave(ShockwaveFx(slot.x, slot.y, 155f, PlasmaViolet, 0.34f, 0.34f))
            pendingSoundEvents.add(CombatSoundEvent.OVERDRIVE)
            addFloatingText(
                FloatingTextFx(slot.x, slot.y - playerRadius - 18f, "DRIVE MODE!", PlasmaViolet, 0.85f, 0.85f)
            )
            for (enemy in enemies) {
                val edx = enemy.x - slot.x
                val edy = enemy.y - slot.y
                val edist = hypot(edx, edy)
                if (edist <= 165f && edist > 0.1f) {
                    enemy.x += (edx / edist) * 44f
                    enemy.y += (edy / edist) * 44f
                }
            }
        }

        // Boost activation using Stamina & Boost Overdrive upgrades
        if (input.dashRequested && slot.dashTimer <= 0f && slot.stamina >= slot.playerUpgrades.boostStaminaCost) {
            slot.stamina -= slot.playerUpgrades.boostStaminaCost
            slot.dashTimer = slot.playerUpgrades.boostDurationSec
            slot.invulnTimer = maxOf(slot.invulnTimer, slot.playerUpgrades.boostDurationSec + 0.06f)
            if (moveLen > 0.1f) {
                slot.dashDirX = normMoveX
                slot.dashDirY = normMoveY
            } else {
                slot.dashDirX = cos(slot.aimAngle)
                slot.dashDirY = sin(slot.aimAngle)
            }
            val shockR = slot.playerUpgrades.boostShockwaveRadius
            addShockwave(ShockwaveFx(slot.x, slot.y, shockR, slot.playerSkin.auraColor, 0.25f, 0.25f))
            pendingSoundEvents.add(CombatSoundEvent.BOOST)
            for (enemy in enemies) {
                val edx = enemy.x - slot.x
                val edy = enemy.y - slot.y
                val edist = hypot(edx, edy)
                if (edist <= shockR + enemy.radius && edist > 0.1f) {
                    enemy.x += (edx / edist) * 26f
                    enemy.y += (edy / edist) * 26f
                }
            }
        }

        val overdriveSpeedScale = if (slot.overdriveTimer > 0f) 1.32f else 1f
        if (slot.dashTimer > 0f) {
            slot.dashTimer -= dt
            val dashSpeed = slot.playerUpgrades.moveSpeed * slot.playerUpgrades.boostSpeedMultiplier * overdriveSpeedScale
            slot.x += slot.dashDirX * dashSpeed * dt
            slot.y += slot.dashDirY * dashSpeed * dt
            addParticle(
                ParticleFx(
                    x = slot.x,
                    y = slot.y,
                    vx = -slot.dashDirX * 45f,
                    vy = -slot.dashDirY * 45f,
                    radius = 8f,
                    color = slot.playerSkin.auraColor.copy(alpha = 0.65f),
                    life = 0.22f,
                    maxLife = 0.22f
                )
            )
        } else {
            val speed = slot.playerUpgrades.moveSpeed * overdriveSpeedScale * moveLen.coerceAtMost(1f)
            slot.x += normMoveX * speed * dt
            slot.y += normMoveY * speed * dt
            slot.stamina = (slot.stamina + slot.playerUpgrades.staminaRecoveryPerSec * dt).coerceAtMost(maxStamina)
        }

        val resolved = resolveCircleArenaAndObstacles(slot.x, slot.y, playerRadius)
        slot.x = resolved.first
        slot.y = resolved.second
    }

    private fun updateWeaponSlot(
        slot: PlayerSlotState,
        dt: Float,
        isFiring: Boolean,
        reloadRequested: Boolean
    ) {
        if (slot.fireCooldown > 0f) slot.fireCooldown -= dt

        val decayRate = if (isFiring && !slot.isReloading) slot.weapon.recoilRecoveryRate * 0.22f else slot.weapon.recoilRecoveryRate
        slot.recoilHeat = (slot.recoilHeat - decayRate * dt).coerceAtLeast(0f)
        if (!isFiring && slot.recoilHeat < 0.35f) {
            slot.consecutiveShots = 0
        }

        if (reloadRequested && !slot.isReloading && slot.ammo < slot.effectiveMagSize) {
            startReload(slot)
        }

        if (slot.isReloading) {
            slot.reloadTimer -= dt
            if (slot.reloadTimer <= 0f) {
                slot.isReloading = false
                slot.ammo = slot.effectiveMagSize
                slot.consecutiveShots = 0
                slot.recoilHeat = 0f
            }
            return
        }

        if (isFiring && slot.fireCooldown <= 0f) {
            if (slot.ammo <= 0) {
                startReload(slot)
                return
            }
            fireShot(slot)
        }
    }

    private fun startReload(slot: PlayerSlotState) {
        slot.isReloading = true
        slot.reloadTimer = slot.effectiveReloadSec
        slot.consecutiveShots = 0
        pendingSoundEvents.add(CombatSoundEvent.RELOAD)
    }

    private fun fireShot(slot: PlayerSlotState) {
        if (slot.overdriveTimer <= 0f) {
            slot.ammo -= 1
        }
        val overdriveDiv = if (slot.overdriveTimer > 0f) 1.45f else 1.0f
        slot.fireCooldown = slot.effectiveFireIntervalSec / overdriveDiv
        slot.consecutiveShots += 1
        pendingSoundEvents.add(
            when (slot.weapon.physicsType) {
                BulletPhysicsType.HIGH_DRAG_PELLET, BulletPhysicsType.PIERCING_RAIL -> CombatSoundEvent.SHOT_HEAVY
                BulletPhysicsType.RICOCHET_ORB,
                BulletPhysicsType.EXPLOSIVE_PLASMA,
                BulletPhysicsType.HELIX_WAVE,
                BulletPhysicsType.BLACK_HOLE_PULSE,
                BulletPhysicsType.WORMHOLE_VORTEX,
                BulletPhysicsType.VORTEX_ENGINE_BEAM,
                BulletPhysicsType.RANGED_WAVE_INVISIBLE -> CombatSoundEvent.SHOT_ENERGY
                else -> CombatSoundEvent.SHOT_LIGHT
            }
        )

        val patternOffsetDeg = computeRecoilPatternOffset(slot.weapon, slot.weapon.recoilPattern, slot.consecutiveShots, slot.recoilHeat) * slot.recoilMultiplier
        slot.recoilHeat = (slot.recoilHeat + slot.weapon.recoilKickDegrees * slot.recoilMultiplier * 0.55f)
            .coerceAtMost(slot.weapon.recoilKickDegrees * slot.recoilMultiplier * 2.2f)

        val muzzleDist = playerRadius + 10f
        val muzzleX = slot.x + cos(slot.aimAngle) * muzzleDist
        val muzzleY = slot.y + sin(slot.aimAngle) * muzzleDist

        repeat(3) {
            val pAngle = slot.aimAngle + (Random.nextFloat() - 0.5f) * 0.6f
            val pSpeed = 120f + Random.nextFloat() * 140f
            addParticle(
                ParticleFx(
                    x = muzzleX,
                    y = muzzleY,
                    vx = cos(pAngle) * pSpeed,
                    vy = sin(pAngle) * pSpeed,
                    radius = 4.5f,
                    color = slot.effectiveWeaponAccent,
                    life = 0.14f,
                    maxLife = 0.14f
                )
            )
        }

        val pelletCount = slot.weapon.pelletsPerShot
        for (i in 0 until pelletCount) {
            val spreadRad = if (pelletCount > 1 && slot.weapon.physicsType == BulletPhysicsType.HIGH_DRAG_PELLET) {
                val frac = if (pelletCount == 1) 0f else (i / (pelletCount - 1f)) - 0.5f
                val coneRad = Math.toRadians((frac * slot.weapon.spreadDegrees * slot.recoilMultiplier).toDouble()).toFloat()
                val jitter = Math.toRadians(((Random.nextFloat() - 0.5f) * 3.5f * slot.recoilMultiplier).toDouble()).toFloat()
                coneRad + jitter
            } else {
                val randomSpread = (Random.nextFloat() - 0.5f) * (slot.weapon.spreadDegrees * slot.recoilMultiplier + slot.recoilHeat * 0.3f)
                Math.toRadians(randomSpread.toDouble()).toFloat()
            }

            val finalAngle = slot.aimAngle + Math.toRadians(patternOffsetDeg.toDouble()).toFloat() + spreadRad
            val speedJitter = if (slot.weapon.physicsType == BulletPhysicsType.HIGH_DRAG_PELLET) {
                0.88f + Random.nextFloat() * 0.24f
            } else {
                1f
            }
            val speed = slot.weapon.bulletSpeed * slot.velocityMultiplier * speedJitter
            val wavePhase = if (slot.weapon.physicsType == BulletPhysicsType.HELIX_WAVE) {
                if (i % 2 == 0) 0f else PI.toFloat()
            } else 0f

            if (bullets.size >= 280) {
                bullets.removeAt(0)
            }
            val isPhantomShot = slot.weapon.physicsType == BulletPhysicsType.RANGED_WAVE_INVISIBLE
            bullets.add(
                ActiveBullet(
                    id = allocateId(),
                    x = muzzleX,
                    y = muzzleY,
                    prevX = muzzleX,
                    prevY = muzzleY,
                    vx = cos(finalAngle) * speed,
                    vy = sin(finalAngle) * speed,
                    radius = slot.weapon.bulletRadius,
                    damage = slot.effectiveDamage,
                    color = slot.effectiveWeaponAccent,
                    physicsType = slot.weapon.physicsType,
                    drag = slot.weapon.bulletDrag,
                    pierceLeft = slot.weapon.pierceCount,
                    bounceLeft = slot.weapon.bounceCount,
                    splashRadius = slot.weapon.splashRadius,
                    knockback = slot.weapon.knockback,
                    waveAmplitude = slot.weapon.waveAmplitude,
                    waveFrequency = slot.weapon.waveFrequency,
                    wavePhase = wavePhase,
                    maxLifetime = if (slot.weapon.physicsType == BulletPhysicsType.HIGH_DRAG_PELLET) 0.72f else 2.5f,
                    ownerPlayerId = slot.playerId,
                    isInvisible = isPhantomShot,
                    specialSkillFactor = slot.specialSkillFactor
                )
            )
            // Phantom Wave Shooter spawns twin angled electronic waves alongside invisible bullets (#33)
            if (isPhantomShot) {
                val waveSpread = (0.34f + (slot.specialSkillFactor - 1f) * 0.08f).coerceAtMost(0.65f)
                val waveSpeed = speed * 0.86f
                val waveDmg = slot.effectiveDamage * (0.55f + (slot.specialSkillFactor - 1f) * 0.25f)
                for (sign in listOf(-1f, 1f)) {
                    val wAngle = finalAngle + sign * waveSpread
                    if (bullets.size >= 280) bullets.removeAt(0)
                    bullets.add(
                        ActiveBullet(
                            id = allocateId(),
                            x = muzzleX,
                            y = muzzleY,
                            prevX = muzzleX,
                            prevY = muzzleY,
                            vx = cos(wAngle) * waveSpeed,
                            vy = sin(wAngle) * waveSpeed,
                            radius = (slot.weapon.bulletRadius * 1.15f).coerceAtLeast(7f),
                            damage = waveDmg,
                            color = NeonCyan,
                            physicsType = BulletPhysicsType.RANGED_WAVE_INVISIBLE,
                            drag = 0f,
                            pierceLeft = 2 + (slot.weaponLevels.specialSkillLevel / 4),
                            bounceLeft = 0,
                            splashRadius = 0f,
                            knockback = slot.weapon.knockback * 0.45f,
                            waveAmplitude = 20f * slot.specialSkillFactor.coerceAtMost(2.2f),
                            waveFrequency = 11f,
                            wavePhase = if (sign < 0f) 0f else PI.toFloat(),
                            maxLifetime = 1.85f,
                            ownerPlayerId = slot.playerId,
                            isInvisible = false,
                            electronicWaveAngle = sign * waveSpread,
                            specialSkillFactor = slot.specialSkillFactor
                        )
                    )
                }
            }
        }

        screenShake = maxOf(screenShake, (slot.weapon.recoilKickDegrees * 0.38f).coerceAtMost(5f))

        if (slot.ammo == 0) {
            startReload(slot)
        }
    }

    private fun computeRecoilPatternOffset(
        w: WeaponSpec,
        pattern: RecoilPatternType,
        shotIndex: Int,
        heat: Float
    ): Float {
        return when (pattern) {
            RecoilPatternType.TIGHT_VERTICAL ->
                if (shotIndex % 2 == 0) 1.1f else -1.1f
            RecoilPatternType.HORIZONTAL_ZIGZAG ->
                sin(shotIndex * 1.15f) * (w.recoilKickDegrees * 0.95f)
            RecoilPatternType.WIDE_BLOOM ->
                (Random.nextFloat() - 0.5f) * (w.recoilKickDegrees + heat * 0.5f)
            RecoilPatternType.DIAGONAL_CLIMB -> {
                val climb = ((shotIndex.coerceAtMost(10)) / 10f) * w.recoilKickDegrees
                climb + (Random.nextFloat() - 0.5f) * 2.2f
            }
            RecoilPatternType.HEAVY_SNAP ->
                if (shotIndex == 1 && heat < 2f) 0f else (Random.nextFloat() - 0.5f) * w.recoilKickDegrees * 1.3f
            RecoilPatternType.SPIRAL_ORBIT ->
                cos(shotIndex * 0.95f) * (w.recoilKickDegrees * 0.85f)
        }
    }

    private fun updateWaves(dt: Float) {
        if (spawnQueue.isNotEmpty()) {
            spawnTimer -= dt
            if (spawnTimer <= 0f) {
                val kind = spawnQueue.removeFirst()
                spawnEnemy(kind)
                val baseInterval = currentWaveConfig?.spawnIntervalSec ?: 0.7f
                spawnTimer = if (ChallengeMutator.SWARM_SURGE in launch.mutators) baseInterval * 0.72f else baseInterval
            }
        } else if (enemies.isEmpty()) {
            if (launch.stageSpec.isInfiniteWaves) {
                wavePauseTimer -= dt
                if (wavePauseTimer <= 0f) {
                    wavesClearedCount += 1
                    currentWaveIndex += 1
                    wavePauseTimer = 1.25f
                    pendingSoundEvents.add(CombatSoundEvent.WAVE_CLEAR)
                    // Reward survival momentum between endless waves
                    score += 120
                    slots.filter { it.alive }.forEach { slot ->
                        slot.score += 100
                        if ((currentWaveIndex) % 3 == 0 && slot.hp < slot.maxHp) {
                            slot.hp = (slot.hp + 15f).coerceAtMost(slot.maxHp)
                        }
                    }
                    enqueueWave(currentWaveIndex)
                }
            } else if (launch.stageSpec.waves.isEmpty()) {
                wavesClearedCount = 0
                finishCombat(victory = true)
            } else if (currentWaveIndex + 1 < launch.stageSpec.waves.size) {
                wavePauseTimer -= dt
                if (wavePauseTimer <= 0f) {
                    wavesClearedCount += 1
                    currentWaveIndex += 1
                    wavePauseTimer = 1.2f
                    pendingSoundEvents.add(CombatSoundEvent.WAVE_CLEAR)
                    enqueueWave(currentWaveIndex)
                }
            } else {
                wavesClearedCount = launch.stageSpec.waves.size
                finishCombat(victory = true)
            }
        }
    }

    private fun spawnEnemy(kind: EnemyKind) {
        var sx = 80f
        var sy = 80f
        val primary = nearestAlivePlayer(arenaW / 2f, arenaH / 2f) ?: slots.first()
        val customPortals = launch.customEnemySpawns
        if (customPortals.isNotEmpty()) {
            val picked = customPortals[Random.nextInt(customPortals.size)]
            val resolved = resolveCircleArenaAndObstacles(
                picked.first + (Random.nextFloat() - 0.5f) * 28f,
                picked.second + (Random.nextFloat() - 0.5f) * 28f,
                kind.radius
            )
            sx = resolved.first
            sy = resolved.second
        } else {
            for (attempt in 0 until 8) {
                when (Random.nextInt(4)) {
                    0 -> {
                        sx = 60f + Random.nextFloat() * (arenaW - 120f)
                        sy = 55f
                    }
                    1 -> {
                        sx = 60f + Random.nextFloat() * (arenaW - 120f)
                        sy = arenaH - 55f
                    }
                    2 -> {
                        sx = 55f
                        sy = 60f + Random.nextFloat() * (arenaH - 120f)
                    }
                    else -> {
                        sx = arenaW - 55f
                        sy = 60f + Random.nextFloat() * (arenaH - 120f)
                    }
                }
                if (hypot(sx - primary.x, sy - primary.y) > 340f) break
            }
        }

        val speedBonus = if (ChallengeMutator.HYPER_FIRE in launch.mutators) 1.25f else 1.0f
        val endlessHpScale = if (launch.stageSpec.isInfiniteWaves) 1f + currentWaveIndex * 0.12f else 1f
        val endlessSpdScale = if (launch.stageSpec.isInfiniteWaves) (1f + currentWaveIndex * 0.03f).coerceAtMost(1.55f) else 1f
        val squadHpScale = if (slots.size > 1) 1f + (slots.size - 1) * 0.25f else 1f

        val finalHp = kind.baseHp * launch.enemyHpMultiplier * endlessHpScale * squadHpScale
        val finalSpeed = kind.speed * launch.enemySpeedMultiplier * speedBonus * endlessSpdScale

        enemies.add(
            ActiveEnemy(
                id = allocateId(),
                kind = kind,
                x = sx,
                y = sy,
                hp = finalHp,
                maxHp = finalHp,
                speed = finalSpeed,
                radius = kind.radius,
                contactDamage = kind.contactDamage,
                coinDrop = kind.coinDrop,
                gemChance = kind.gemChance,
                color = kind.color,
                attackCooldown = 1.0f + Random.nextFloat() * 1.1f
            )
        )
    }

    private fun updateBullets(dt: Float) {
        val iterator = bullets.iterator()
        val newlyExploded = mutableListOf<Triple<Float, Float, ActiveBullet>>()

        while (iterator.hasNext()) {
            val b = iterator.next()
            b.age += dt
            if (b.age >= b.maxLifetime) {
                iterator.remove()
                continue
            }

            b.prevX = b.x
            b.prevY = b.y

            if (b.drag != 0f) {
                val factor = (1f - b.drag * dt).coerceIn(0.25f, 1.45f)
                b.vx *= factor
                b.vy *= factor
                if (hypot(b.vx, b.vy) < 95f) {
                    iterator.remove()
                    continue
                }
            }

            var nextX = b.x + b.vx * dt
            var nextY = b.y + b.vy * dt
            if ((b.physicsType == BulletPhysicsType.HELIX_WAVE || b.electronicWaveAngle != 0f) && b.waveAmplitude > 0f) {
                val speed = hypot(b.vx, b.vy).coerceAtLeast(1f)
                val perpX = -b.vy / speed
                val perpY = b.vx / speed
                val oscVel = cos(b.age * b.waveFrequency + b.wavePhase) * b.waveAmplitude * b.waveFrequency * 0.25f
                nextX += perpX * oscVel * dt
                nextY += perpY * oscVel * dt
            }

            b.x = nextX
            b.y = nextY

            var hitWall = false
            var hitVerticalWall = false
            if (b.x - b.radius < 0f) {
                b.x = b.radius
                hitWall = true
                hitVerticalWall = true
            } else if (b.x + b.radius > arenaW) {
                b.x = arenaW - b.radius
                hitWall = true
                hitVerticalWall = true
            }
            if (b.y - b.radius < 0f) {
                b.y = b.radius
                hitWall = true
                hitVerticalWall = false
            } else if (b.y + b.radius > arenaH) {
                b.y = arenaH - b.radius
                hitWall = true
                hitVerticalWall = false
            }

            if (hitWall) {
                if (b.bounceLeft > 0) {
                    b.bounceLeft -= 1
                    if (hitVerticalWall) b.vx = -b.vx else b.vy = -b.vy
                    spawnHitSparks(b.x, b.y, b.color, 4)
                } else {
                    if (b.splashRadius > 0f && !b.fromEnemy) {
                        newlyExploded.add(Triple(b.x, b.y, b))
                    } else {
                        spawnHitSparks(b.x, b.y, b.color, 3)
                    }
                    iterator.remove()
                    continue
                }
            }

            var removedByObstacle = false
            val moveDist = hypot(b.x - b.prevX, b.y - b.prevY)
            val sweepSteps = (moveDist / maxOf(b.radius * 1.4f, 16f)).toInt().coerceIn(1, 6)
            for (obs in obstacles) {
                var hitX = b.x
                var hitY = b.y
                var hitObs = false
                for (stepIdx in 1..sweepSteps) {
                    val t = stepIdx.toFloat() / sweepSteps.toFloat()
                    val sx = b.prevX + (b.x - b.prevX) * t
                    val sy = b.prevY + (b.y - b.prevY) * t
                    if (circleIntersectsRect(sx, sy, b.radius, obs)) {
                        hitX = sx
                        hitY = sy
                        hitObs = true
                        break
                    }
                }
                if (hitObs) {
                    b.x = hitX
                    b.y = hitY
                    if (b.bounceLeft > 0) {
                        b.bounceLeft -= 1
                        val dxLeft = kotlin.math.abs(b.x - obs.x)
                        val dxRight = kotlin.math.abs(b.x - (obs.x + obs.width))
                        val dyTop = kotlin.math.abs(b.y - obs.y)
                        val dyBottom = kotlin.math.abs(b.y - (obs.y + obs.height))
                        val minX = minOf(dxLeft, dxRight)
                        val minY = minOf(dyTop, dyBottom)
                        if (minX < minY) {
                            b.vx = -b.vx
                            b.x = if (dxLeft < dxRight) obs.x - b.radius - 1f else obs.x + obs.width + b.radius + 1f
                        } else {
                            b.vy = -b.vy
                            b.y = if (dyTop < dyBottom) obs.y - b.radius - 1f else obs.y + obs.height + b.radius + 1f
                        }
                        spawnHitSparks(b.x, b.y, b.color, 5)
                    } else {
                        if (b.splashRadius > 0f && !b.fromEnemy) {
                            newlyExploded.add(Triple(b.x, b.y, b))
                        } else {
                            spawnHitSparks(b.x, b.y, b.color, 4)
                        }
                        iterator.remove()
                        removedByObstacle = true
                    }
                    break
                }
            }
            if (removedByObstacle) continue

            if (b.fromEnemy) {
                var hitAnyPlayer = false
                for (slot in slots) {
                    if (!slot.alive || slot.invulnTimer > 0f) continue
                    if (segmentDistanceToPoint(b.prevX, b.prevY, b.x, b.y, slot.x, slot.y) <= b.radius + playerRadius) {
                        damagePlayerSlot(slot, b.damage)
                        spawnHitSparks(b.x, b.y, DangerCrimson, 6)
                        iterator.remove()
                        hitAnyPlayer = true
                        break
                    }
                }
                if (hitAnyPlayer) continue
            } else {
                var bulletConsumed = false
                for (enemy in enemies) {
                    if (enemy.id in b.hitEnemyIds) continue
                    val dist = segmentDistanceToPoint(b.prevX, b.prevY, b.x, b.y, enemy.x, enemy.y)
                    if (dist <= b.radius + enemy.radius) {
                        b.hitEnemyIds.add(enemy.id)
                        if (b.splashRadius > 0f) {
                            newlyExploded.add(Triple(b.x, b.y, b))
                            bulletConsumed = true
                            break
                        } else {
                            applyDamageToEnemy(
                                enemy = enemy,
                                ownerPlayerId = b.ownerPlayerId,
                                damage = b.damage,
                                dirX = b.vx,
                                dirY = b.vy,
                                knockback = b.knockback,
                                accentColor = b.color,
                                bulletPhysicsType = b.physicsType,
                                impactX = b.x,
                                impactY = b.y,
                                specialSkillFactor = b.specialSkillFactor
                            )
                            if (b.pierceLeft > 0) {
                                b.pierceLeft -= 1
                            } else {
                                bulletConsumed = true
                                break
                            }
                        }
                    }
                }
                if (bulletConsumed) {
                    iterator.remove()
                }
            }
        }

        newlyExploded.forEach { (ex, ey, bullet) ->
            triggerExplosion(
                ex = ex,
                ey = ey,
                radius = bullet.splashRadius,
                ownerPlayerId = bullet.ownerPlayerId,
                damage = bullet.damage,
                knockback = bullet.knockback,
                color = bullet.color,
                bulletPhysicsType = bullet.physicsType,
                specialSkillFactor = bullet.specialSkillFactor
            )
        }
    }

    private fun triggerExplosion(
        ex: Float,
        ey: Float,
        radius: Float,
        ownerPlayerId: String,
        damage: Float,
        knockback: Float,
        color: Color,
        bulletPhysicsType: BulletPhysicsType = BulletPhysicsType.STANDARD,
        specialSkillFactor: Float = 1f
    ) {
        addShockwave(ShockwaveFx(ex, ey, radius, color, 0.28f, 0.28f))
        spawnHitSparks(ex, ey, color, 14)
        screenShake = maxOf(screenShake, 7f)
        pendingSoundEvents.add(CombatSoundEvent.EXPLOSION)

        for (enemy in enemies.toList()) {
            val dx = enemy.x - ex
            val dy = enemy.y - ey
            val dist = hypot(dx, dy)
            if (dist <= radius + enemy.radius) {
                val falloff = (1f - (dist / (radius + enemy.radius)) * 0.45f).coerceAtLeast(0.55f)
                applyDamageToEnemy(
                    enemy = enemy,
                    ownerPlayerId = ownerPlayerId,
                    damage = damage * falloff,
                    dirX = dx,
                    dirY = dy,
                    knockback = knockback,
                    accentColor = color,
                    bulletPhysicsType = bulletPhysicsType,
                    impactX = ex,
                    impactY = ey,
                    specialSkillFactor = specialSkillFactor
                )
            }
        }
    }

    private fun applyDamageToEnemy(
        enemy: ActiveEnemy,
        ownerPlayerId: String,
        damage: Float,
        dirX: Float,
        dirY: Float,
        knockback: Float,
        accentColor: Color,
        bulletPhysicsType: BulletPhysicsType = BulletPhysicsType.STANDARD,
        impactX: Float = enemy.x,
        impactY: Float = enemy.y,
        specialSkillFactor: Float = 1f
    ) {
        val ownerSlot = slots.firstOrNull { it.playerId == ownerPlayerId } ?: slots.firstOrNull()
        val critChance = (ownerSlot?.playerUpgrades?.critChance ?: playerUpgrades.critChance) +
            (ownerSlot?.weaponCritBonus ?: 0f)
        val critMult = (ownerSlot?.playerUpgrades?.critMultiplier ?: playerUpgrades.critMultiplier) +
            ((ownerSlot?.weaponCritBonus ?: 0f) * 2.0f)
        val isCrit = Random.nextFloat() < critChance
        val isArmored = enemy.kind == EnemyKind.SHIELD_BRUTE ||
            enemy.kind == EnemyKind.APEX_BOSS ||
            enemy.kind == EnemyKind.WHITE_HOLE
        val armorScale = if (isArmored) {
            val shred = (ownerSlot?.armorShredBonus ?: 0f).coerceAtMost(0.45f)
            (0.84f + shred * 0.65f).coerceAtMost(1.25f)
        } else {
            1.0f
        }
        val vortexBoost = if (bulletPhysicsType == BulletPhysicsType.VORTEX_ENGINE_BEAM) {
            1.0f + (specialSkillFactor - 1f) * 0.35f
        } else {
            1.0f
        }
        val baseHitDamage = damage * armorScale * vortexBoost
        val finalDamage = if (isCrit) baseHitDamage * critMult else baseHitDamage
        enemy.hp -= finalDamage
        enemy.lastHitByPlayerId = ownerPlayerId
        enemy.hitFlashTimer = 0.1f
        ownerSlot?.let {
            val hitPts = (finalDamage / 6f).toInt().coerceAtLeast(1)
            it.score += hitPts
            score += hitPts
        }
        pendingSoundEvents.add(CombatSoundEvent.ENEMY_HIT)

        val len = hypot(dirX, dirY).coerceAtLeast(1f)
        val kbFactor = when (enemy.kind) {
            EnemyKind.WHITE_HOLE -> 0.18f
            EnemyKind.SHIELD_BRUTE, EnemyKind.APEX_BOSS -> 0.28f
            else -> 1.0f
        }

        // Special weapon physics (#33)
        when (bulletPhysicsType) {
            BulletPhysicsType.BLACK_HOLE_PULSE -> {
                val pushDist = (knockback * 0.42f * specialSkillFactor * kbFactor).coerceAtMost(160f)
                enemy.x += (dirX / len) * pushDist
                enemy.y += (dirY / len) * pushDist
                enemy.drainDps = maxOf(enemy.drainDps, finalDamage * 0.42f * specialSkillFactor)
                enemy.drainTimer = maxOf(enemy.drainTimer, 2.2f)
            }
            BulletPhysicsType.WORMHOLE_VORTEX -> {
                val pdx = impactX - enemy.x
                val pdy = impactY - enemy.y
                val pdist = hypot(pdx, pdy).coerceAtLeast(1f)
                val pullForce = (115f * specialSkillFactor) / enemy.massWeight.coerceAtLeast(0.5f)
                enemy.x += (pdx / pdist) * pullForce * 0.45f
                enemy.y += (pdy / pdist) * pullForce * 0.45f
                if (pdist <= enemy.radius + 54f && enemy.swallowedTimer <= 0f) {
                    enemy.swallowedTimer = 0.48f
                    val ejectAngle = atan2(enemy.y - (ownerSlot?.y ?: arenaH / 2f), enemy.x - (ownerSlot?.x ?: arenaW / 2f))
                    val ejectSpeed = (460f * specialSkillFactor) / enemy.massWeight.coerceAtLeast(0.6f)
                    enemy.ejectVx = cos(ejectAngle) * ejectSpeed
                    enemy.ejectVy = sin(ejectAngle) * ejectSpeed
                    addFloatingText(
                        FloatingTextFx(enemy.x, enemy.y - enemy.radius - 12f, "SWALLOWED!", PlasmaViolet, 0.7f, 0.7f)
                    )
                }
            }
            BulletPhysicsType.VORTEX_ENGINE_BEAM -> {
                enemy.x += (dirX / len) * (knockback * 0.16f * kbFactor)
                enemy.y += (dirY / len) * (knockback * 0.16f * kbFactor)
                addShockwave(ShockwaveFx(enemy.x, enemy.y, 44f, accentColor, 0.18f, 0.18f))
            }
            else -> {
                enemy.x += (dirX / len) * (knockback * 0.12f * kbFactor)
                enemy.y += (dirY / len) * (knockback * 0.12f * kbFactor)
            }
        }

        spawnHitSparks(enemy.x, enemy.y, if (isCrit) CoinGold else accentColor, if (isCrit) 8 else 5)
        addFloatingText(
            FloatingTextFx(
                x = enemy.x + (Random.nextFloat() - 0.5f) * 16f,
                y = enemy.y - enemy.radius,
                text = if (isCrit) "CRIT ${finalDamage.toInt()}!" else "${finalDamage.toInt()}",
                color = if (isCrit || finalDamage >= 60f) CoinGold else Color.White,
                life = if (isCrit) 0.6f else 0.45f,
                maxLife = if (isCrit) 0.6f else 0.45f
            )
        )
    }

    private fun nearestAlivePlayer(x: Float, y: Float): PlayerSlotState? {
        var best: PlayerSlotState? = null
        var bestDist = Float.MAX_VALUE
        for (slot in slots) {
            if (!slot.alive) continue
            val d = hypot(slot.x - x, slot.y - y)
            if (d < bestDist) {
                bestDist = d
                best = slot
            }
        }
        return best
    }

    private fun updateEnemies(dt: Float) {
        val iterator = enemies.iterator()
        val volatileBlasts = mutableListOf<Pair<Float, Float>>()

        while (iterator.hasNext()) {
            val e = iterator.next()
            if (e.hp <= 0f) {
                handleEnemyKilled(e)
                if (e.kind == EnemyKind.BOMBER || ChallengeMutator.VOLATILE_FOES in launch.mutators) {
                    volatileBlasts.add(e.x to e.y)
                }
                iterator.remove()
                continue
            }

            if (e.drainTimer > 0f) {
                e.drainTimer = (e.drainTimer - dt).coerceAtLeast(0f)
                e.hp -= e.drainDps * dt
                if (e.drainTimer <= 0f) e.drainDps = 0f
                if (e.hp <= 0f) {
                    handleEnemyKilled(e)
                    if (e.kind == EnemyKind.BOMBER || ChallengeMutator.VOLATILE_FOES in launch.mutators) {
                        volatileBlasts.add(e.x to e.y)
                    }
                    iterator.remove()
                    continue
                }
            }

            if (e.swallowedTimer > 0f) {
                e.swallowedTimer = (e.swallowedTimer - dt).coerceAtLeast(0f)
                if (e.swallowedTimer <= 0f) {
                    e.vx = e.ejectVx
                    e.vy = e.ejectVy
                    e.ejectVx = 0f
                    e.ejectVy = 0f
                    e.hp -= 95f / e.massWeight.coerceAtLeast(0.6f)
                    addShockwave(ShockwaveFx(e.x, e.y, 70f, PlasmaViolet, 0.24f, 0.24f))
                    addFloatingText(FloatingTextFx(e.x, e.y - e.radius, "EJECTED!", NeonCyan, 0.55f, 0.55f))
                }
                continue
            }

            if (hypot(e.vx, e.vy) > 12f) {
                e.x += e.vx * dt
                e.y += e.vy * dt
                val damping = (1f - 4.2f * dt).coerceAtLeast(0f)
                e.vx *= damping
                e.vy *= damping
            }

            if (e.hitFlashTimer > 0f) e.hitFlashTimer -= dt

            val target = nearestAlivePlayer(e.x, e.y) ?: break
            val dx = target.x - e.x
            val dy = target.y - e.y
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val nx = dx / dist
            val ny = dy / dist

            // White Hole radiant repulsion aura pushes nearby players outward (#5)
            if (e.kind == EnemyKind.WHITE_HOLE && dist < 280f) {
                val pushStrength = (1f - dist / 280f) * 145f * dt
                val pushed = resolveCircleArenaAndObstacles(
                    target.x + nx * pushStrength,
                    target.y + ny * pushStrength,
                    playerRadius
                )
                target.x = pushed.first
                target.y = pushed.second
            }

            val moveFactor = when (e.kind) {
                EnemyKind.RANGER -> when {
                    dist < 230f -> -0.6f
                    dist < 360f -> 0.15f
                    else -> 1.0f
                }
                EnemyKind.WHITE_HOLE -> when {
                    dist < 180f -> 0.35f
                    else -> 0.85f
                }
                else -> 1.0f
            }
            e.x += nx * e.speed * moveFactor * dt
            e.y += ny * e.speed * moveFactor * dt

            val resolved = resolveCircleArenaAndObstacles(e.x, e.y, e.radius)
            e.x = resolved.first
            e.y = resolved.second

            if (e.kind.shootsProjectiles) {
                e.attackCooldown -= dt
                if (e.attackCooldown <= 0f) {
                    val aimAngle = atan2(dy, dx)
                    when (e.kind) {
                        EnemyKind.APEX_BOSS -> {
                            for (i in -2..2) {
                                val angle = aimAngle + i * 0.22f
                                spawnEnemyBullet(e.x, e.y, angle, 350f, 16f, DangerCrimson)
                            }
                            e.attackCooldown = 2.1f
                        }
                        EnemyKind.WHITE_HOLE -> {
                            // Radiant 8-way white-cyan star burst volley (#5)
                            val spinOffset = frameTick * 0.04f
                            for (i in 0 until 8) {
                                val angle = spinOffset + i * (PI.toFloat() / 4f)
                                spawnEnemyBullet(e.x, e.y, angle, 340f, 20f, Color(0xFFE0F2FE))
                            }
                            addShockwave(ShockwaveFx(e.x, e.y, 120f, Color(0xFFBAE6FD), 0.30f, 0.30f))
                            e.attackCooldown = 1.95f
                        }
                        else -> {
                            spawnEnemyBullet(e.x, e.y, aimAngle, 390f, 12f, PlasmaViolet)
                            e.attackCooldown = 2.0f + Random.nextFloat() * 0.6f
                        }
                    }
                }
            }

            // Contact check against any alive player
            var bomberDetonated = false
            for (slot in slots) {
                if (!slot.alive) continue
                if (hypot(slot.x - e.x, slot.y - e.y) <= playerRadius + e.radius) {
                    if (e.kind == EnemyKind.BOMBER) {
                        volatileBlasts.add(e.x to e.y)
                        if (slot.invulnTimer <= 0f) damagePlayerSlot(slot, e.contactDamage)
                        bomberDetonated = true
                        break
                    } else if (slot.invulnTimer <= 0f) {
                        damagePlayerSlot(slot, e.contactDamage)
                    }
                }
            }
            if (bomberDetonated) {
                iterator.remove()
                continue
            }
        }

        volatileBlasts.forEach { (bx, by) ->
            addShockwave(ShockwaveFx(bx, by, 95f, WarningAmber, 0.26f, 0.26f))
            spawnHitSparks(bx, by, WarningAmber, 10)
            for (slot in slots) {
                if (slot.alive && slot.invulnTimer <= 0f && hypot(slot.x - bx, slot.y - by) <= 95f + playerRadius) {
                    damagePlayerSlot(slot, 18f)
                }
            }
        }
    }

    private fun spawnEnemyBullet(
        x: Float,
        y: Float,
        angle: Float,
        speed: Float,
        damage: Float,
        color: Color
    ) {
        bullets.add(
            ActiveBullet(
                id = allocateId(),
                x = x,
                y = y,
                prevX = x,
                prevY = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                radius = 7f,
                damage = damage,
                color = color,
                physicsType = BulletPhysicsType.STANDARD,
                drag = 0f,
                pierceLeft = 0,
                bounceLeft = 0,
                splashRadius = 0f,
                knockback = 0f,
                waveAmplitude = 0f,
                waveFrequency = 0f,
                wavePhase = 0f,
                maxLifetime = 3.2f,
                fromEnemy = true,
                ownerPlayerId = "enemy"
            )
        )
    }

    private fun handleEnemyKilled(e: ActiveEnemy) {
        kills += 1
        val killPoints = e.coinDrop * 10
        score += killPoints
        val killerSlot = slots.firstOrNull { it.playerId == e.lastHitByPlayerId } ?: slots.firstOrNull()
        killerSlot?.let {
            it.kills += 1
            it.score += killPoints
        }
        spawnHitSparks(e.x, e.y, e.color, 10)
        pendingSoundEvents.add(CombatSoundEvent.ENEMY_KILL)

        if (pickups.size >= 120) {
            pickups.removeAt(0)
        }

        val coinPos = resolveCircleArenaAndObstacles(
            e.x + (Random.nextFloat() - 0.5f) * 18f,
            e.y + (Random.nextFloat() - 0.5f) * 18f,
            14f
        )
        val coinMultiplier = killerSlot?.playerUpgrades?.lootBonusMultiplier ?: 1.0f
        pickups.add(
            ActivePickup(
                id = allocateId(),
                kind = PickupKind.COIN,
                x = coinPos.first,
                y = coinPos.second,
                value = (e.coinDrop * coinMultiplier).toInt().coerceAtLeast(1)
            )
        )

        if (Random.nextFloat() < e.gemChance) {
            val gemPos = resolveCircleArenaAndObstacles(
                e.x + (Random.nextFloat() - 0.5f) * 22f,
                e.y + (Random.nextFloat() - 0.5f) * 22f,
                14f
            )
            val gemAmt = when (e.kind) {
                EnemyKind.WHITE_HOLE -> 5
                EnemyKind.APEX_BOSS -> 3
                else -> 1
            }
            pickups.add(
                ActivePickup(
                    id = allocateId(),
                    kind = PickupKind.GEM,
                    x = gemPos.first,
                    y = gemPos.second,
                    value = gemAmt
                )
            )
        }

        if (ChallengeMutator.NO_MEDKIT_DROPS !in launch.mutators && Random.nextFloat() < 0.14f) {
            val medPos = resolveCircleArenaAndObstacles(e.x, e.y, 14f)
            pickups.add(
                ActivePickup(
                    id = allocateId(),
                    kind = PickupKind.MEDKIT,
                    x = medPos.first,
                    y = medPos.second,
                    value = 22
                )
            )
        }
    }

    private fun damagePlayerSlot(slot: PlayerSlotState, amount: Float) {
        if (Random.nextFloat() < slot.playerUpgrades.evasionChance) {
            slot.invulnTimer = maxOf(slot.invulnTimer, 0.22f)
            addFloatingText(
                FloatingTextFx(
                    x = slot.x,
                    y = slot.y - playerRadius - 8f,
                    text = "DODGE!",
                    color = NeonCyan,
                    life = 0.55f,
                    maxLife = 0.55f
                )
            )
            return
        }
        val mitigated = (amount * (1f - slot.playerUpgrades.armorReduction)).coerceAtLeast(1f)
        slot.hp = (slot.hp - mitigated).coerceAtLeast(0f)
        slot.invulnTimer = slot.playerUpgrades.postHitInvulnSec
        screenShake = maxOf(screenShake, 9f)
        pendingSoundEvents.add(CombatSoundEvent.PLAYER_HIT)
        addFloatingText(
            FloatingTextFx(
                x = slot.x,
                y = slot.y - playerRadius - 8f,
                text = "-${mitigated.toInt()}",
                color = DangerCrimson,
                life = 0.55f,
                maxLife = 0.55f
            )
        )
        if (slot.hp <= 0f && slot.alive) {
            slot.alive = false
            spawnHitSparks(slot.x, slot.y, DangerCrimson, 14)
            addFloatingText(
                FloatingTextFx(slot.x, slot.y - 24f, "${slot.displayName} DOWN!", DangerCrimson, 1.1f, 1.1f)
            )
        }
    }

    private fun updatePickups(dt: Float) {
        val iterator = pickups.iterator()
        while (iterator.hasNext()) {
            val p = iterator.next()
            p.age += dt
            val target = nearestAlivePlayer(p.x, p.y)
            if (target != null) {
                val dx = target.x - p.x
                val dy = target.y - p.y
                val dist = hypot(dx, dy).coerceAtLeast(1f)

                if (dist < target.playerUpgrades.pickupMagnetRadius) {
                    val pullSpeed = 460f
                    p.x += (dx / dist) * pullSpeed * dt
                    p.y += (dy / dist) * pullSpeed * dt
                }

                if (dist <= playerRadius + 16f) {
                    when (p.kind) {
                        PickupKind.COIN -> {
                            pickupCoins += p.value
                            target.score += p.value
                            pendingSoundEvents.add(CombatSoundEvent.COIN_PICKUP)
                            addFloatingText(
                                FloatingTextFx(p.x, p.y - 12f, "+${p.value}c", CoinGold, 0.55f, 0.55f)
                            )
                        }
                        PickupKind.GEM -> {
                            pickupGems += p.value
                            target.score += p.value * 25
                            pendingSoundEvents.add(CombatSoundEvent.GEM_PICKUP)
                            addFloatingText(
                                FloatingTextFx(p.x, p.y - 12f, "+${p.value} GEM", GemEmerald, 0.7f, 0.7f)
                            )
                        }
                        PickupKind.MEDKIT -> {
                            val medValue = p.value * target.playerUpgrades.medkitBonusMultiplier
                            val healed = minOf(medValue, target.maxHp - target.hp).toInt()
                            target.hp = (target.hp + medValue).coerceAtMost(target.maxHp)
                            pendingSoundEvents.add(CombatSoundEvent.MEDKIT_PICKUP)
                            if (healed > 0) {
                                addFloatingText(
                                    FloatingTextFx(p.x, p.y - 12f, "+$healed HP", HealthGreen, 0.6f, 0.6f)
                                )
                            }
                        }
                    }
                    iterator.remove()
                    continue
                }
            }
            if (p.age > 24f) {
                iterator.remove()
            }
        }
    }

    private fun updateEffects(dt: Float) {
        val pIt = particles.iterator()
        while (pIt.hasNext()) {
            val p = pIt.next()
            p.life -= dt
            if (p.life <= 0f) {
                pIt.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.vx *= (1f - 3.5f * dt).coerceAtLeast(0f)
                p.vy *= (1f - 3.5f * dt).coerceAtLeast(0f)
            }
        }

        val sIt = shockwaves.iterator()
        while (sIt.hasNext()) {
            val s = sIt.next()
            s.life -= dt
            if (s.life <= 0f) sIt.remove()
        }

        val tIt = floatingTexts.iterator()
        while (tIt.hasNext()) {
            val t = tIt.next()
            t.life -= dt
            if (t.life <= 0f) {
                tIt.remove()
            } else {
                t.y -= 36f * dt
            }
        }
    }

    private fun addParticle(p: ParticleFx) {
        if (particles.size >= 180) particles.removeAt(0)
        particles.add(p)
    }

    private fun addShockwave(sw: ShockwaveFx) {
        if (shockwaves.size >= 32) shockwaves.removeAt(0)
        shockwaves.add(sw)
    }

    private fun addFloatingText(ft: FloatingTextFx) {
        if (floatingTexts.size >= 60) floatingTexts.removeAt(0)
        floatingTexts.add(ft)
    }

    private fun spawnHitSparks(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 80f + Random.nextFloat() * 190f
            addParticle(
                ParticleFx(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    radius = 3.5f + Random.nextFloat() * 2.5f,
                    color = color,
                    life = 0.25f + Random.nextFloat() * 0.15f,
                    maxLife = 0.4f
                )
            )
        }
    }

    private fun resolveCircleArenaAndObstacles(cx: Float, cy: Float, radius: Float): Pair<Float, Float> {
        var rx = (if (cx.isFinite()) cx else arenaW / 2f).coerceIn(radius, arenaW - radius)
        var ry = (if (cy.isFinite()) cy else arenaH / 2f).coerceIn(radius, arenaH - radius)

        repeat(3) {
            for (obs in obstacles) {
                val closestX = rx.coerceIn(obs.x, obs.x + obs.width)
                val closestY = ry.coerceIn(obs.y, obs.y + obs.height)
                val dx = rx - closestX
                val dy = ry - closestY
                val distSq = dx * dx + dy * dy
                if (distSq < radius * radius) {
                    val dist = hypot(dx, dy)
                    if (dist > 0.001f) {
                        val push = radius - dist
                        rx += (dx / dist) * push
                        ry += (dy / dist) * push
                    } else {
                        val toLeft = kotlin.math.abs(rx - obs.x)
                        val toRight = kotlin.math.abs((obs.x + obs.width) - rx)
                        val toTop = kotlin.math.abs(ry - obs.y)
                        val toBottom = kotlin.math.abs((obs.y + obs.height) - ry)
                        val minEdge = minOf(toLeft, toRight, toTop, toBottom)
                        when (minEdge) {
                            toLeft -> rx = obs.x - radius
                            toRight -> rx = obs.x + obs.width + radius
                            toTop -> ry = obs.y - radius
                            else -> ry = obs.y + obs.height + radius
                        }
                    }
                }
            }
            rx = rx.coerceIn(radius, arenaW - radius)
            ry = ry.coerceIn(radius, arenaH - radius)
        }
        return rx to ry
    }

    private fun segmentDistanceToPoint(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        px: Float,
        py: Float
    ): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 0.0001f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = x1 + t * dx
        val projY = y1 + t * dy
        return hypot(px - projX, py - projY)
    }

    private fun circleIntersectsRect(cx: Float, cy: Float, radius: Float, obs: ArenaObstacle): Boolean {
        val closestX = cx.coerceIn(obs.x, obs.x + obs.width)
        val closestY = cy.coerceIn(obs.y, obs.y + obs.height)
        val dx = cx - closestX
        val dy = cy - closestY
        return (dx * dx + dy * dy) <= (radius * radius)
    }

    private fun finishCombat(victory: Boolean) {
        finished = true
        pendingSoundEvents.add(if (victory) CombatSoundEvent.VICTORY else CombatSoundEvent.DEFEAT)

        val isInf = launch.stageSpec.isInfiniteWaves
        val wavesCleared = if (isInf) wavesClearedCount else if (victory) launch.stageSpec.waves.size else currentWaveIndex
        val totalWavesOut = if (isInf) (currentWaveIndex + 1) else launch.stageSpec.waves.size

        val primary = slots.first()
        val hpRatio = if (isLanSquadMatch) {
            val aliveRatios = slots.filter { it.alive && it.maxHp > 0f }
                .map { (it.hp / it.maxHp).coerceIn(0f, 1f) }
            if (aliveRatios.isEmpty()) 0f else aliveRatios.average().toFloat()
        } else {
            (primary.hp / primary.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
        val stars = when {
            !victory -> 0
            hpRatio >= 0.75f -> 3
            hpRatio >= 0.40f -> 2
            else -> 1
        }

        val scoreboard = if (isLanSquadMatch) {
            slots.map { slot ->
                val earnedCoins = LanRewardFormula.computePlayerCoins(
                    victory = victory,
                    wavesCleared = wavesCleared,
                    baseStageCoins = launch.stageSpec.coinReward,
                    playerKills = slot.kills,
                    playerScore = slot.score
                )
                val earnedGems = LanRewardFormula.computePlayerGems(
                    victory = victory,
                    wavesCleared = wavesCleared,
                    isInfiniteMode = isInf,
                    baseStageGems = launch.stageSpec.firstClearGemReward
                )
                LanPlayerRewardEntry(
                    playerId = slot.playerId,
                    displayName = slot.displayName,
                    username = slot.username,
                    kills = slot.kills,
                    score = slot.score,
                    earnedCoins = earnedCoins,
                    earnedGems = earnedGems,
                    alive = slot.alive
                )
            }.sortedByDescending { it.score }
        } else emptyList()

        val completionCoins: Int
        val completionGems: Int
        val finalPickupCoins: Int
        val finalPickupGems: Int

        if (isLanSquadMatch) {
            val hostReward = scoreboard.firstOrNull { it.playerId == primary.playerId }
            finalPickupCoins = hostReward?.earnedCoins ?: 0
            finalPickupGems = hostReward?.earnedGems ?: 0
            completionCoins = 0
            completionGems = 0
        } else if (isInf) {
            finalPickupCoins = pickupCoins
            finalPickupGems = pickupGems
            completionCoins = wavesCleared * 35
            completionGems = (wavesCleared / 3).coerceAtLeast(if (wavesCleared >= 2) 1 else 0)
        } else {
            finalPickupCoins = pickupCoins
            finalPickupGems = pickupGems
            completionCoins = if (victory) launch.stageSpec.coinReward else (wavesCleared * 25)
            completionGems = if (victory) {
                if (launch.isFirstStageClear) launch.stageSpec.firstClearGemReward else launch.stageSpec.repeatGemReward
            } else 0
        }

        finalResult = CombatResult(
            victory = victory,
            stageId = launch.stageId,
            challengeId = launch.challengeId,
            wavesCleared = wavesCleared,
            totalWaves = totalWavesOut,
            kills = kills,
            score = score + if (victory) (hpRatio * 500).toInt() else 0,
            pickupCoins = finalPickupCoins,
            pickupGems = finalPickupGems,
            completionCoins = completionCoins,
            completionGems = completionGems,
            stars = stars,
            isInfiniteMode = isInf,
            lanScoreboard = scoreboard
        )
    }

    fun snapshot(): CombatRenderState {
        val primary = slots.first()
        val isInf = launch.stageSpec.isInfiniteWaves
        val renderedWave = if (isInf) {
            currentWaveIndex + 1
        } else {
            (currentWaveIndex + 1).coerceAtMost(launch.stageSpec.waves.size.coerceAtLeast(1))
        }
        val squadStates = if (isLanSquadMatch) {
            slots.map { s ->
                CombatPlayerRenderState(
                    playerId = s.playerId,
                    displayName = s.displayName,
                    username = s.username,
                    x = s.x,
                    y = s.y,
                    aimAngle = s.aimAngle,
                    hp = s.hp,
                    maxHp = s.maxHp,
                    stamina = s.stamina,
                    isDashing = s.dashTimer > 0f,
                    invulnTimer = s.invulnTimer,
                    overdriveActive = s.overdriveTimer > 0f,
                    overdriveRemainingSec = s.overdriveTimer,
                    overdriveCooldownRemainingSec = s.overdriveCooldownTimer,
                    overdriveUnlocked = s.driveCharges > 0,
                    driveCharges = s.driveCharges,
                    ammoInMag = s.ammo,
                    magCapacity = s.effectiveMagSize,
                    isReloading = s.isReloading,
                    reloadProgress = if (s.isReloading) (1f - s.reloadTimer / s.effectiveReloadSec).coerceIn(0f, 1f) else 1f,
                    weapon = s.weapon,
                    playerSkin = s.playerSkin,
                    gunSkin = s.gunSkin,
                    kills = s.kills,
                    score = s.score,
                    alive = s.alive
                )
            }
        } else emptyList()

        return CombatRenderState(
            frameTick = frameTick,
            playerX = primary.x,
            playerY = primary.y,
            playerRadius = playerRadius,
            playerAimAngle = primary.aimAngle,
            playerHp = primary.hp,
            playerMaxHp = primary.maxHp,
            playerStamina = primary.stamina,
            playerMaxStamina = maxStamina,
            boostCost = primary.playerUpgrades.boostStaminaCost,
            isDashing = primary.dashTimer > 0f,
            invulnTimer = primary.invulnTimer,
            ammoInMag = primary.ammo,
            magCapacity = primary.effectiveMagSize,
            isReloading = primary.isReloading,
            reloadProgress = if (primary.isReloading) (1f - primary.reloadTimer / primary.effectiveReloadSec).coerceIn(0f, 1f) else 1f,
            recoilBloomDegrees = primary.weapon.spreadDegrees * primary.recoilMultiplier + primary.recoilHeat,
            currentWave = renderedWave,
            totalWaves = if (isInf) 0 else launch.stageSpec.waves.size,
            remainingWaveEnemies = spawnQueue.size + enemies.size,
            kills = if (isLanSquadMatch) primary.kills else kills,
            score = if (isLanSquadMatch) primary.score else score,
            collectedCoins = pickupCoins,
            collectedGems = pickupGems,
            waveBannerText = waveBannerText,
            weapon = primary.weapon,
            weaponLevels = primary.weaponLevels,
            playerUpgrades = primary.playerUpgrades,
            obstacles = obstacles,
            arenaColor = launch.stageSpec.themeColor,
            bullets = bullets.map { it.copy(hitEnemyIds = it.hitEnemyIds.toMutableSet()) },
            enemies = enemies.map { it.copy() },
            pickups = pickups.map { it.copy() },
            particles = particles.map { it.copy() },
            shockwaves = shockwaves.map { it.copy() },
            floatingTexts = floatingTexts.map { it.copy() },
            overdriveActive = primary.overdriveTimer > 0f,
            overdriveRemainingSec = primary.overdriveTimer,
            overdriveCooldownRemainingSec = primary.overdriveCooldownTimer,
            overdriveCooldownTotalSec = PlayerUpgradeState.DRIVE_MODE_POST_USE_COOLDOWN_SEC,
            overdriveUnlocked = primary.driveCharges > 0,
            driveCharges = primary.driveCharges,
            nanoRegenPerSec = primary.playerUpgrades.hpRegenPerSec,
            critChance = primary.playerUpgrades.critChance,
            playerSkin = primary.playerSkin,
            gunSkin = primary.gunSkin,
            screenShake = screenShake,
            isFinished = finished,
            result = finalResult,
            isInfiniteMode = isInf,
            localPlayerId = primary.playerId,
            remotePlayers = squadStates
        )
    }
}
