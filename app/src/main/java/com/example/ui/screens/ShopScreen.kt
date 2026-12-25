package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.RewardedAdUiState
import com.example.billing.BillingConnectionStatus
import com.example.billing.BillingUiState
import com.example.data.GameProfileSnapshot
import com.example.game.model.AdSuppressionPolicy
import com.example.game.model.AdSuppressionStatus
import com.example.game.model.PurchaseKind
import com.example.game.model.RewardedAdTarget
import com.example.game.model.ShopCatalog
import com.example.game.model.ShopCategory
import com.example.game.model.ShopProductSpec
import com.example.ui.components.CurrencyPillsRow
import com.example.ui.components.FortuneWheelUiState
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarningAmber
import kotlinx.coroutines.delay

@Composable
fun ShopScreen(
    profile: GameProfileSnapshot,
    selectedCategory: ShopCategory,
    billingState: BillingUiState,
    adUiState: RewardedAdUiState,
    wheelState: FortuneWheelUiState,
    onSelectCategory: (ShopCategory) -> Unit,
    onPurchaseProduct: (ShopProductSpec) -> Unit,
    onWatchRewardedAd: (RewardedAdTarget) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenFortuneWheel: () -> Unit,
    onBuyDriveModeCharge: () -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(profile.permanentNoAds, profile.adFreeUntilEpochMs) {
        nowEpochMs = System.currentTimeMillis()
        if (!profile.permanentNoAds && profile.adFreeUntilEpochMs > nowEpochMs) {
            while (true) {
                delay(1000L)
                nowEpochMs = System.currentTimeMillis()
                if (nowEpochMs >= profile.adFreeUntilEpochMs) break
            }
        }
    }

    val adStatus = profile.adStatusAt(nowEpochMs)
    val adsDisabled = adStatus != AdSuppressionStatus.AdsEnabled
    val products = remember(selectedCategory) { ShopCatalog.productsForCategory(selectedCategory) }
    val ownedWeaponIds = remember(profile.weaponLevels) {
        profile.weaponLevels.filterValues { it.unlocked }.keys
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        Surface(
            color = GunmetalDark,
            border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("shop_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = NeonCyan
                            )
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.shop_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.shop_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onRestorePurchases,
                        enabled = !billingState.isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("shop_restore_purchases_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RESTORE",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                    }
                }

                CurrencyPillsRow(
                    coins = profile.coins,
                    gems = profile.gems,
                    onOpenShop = onSelectCategory
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AdAndBillingStatusCard(
                    adStatus = adStatus,
                    billingState = billingState,
                    adUiState = adUiState
                )
            }

            item {
                FortuneWheelPromoCard(
                    spinsRemaining = profile.fortuneWheelSpins,
                    isSpinning = wheelState.isSpinning,
                    onOpenWheel = onOpenFortuneWheel
                )
            }

            item(key = "shop_drive_mode_card") {
                val cost = com.example.game.model.PlayerUpgradeState.DRIVE_MODE_CHARGE_GEMS
                val charges = profile.playerStats.driveCharges
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Drive Mode Charge",
                                tint = PlasmaViolet,
                                modifier = Modifier.size(26.dp)
                            )
                            Column {
                                Text(
                                    text = "Drive Mode Charge  •  x$charges",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "5s burst • No recharge • 2.5s cooldown after use",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onBuyDriveModeCharge,
                            enabled = profile.gems >= cost,
                            modifier = Modifier.testTag("shop_buy_drive_mode_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GemEmerald,
                                contentColor = VoidBlack,
                                disabledContainerColor = GunmetalElevated,
                                disabledContentColor = TextMuted
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Filled.Diamond, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("$cost", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ShopCategory.entries.toList(), key = { it.name }) { category ->
                        val selected = selectedCategory == category
                        val accent = categoryAccentColor(category)
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategory(category) },
                            label = {
                                Text(
                                    text = category.title.uppercase(),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = {
                                when (category) {
                                    ShopCategory.GOLD_COINS -> Icon(
                                        Icons.Filled.MonetizationOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    ShopCategory.GEMS -> Icon(
                                        Icons.Filled.Diamond,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    ShopCategory.SPECIAL_WEAPONS -> Icon(
                                        Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    ShopCategory.MISCELLANEOUS -> Icon(
                                        Icons.Filled.Casino,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("shop_tab_${category.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.22f),
                                selectedLabelColor = accent,
                                selectedLeadingIconColor = accent,
                                containerColor = GunmetalSurface,
                                labelColor = TextSecondary,
                                iconColor = accent.copy(alpha = 0.75f)
                            )
                        )
                    }
                }
            }

            item {
                CategoryCalloutBanner(category = selectedCategory)
            }

            items(products, key = { it.productId }) { product ->
                val localizedPrice = billingState.localizedPrices[product.productId] ?: product.fallbackPriceLabel
                val isOwnedPermanent = (product.grantsPermanentNoAds && profile.permanentNoAds) ||
                    (product.grantedWeaponId != null && product.grantedWeaponId in ownedWeaponIds)
                val isPending = product.productId in billingState.pendingProductIds
                val isAdItem = product.kind == PurchaseKind.REWARDED_AD
                val adReady = when (product.adRewardTarget) {
                    RewardedAdTarget.GOLD_COINS_100 -> adUiState.isCoinsAdReady
                    RewardedAdTarget.GEMS_3 -> adUiState.isGemsAdReady
                    null -> false
                }

                ShopProductCard(
                    product = product,
                    priceLabel = localizedPrice,
                    isOwnedPermanent = isOwnedPermanent,
                    isPending = isPending,
                    adsDisabled = adsDisabled,
                    adReady = adReady,
                    onClickAction = {
                        if (isAdItem) {
                            product.adRewardTarget?.let(onWatchRewardedAd)
                        } else {
                            onPurchaseProduct(product)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AdAndBillingStatusCard(
    adStatus: AdSuppressionStatus,
    billingState: BillingUiState,
    adUiState: RewardedAdUiState
) {
    val (statusTitle, statusDesc, statusColor, statusIcon) = when (adStatus) {
        AdSuppressionStatus.PermanentlyDisabled -> Quadruple(
            stringResource(R.string.ads_permanent_no_ads_status),
            "No-Ads pass is active forever and overrides temporary ad pauses.",
            HealthGreen,
            Icons.Filled.CheckCircle
        )
        is AdSuppressionStatus.TemporarilySuspended -> {
            val formatted = AdSuppressionPolicy.formatRemainingCountdown(adStatus.remainingMs)
            Quadruple(
                stringResource(R.string.ads_suspended_status, formatted),
                "Triggered by a qualifying purchase below $2.99. Auto-resumes after 30 minutes.",
                WarningAmber,
                Icons.Filled.Timer
            )
        }
        AdSuppressionStatus.AdsEnabled -> Quadruple(
            stringResource(R.string.ads_enabled_status),
            if (adUiState.isCoinsAdReady || adUiState.isGemsAdReady) {
                "Rewarded video refills are ready. Any pack under $2.99 pauses ads for 30m."
            } else {
                "Any pack under $2.99 pauses ads for 30m."
            },
            NeonCyan,
            Icons.Filled.OndemandVideo
        )
    }

    val billingDotColor = when (billingState.connectionStatus) {
        BillingConnectionStatus.READY -> HealthGreen
        BillingConnectionStatus.CONNECTING -> WarningAmber
        else -> TextSecondary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = statusTitle,
                    tint = statusColor,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusTitle.uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        color = statusColor
                    )
                    Text(
                        text = statusDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(GunmetalDark)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(billingDotColor)
                )
                Text(
                    text = billingState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun FortuneWheelPromoCard(
    spinsRemaining: Int,
    isSpinning: Boolean,
    onOpenWheel: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenWheel)
            .testTag("shop_fortune_wheel_card"),
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface,
        border = BorderStroke(
            1.4.dp,
            Brush.horizontalGradient(listOf(NeonCyan, PlasmaViolet, CoinGold))
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            PlasmaViolet.copy(alpha = 0.22f),
                            GunmetalDark.copy(alpha = 0.9f)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GunmetalDark,
                        border = BorderStroke(1.dp, PlasmaViolet)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Casino,
                            contentDescription = "Fortune Wheel",
                            tint = NeonCyan,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "FORTUNE WHEEL • $spinsRemaining SPINS",
                            style = MaterialTheme.typography.titleSmall,
                            color = NeonCyan
                        )
                        Text(
                            text = "Top Drop (5.5%): 2 Spins + 10 Gems",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenWheel,
                    enabled = !isSpinning,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("open_fortune_wheel_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (spinsRemaining > 0) NeonCyan else GunmetalElevated,
                        contentColor = if (spinsRemaining > 0) VoidBlack else TextPrimary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (spinsRemaining > 0) "SPIN" else "ODDS",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryCalloutBanner(category: ShopCategory) {
    when (category) {
        ShopCategory.SPECIAL_WEAPONS -> Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = PlasmaViolet.copy(alpha = 0.16f),
            border = BorderStroke(
                1.2.dp,
                Brush.horizontalGradient(listOf(PlasmaViolet, NeonCyan))
            )
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = PlasmaViolet,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "APEX SUPER WEAPONS",
                        style = MaterialTheme.typography.labelLarge,
                        color = PlasmaViolet
                    )
                    Text(
                        text = "Unlock Black Hole, Wormhole, Vortex Engine, and Ranged Shooter with dedicated upgrade cores.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
        ShopCategory.MISCELLANEOUS -> Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = PlasmaViolet.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = 0.5f))
        ) {
            Text(
                text = "Permanent No Ads ($2.99) permanently disables advertisements forever. x5 Fortune Wheel ($5.99) grants exactly 5 individual spins.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(12.dp)
            )
        }
        else -> Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = GunmetalDark,
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Text(
                text = "${category.title}: ${category.subtitle}. Real-money packs below $2.99 also pause advertisements for 30 minutes.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun ShopProductCard(
    product: ShopProductSpec,
    priceLabel: String,
    isOwnedPermanent: Boolean,
    isPending: Boolean,
    adsDisabled: Boolean,
    adReady: Boolean,
    onClickAction: () -> Unit
) {
    val isSpecialWeapon = product.category == ShopCategory.SPECIAL_WEAPONS
    val isAd = product.kind == PurchaseKind.REWARDED_AD
    val accent = categoryAccentColor(product.category)

    val containerBrush = if (isSpecialWeapon) {
        Brush.horizontalGradient(
            listOf(PlasmaViolet.copy(alpha = 0.2f), GunmetalSurface)
        )
    } else {
        Brush.horizontalGradient(listOf(GunmetalSurface, GunmetalSurface))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = if (isSpecialWeapon) {
            BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(PlasmaViolet, NeonCyan)))
        } else {
            BorderStroke(1.dp, accent.copy(alpha = 0.4f))
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerBrush)
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GunmetalDark,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                ) {
                    Box(
                        modifier = Modifier.padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isAd -> Icon(
                                imageVector = Icons.Filled.OndemandVideo,
                                contentDescription = product.name,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            isSpecialWeapon -> Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = product.name,
                                tint = PlasmaViolet,
                                modifier = Modifier.size(22.dp)
                            )
                            product.category == ShopCategory.GOLD_COINS -> Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = product.name,
                                tint = CoinGold,
                                modifier = Modifier.size(22.dp)
                            )
                            product.category == ShopCategory.GEMS -> Icon(
                                imageVector = Icons.Filled.Diamond,
                                contentDescription = product.name,
                                tint = GemEmerald,
                                modifier = Modifier.size(22.dp)
                            )
                            product.grantsPermanentNoAds -> Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = product.name,
                                tint = HealthGreen,
                                modifier = Modifier.size(22.dp)
                            )
                            else -> Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = product.name,
                                tint = PlasmaViolet,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isSpecialWeapon) NeonCyan else TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = product.benefitSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            val buttonEnabled = when {
                isOwnedPermanent -> false
                isAd -> !adsDisabled
                else -> !isPending
            }
            val buttonLabel = when {
                isOwnedPermanent -> "OWNED"
                isPending -> "PENDING"
                isAd && adsDisabled -> "NO ADS"
                isAd && !adReady -> "LOAD AD"
                isAd -> "WATCH AD"
                else -> priceLabel
            }

            Button(
                onClick = onClickAction,
                enabled = buttonEnabled,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("shop_buy_${product.productId}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isOwnedPermanent -> HealthGreen.copy(alpha = 0.25f)
                        isAd && adsDisabled -> SlateBorder
                        isSpecialWeapon -> PlasmaViolet
                        else -> accent
                    },
                    contentColor = if (isOwnedPermanent) HealthGreen else if (isSpecialWeapon) TextPrimary else VoidBlack,
                    disabledContainerColor = if (isOwnedPermanent) HealthGreen.copy(alpha = 0.22f) else GunmetalElevated,
                    disabledContentColor = if (isOwnedPermanent) HealthGreen else TextSecondary
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (!isOwnedPermanent && !isPending && !isAd) {
                    Icon(
                        imageVector = Icons.Filled.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = buttonLabel,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

private fun categoryAccentColor(category: ShopCategory): Color = when (category) {
    ShopCategory.GOLD_COINS -> CoinGold
    ShopCategory.GEMS -> GemEmerald
    ShopCategory.SPECIAL_WEAPONS -> PlasmaViolet
    ShopCategory.MISCELLANEOUS -> NeonCyan
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
