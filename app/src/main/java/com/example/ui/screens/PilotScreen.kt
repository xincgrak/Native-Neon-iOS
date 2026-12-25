package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GameProfileSnapshot
import com.example.data.PlayerIdentityProfile
import com.example.game.model.CurrencyType
import com.example.game.model.PlayerSkinSpec
import com.example.game.model.PlayerStatType
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.ShopCategory
import com.example.game.model.SkinCatalog
import com.example.ui.components.CurrencyHeaderBar
import com.example.ui.components.PlayerAvatarPreviewCanvas
import com.example.ui.components.SegmentedLevelBar
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.StaminaSky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarningAmber

@Composable
fun PilotScreen(
    profile: GameProfileSnapshot,
    playerIdentity: PlayerIdentityProfile = PlayerIdentityProfile(),
    isCloudSaveActive: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onUpgradePlayerStat: (PlayerStatType) -> Unit,
    onSelectPlayerSkin: (String) -> Unit = {},
    onOpenShop: (ShopCategory) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val stats = profile.playerStats
    val boostRechargeSec = stats.boostStaminaCost / stats.staminaRecoveryPerSec
    val equippedSkin = SkinCatalog.playerSkinById(profile.selectedPlayerSkinId)

    Column(modifier = modifier.fillMaxSize()) {
        CurrencyHeaderBar(
            title = "PLAYER UPGRADES",
            subtitle = "${playerIdentity.displayName} (@${playerIdentity.username})",
            coins = profile.coins,
            gems = profile.gems,
            isCloudSaveActive = isCloudSaveActive,
            onOpenSettings = onOpenSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Operative Combat Vitals & Capabilities Overview
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "OPERATIVE COMBAT VITALS & BIO-MODS",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Upgrade plating, thrusters, Boost, active Overdrive burst, Nano-Repair regen, and Optic Crit modules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerMetricBox(
                                label = "Max HP",
                                value = "${stats.maxHealth.toInt()}",
                                color = HealthGreen,
                                modifier = Modifier.weight(1f)
                            )
                            PlayerMetricBox(
                                label = "Boost Cycle",
                                value = "${"%.2f".format(boostRechargeSec)}s",
                                color = StaminaSky,
                                modifier = Modifier.weight(1f)
                            )
                            PlayerMetricBox(
                                label = "Nano Regen",
                                value = "+${"%.1f".format(stats.hpRegenPerSec)}/s",
                                color = GemEmerald,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerMetricBox(
                                label = "Move Speed",
                                value = "${stats.moveSpeed.toInt()} u/s",
                                color = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            PlayerMetricBox(
                                label = "Drive Mode",
                                value = "x${stats.driveCharges}",
                                color = if (stats.driveCharges > 0) PlasmaViolet else TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            PlayerMetricBox(
                                label = "Crit Chance",
                                value = "${(stats.critChance * 100).toInt()}%",
                                color = CoinGold,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerMetricBox(
                                label = "Armor",
                                value = "-${(stats.armorReduction * 100).toInt()}%",
                                color = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            PlayerMetricBox(
                                label = "DMG Bonus",
                                value = "+${((stats.globalDamageMultiplier - 1f) * 100).toInt()}%",
                                color = WarningAmber,
                                modifier = Modifier.weight(1f)
                            )
                            PlayerMetricBox(
                                label = "Evasion",
                                value = "${(stats.evasionChance * 100).toInt()}%",
                                color = PlasmaViolet,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlayerMetricBox(
                                label = "Loot Bonus",
                                value = "+${((stats.lootBonusMultiplier - 1f) * 100).toInt()}%",
                                color = CoinGold,
                                modifier = Modifier.weight(1f)
                            )
                            PlayerMetricBox(
                                label = "CD Reduct.",
                                value = "-${(stats.cooldownReduction * 100).toInt()}%",
                                color = StaminaSky,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Operative Chassis Skins Wardrobe
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, equippedSkin.primaryColor.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "PLAYER CHASSIS SKINS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = equippedSkin.primaryColor
                                )
                                Text(
                                    text = "Equipped: ${equippedSkin.name} (${equippedSkin.shapeStyle.label})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            PlayerAvatarPreviewCanvas(
                                skin = equippedSkin,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GunmetalDark)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(SkinCatalog.playerSkins, key = { it.id }) { skin ->
                                val unlocked = skin.cost == 0 || skin.id in profile.unlockedSkinIds
                                val equipped = skin.id == profile.selectedPlayerSkinId
                                val canAfford = when (skin.currency) {
                                    CurrencyType.COINS -> profile.coins >= skin.cost
                                    CurrencyType.GEMS -> profile.gems >= skin.cost
                                }
                                PlayerSkinCard(
                                    skin = skin,
                                    unlocked = unlocked,
                                    equipped = equipped,
                                    canAfford = canAfford,
                                    onAction = { onSelectPlayerSkin(skin.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Consumable Drive Mode Tactical Item (buyable only in the Shop for 50 Gems)
            item(key = "drive_mode_consumable_item") {
                DriveModeItemCard(
                    charges = stats.driveCharges,
                    onOpenShop = { onOpenShop(ShopCategory.MISCELLANEOUS) }
                )
            }

            // All 12 Operative Capability Upgrade Cards (first 5 slots use Coins, last 5 use Gems)
            items(PlayerStatType.entries.toList(), key = { it.name }) { stat ->
                val (icon, accentColor) = pilotStatVisuals(stat)
                PlayerStatCard(
                    stat = stat,
                    icon = icon,
                    accentColor = accentColor,
                    state = stats,
                    coins = profile.coins,
                    gems = profile.gems,
                    onUpgrade = { onUpgradePlayerStat(stat) }
                )
            }
        }
    }
}

@Composable
private fun DriveModeItemCard(
    charges: Int,
    onOpenShop: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, PlasmaViolet.copy(alpha = if (charges > 0) 0.7f else 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PlasmaViolet.copy(alpha = 0.18f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Drive Mode Item",
                            tint = PlasmaViolet,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Drive Mode  •  x$charges Owned",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Tactical Item • 5.0s burst • 2.5s cooldown after use",
                            style = MaterialTheme.typography.labelMedium,
                            color = PlasmaViolet
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenShop,
                    modifier = Modifier.testTag("drive_mode_open_shop_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlasmaViolet,
                        contentColor = VoidBlack
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text("SHOP", style = MaterialTheme.typography.labelMedium)
                }
            }
            Text(
                text = "Single-use combat item (+speed, infinite mag & faster fire for 5s). Does not auto-recharge—buy in the Shop for ${PlayerUpgradeState.DRIVE_MODE_CHARGE_GEMS} Gems. Wait 2.5s after use before activating again.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun PlayerSkinCard(
    skin: PlayerSkinSpec,
    unlocked: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(152.dp)
            .testTag("player_skin_${skin.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (equipped) GunmetalElevated else GunmetalDark,
        border = BorderStroke(
            if (equipped) 1.5.dp else 1.dp,
            if (equipped) skin.primaryColor else SlateBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PlayerAvatarPreviewCanvas(
                skin = skin,
                modifier = Modifier.size(56.dp)
            )
            Text(
                text = skin.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = skin.shapeStyle.label,
                style = MaterialTheme.typography.labelSmall,
                color = skin.primaryColor
            )
            Button(
                onClick = onAction,
                enabled = equipped || unlocked || canAfford,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        equipped -> GunmetalSurface
                        unlocked -> skin.primaryColor
                        skin.currency == CurrencyType.GEMS -> GemEmerald
                        else -> CoinGold
                    },
                    contentColor = if (equipped) skin.primaryColor else VoidBlack,
                    disabledContainerColor = GunmetalSurface,
                    disabledContentColor = TextMuted
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    text = when {
                        equipped -> "EQUIPPED"
                        unlocked -> "EQUIP"
                        else -> "${skin.cost} ${if (skin.currency == CurrencyType.GEMS) "Gems" else "Coins"}"
                    },
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

private fun pilotStatVisuals(stat: PlayerStatType): Pair<ImageVector, Color> = when (stat) {
    PlayerStatType.MAX_HEALTH -> Icons.Filled.Favorite to HealthGreen
    PlayerStatType.MOVE_SPEED -> Icons.Filled.Speed to NeonCyan
    PlayerStatType.STAMINA_RECOVERY -> Icons.Filled.Bolt to StaminaSky
    PlayerStatType.BOOST_POWER -> Icons.Filled.RocketLaunch to WarningAmber
    PlayerStatType.SHIELD_MAGNET -> Icons.Filled.Shield to PlasmaViolet
    PlayerStatType.NANO_REGEN -> Icons.Filled.Healing to GemEmerald
    PlayerStatType.CRIT_MODULES -> Icons.Filled.GpsFixed to CoinGold
    PlayerStatType.ARMOR_PLATING -> Icons.Filled.Security to NeonCyan
    PlayerStatType.KINETIC_SURGE -> Icons.Filled.FlashOn to WarningAmber
    PlayerStatType.PHASE_EVASION -> Icons.Filled.VisibilityOff to PlasmaViolet
    PlayerStatType.SALVAGE_SCANNER -> Icons.Filled.Inventory2 to CoinGold
    PlayerStatType.COOLDOWN_MATRIX -> Icons.Filled.Timer to StaminaSky
}

@Composable
private fun PlayerMetricBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GunmetalDark)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = color)
    }
}

@Composable
private fun PlayerStatCard(
    stat: PlayerStatType,
    icon: ImageVector,
    accentColor: Color,
    state: PlayerUpgradeState,
    coins: Int,
    gems: Int,
    onUpgrade: () -> Unit
) {
    val currentLv = state.levelFor(stat)
    val isMax = currentLv >= PlayerUpgradeState.MAX_LEVEL
    val costSpec = state.upgradeCostSpecFor(stat)
    val isCoinUpgrade = costSpec.currency == CurrencyType.COINS
    val cost = costSpec.amount
    val canAfford = !isMax && if (isCoinUpgrade) coins >= cost else gems >= cost
    val currentLabel = state.valueLabelFor(stat, currentLv)
    val nextLabel = if (isMax) "MAX" else state.valueLabelFor(stat, currentLv + 1)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface,
        border = BorderStroke(
            1.dp,
            if (isMax) GemEmerald.copy(alpha = 0.45f) else SlateBorder
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = stat.title,
                            tint = accentColor,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "${stat.title}  •  Lv $currentLv/${PlayerUpgradeState.MAX_LEVEL}",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isMax) currentLabel else "$currentLabel → $nextLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                }

                Button(
                    onClick = onUpgrade,
                    enabled = canAfford,
                    modifier = Modifier.testTag("upgrade_player_${stat.name.lowercase()}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCoinUpgrade) CoinGold else GemEmerald,
                        contentColor = VoidBlack,
                        disabledContainerColor = GunmetalElevated,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (isMax) {
                        Text("MAX", style = MaterialTheme.typography.labelMedium)
                    } else {
                        Icon(Icons.Filled.Upgrade, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isCoinUpgrade) Icons.Filled.MonetizationOn else Icons.Filled.Diamond,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("$cost", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = stat.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Spacer(modifier = Modifier.height(10.dp))
            SegmentedLevelBar(
                currentLevel = currentLv,
                maxLevel = PlayerUpgradeState.MAX_LEVEL,
                accentColor = accentColor,
                coinTierSegments = PlayerUpgradeState.COIN_UPGRADE_SLOTS
            )
        }
    }
}
