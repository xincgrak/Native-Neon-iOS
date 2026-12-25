package com.example.game.model

import androidx.compose.ui.graphics.Color
import java.security.SecureRandom

enum class ShopCategory(
    val title: String,
    val subtitle: String
) {
    GOLD_COINS("Gold Coins", "Coin packs & quick refills"),
    GEMS("Gems", "Upgrades & special tech"),
    SPECIAL_WEAPONS("Special Weapons", "Mythic gravity & wave cannons"),
    MISCELLANEOUS("Extras", "No-Ads pass & Fortune Wheel")
}

enum class PurchaseKind {
    CONSUMABLE,
    NON_CONSUMABLE,
    REWARDED_AD
}

enum class RewardedAdTarget(
    val coinsReward: Int,
    val gemsReward: Int
) {
    GOLD_COINS_100(coinsReward = 100, gemsReward = 0),
    GEMS_3(coinsReward = 0, gemsReward = 3)
}

data class ShopProductSpec(
    val productId: String,
    val category: ShopCategory,
    val name: String,
    val benefitSummary: String,
    val fallbackPriceLabel: String,
    val usdPriceCents: Int,
    val kind: PurchaseKind,
    val adRewardTarget: RewardedAdTarget? = null,
    val coinsGranted: Int = 0,
    val gemsGranted: Int = 0,
    val wheelSpinsGranted: Int = 0,
    val grantsPermanentNoAds: Boolean = false,
    val grantedWeaponId: String? = null
) {
    val isRealMoneyIap: Boolean
        get() = kind != PurchaseKind.REWARDED_AD

    val triggersTempAdSuspension: Boolean
        get() = isRealMoneyIap && !grantsPermanentNoAds && usdPriceCents in 1 until 299
}

object ShopCatalog {
    const val PRODUCT_AD_COINS_100 = "ad_reward_coins_100"
    const val PRODUCT_AD_GEMS_3 = "ad_reward_gems_3"

    const val PRODUCT_COINS_500 = "neon_coins_500"
    const val PRODUCT_COINS_2000 = "neon_coins_2000"
    const val PRODUCT_COINS_10000 = "neon_coins_10000"
    const val PRODUCT_COINS_20000 = "neon_coins_20000"
    const val PRODUCT_COINS_50000 = "neon_coins_50000"

    const val PRODUCT_GEMS_10 = "neon_gems_10"
    const val PRODUCT_GEMS_20 = "neon_gems_20"
    const val PRODUCT_GEMS_500 = "neon_gems_500"
    const val PRODUCT_GEMS_1000 = "neon_gems_1000"
    const val PRODUCT_GEMS_2500 = "neon_gems_2500"

    const val PRODUCT_WEAPON_BLACK_HOLE = "neon_weapon_black_hole"
    const val PRODUCT_WEAPON_WORMHOLE = "neon_weapon_wormhole"
    const val PRODUCT_WEAPON_VORTEX_ENGINE = "neon_weapon_vortex_engine"
    const val PRODUCT_WEAPON_RANGED_SHOOTER = "neon_weapon_ranged_shooter"

    const val PRODUCT_PERMANENT_NO_ADS = "neon_permanent_no_ads"
    const val PRODUCT_FORTUNE_WHEEL_X5 = "neon_fortune_wheel_x5"

    val goldCoinProducts: List<ShopProductSpec> = listOf(
        ShopProductSpec(
            productId = PRODUCT_AD_COINS_100,
            category = ShopCategory.GOLD_COINS,
            name = "100 Gold Coins",
            benefitSummary = "Watch a short video for +100 Gold Coins",
            fallbackPriceLabel = "Watch Ad",
            usdPriceCents = 0,
            kind = PurchaseKind.REWARDED_AD,
            adRewardTarget = RewardedAdTarget.GOLD_COINS_100,
            coinsGranted = 100
        ),
        ShopProductSpec(
            productId = PRODUCT_COINS_500,
            category = ShopCategory.GOLD_COINS,
            name = "500 Gold Coins",
            benefitSummary = "+500 Gold Coins + 30 min Ad Pause",
            fallbackPriceLabel = "$0.99",
            usdPriceCents = 99,
            kind = PurchaseKind.CONSUMABLE,
            coinsGranted = 500
        ),
        ShopProductSpec(
            productId = PRODUCT_COINS_2000,
            category = ShopCategory.GOLD_COINS,
            name = "2,000 Gold Coins",
            benefitSummary = "+2,000 Gold Coins + 30 min Ad Pause",
            fallbackPriceLabel = "$1.99",
            usdPriceCents = 199,
            kind = PurchaseKind.CONSUMABLE,
            coinsGranted = 2_000
        ),
        ShopProductSpec(
            productId = PRODUCT_COINS_10000,
            category = ShopCategory.GOLD_COINS,
            name = "10,000 Gold Coins",
            benefitSummary = "+10,000 Gold Coins",
            fallbackPriceLabel = "$5.99",
            usdPriceCents = 599,
            kind = PurchaseKind.CONSUMABLE,
            coinsGranted = 10_000
        ),
        ShopProductSpec(
            productId = PRODUCT_COINS_20000,
            category = ShopCategory.GOLD_COINS,
            name = "20,000 Gold Coins",
            benefitSummary = "+20,000 Gold Coins",
            fallbackPriceLabel = "$10.99",
            usdPriceCents = 1099,
            kind = PurchaseKind.CONSUMABLE,
            coinsGranted = 20_000
        ),
        ShopProductSpec(
            productId = PRODUCT_COINS_50000,
            category = ShopCategory.GOLD_COINS,
            name = "50,000 Gold Coins",
            benefitSummary = "+50,000 Gold Coins • Reserve Pack",
            fallbackPriceLabel = "$20.00",
            usdPriceCents = 2000,
            kind = PurchaseKind.CONSUMABLE,
            coinsGranted = 50_000
        )
    )

    val gemProducts: List<ShopProductSpec> = listOf(
        ShopProductSpec(
            productId = PRODUCT_AD_GEMS_3,
            category = ShopCategory.GEMS,
            name = "3 Gems",
            benefitSummary = "Watch a short video for +3 Gems",
            fallbackPriceLabel = "Watch Ad",
            usdPriceCents = 0,
            kind = PurchaseKind.REWARDED_AD,
            adRewardTarget = RewardedAdTarget.GEMS_3,
            gemsGranted = 3
        ),
        ShopProductSpec(
            productId = PRODUCT_GEMS_10,
            category = ShopCategory.GEMS,
            name = "10 Gems",
            benefitSummary = "+10 Gems + 30 min Ad Pause",
            fallbackPriceLabel = "$0.99",
            usdPriceCents = 99,
            kind = PurchaseKind.CONSUMABLE,
            gemsGranted = 10
        ),
        ShopProductSpec(
            productId = PRODUCT_GEMS_20,
            category = ShopCategory.GEMS,
            name = "20 Gems",
            benefitSummary = "+20 Gems + 30 min Ad Pause",
            fallbackPriceLabel = "$1.99",
            usdPriceCents = 199,
            kind = PurchaseKind.CONSUMABLE,
            gemsGranted = 20
        ),
        ShopProductSpec(
            productId = PRODUCT_GEMS_500,
            category = ShopCategory.GEMS,
            name = "500 Gems",
            benefitSummary = "+500 Gems",
            fallbackPriceLabel = "$5.99",
            usdPriceCents = 599,
            kind = PurchaseKind.CONSUMABLE,
            gemsGranted = 500
        ),
        ShopProductSpec(
            productId = PRODUCT_GEMS_1000,
            category = ShopCategory.GEMS,
            name = "1,000 Gems",
            benefitSummary = "+1,000 Gems",
            fallbackPriceLabel = "$10.00",
            usdPriceCents = 1000,
            kind = PurchaseKind.CONSUMABLE,
            gemsGranted = 1_000
        ),
        ShopProductSpec(
            productId = PRODUCT_GEMS_2500,
            category = ShopCategory.GEMS,
            name = "2,500 Gems",
            benefitSummary = "+2,500 Gems • Tech Core Bundle",
            fallbackPriceLabel = "$25.00",
            usdPriceCents = 2500,
            kind = PurchaseKind.CONSUMABLE,
            gemsGranted = 2_500
        )
    )

    val specialWeaponProducts: List<ShopProductSpec> = listOf(
        ShopProductSpec(
            productId = PRODUCT_WEAPON_BLACK_HOLE,
            category = ShopCategory.SPECIAL_WEAPONS,
            name = "Black Hole",
            benefitSummary = "Pushes enemies away and drains their HP continuously",
            fallbackPriceLabel = "$5.99",
            usdPriceCents = 599,
            kind = PurchaseKind.NON_CONSUMABLE,
            grantedWeaponId = "black_hole"
        ),
        ShopProductSpec(
            productId = PRODUCT_WEAPON_WORMHOLE,
            category = ShopCategory.SPECIAL_WEAPONS,
            name = "Wormhole",
            benefitSummary = "Pulls & swallows enemies by weight, then launches them back out",
            fallbackPriceLabel = "$7.99",
            usdPriceCents = 799,
            kind = PurchaseKind.NON_CONSUMABLE,
            grantedWeaponId = "wormhole"
        ),
        ShopProductSpec(
            productId = PRODUCT_WEAPON_VORTEX_ENGINE,
            category = ShopCategory.SPECIAL_WEAPONS,
            name = "Vortex Engine",
            benefitSummary = "Ultimate vortex cannon surpassing every standard & stage gun",
            fallbackPriceLabel = "$4.99",
            usdPriceCents = 499,
            kind = PurchaseKind.NON_CONSUMABLE,
            grantedWeaponId = "vortex_engine"
        ),
        ShopProductSpec(
            productId = PRODUCT_WEAPON_RANGED_SHOOTER,
            category = ShopCategory.SPECIAL_WEAPONS,
            name = "Ranged Shooter",
            benefitSummary = "Fires invisible bullets & angled electronic wave arcs",
            fallbackPriceLabel = "$5.00",
            usdPriceCents = 500,
            kind = PurchaseKind.NON_CONSUMABLE,
            grantedWeaponId = "ranged_shooter"
        )
    )

    val miscProducts: List<ShopProductSpec> = listOf(
        ShopProductSpec(
            productId = PRODUCT_PERMANENT_NO_ADS,
            category = ShopCategory.MISCELLANEOUS,
            name = "Permanent No Ads",
            benefitSummary = "Permanently disables advertisements forever",
            fallbackPriceLabel = "$2.99",
            usdPriceCents = 299,
            kind = PurchaseKind.NON_CONSUMABLE,
            grantsPermanentNoAds = true
        ),
        ShopProductSpec(
            productId = PRODUCT_FORTUNE_WHEEL_X5,
            category = ShopCategory.MISCELLANEOUS,
            name = "x5 Fortune Wheel",
            benefitSummary = "Grants exactly 5 individual Fortune Wheel spins",
            fallbackPriceLabel = "$5.99",
            usdPriceCents = 599,
            kind = PurchaseKind.CONSUMABLE,
            wheelSpinsGranted = 5
        )
    )

    val allProducts: List<ShopProductSpec>
        get() = goldCoinProducts + gemProducts + specialWeaponProducts + miscProducts

    fun productsForCategory(category: ShopCategory): List<ShopProductSpec> = when (category) {
        ShopCategory.GOLD_COINS -> goldCoinProducts
        ShopCategory.GEMS -> gemProducts
        ShopCategory.SPECIAL_WEAPONS -> specialWeaponProducts
        ShopCategory.MISCELLANEOUS -> miscProducts
    }

    val playBillingProductIds: List<String>
        get() = allProducts.filter { it.isRealMoneyIap }.map { it.productId }

    fun findById(productId: String): ShopProductSpec? =
        allProducts.firstOrNull { it.productId == productId }

    fun findByNameOrId(nameOrId: String): ShopProductSpec? {
        val key = nameOrId.trim().lowercase()
        if (key.isEmpty()) return null
        return allProducts.firstOrNull {
            it.productId.lowercase() == key || it.name.trim().lowercase() == key
        }
    }
}

data class DailyRewardSpec(
    val day: Int,
    val title: String,
    val coins: Int = 0,
    val gems: Int = 0,
    val wheelSpins: Int = 0
)

object DailyRewardCatalog {
    const val CYCLE_DAYS = 7

    val rewards: List<DailyRewardSpec> = listOf(
        DailyRewardSpec(day = 1, title = "200 Coins", coins = 200),
        DailyRewardSpec(day = 2, title = "400 Coins", coins = 400),
        DailyRewardSpec(day = 3, title = "1,000 Coins", coins = 1_000),
        DailyRewardSpec(day = 4, title = "2,000 Coins", coins = 2_000),
        DailyRewardSpec(day = 5, title = "2,000 Coins + 10 Gems", coins = 2_000, gems = 10),
        DailyRewardSpec(day = 6, title = "4,000 Coins + 20 Gems", coins = 4_000, gems = 20),
        DailyRewardSpec(day = 7, title = "1 Wheel + 10,000 Coins + 10 Gems", coins = 10_000, gems = 10, wheelSpins = 1)
    )

    const val CLAIM_COOLDOWN_MS: Long = 24L * 60L * 60L * 1000L

    fun canClaimToday(
        lastClaimEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean = lastClaimEpochMs <= 0L || (nowEpochMs - lastClaimEpochMs) >= CLAIM_COOLDOWN_MS

    fun nextClaimDay(completedDays: Int): Int = (completedDays.coerceAtLeast(0) % CYCLE_DAYS) + 1

    fun completedInCurrentCycle(completedDays: Int): Int = completedDays.coerceAtLeast(0) % CYCLE_DAYS

    fun lastClaimedDayInCycle(completedDays: Int): Int = when {
        completedDays <= 0 -> 0
        completedDays % CYCLE_DAYS == 0 -> CYCLE_DAYS
        else -> completedDays % CYCLE_DAYS
    }

    fun forDay(day: Int): DailyRewardSpec =
        rewards[((day - 1).coerceIn(0, CYCLE_DAYS - 1))]
}

enum class WheelRewardIcon {
    JACKPOT_SPIN_GEM,
    COINS_AND_GEMS,
    COINS_ONLY,
    NOTHING
}

data class FortuneWheelOutcome(
    val number: Int,
    val weightPermille: Int,
    val probabilityLabel: String,
    val shortValueLabel: String,
    val title: String,
    val subtitle: String,
    val iconType: WheelRewardIcon,
    val spinsGranted: Int = 0,
    val coinsGranted: Int = 0,
    val gemsGranted: Int = 0,
    val accentColor: Color
) {
    val isJackpot: Boolean
        get() = spinsGranted > 0 && gemsGranted > 0

    val isNothing: Boolean
        get() = spinsGranted == 0 && coinsGranted == 0 && gemsGranted == 0
}

object FortuneWheelCatalog {
    const val TOTAL_WEIGHT_PERMILLE = 1000
    private val secureRandom = SecureRandom()

    val outcomes: List<FortuneWheelOutcome> = listOf(
        FortuneWheelOutcome(
            number = 1,
            weightPermille = 55,
            probabilityLabel = "5.5%",
            shortValueLabel = "2W + 10G",
            title = "2 Fortune Wheel Spins + 10 Gems",
            subtitle = "Jackpot: grants 2 extra wheel spins and 10 Gems",
            iconType = WheelRewardIcon.JACKPOT_SPIN_GEM,
            spinsGranted = 2,
            coinsGranted = 0,
            gemsGranted = 10,
            accentColor = Color(0xFF93C5FD)
        ),
        FortuneWheelOutcome(
            number = 2,
            weightPermille = 72,
            probabilityLabel = "7.2%",
            shortValueLabel = "10K + 100G",
            title = "10,000 Gold Coins + 100 Gems",
            subtitle = "High-yield tactical cache",
            iconType = WheelRewardIcon.COINS_AND_GEMS,
            coinsGranted = 10_000,
            gemsGranted = 100,
            accentColor = Color(0xFFA855F7)
        ),
        FortuneWheelOutcome(
            number = 3,
            weightPermille = 91,
            probabilityLabel = "9.1%",
            shortValueLabel = "5K + 50G",
            title = "5,000 Gold Coins + 50 Gems",
            subtitle = "Heavy ordnance supply crate",
            iconType = WheelRewardIcon.COINS_AND_GEMS,
            coinsGranted = 5_000,
            gemsGranted = 50,
            accentColor = Color(0xFF10F4B2)
        ),
        FortuneWheelOutcome(
            number = 4,
            weightPermille = 105,
            probabilityLabel = "10.5%",
            shortValueLabel = "3K + 30G",
            title = "3,000 Gold Coins + 30 Gems",
            subtitle = "Armory vanguard drop",
            iconType = WheelRewardIcon.COINS_AND_GEMS,
            coinsGranted = 3_000,
            gemsGranted = 30,
            accentColor = Color(0xFF22D3EE)
        ),
        FortuneWheelOutcome(
            number = 5,
            weightPermille = 127,
            probabilityLabel = "12.7%",
            shortValueLabel = "1K + 10G",
            title = "1,000 Gold Coins + 10 Gems",
            subtitle = "Balanced tactical payout",
            iconType = WheelRewardIcon.COINS_AND_GEMS,
            coinsGranted = 1_000,
            gemsGranted = 10,
            accentColor = Color(0xFF38BDF8)
        ),
        FortuneWheelOutcome(
            number = 6,
            weightPermille = 150,
            probabilityLabel = "15%",
            shortValueLabel = "1,000 C",
            title = "1,000 Gold Coins",
            subtitle = "Standard credit drop",
            iconType = WheelRewardIcon.COINS_ONLY,
            coinsGranted = 1_000,
            accentColor = Color(0xFFFBBF24)
        ),
        FortuneWheelOutcome(
            number = 7,
            weightPermille = 180,
            probabilityLabel = "18%",
            shortValueLabel = "500 C",
            title = "500 Gold Coins",
            subtitle = "Reserve coin drop",
            iconType = WheelRewardIcon.COINS_ONLY,
            coinsGranted = 500,
            accentColor = Color(0xFFF59E0B)
        ),
        FortuneWheelOutcome(
            number = 8,
            weightPermille = 220,
            probabilityLabel = "22%",
            shortValueLabel = "0",
            title = "Nothing",
            subtitle = "Empty pod — better luck on the next spin",
            iconType = WheelRewardIcon.NOTHING,
            accentColor = Color(0xFF64748B)
        )
    )

    fun pickOutcomeForPermille(permille: Int): FortuneWheelOutcome {
        val clamped = permille.coerceIn(0, TOTAL_WEIGHT_PERMILLE - 1)
        var cumulative = 0
        outcomes.forEach { outcome ->
            cumulative += outcome.weightPermille
            if (clamped < cumulative) {
                return outcome
            }
        }
        return outcomes.last()
    }

    fun rollOutcome(rollSource: () -> Int = { secureRandom.nextInt(TOTAL_WEIGHT_PERMILLE) }): FortuneWheelOutcome {
        return pickOutcomeForPermille(rollSource())
    }
}

sealed interface AdSuppressionStatus {
    data object AdsEnabled : AdSuppressionStatus
    data class TemporarilySuspended(
        val remainingMs: Long,
        val expiresAtEpochMs: Long
    ) : AdSuppressionStatus
    data object PermanentlyDisabled : AdSuppressionStatus
}

object AdSuppressionPolicy {
    const val TEMP_AD_SUSPENSION_MS: Long = 30L * 60L * 1000L

    fun evaluate(
        permanentNoAds: Boolean,
        adFreeUntilEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): AdSuppressionStatus {
        if (permanentNoAds) return AdSuppressionStatus.PermanentlyDisabled
        val remaining = adFreeUntilEpochMs - nowEpochMs
        return if (remaining > 0L) {
            AdSuppressionStatus.TemporarilySuspended(
                remainingMs = remaining,
                expiresAtEpochMs = adFreeUntilEpochMs
            )
        } else {
            AdSuppressionStatus.AdsEnabled
        }
    }

    fun areAdsDisabled(
        permanentNoAds: Boolean,
        adFreeUntilEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean = evaluate(permanentNoAds, adFreeUntilEpochMs, nowEpochMs) != AdSuppressionStatus.AdsEnabled

    fun applyPurchaseAdEntitlement(
        currentPermanentNoAds: Boolean,
        currentAdFreeUntilEpochMs: Long,
        product: ShopProductSpec,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Pair<Boolean, Long> {
        if (currentPermanentNoAds || product.grantsPermanentNoAds) {
            return true to 0L
        }
        if (product.triggersTempAdSuspension) {
            val targetUntil = nowEpochMs + TEMP_AD_SUSPENSION_MS
            return false to maxOf(currentAdFreeUntilEpochMs, targetUntil)
        }
        return false to currentAdFreeUntilEpochMs
    }

    fun formatRemainingCountdown(remainingMs: Long): String {
        val totalSeconds = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
        val mins = totalSeconds / 60L
        val secs = totalSeconds % 60L
        return "%02d:%02d".format(mins, secs)
    }
}
