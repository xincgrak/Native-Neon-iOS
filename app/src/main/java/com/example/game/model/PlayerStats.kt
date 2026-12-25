package com.example.game.model

import kotlin.math.roundToInt

enum class PlayerStatType(
    val title: String,
    val subtitle: String,
    val unit: String
) {
    MAX_HEALTH(
        title = "Bio-Armor Health",
        subtitle = "Reinforces operative plating up to the 5,000 HP cap; overflow strengthens shield resistance.",
        unit = "HP"
    ),
    MOVE_SPEED(
        title = "Kinetic Thrusters",
        subtitle = "Increases base ground agility for strafing and kiting swarms.",
        unit = "u/s"
    ),
    STAMINA_RECOVERY(
        title = "Stamina Core",
        subtitle = "Accelerates stamina regeneration for rapid tactical Boosts.",
        unit = "/s"
    ),
    BOOST_POWER(
        title = "Boost Overdrive",
        subtitle = "Increases Boost speed, duration, shockwave, and lowers stamina cost.",
        unit = "x"
    ),
    SHIELD_MAGNET(
        title = "Tactical Field & Magnet",
        subtitle = "Extends coin/gem pickup radius and post-hit shield frames.",
        unit = "u"
    ),
    NANO_REGEN(
        title = "Nano-Repair Armor",
        subtitle = "Continuously regenerates HP during combat and amplifies Medkits.",
        unit = "HP/s"
    ),
    CRIT_MODULES(
        title = "Optic Crit Targeting",
        subtitle = "Unlocks & boosts critical hit chance and critical damage multiplier.",
        unit = "%"
    ),
    // 5 additional pilot upgrade slots (#32)
    ARMOR_PLATING(
        title = "Reactive Plating",
        subtitle = "Reduces incoming contact and projectile damage.",
        unit = "%"
    ),
    KINETIC_SURGE(
        title = "Kinetic Surge",
        subtitle = "Boosts global weapon damage output across all equipped guns.",
        unit = "%"
    ),
    PHASE_EVASION(
        title = "Phase Evasion",
        subtitle = "Chance to phase-dodge enemy projectiles completely.",
        unit = "%"
    ),
    SALVAGE_SCANNER(
        title = "Salvage Scanner",
        subtitle = "Multiplies coins and bonus loot recovered from defeated enemies.",
        unit = "%"
    ),
    COOLDOWN_MATRIX(
        title = "Cooldown Matrix",
        subtitle = "Speeds up reload, boost recovery, and Drive Mode recharge.",
        unit = "%"
    )
}

data class PlayerUpgradeState(
    val healthLevel: Int = 1,
    val speedLevel: Int = 1,
    val staminaRecoveryLevel: Int = 1,
    val boostLevel: Int = 1,
    val fieldMagnetLevel: Int = 1,
    val overdriveLevel: Int = 1,
    val nanoRegenLevel: Int = 1,
    val critModuleLevel: Int = 1,
    val armorPlatingLevel: Int = 1,
    val kineticSurgeLevel: Int = 1,
    val phaseEvasionLevel: Int = 1,
    val salvageScannerLevel: Int = 1,
    val cooldownMatrixLevel: Int = 1,
    val overdriveUnlocked: Boolean = false,
    val driveCharges: Int = 0
) {
    companion object {
        const val MAX_LEVEL = 11 // +1 over previous 10 (#32)
        const val COIN_UPGRADE_SLOTS = 5 // First 5 upgrades (Lv 1->6) cost Coins; last 5 (Lv 6->11) cost Gems
        const val MAX_STAMINA = 100f
        const val DRIVE_MODE_CHARGE_GEMS = 50 // Consumable Drive Mode item cost (replaces permanent unlock/upgrades)
        const val DRIVE_MODE_DURATION_SEC = 5.0f // Fixed active duration per Drive Mode charge
        const val DRIVE_MODE_POST_USE_COOLDOWN_SEC = 2.5f // Lockout after Drive Mode ends, even if bought right away
        const val DRIVE_MODE_UNLOCK_GEMS = 5 // Legacy constant retained for save-integrity compatibility
        const val MAX_HEALTH_CAP = 5_000f // Hard health cap (#32)
    }

    /** Uncapped health formula used to compute overflow mitigation beyond 5,000 HP. */
    val rawMaxHealth: Float
        get() = 100f + (healthLevel - 1) * 520f

    val maxHealth: Float
        get() = rawMaxHealth.coerceAtMost(MAX_HEALTH_CAP)

    /** Any health above the 5,000 HP cap converts into extra shield damage reduction (up to +25%). */
    val healthOverflowReduction: Float
        get() {
            val overflow = (rawMaxHealth - MAX_HEALTH_CAP).coerceAtLeast(0f)
            return (overflow / 2_000f * 0.15f).coerceIn(0f, 0.25f)
        }

    val moveSpeed: Float
        get() = 245f + (speedLevel - 1) * 21f

    val staminaRecoveryPerSec: Float
        get() = 18f + (staminaRecoveryLevel - 1) * 5.6f

    val boostStaminaCost: Float
        get() = (34f - (boostLevel - 1) * 1.8f).coerceAtLeast(14f)

    val boostSpeedMultiplier: Float
        get() = 2.75f + (boostLevel - 1) * 0.22f

    val boostDurationSec: Float
        get() = 0.23f + (boostLevel - 1) * 0.02f

    val boostShockwaveRadius: Float
        get() = 50f + (boostLevel - 1) * 11f

    val pickupMagnetRadius: Float
        get() = 165f + (fieldMagnetLevel - 1) * 30f

    val postHitInvulnSec: Float
        get() = 0.52f + (fieldMagnetLevel - 1) * 0.06f

    val overdriveDurationSec: Float
        get() = DRIVE_MODE_DURATION_SEC

    val overdriveCooldownSec: Float
        get() = DRIVE_MODE_POST_USE_COOLDOWN_SEC

    val hpRegenPerSec: Float
        get() = 0.8f + (nanoRegenLevel - 1) * 0.75f

    val medkitBonusMultiplier: Float
        get() = 1.0f + (nanoRegenLevel - 1) * 0.14f

    val critChance: Float
        get() = 0.06f + (critModuleLevel - 1) * 0.03f

    val critMultiplier: Float
        get() = 1.65f + (critModuleLevel - 1) * 0.10f

    // 5 new pilot capabilities (#32)
    val armorReduction: Float
        get() = ((armorPlatingLevel - 1) * 0.04f + healthOverflowReduction).coerceIn(0f, 0.60f)

    val globalDamageMultiplier: Float
        get() = 1.0f + (kineticSurgeLevel - 1) * 0.08f

    val evasionChance: Float
        get() = ((phaseEvasionLevel - 1) * 0.025f).coerceIn(0f, 0.30f)

    val lootBonusMultiplier: Float
        get() = 1.0f + (salvageScannerLevel - 1) * 0.07f

    val cooldownReduction: Float
        get() = ((cooldownMatrixLevel - 1) * 0.035f).coerceIn(0f, 0.40f)

    val maxedCapabilityCount: Int
        get() = PlayerStatType.entries.count { levelFor(it) >= MAX_LEVEL }

    fun levelFor(stat: PlayerStatType): Int = when (stat) {
        PlayerStatType.MAX_HEALTH -> healthLevel
        PlayerStatType.MOVE_SPEED -> speedLevel
        PlayerStatType.STAMINA_RECOVERY -> staminaRecoveryLevel
        PlayerStatType.BOOST_POWER -> boostLevel
        PlayerStatType.SHIELD_MAGNET -> fieldMagnetLevel
        PlayerStatType.NANO_REGEN -> nanoRegenLevel
        PlayerStatType.CRIT_MODULES -> critModuleLevel
        PlayerStatType.ARMOR_PLATING -> armorPlatingLevel
        PlayerStatType.KINETIC_SURGE -> kineticSurgeLevel
        PlayerStatType.PHASE_EVASION -> phaseEvasionLevel
        PlayerStatType.SALVAGE_SCANNER -> salvageScannerLevel
        PlayerStatType.COOLDOWN_MATRIX -> cooldownMatrixLevel
    }

    fun valueLabelFor(stat: PlayerStatType, level: Int = levelFor(stat)): String = when (stat) {
        PlayerStatType.MAX_HEALTH -> {
            val raw = 100f + (level - 1) * 520f
            val capped = raw.coerceAtMost(MAX_HEALTH_CAP).toInt()
            if (raw > MAX_HEALTH_CAP) "$capped HP (Cap +${((raw - MAX_HEALTH_CAP) / 2000f * 15f).toInt()}% Armor)"
            else "$capped HP"
        }
        PlayerStatType.MOVE_SPEED -> "${245 + (level - 1) * 21} u/s"
        PlayerStatType.STAMINA_RECOVERY -> "${"%.1f".format(18f + (level - 1) * 5.6f)} /s"
        PlayerStatType.BOOST_POWER -> "${"%.2f".format(2.75f + (level - 1) * 0.22f)}x (${(34f - (level - 1) * 1.8f).coerceAtLeast(14f).toInt()} stm)"
        PlayerStatType.SHIELD_MAGNET -> "${165 + (level - 1) * 30}u • ${"%.2f".format(0.52f + (level - 1) * 0.06f)}s"
        PlayerStatType.NANO_REGEN -> "+${"%.1f".format(0.8f + (level - 1) * 0.75f)} HP/s"
        PlayerStatType.CRIT_MODULES -> "${((0.06f + (level - 1) * 0.03f) * 100).toInt()}% (${"%.2f".format(1.65f + (level - 1) * 0.10f)}x)"
        PlayerStatType.ARMOR_PLATING -> "-${((level - 1) * 4)}% dmg"
        PlayerStatType.KINETIC_SURGE -> "+${((level - 1) * 8)}% dmg"
        PlayerStatType.PHASE_EVASION -> "${"%.1f".format((level - 1) * 2.5f)}% dodge"
        PlayerStatType.SALVAGE_SCANNER -> "+${((level - 1) * 7)}% loot"
        PlayerStatType.COOLDOWN_MATRIX -> "-${"%.1f".format((level - 1) * 3.5f)}% CD"
    }

    /** First 5 upgrade slots (Lv 1->6) require Coins; last 5 upgrade slots (Lv 6->11) require Gems. */
    fun upgradeCurrencyFor(stat: PlayerStatType): CurrencyType =
        if (levelFor(stat) <= COIN_UPGRADE_SLOTS) CurrencyType.COINS else CurrencyType.GEMS

    private fun upgradeBaseFactorFor(stat: PlayerStatType): Float = when (stat) {
        PlayerStatType.MAX_HEALTH -> 2.4f
        PlayerStatType.MOVE_SPEED -> 2.6f
        PlayerStatType.STAMINA_RECOVERY -> 2.5f
        PlayerStatType.BOOST_POWER -> 2.8f
        PlayerStatType.SHIELD_MAGNET -> 2.2f
        PlayerStatType.NANO_REGEN -> 2.9f
        PlayerStatType.CRIT_MODULES -> 2.9f
        PlayerStatType.ARMOR_PLATING -> 3.0f
        PlayerStatType.KINETIC_SURGE -> 3.2f
        PlayerStatType.PHASE_EVASION -> 3.1f
        PlayerStatType.SALVAGE_SCANNER -> 2.8f
        PlayerStatType.COOLDOWN_MATRIX -> 3.0f
    }

    /** Coin cost for the first 5 upgrade slots (Lv 1->2 through Lv 5->6). Returns 0 outside that range. */
    fun upgradeCoinCostFor(stat: PlayerStatType): Int {
        val currentLevel = levelFor(stat)
        if (currentLevel >= MAX_LEVEL || currentLevel > COIN_UPGRADE_SLOTS) return 0
        val step = currentLevel.coerceAtLeast(1)
        val baseCoins = upgradeBaseFactorFor(stat) * 65f * 1.45f
        return (baseCoins * step * (1f + 0.12f * (step - 1))).roundToInt().coerceAtLeast(100)
    }

    /** Gem cost for the last 5 upgrade slots (Lv 6->7 through Lv 10->11). Returns 0 outside that range. */
    fun upgradeGemCostFor(stat: PlayerStatType): Int {
        val currentLevel = levelFor(stat)
        if (currentLevel >= MAX_LEVEL || currentLevel <= COIN_UPGRADE_SLOTS) return 0
        val gemStep = (currentLevel - COIN_UPGRADE_SLOTS).coerceAtLeast(1)
        val baseGems = upgradeBaseFactorFor(stat) * 1.45f
        return (baseGems * gemStep * (1f + 0.12f * (gemStep - 1))).roundToInt().coerceAtLeast(2)
    }

    fun upgradeCostSpecFor(stat: PlayerStatType): UpgradeCost {
        val currentLevel = levelFor(stat)
        if (currentLevel >= MAX_LEVEL) return UpgradeCost(CurrencyType.GEMS, 0)
        return when (val currency = upgradeCurrencyFor(stat)) {
            CurrencyType.COINS -> UpgradeCost(currency, upgradeCoinCostFor(stat))
            CurrencyType.GEMS -> UpgradeCost(currency, upgradeGemCostFor(stat))
        }
    }

    fun upgradeCostFor(stat: PlayerStatType): Int = upgradeCostSpecFor(stat).amount
}
