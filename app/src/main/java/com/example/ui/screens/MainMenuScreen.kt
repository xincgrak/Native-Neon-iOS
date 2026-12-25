package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameProfileSnapshot
import com.example.data.PlayerIdentityProfile
import com.example.game.model.AdSuppressionPolicy
import com.example.game.model.AdSuppressionStatus
import com.example.game.model.DailyRewardCatalog
import com.example.game.model.DailyRewardSpec
import com.example.game.model.PlayerStatType
import com.example.game.model.ShopCategory
import com.example.game.model.StageCatalog
import com.example.game.model.WeaponCatalog
import com.example.game.model.WeaponUpgradeLevels
import com.example.ui.AppTab
import com.example.ui.components.CurrencyHeaderBar
import com.example.ui.components.WeaponSilhouetteCanvas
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
fun MainMenuScreen(
    profile: GameProfileSnapshot,
    playerIdentity: PlayerIdentityProfile = PlayerIdentityProfile(),
    isAudioEnabled: Boolean = true,
    onToggleAudio: () -> Unit = {},
    isCloudSaveActive: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onDeployNextStage: () -> Unit,
    onClaimDailyReward: () -> Unit = {},
    onNavigateTab: (AppTab) -> Unit,
    onOpenShop: (ShopCategory, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val equippedWeapon = WeaponCatalog.byId(profile.selectedWeaponId)
    val weaponLevels = profile.levelsForWeapon(equippedWeapon.id)
    val unlockedStagesCount = profile.stageProgress.values.count { it.unlocked }
    val completedStagesCount = profile.stageProgress.values.count { it.completed }
    val nextStage = StageCatalog.stages.lastOrNull {
        profile.stageProgress[it.id]?.unlocked == true
    } ?: StageCatalog.stages.first()
    val adStatus = profile.adStatusAt()

    val canClaimDaily = DailyRewardCatalog.canClaimToday(profile.lastDailyRewardEpochMs)
    val nextDailyDay = DailyRewardCatalog.nextClaimDay(profile.dailyRewardDay)

    Column(modifier = modifier.fillMaxSize()) {
        // No "Status: ..." text (#14), no separate Shop header button (#17), no Diamonds (#34)
        CurrencyHeaderBar(
            title = "MAIN MENU",
            subtitle = "${playerIdentity.displayName} (${playerIdentity.fullTag}) • Sector $unlockedStagesCount/${StageCatalog.stages.size}",
            coins = profile.coins,
            gems = profile.gems,
            isAudioEnabled = isAudioEnabled,
            onToggleAudio = onToggleAudio,
            isCloudSaveActive = isCloudSaveActive,
            onOpenSettings = onOpenSettings
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 660.dp

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Deploy Banner (Gem Vault & Heist Card removed per #15)
                item {
                    MainHeroDeployBanner(
                        nextStage = nextStage,
                        completedStagesCount = completedStagesCount,
                        isFirstClear = profile.stageProgress[nextStage.id]?.completed != true,
                        onDeployNextStage = onDeployNextStage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(194.dp)
                    )
                }

                // 7-Day Daily Rewards (#2)
                item {
                    DailyRewardsCard(
                        currentStreakDay = profile.dailyRewardDay,
                        nextClaimDay = nextDailyDay,
                        canClaimToday = canClaimDaily,
                        onClaim = onClaimDailyReward
                    )
                }

                // Primary Menu Options: Pilot, Missions, Armory, Shop (#17)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Filled.Person,
                            title = "Pilot",
                            subtitle = "${PlayerStatType.entries.size} Upgrade Slots",
                            accent = NeonCyan,
                            onClick = { onNavigateTab(AppTab.PILOT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("menu_pilot_button")
                        )
                        QuickActionCard(
                            icon = Icons.Filled.Flag,
                            title = "Missions",
                            subtitle = "${StageCatalog.stages.size} Story Stages",
                            accent = PlasmaViolet,
                            onClick = { onNavigateTab(AppTab.MISSIONS) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("menu_missions_button")
                        )
                        QuickActionCard(
                            icon = Icons.Filled.Storefront,
                            title = "Shop",
                            subtitle = when (adStatus) {
                                AdSuppressionStatus.PermanentlyDisabled -> "No Ads Active"
                                is AdSuppressionStatus.TemporarilySuspended -> AdSuppressionPolicy.formatRemainingCountdown(adStatus.remainingMs)
                                AdSuppressionStatus.AdsEnabled -> "Packs & Weapons"
                            },
                            accent = CoinGold,
                            onClick = { onOpenShop(ShopCategory.GOLD_COINS, false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("menu_shop_button")
                        )
                    }
                }

                // Active Loadout Showcase + Pilot Operative Stats
                item {
                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MainEquippedWeaponCard(
                                equippedWeapon = equippedWeapon,
                                weaponLevels = weaponLevels,
                                onOpenArmory = { onNavigateTab(AppTab.ARMORY) },
                                modifier = Modifier.weight(1f)
                            )
                            MainPilotSummaryCard(
                                profile = profile,
                                onOpenPilot = { onNavigateTab(AppTab.PILOT) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            MainEquippedWeaponCard(
                                equippedWeapon = equippedWeapon,
                                weaponLevels = weaponLevels,
                                onOpenArmory = { onNavigateTab(AppTab.ARMORY) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            MainPilotSummaryCard(
                                profile = profile,
                                onOpenPilot = { onNavigateTab(AppTab.PILOT) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Fortune Wheel & Armory Shortcuts
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Filled.Casino,
                            title = if (profile.fortuneWheelSpins > 0) {
                                "Fortune Wheel (${profile.fortuneWheelSpins})"
                            } else {
                                "Fortune Wheel"
                            },
                            subtitle = "Spin for Bonus Spins, Gems & Coins",
                            accent = NeonCyan,
                            onClick = { onOpenShop(ShopCategory.MISCELLANEOUS, true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("menu_fortune_wheel_button")
                        )
                        QuickActionCard(
                            icon = Icons.Filled.Diamond,
                            title = "${WeaponCatalog.weapons.size}-Gun Armory",
                            subtitle = "11 Slots • Special Apex Weapons",
                            accent = GemEmerald,
                            onClick = { onNavigateTab(AppTab.ARMORY) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("menu_armory_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyRewardsCard(
    currentStreakDay: Int,
    nextClaimDay: Int,
    canClaimToday: Boolean,
    onClaim: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_rewards_card"),
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.2.dp, if (canClaimToday) CoinGold.copy(alpha = 0.75f) else SlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CardGiftcard,
                        contentDescription = "Daily Rewards",
                        tint = CoinGold,
                        modifier = Modifier.size(20.dp)
                    )
                    val completedInCycle = DailyRewardCatalog.completedInCurrentCycle(currentStreakDay)
                    val lastClaimedDay = DailyRewardCatalog.lastClaimedDayInCycle(currentStreakDay)
                    Column {
                        Text(
                            text = "7-DAY DAILY REWARDS",
                            style = MaterialTheme.typography.titleSmall,
                            color = CoinGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                canClaimToday -> "Day $nextClaimDay ready to claim"
                                completedInCycle == 0 && currentStreakDay > 0 -> "Day 7 claimed • Reset to Day 1 for tomorrow"
                                else -> "Day $lastClaimedDay claimed • Return tomorrow"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Button(
                    onClick = onClaim,
                    enabled = canClaimToday,
                    modifier = Modifier.testTag("claim_daily_reward_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoinGold,
                        contentColor = VoidBlack,
                        disabledContainerColor = GunmetalElevated,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (canClaimToday) "CLAIM DAY $nextClaimDay" else "CLAIMED",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            val completedInCycle = DailyRewardCatalog.completedInCurrentCycle(currentStreakDay)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DailyRewardCatalog.rewards, key = { it.day }) { reward ->
                    val claimed = reward.day <= completedInCycle
                    val isNext = canClaimToday && reward.day == nextClaimDay
                    DailyRewardChip(
                        reward = reward,
                        claimed = claimed,
                        isNext = isNext
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyRewardChip(
    reward: DailyRewardSpec,
    claimed: Boolean,
    isNext: Boolean
) {
    val borderColor = when {
        isNext -> CoinGold
        claimed -> GemEmerald.copy(alpha = 0.55f)
        else -> SlateBorder
    }
    Surface(
        modifier = Modifier.width(102.dp),
        shape = RoundedCornerShape(12.dp),
        color = when {
            isNext -> CoinGold.copy(alpha = 0.14f)
            claimed -> GemEmerald.copy(alpha = 0.10f)
            else -> GunmetalDark
        },
        border = BorderStroke(if (isNext) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "DAY ${reward.day}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isNext) CoinGold else if (claimed) GemEmerald else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
                if (claimed && !isNext) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Claimed",
                        tint = GemEmerald,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            if (reward.wheelSpins > 0) {
                Icon(Icons.Filled.Casino, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
            } else if (reward.gems > 0) {
                Icon(Icons.Filled.Diamond, contentDescription = null, tint = GemEmerald, modifier = Modifier.size(16.dp))
            } else {
                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = CoinGold, modifier = Modifier.size(16.dp))
            }
            Text(
                text = reward.title,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MainHeroDeployBanner(
    nextStage: com.example.game.model.StageSpec,
    completedStagesCount: Int,
    isFirstClear: Boolean,
    onDeployNextStage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
        color = GunmetalSurface
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_command_banner_1795784242999),
                contentDescription = "Neon Striker deployment bay",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                VoidBlack.copy(alpha = 0.25f),
                                VoidBlack.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = nextStage.themeColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, nextStage.themeColor.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "${nextStage.code} READY",
                            style = MaterialTheme.typography.labelMedium,
                            color = nextStage.themeColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "$completedStagesCount/${StageCatalog.stages.size} CLEARED",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = nextStage.chapter,
                            style = MaterialTheme.typography.labelSmall,
                            color = nextStage.themeColor
                        )
                        Text(
                            text = nextStage.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        if (nextStage.loreBriefing.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = nextStage.loreBriefing,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        val gemBonus = if (isFirstClear) nextStage.firstClearGemReward else nextStage.repeatGemReward
                        Text(
                            text = "+${nextStage.coinReward} Coins  •  +$gemBonus Gems",
                            style = MaterialTheme.typography.labelMedium,
                            color = CoinGold
                        )
                    }
                    Button(
                        onClick = onDeployNextStage,
                        modifier = Modifier.testTag("deploy_next_stage_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonCyan,
                            contentColor = VoidBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Deploy",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "DEPLOY",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MainEquippedWeaponCard(
    equippedWeapon: com.example.game.model.WeaponSpec,
    weaponLevels: WeaponUpgradeLevels,
    onOpenArmory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onOpenArmory)
            .testTag("menu_equipped_weapon_card"),
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, equippedWeapon.accentColor.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "EQUIPPED ${equippedWeapon.category.singular.uppercase()} • Lv ${weaponLevels.totalLevel}/${WeaponUpgradeLevels.MAX_TOTAL_LEVEL}",
                        style = MaterialTheme.typography.labelSmall,
                        color = equippedWeapon.accentColor
                    )
                    Text(
                        text = equippedWeapon.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "${equippedWeapon.physicsType.displayName} • ${equippedWeapon.recoilPattern.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Open Armory",
                    tint = TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            WeaponSilhouetteCanvas(
                weapon = equippedWeapon,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GunmetalDark)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MainMiniStatChip("DMG", "${equippedWeapon.damageAt(weaponLevels.damageLevel).toInt()}", Modifier.weight(1f))
                MainMiniStatChip("CAD", "${"%.2f".format(equippedWeapon.fireIntervalSecAt(weaponLevels.fireRateLevel))}s", Modifier.weight(1f))
                MainMiniStatChip("MAG", "${equippedWeapon.magSizeAt(weaponLevels.magSizeLevel)}", Modifier.weight(1f))
                MainMiniStatChip("RLD", "${"%.2f".format(equippedWeapon.reloadSecAt(weaponLevels.reloadSpeedLevel))}s", Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MainPilotSummaryCard(
    profile: GameProfileSnapshot,
    onOpenPilot: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onOpenPilot)
            .testTag("menu_pilot_card"),
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PILOT UPGRADES (${PlayerStatType.entries.size} SLOTS)",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Text(
                    text = "UPGRADE →",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MainPilotMiniBadge(
                    icon = Icons.Filled.Favorite,
                    label = "Health & Armor",
                    value = "${profile.playerStats.maxHealth.toInt()} HP • -${(profile.playerStats.armorReduction * 100).toInt()}%",
                    color = HealthGreen,
                    modifier = Modifier.weight(1f)
                )
                MainPilotMiniBadge(
                    icon = Icons.Filled.AutoAwesome,
                    label = "Drive & Crit",
                    value = "${(profile.playerStats.critChance * 100).toInt()}% • +${((profile.playerStats.globalDamageMultiplier - 1f) * 100).toInt()}%",
                    color = PlasmaViolet,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MainPilotMiniBadge(
                    icon = Icons.Filled.Bolt,
                    label = "Evasion",
                    value = "${"%.1f".format(profile.playerStats.evasionChance * 100)}% dodge",
                    color = StaminaSky,
                    modifier = Modifier.weight(1f)
                )
                MainPilotMiniBadge(
                    icon = Icons.Filled.RocketLaunch,
                    label = "Loot Bonus",
                    value = "+${((profile.playerStats.lootBonusMultiplier - 1f) * 100).toInt()}% • CD -${(profile.playerStats.cooldownReduction * 100).toInt()}%",
                    color = WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MainMiniStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(GunmetalElevated)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
    }
}

@Composable
private fun MainPilotMiniBadge(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GunmetalElevated)
            .padding(10.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
