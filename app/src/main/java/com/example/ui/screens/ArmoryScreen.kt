package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameProfileSnapshot
import com.example.game.model.CurrencyType
import com.example.game.model.GunSkinSpec
import com.example.game.model.ShopCategory
import com.example.game.model.SkinCatalog
import com.example.game.model.UpgradeStatType
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponCategory
import com.example.game.model.WeaponSpec
import com.example.game.model.WeaponTier
import com.example.game.model.WeaponUpgradeLevels
import com.example.ui.components.CurrencyHeaderBar
import com.example.ui.components.RecoilPatternVisualizer
import com.example.ui.components.SegmentedLevelBar
import com.example.ui.components.WeaponSilhouetteCanvas
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

private enum class ArmoryFilter(val label: String) {
    ALL("All"),
    PISTOL("Pistols"),
    SMG("SMGs"),
    MG("MGs"),
    SHOTGUN("Shotguns"),
    RIFLE("Rifles"),
    SNIPER("Rails"),
    STANDARD("Coin Tier"),
    SPECIAL("Gem Specials"),
    SUPER_SPECIAL("Apex")
}

private fun filterWeapons(filter: ArmoryFilter): List<WeaponSpec> = when (filter) {
    ArmoryFilter.ALL -> WeaponCatalog.weapons
    ArmoryFilter.PISTOL -> WeaponCatalog.weapons.filter { it.category == WeaponCategory.PISTOL }
    ArmoryFilter.SMG -> WeaponCatalog.weapons.filter { it.category == WeaponCategory.SMG }
    ArmoryFilter.MG -> WeaponCatalog.weapons.filter { it.category == WeaponCategory.MG }
    ArmoryFilter.SHOTGUN -> WeaponCatalog.weapons.filter { it.category == WeaponCategory.SHOTGUN }
    ArmoryFilter.RIFLE -> WeaponCatalog.weapons.filter { it.category == WeaponCategory.RIFLE }
    ArmoryFilter.SNIPER -> WeaponCatalog.weapons.filter { it.category == WeaponCategory.SNIPER }
    ArmoryFilter.STANDARD -> WeaponCatalog.weapons.filter { it.tier == WeaponTier.STANDARD }
    ArmoryFilter.SPECIAL -> WeaponCatalog.weapons.filter { it.tier == WeaponTier.SPECIAL }
    ArmoryFilter.SUPER_SPECIAL -> WeaponCatalog.weapons.filter { it.tier == WeaponTier.SUPER_SPECIAL }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArmoryScreen(
    profile: GameProfileSnapshot,
    inspectedWeaponId: String,
    onInspectWeapon: (String) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onUnlockWeapon: (String) -> Unit,
    onUpgradeStat: (String, UpgradeStatType) -> Unit,
    onSelectGunSkin: (String, String) -> Unit = { _, _ -> },
    onOpenShop: (ShopCategory) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var filter by remember { mutableStateOf(ArmoryFilter.ALL) }

    val filteredWeapons = remember(filter) { filterWeapons(filter) }

    val weapon = WeaponCatalog.byId(inspectedWeaponId)
    val levels = profile.levelsForWeapon(weapon.id)
    val isEquipped = profile.selectedWeaponId == weapon.id
    val equippedGunSkin = SkinCatalog.gunSkinForWeapon(
        weapon.id,
        profile.skinIdForWeapon(weapon.id)
    ) ?: SkinCatalog.defaultGunSkin

    Column(modifier = modifier.fillMaxSize()) {
        CurrencyHeaderBar(
            title = "WEAPONS & UPGRADES",
            subtitle = "${WeaponCatalog.weapons.size} Firearms • Tactical Arsenal",
            coins = profile.coins,
            gems = profile.gems
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Scrollable Category & Tier Filter Chips
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ArmoryFilter.entries.toList(), key = { it.name }) { entry ->
                        val selected = filter == entry
                        val highlightColor = when (entry) {
                            ArmoryFilter.SPECIAL -> GemEmerald
                            ArmoryFilter.SUPER_SPECIAL -> PlasmaViolet
                            else -> NeonCyan
                        }
                        FilterChip(
                            selected = selected,
                            onClick = {
                                filter = entry
                                val matches = filterWeapons(entry)
                                if (matches.isNotEmpty() && matches.none { it.id == inspectedWeaponId }) {
                                    onInspectWeapon(matches.first().id)
                                }
                            },
                            label = { Text(entry.label, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("armory_filter_${entry.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = highlightColor.copy(alpha = 0.2f),
                                selectedLabelColor = highlightColor,
                                containerColor = GunmetalSurface,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = SlateBorder,
                                selectedBorderColor = highlightColor
                            )
                        )
                    }
                }
            }

            // Horizontal Weapon Selector Strip
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredWeapons, key = { it.id }) { item ->
                        val itemLevels = profile.levelsForWeapon(item.id)
                        val itemSkin = SkinCatalog.gunSkinForWeapon(
                            item.id,
                            profile.skinIdForWeapon(item.id)
                        ) ?: SkinCatalog.defaultGunSkin
                        WeaponSelectorCard(
                            weapon = item,
                            gunSkin = itemSkin,
                            levels = itemLevels,
                            equipped = item.id == profile.selectedWeaponId,
                            selected = item.id == weapon.id,
                            onClick = { onInspectWeapon(item.id) }
                        )
                    }
                }
            }

            // Selected Weapon Showcase + Unlock / Equip CTA
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, weapon.accentColor.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                val tierColor = when (weapon.tier) {
                                    WeaponTier.STANDARD -> NeonCyan
                                    WeaponTier.SPECIAL -> GemEmerald
                                    WeaponTier.SUPER_SPECIAL -> PlasmaViolet
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = tierColor.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = weapon.tier.label.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tierColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = GunmetalDark,
                                    border = BorderStroke(1.dp, SlateBorder)
                                ) {
                                    Text(
                                        text = weapon.category.singular.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = weapon.accentColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (levels.isFullyUpgraded) {
                                    "MAXED ${WeaponUpgradeLevels.MAX_TOTAL_LEVEL}/${WeaponUpgradeLevels.MAX_TOTAL_LEVEL}"
                                } else {
                                    "Lv ${levels.totalLevel}/${WeaponUpgradeLevels.MAX_TOTAL_LEVEL}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (levels.isFullyUpgraded) GemEmerald else CoinGold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = weapon.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Text(text = weapon.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                        Spacer(modifier = Modifier.height(10.dp))
                        WeaponSilhouetteCanvas(
                            weapon = weapon,
                            gunSkin = equippedGunSkin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(GunmetalDark)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        if (!levels.unlocked) {
                            if (weapon.isRealMoneyWeapon) {
                                Button(
                                    onClick = { onOpenShop(ShopCategory.SPECIAL_WEAPONS) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("shop_weapon_${weapon.id}"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = PlasmaViolet,
                                        contentColor = TextPrimary
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ShoppingCart,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "GET IN SHOP (${weapon.realMoneyPriceLabel})",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            } else {
                                val canAfford = when (weapon.currency) {
                                    CurrencyType.COINS -> profile.coins >= weapon.unlockCost
                                    CurrencyType.GEMS -> profile.gems >= weapon.unlockCost
                                }
                                val btnColor = when (weapon.currency) {
                                    CurrencyType.COINS -> CoinGold
                                    CurrencyType.GEMS -> GemEmerald
                                }
                                Button(
                                    onClick = { onUnlockWeapon(weapon.id) },
                                    enabled = canAfford,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("unlock_weapon_${weapon.id}"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = btnColor,
                                        contentColor = VoidBlack,
                                        disabledContainerColor = GunmetalElevated,
                                        disabledContentColor = TextMuted
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (weapon.currency == CurrencyType.GEMS) Icons.Filled.Diamond else Icons.Filled.MonetizationOn,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (canAfford) {
                                            "UNLOCK FOR ${weapon.unlockCost} ${weapon.currency.name}"
                                        } else {
                                            "REQUIRES ${weapon.unlockCost} ${weapon.currency.name}"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = { if (!isEquipped) onEquipWeapon(weapon.id) },
                                enabled = !isEquipped,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("equip_weapon_${weapon.id}"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = VoidBlack,
                                    disabledContainerColor = GunmetalElevated,
                                    disabledContentColor = NeonCyan
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isEquipped) "EQUIPPED IN LOADOUT" else "EQUIP WEAPON",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Weapon Skins (Per-Weapon Exclusive Finishes & Tracer Colors)
            item {
                val weaponSkins = remember(weapon.id) { SkinCatalog.gunSkinsForWeapon(weapon) }
                val ownedCount = weaponSkins.count { profile.isGunSkinUnlocked(weapon.id, it) }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, equippedGunSkin.effectiveAccent(weapon).copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "GUN SKINS • ${equippedGunSkin.name.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = equippedGunSkin.effectiveAccent(weapon)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${weapon.name} exclusive skins ($ownedCount/${weaponSkins.size} owned)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(weaponSkins, key = { "${weapon.id}_${it.id}" }) { skin ->
                                val unlocked = profile.isGunSkinUnlocked(weapon.id, skin)
                                val equippedOnGun = skin.id == equippedGunSkin.id
                                val canAfford = when (skin.currency) {
                                    CurrencyType.COINS -> profile.coins >= skin.cost
                                    CurrencyType.GEMS -> profile.gems >= skin.cost
                                }
                                GunSkinCard(
                                    weapon = weapon,
                                    skin = skin,
                                    unlocked = unlocked,
                                    equipped = equippedOnGun,
                                    canAfford = canAfford,
                                    onAction = { onSelectGunSkin(weapon.id, skin.id) }
                                )
                            }
                        }
                    }
                }
            }

            // Custom Bullet Physics & Recoil Pattern Lab (uses THIS weapon's individual upgrade levels)
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("BALLISTICS & RECOIL LAB", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                RecoilPatternVisualizer(weapon = weapon, modifier = Modifier.size(102.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("12-Shot Pattern", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column {
                                    Text("Physics: ${weapon.physicsType.displayName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(weapon.physicsType.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Column {
                                    Text("Recoil: ${weapon.recoilPattern.displayName}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text(weapon.recoilPattern.summary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val effectiveInterval = "%.2f".format(weapon.fireIntervalSecAt(levels.fireRateLevel))
                            val effectiveSpeed = (weapon.bulletSpeed * weapon.velocityMultiplierAt(levels.bulletVelocityLevel)).toInt()
                            val effectiveSpread = "%.1f".format(weapon.spreadDegrees * weapon.recoilMultiplierAt(levels.recoilControlLevel))
                            PhysicsTag("${effectiveInterval}s / Shot", NeonCyan)
                            PhysicsTag("Speed $effectiveSpeed u/s", weapon.accentColor)
                            PhysicsTag("Spread $effectiveSpread°", TextSecondary)
                            if (weapon.pelletsPerShot > 1) PhysicsTag("${weapon.pelletsPerShot} Projectiles", CoinGold)
                            if (weapon.pierceCount > 0) PhysicsTag("Pierce x${weapon.pierceCount}", NeonCyan)
                            if (weapon.bounceCount > 0) PhysicsTag("Ricochet x${weapon.bounceCount}", GemEmerald)
                            if (weapon.splashRadius > 0f) PhysicsTag("AOE ${weapon.splashRadius.toInt()}u", weapon.accentColor)
                            if (weapon.bulletDrag > 0.3f) PhysicsTag("High Drag", Color(0xFFF59E0B))
                        }
                    }
                }
            }

            // 11 Weapon Upgrade Cards (first 5 slots use Coins, last 5 use Gems) with Segmented Bars
            items(UpgradeStatType.entries.toList(), key = { "${weapon.id}_${it.name}" }) { stat ->
                WeaponUpgradeCard(
                    weapon = weapon,
                    levels = levels,
                    stat = stat,
                    playerCoins = profile.coins,
                    playerGems = profile.gems,
                    onUpgrade = { onUpgradeStat(weapon.id, stat) }
                )
            }
        }
    }
}

@Composable
private fun WeaponSelectorCard(
    weapon: WeaponSpec,
    gunSkin: GunSkinSpec,
    levels: WeaponUpgradeLevels,
    equipped: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val unlocked = levels.unlocked
    val borderColor = when {
        selected -> weapon.accentColor
        equipped -> NeonCyan.copy(alpha = 0.5f)
        else -> SlateBorder
    }
    Surface(
        modifier = Modifier
            .width(156.dp)
            .clickable(onClick = onClick)
            .testTag("weapon_card_${weapon.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) GunmetalElevated else GunmetalSurface,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = weapon.category.singular.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (weapon.currency == CurrencyType.GEMS) GemEmerald else CoinGold
                )
                if (!unlocked) {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = TextMuted, modifier = Modifier.size(14.dp))
                } else if (equipped) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Equipped", tint = NeonCyan, modifier = Modifier.size(14.dp))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            WeaponSilhouetteCanvas(
                weapon = weapon,
                gunSkin = gunSkin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = weapon.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (unlocked) {
                    if (levels.isFullyUpgraded) {
                        "MAX ${WeaponUpgradeLevels.MAX_TOTAL_LEVEL}"
                    } else {
                        "Lv ${levels.totalLevel}/${WeaponUpgradeLevels.MAX_TOTAL_LEVEL}"
                    }
                } else if (weapon.isRealMoneyWeapon) {
                    weapon.realMoneyPriceLabel ?: "SHOP"
                } else {
                    "${weapon.unlockCost} ${if (weapon.currency == CurrencyType.GEMS) "Gems" else "Coins"}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    levels.isFullyUpgraded -> GemEmerald
                    unlocked -> TextSecondary
                    weapon.isRealMoneyWeapon -> PlasmaViolet
                    weapon.currency == CurrencyType.GEMS -> GemEmerald
                    else -> CoinGold
                }
            )
        }
    }
}

@Composable
private fun PhysicsTag(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun WeaponUpgradeCard(
    weapon: WeaponSpec,
    levels: WeaponUpgradeLevels,
    stat: UpgradeStatType,
    playerCoins: Int,
    playerGems: Int,
    onUpgrade: () -> Unit
) {
    val currentLv = levels.levelFor(stat)
    val maxLv = WeaponUpgradeLevels.MAX_STAT_LEVEL
    val isMax = currentLv >= maxLv
    val costSpec = weapon.upgradeCostSpec(stat, currentLv)
    val isCoinUpgrade = costSpec.currency == CurrencyType.COINS
    val cost = costSpec.amount
    val canUpgrade = levels.unlocked && !isMax && if (isCoinUpgrade) playerCoins >= cost else playerGems >= cost

    val currentText = formatWeaponStatValue(weapon, stat, currentLv)
    val nextText = if (isMax) "MAX" else formatWeaponStatValue(weapon, stat, currentLv + 1)
    val statLabel = stat.displayLabelFor(weapon.id)
    val statSubtitle = stat.displaySubtitleFor(weapon.id)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(
            1.dp,
            when {
                isMax -> GemEmerald.copy(alpha = 0.45f)
                stat == UpgradeStatType.SPECIAL_SKILL -> PlasmaViolet.copy(alpha = 0.55f)
                else -> SlateBorder
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$statLabel  •  Lv $currentLv/$maxLv",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (stat == UpgradeStatType.SPECIAL_SKILL) PlasmaViolet else TextPrimary
                    )
                    Text(
                        text = if (isMax) currentText else "$currentText → $nextText",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isMax) GemEmerald else NeonCyan
                    )
                    Text(
                        text = statSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onUpgrade,
                    enabled = canUpgrade,
                    modifier = Modifier.testTag("upgrade_weapon_${weapon.id}_${stat.name.lowercase()}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCoinUpgrade) CoinGold else GemEmerald,
                        contentColor = VoidBlack,
                        disabledContainerColor = GunmetalElevated,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    when {
                        !levels.unlocked -> Text("LOCKED", style = MaterialTheme.typography.labelMedium)
                        isMax -> Text("MAXED", style = MaterialTheme.typography.labelMedium)
                        else -> {
                            Icon(
                                if (stat == UpgradeStatType.SPECIAL_SKILL) Icons.Filled.AutoAwesome else Icons.Filled.Upgrade,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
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
            }
            Spacer(modifier = Modifier.height(10.dp))
            SegmentedLevelBar(
                currentLevel = currentLv,
                maxLevel = maxLv,
                accentColor = if (stat == UpgradeStatType.SPECIAL_SKILL) PlasmaViolet else weapon.accentColor,
                coinTierSegments = WeaponUpgradeLevels.COIN_UPGRADE_SLOTS
            )
        }
    }
}

private fun formatWeaponStatValue(weapon: WeaponSpec, stat: UpgradeStatType, level: Int): String {
    return when (stat) {
        UpgradeStatType.FIRE_RATE -> "${"%.2f".format(weapon.fireIntervalSecAt(level))}s/shot"
        UpgradeStatType.MAGAZINE_SIZE -> "${weapon.magSizeAt(level)} rds"
        UpgradeStatType.DAMAGE -> {
            val dmg = weapon.damageAt(level).toInt()
            if (weapon.pelletsPerShot > 1) "$dmg×${weapon.pelletsPerShot}" else "$dmg dmg"
        }
        UpgradeStatType.RELOAD_SPEED -> "${"%.2f".format(weapon.reloadSecAt(level))}s"
        UpgradeStatType.RECOIL_CONTROL -> "-${((1f - weapon.recoilMultiplierAt(level)) * 100).toInt()}% bloom"
        UpgradeStatType.BULLET_VELOCITY -> "+${((weapon.velocityMultiplierAt(level) - 1f) * 100).toInt()}% speed"
        UpgradeStatType.ARMOR_SHRED -> "+${(weapon.armorShredBonusAt(level) * 100).toInt()}% shred"
        UpgradeStatType.CRIT_AMPLIFIER -> "+${"%.1f".format(weapon.critBonusAt(level) * 100)}% crit"
        UpgradeStatType.ELEMENTAL_CHARGE -> "+${weapon.elementalBonusDamageAt(level).toInt()} dmg"
        UpgradeStatType.TARGET_LOCK -> "+${(weapon.targetLockBonusAt(level) * 100).toInt()}% lock"
        UpgradeStatType.SPECIAL_SKILL -> "${"%.2f".format(weapon.specialSkillFactorAt(level))}x power"
    }
}

@Composable
private fun GunSkinCard(
    weapon: WeaponSpec,
    skin: GunSkinSpec,
    unlocked: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onAction: () -> Unit
) {
    val accent = skin.effectiveAccent(weapon)
    Surface(
        modifier = Modifier
            .width(164.dp)
            .testTag("gun_skin_${weapon.id}_${skin.id}"),
        shape = RoundedCornerShape(14.dp),
        color = if (equipped) GunmetalElevated else GunmetalDark,
        border = BorderStroke(
            if (equipped) 1.5.dp else 1.dp,
            if (equipped) accent else SlateBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WeaponSilhouetteCanvas(
                weapon = weapon,
                gunSkin = skin,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VoidBlack)
            )
            Text(
                text = skin.name,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = skin.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Button(
                onClick = onAction,
                enabled = equipped || unlocked || canAfford,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        equipped -> GunmetalSurface
                        unlocked -> accent
                        skin.currency == CurrencyType.GEMS -> GemEmerald
                        else -> CoinGold
                    },
                    contentColor = if (equipped) accent else VoidBlack,
                    disabledContainerColor = GunmetalSurface,
                    disabledContentColor = TextMuted
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
            ) {
                if (!equipped && !unlocked) {
                    Icon(
                        imageVector = if (skin.currency == CurrencyType.GEMS) {
                            Icons.Filled.Diamond
                        } else {
                            Icons.Filled.MonetizationOn
                        },
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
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
