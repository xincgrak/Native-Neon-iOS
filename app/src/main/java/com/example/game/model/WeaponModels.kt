package com.example.game.model

import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

enum class CurrencyType {
    COINS,
    GEMS
}

data class UpgradeCost(
    val currency: CurrencyType,
    val amount: Int
)

enum class WeaponCategory(val label: String, val singular: String) {
    PISTOL("Pistols", "Pistol"),
    SMG("SMGs", "SMG"),
    MG("MGs", "MG"),
    SHOTGUN("Shotguns", "Shotgun"),
    RIFLE("Rifles", "Rifle"),
    SNIPER("Rails", "Railgun"),
    SPECIAL_TECH("Specials", "Special"),
    SUPER_SPECIAL("Apex Weapons", "Apex")
}

enum class WeaponTier(val label: String) {
    STANDARD("Standard Arsenal"),
    SPECIAL("Gem-Tech Special"),
    SUPER_SPECIAL("Apex Super Weapon")
}

enum class BulletPhysicsType(
    val displayName: String,
    val summary: String
) {
    STANDARD(
        displayName = "Ballistic",
        summary = "Clean linear trajectory with low air drag."
    ),
    HIGH_VELOCITY_LIGHT(
        displayName = "Hyper-Light",
        summary = "Ultra-fast bolts that lose velocity over long range."
    ),
    HIGH_DRAG_PELLET(
        displayName = "Buckshot Cone",
        summary = "Multi-pellet spread burst with heavy knockback & drag falloff."
    ),
    ARMOR_PIERCING(
        displayName = "AP Slug",
        summary = "High-energy rounds that punch through extra targets."
    ),
    PIERCING_RAIL(
        displayName = "Rail Pierce",
        summary = "Hypersonic beam slug piercing multiple enemies."
    ),
    RICOCHET_ORB(
        displayName = "Ricochet Bounce",
        summary = "Energy projectiles bounce off arena walls & cover."
    ),
    EXPLOSIVE_PLASMA(
        displayName = "Splash Plasma",
        summary = "Accelerating core that detonates with AOE shockwave."
    ),
    HELIX_WAVE(
        displayName = "Helix Wave",
        summary = "Twin-phase oscillating bolts that weave & pierce."
    ),
    BLACK_HOLE_PULSE(
        displayName = "Singularity Repulse",
        summary = "Pushes enemies back and drains HP in a dark gravity field."
    ),
    WORMHOLE_VORTEX(
        displayName = "Wormhole Swallow",
        summary = "Pulls enemies by weight, swallows them, and ejects them back out."
    ),
    VORTEX_ENGINE_BEAM(
        displayName = "Vortex Overload",
        summary = "Extreme-power piercing vortex surge surpassing every standard gun."
    ),
    RANGED_WAVE_INVISIBLE(
        displayName = "Phantom Wave",
        summary = "Fires invisible high-speed rounds plus angled electronic waves."
    )
}

enum class RecoilPatternType(
    val displayName: String,
    val summary: String
) {
    TIGHT_VERTICAL(
        displayName = "Tight Vertical",
        summary = "Minimal alternating micro-jitter; easy precision."
    ),
    HORIZONTAL_ZIGZAG(
        displayName = "Lateral Zig-Zag",
        summary = "Rapid left-right sway during sustained auto fire."
    ),
    WIDE_BLOOM(
        displayName = "Heavy Kick Bloom",
        summary = "Wide initial kick that settles quickly between blasts."
    ),
    DIAGONAL_CLIMB(
        displayName = "Diagonal Climb",
        summary = "Predictable right-upward drift; rewards burst control."
    ),
    HEAVY_SNAP(
        displayName = "High-Impulse Snap",
        summary = "Pinpoint first shot followed by sharp recoil recovery."
    ),
    SPIRAL_ORBIT(
        displayName = "Vortex Spiral",
        summary = "Rotational phase spread around the laser sightline."
    )
}

enum class UpgradeStatType(
    val label: String,
    val subtitle: String,
    val unit: String
) {
    FIRE_RATE("Fire Rate", "Reduces seconds delay between each fired bullet.", "s/shot"),
    MAGAZINE_SIZE("Magazine Size", "Expands magazine capacity before reload.", "rds"),
    DAMAGE("Bullet Damage", "Boosts kinetic and plasma impact damage.", "dmg"),
    RELOAD_SPEED("Reload Speed", "Shortens tactical magazine swap duration.", "s"),
    RECOIL_CONTROL("Recoil Stabilizer", "Tightens spread bloom and kickback.", "%"),
    BULLET_VELOCITY("Muzzle Velocity", "Accelerates projectile flight speed.", "%"),
    // 5 additional upgrade slots (#32 & #33)
    ARMOR_SHRED("Armor Shred", "Ignores enemy defense and ramps damage on armored targets.", "%"),
    CRIT_AMPLIFIER("Crit Amplifier", "Boosts weapon critical hit chance and bonus damage.", "%"),
    ELEMENTAL_CHARGE("Elemental Charge", "Adds bonus shock/void pulse damage on every hit.", "dmg"),
    TARGET_LOCK("Targeting Lock", "Improves tracking width and projectile stability.", "%"),
    SPECIAL_SKILL("Special Core", "Enhances the weapon's dedicated signature ability.", "lv");

    fun displayLabelFor(weaponId: String): String = if (this == SPECIAL_SKILL) {
        when (weaponId) {
            "wormhole" -> "Pull Strength"
            "ranged_shooter" -> "Electronic Waves"
            "black_hole" -> "Repulse & Drain"
            "vortex_engine" -> "Vortex Surge"
            else -> "Apex Core"
        }
    } else {
        label
    }

    fun displaySubtitleFor(weaponId: String): String = if (this == SPECIAL_SKILL) {
        when (weaponId) {
            "wormhole" -> "Increases gravity pull force and ejection damage based on enemy weight."
            "ranged_shooter" -> "Widens and powers up the angled electronic wave arcs fired with invisible rounds."
            "black_hole" -> "Expands pushback distance and continuous HP drain radius."
            "vortex_engine" -> "Multiplies vortex beam power and pierce saturation."
            else -> "Boosts special burst resonance and bonus impact output."
        }
    } else {
        subtitle
    }
}

data class WeaponSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val category: WeaponCategory,
    val tier: WeaponTier,
    val currency: CurrencyType,
    val unlockCost: Int,
    val accentColor: Color,
    val physicsType: BulletPhysicsType,
    val recoilPattern: RecoilPatternType,
    val baseFireRate: Float,
    val fireRatePerLevel: Float,
    val baseMagSize: Int,
    val magSizePerLevel: Int,
    val baseDamage: Float,
    val damagePerLevel: Float,
    val baseReloadSec: Float,
    val reloadReductionPerLevel: Float,
    val pelletsPerShot: Int = 1,
    val spreadDegrees: Float = 2f,
    val bulletSpeed: Float = 820f,
    val bulletDrag: Float = 0f,
    val bulletRadius: Float = 6f,
    val pierceCount: Int = 0,
    val bounceCount: Int = 0,
    val splashRadius: Float = 0f,
    val knockback: Float = 60f,
    val waveAmplitude: Float = 0f,
    val waveFrequency: Float = 0f,
    val recoilKickDegrees: Float = 3f,
    val recoilRecoveryRate: Float = 14f,
    val maxUpgradeLevel: Int = WeaponUpgradeLevels.MAX_STAT_LEVEL,
    val baseUpgradeCoinCost: Int = 208,
    val realMoneyPriceLabel: String? = null,
    val shopProductId: String? = null
) {
    val isRealMoneyWeapon: Boolean
        get() = realMoneyPriceLabel != null && shopProductId != null

    fun fireRateAt(level: Int): Float = baseFireRate + (level - 1) * fireRatePerLevel

    /** Delay in seconds between each bullet fired. Lower = faster automatic fire. */
    fun fireIntervalSecAt(level: Int): Float = 1f / fireRateAt(level).coerceAtLeast(0.1f)

    fun magSizeAt(level: Int): Int = baseMagSize + (level - 1) * magSizePerLevel

    fun damageAt(level: Int): Float = baseDamage + (level - 1) * damagePerLevel

    fun reloadSecAt(level: Int): Float =
        (baseReloadSec - (level - 1) * reloadReductionPerLevel).coerceAtLeast(0.30f)

    fun recoilMultiplierAt(level: Int): Float =
        (1f - (level - 1) * 0.06f).coerceAtLeast(0.40f)

    fun velocityMultiplierAt(level: Int): Float =
        1f + (level - 1) * 0.07f

    fun armorShredBonusAt(level: Int): Float = (level - 1) * 0.045f

    fun critBonusAt(level: Int): Float = (level - 1) * 0.025f

    fun elementalBonusDamageAt(level: Int): Float = (level - 1) * (baseDamage * 0.09f)

    fun targetLockBonusAt(level: Int): Float = (level - 1) * 0.05f

    fun specialSkillFactorAt(level: Int): Float = 1f + (level - 1) * 0.16f

    /** First 5 upgrade slots (Lv 1->6) require Coins; last 5 upgrade slots (Lv 6->11) require Gems. */
    fun upgradeCurrencyFor(currentLevel: Int): CurrencyType =
        if (currentLevel <= WeaponUpgradeLevels.COIN_UPGRADE_SLOTS) CurrencyType.COINS else CurrencyType.GEMS

    private fun upgradeStatWeight(stat: UpgradeStatType): Float = when (stat) {
        UpgradeStatType.DAMAGE -> 1.15f
        UpgradeStatType.FIRE_RATE -> 1.08f
        UpgradeStatType.MAGAZINE_SIZE -> 0.96f
        UpgradeStatType.RELOAD_SPEED -> 0.92f
        UpgradeStatType.RECOIL_CONTROL -> 0.88f
        UpgradeStatType.BULLET_VELOCITY -> 0.95f
        UpgradeStatType.ARMOR_SHRED -> 1.12f
        UpgradeStatType.CRIT_AMPLIFIER -> 1.10f
        UpgradeStatType.ELEMENTAL_CHARGE -> 1.06f
        UpgradeStatType.TARGET_LOCK -> 0.94f
        UpgradeStatType.SPECIAL_SKILL -> 1.25f
    }

    /** Coin cost for the first 5 upgrade slots (Lv 1->2 through Lv 5->6). Returns 0 outside that range. */
    fun upgradeCoinCost(stat: UpgradeStatType, currentLevel: Int): Int {
        if (currentLevel >= maxUpgradeLevel || currentLevel > WeaponUpgradeLevels.COIN_UPGRADE_SLOTS) return 0
        val step = currentLevel.coerceAtLeast(1)
        val statWeight = upgradeStatWeight(stat)
        return (baseUpgradeCoinCost * statWeight * step * (1f + 0.12f * (step - 1))).roundToInt().coerceAtLeast(50)
    }

    /** Gem cost for the last 5 upgrade slots (Lv 6->7 through Lv 10->11). Returns 0 outside that range. */
    fun upgradeGemCost(stat: UpgradeStatType, currentLevel: Int): Int {
        if (currentLevel >= maxUpgradeLevel || currentLevel <= WeaponUpgradeLevels.COIN_UPGRADE_SLOTS) return 0
        val gemStep = (currentLevel - WeaponUpgradeLevels.COIN_UPGRADE_SLOTS).coerceAtLeast(1)
        val statWeight = upgradeStatWeight(stat)
        val tierFactor = when (tier) {
            WeaponTier.STANDARD -> 1.0f
            WeaponTier.SPECIAL -> 1.22f
            WeaponTier.SUPER_SPECIAL -> 1.45f
        }
        val baseGems = 2.0f * 1.45f * tierFactor
        return (baseGems * statWeight * gemStep * (1f + 0.12f * (gemStep - 1))).roundToInt().coerceAtLeast(2)
    }

    fun upgradeCostSpec(stat: UpgradeStatType, currentLevel: Int): UpgradeCost {
        if (currentLevel >= maxUpgradeLevel) return UpgradeCost(CurrencyType.GEMS, 0)
        return when (val currency = upgradeCurrencyFor(currentLevel)) {
            CurrencyType.COINS -> UpgradeCost(currency, upgradeCoinCost(stat, currentLevel))
            CurrencyType.GEMS -> UpgradeCost(currency, upgradeGemCost(stat, currentLevel))
        }
    }

    /** Returns the numeric cost in whichever currency the current slot requires (Coins for 1-5, Gems for 6-10). */
    fun upgradeCost(stat: UpgradeStatType, currentLevel: Int): Int =
        upgradeCostSpec(stat, currentLevel).amount
}

data class WeaponUpgradeLevels(
    val weaponId: String,
    val unlocked: Boolean,
    val fireRateLevel: Int = 1,
    val magSizeLevel: Int = 1,
    val damageLevel: Int = 1,
    val reloadSpeedLevel: Int = 1,
    val recoilControlLevel: Int = 1,
    val bulletVelocityLevel: Int = 1,
    val armorShredLevel: Int = 1,
    val critAmplifierLevel: Int = 1,
    val elementalChargeLevel: Int = 1,
    val targetLockLevel: Int = 1,
    val specialSkillLevel: Int = 1
) {
    companion object {
        const val MAX_STAT_LEVEL = 11 // +1 over previous 10 (#32)
        const val COIN_UPGRADE_SLOTS = 5 // First 5 upgrades (Lv 1->6) cost Coins; last 5 (Lv 6->11) cost Gems
        const val STAT_COUNT = 11     // 6 original + 5 new slots (#32)
        const val MAX_TOTAL_LEVEL = MAX_STAT_LEVEL * STAT_COUNT // 121
    }

    val totalLevel: Int
        get() = fireRateLevel + magSizeLevel + damageLevel + reloadSpeedLevel + recoilControlLevel +
            bulletVelocityLevel + armorShredLevel + critAmplifierLevel + elementalChargeLevel +
            targetLockLevel + specialSkillLevel

    val maxedStatCount: Int
        get() = listOf(
            fireRateLevel,
            magSizeLevel,
            damageLevel,
            reloadSpeedLevel,
            recoilControlLevel,
            bulletVelocityLevel,
            armorShredLevel,
            critAmplifierLevel,
            elementalChargeLevel,
            targetLockLevel,
            specialSkillLevel
        ).count { it >= MAX_STAT_LEVEL }

    val isFullyUpgraded: Boolean
        get() = maxedStatCount == STAT_COUNT

    fun levelFor(stat: UpgradeStatType): Int = when (stat) {
        UpgradeStatType.FIRE_RATE -> fireRateLevel
        UpgradeStatType.MAGAZINE_SIZE -> magSizeLevel
        UpgradeStatType.DAMAGE -> damageLevel
        UpgradeStatType.RELOAD_SPEED -> reloadSpeedLevel
        UpgradeStatType.RECOIL_CONTROL -> recoilControlLevel
        UpgradeStatType.BULLET_VELOCITY -> bulletVelocityLevel
        UpgradeStatType.ARMOR_SHRED -> armorShredLevel
        UpgradeStatType.CRIT_AMPLIFIER -> critAmplifierLevel
        UpgradeStatType.ELEMENTAL_CHARGE -> elementalChargeLevel
        UpgradeStatType.TARGET_LOCK -> targetLockLevel
        UpgradeStatType.SPECIAL_SKILL -> specialSkillLevel
    }
}
