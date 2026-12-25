import SwiftUI

struct MainMenuScreen: View {
    @ObservedObject var store: GameStore

    var body: some View {
        let equipped = WeaponCatalog.byId(store.selectedWeaponId)
        let weaponLevels = store.levels(for: equipped.id)
        let unlockedCount = store.stageProgress.values.filter(\.unlocked).count
        let completedCount = store.completedStagesCount
        let nextStage = StageCatalog.stages.last { store.stageProgress[$0.id]?.unlocked == true } ?? StageCatalog.stages[0]
        let isFirstClear = store.stageProgress[nextStage.id]?.completed != true
        let canClaimDaily = DailyRewardCatalog.canClaimToday(lastClaimEpochSec: store.lastDailyRewardEpochSec)
        let nextDailyDay = DailyRewardCatalog.nextClaimDay(store.dailyRewardDay)
        let completedCycle = DailyRewardCatalog.completedInCurrentCycle(store.dailyRewardDay)
        let lastClaimedDay = DailyRewardCatalog.lastClaimedDayInCycle(store.dailyRewardDay)

        VStack(spacing: 0) {
            CurrencyHeaderBar(
                title: "MAIN MENU",
                subtitle: "\(store.playerIdentity.displayName) (\(store.playerIdentity.fullTag)) • Sector \(unlockedCount)/\(StageCatalog.stages.count)",
                coins: store.coins,
                gems: store.gems,
                isAudioEnabled: store.isAudioEnabled,
                onToggleAudio: { store.isAudioEnabled.toggle() },
                isCloudSaveActive: store.isCloudSaveEnabled,
                onOpenSettings: { store.showSettingsDialog = true },
                onOpenShop: { cat in store.openShop(category: cat, returnTab: .mainMenu) }
            )

            ScrollView {
                VStack(spacing: 14) {
                    // Hero Deploy Banner
                    ZStack(alignment: .bottomLeading) {
                        LinearGradient(
                            colors: [nextStage.themeColor.opacity(0.28), .gunmetalSurface, .voidBlack.opacity(0.95)],
                            startPoint: .topTrailing,
                            endPoint: .bottomLeading
                        )
                        VStack(alignment: .leading, spacing: 10) {
                            HStack {
                                Text("\(nextStage.code) READY")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(nextStage.themeColor)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 4)
                                    .tacticalCard(cornerRadius: 8, fill: nextStage.themeColor.opacity(0.18), border: nextStage.themeColor.opacity(0.6))
                                Spacer()
                                Text("\(completedCount)/\(StageCatalog.stages.count) CLEARED")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(Color.textSecondary)
                            }
                            Spacer()
                            HStack(alignment: .bottom, spacing: 10) {
                                VStack(alignment: .leading, spacing: 3) {
                                    Text(nextStage.chapter)
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(nextStage.themeColor)
                                    Text(nextStage.title)
                                        .font(NeonFont.headlineSmall)
                                        .foregroundStyle(Color.textPrimary)
                                    Text(nextStage.loreBriefing)
                                        .font(NeonFont.bodySmall)
                                        .foregroundStyle(Color.textSecondary)
                                        .lineLimit(2)
                                    let gemBonus = isFirstClear ? nextStage.firstClearGemReward : nextStage.repeatGemReward
                                    Text("+\(nextStage.coinReward) Coins  •  +\(gemBonus) Gems")
                                        .font(NeonFont.labelMedium)
                                        .foregroundStyle(Color.coinGold)
                                }
                                Spacer(minLength: 4)
                                PrimaryNeonButton(title: "DEPLOY", icon: "play.fill") {
                                    store.launchNextUnlockedStage()
                                }
                            }
                        }
                        .padding(16)
                    }
                    .frame(height: 194)
                    .tacticalCard(cornerRadius: 20, fill: .gunmetalSurface, border: .neonCyan.opacity(0.35))

                    // 7-Day Daily Rewards (Resets cleanly back to Day 1 after Day 7)
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            HStack(spacing: 8) {
                                Image(systemName: "gift.fill")
                                    .font(.system(size: 18))
                                    .foregroundStyle(Color.coinGold)
                                VStack(alignment: .leading, spacing: 2) {
                                    Text("7-DAY DAILY REWARDS")
                                        .font(NeonFont.titleSmall)
                                        .foregroundStyle(Color.coinGold)
                                    Text(
                                        canClaimDaily
                                        ? "Day \(nextDailyDay) ready to claim"
                                        : (completedCycle == 0 && store.dailyRewardDay > 0
                                           ? "Day 7 claimed • Reset to Day 1 for tomorrow"
                                           : "Day \(lastClaimedDay) claimed • Return tomorrow")
                                    )
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(Color.textSecondary)
                                }
                            }
                            Spacer()
                            PrimaryNeonButton(
                                title: canClaimDaily ? "CLAIM DAY \(nextDailyDay)" : "CLAIMED",
                                background: .coinGold,
                                disabled: !canClaimDaily
                            ) {
                                store.claimDailyReward()
                            }
                        }

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(DailyRewardCatalog.rewards) { reward in
                                    let claimed = reward.day <= completedCycle
                                    let isNext = canClaimDaily && reward.day == nextDailyDay
                                    VStack(spacing: 4) {
                                        HStack(spacing: 3) {
                                            Text("DAY \(reward.day)")
                                                .font(NeonFont.labelSmall)
                                                .foregroundStyle(isNext ? .coinGold : (claimed ? .gemEmerald : .textSecondary))
                                            if claimed && !isNext {
                                                Image(systemName: "checkmark.circle.fill")
                                                    .font(.system(size: 10))
                                                    .foregroundStyle(Color.gemEmerald)
                                            }
                                        }
                                        Image(systemName: reward.wheelSpins > 0 ? "dice.fill" : (reward.gems > 0 ? "diamond.fill" : "circle.fill"))
                                            .font(.system(size: 14))
                                            .foregroundStyle(reward.wheelSpins > 0 ? .neonCyan : (reward.gems > 0 ? .gemEmerald : .coinGold))
                                        Text(reward.title)
                                            .font(NeonFont.labelSmall)
                                            .foregroundStyle(Color.textPrimary)
                                            .multilineTextAlignment(.center)
                                            .lineLimit(2)
                                    }
                                    .frame(width: 100, height: 74)
                                    .tacticalCard(
                                        cornerRadius: 12,
                                        fill: isNext ? .coinGold.opacity(0.14) : (claimed ? .gemEmerald.opacity(0.10) : .gunmetalDark),
                                        border: isNext ? .coinGold : (claimed ? .gemEmerald.opacity(0.55) : .slateBorder),
                                        borderWidth: isNext ? 1.5 : 1
                                    )
                                }
                            }
                        }
                    }
                    .padding(14)
                    .tacticalCard(cornerRadius: 18, fill: .gunmetalSurface, border: canClaimDaily ? .coinGold.opacity(0.75) : .slateBorder, borderWidth: 1.2)

                    // Quick Action Row: Pilot, Missions, Shop (NO Achievements)
                    HStack(spacing: 10) {
                        QuickActionCard(icon: "person.fill", title: "Pilot", subtitle: "\(PlayerStatType.allCases.count) Upgrade Slots", accent: .neonCyan) {
                            store.selectTab(.pilot)
                        }
                        QuickActionCard(icon: "flag.fill", title: "Missions", subtitle: "\(StageCatalog.stages.count) Story Stages", accent: .plasmaViolet) {
                            store.selectTab(.missions)
                        }
                        QuickActionCard(icon: "storefront.fill", title: "Shop", subtitle: store.adStatusLabel, accent: .coinGold) {
                            store.openShop(category: .goldCoins, returnTab: .mainMenu)
                        }
                    }

                    // Equipped Weapon Showcase
                    Button { store.selectTab(.armory) } label: {
                        VStack(alignment: .leading, spacing: 10) {
                            HStack {
                                VStack(alignment: .leading, spacing: 2) {
                                    Text("EQUIPPED \(equipped.category.rawValue.uppercased()) • Lv \(weaponLevels.totalLevel)/\(WeaponUpgradeLevels.maxTotalLevel)")
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(equipped.accent)
                                    Text(equipped.name)
                                        .font(NeonFont.titleLarge)
                                        .foregroundStyle(Color.textPrimary)
                                    Text("\(equipped.physicsName) • \(equipped.recoilPatternName)")
                                        .font(NeonFont.bodySmall)
                                        .foregroundStyle(Color.textSecondary)
                                }
                                Spacer()
                                Image(systemName: "arrow.right")
                                    .foregroundStyle(Color.textSecondary)
                            }
                            WeaponSilhouetteView(weapon: equipped)
                                .frame(height: 82)
                                .tacticalCard(cornerRadius: 12, fill: .gunmetalDark, border: .slateBorder.opacity(0.6))
                            HStack(spacing: 8) {
                                MiniStatChip(label: "DMG", value: "\(Int(equipped.damage(level: weaponLevels.level(for: .damage))))")
                                MiniStatChip(label: "CAD", value: String(format: "%.2fs", equipped.fireInterval(level: weaponLevels.level(for: .fireRate))))
                                MiniStatChip(label: "MAG", value: "\(equipped.magSize(level: weaponLevels.level(for: .magSize)))")
                                MiniStatChip(label: "RLD", value: String(format: "%.2fs", equipped.reloadSec(level: weaponLevels.level(for: .reloadSpeed))))
                            }
                        }
                        .padding(16)
                        .tacticalCard(cornerRadius: 18, fill: .gunmetalSurface, border: equipped.accent.opacity(0.4))
                    }
                    .buttonStyle(.plain)

                    // Pilot Summary Card
                    Button { store.selectTab(.pilot) } label: {
                        VStack(alignment: .leading, spacing: 10) {
                            HStack {
                                Text("PILOT UPGRADES (\(PlayerStatType.allCases.count) SLOTS)")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(Color.textSecondary)
                                Spacer()
                                Text("UPGRADE →")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(Color.neonCyan)
                            }
                            HStack(spacing: 8) {
                                PilotBadge(icon: "heart.fill", label: "Health & Armor", value: "\(Int(store.playerStats.maxHealth)) HP • -\(Int(store.playerStats.armorReduction * 100))%", color: .healthGreen)
                                PilotBadge(icon: "sparkles", label: "Drive & Crit", value: "x\(store.playerStats.driveCharges) • \(Int(store.playerStats.critChance * 100))%", color: .plasmaViolet)
                            }
                            HStack(spacing: 8) {
                                PilotBadge(icon: "bolt.fill", label: "Evasion", value: String(format: "%.1f%% dodge", store.playerStats.evasionChance * 100), color: .staminaSky)
                                PilotBadge(icon: "shippingbox.fill", label: "Loot Bonus", value: "+\(Int((store.playerStats.lootBonusMultiplier - 1) * 100))%", color: .warningAmber)
                            }
                        }
                        .padding(16)
                        .tacticalCard(cornerRadius: 18, fill: .gunmetalSurface, border: .slateBorder)
                    }
                    .buttonStyle(.plain)

                    // Fortune Wheel & Armory Shortcuts
                    HStack(spacing: 12) {
                        QuickActionCard(
                            icon: "dice.fill",
                            title: store.fortuneWheelSpins > 0 ? "Fortune Wheel (\(store.fortuneWheelSpins))" : "Fortune Wheel",
                            subtitle: "Spin for Bonus Spins, Gems & Coins",
                            accent: .neonCyan
                        ) {
                            store.openShop(category: .miscellaneous, showWheel: true, returnTab: .mainMenu)
                        }
                        QuickActionCard(
                            icon: "diamond.fill",
                            title: "\(WeaponCatalog.weapons.count)-Gun Armory",
                            subtitle: "11 Slots • Special Apex Weapons",
                            accent: .gemEmerald
                        ) {
                            store.selectTab(.armory)
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 24)
            }
        }
    }
}

private struct MiniStatChip: View {
    let label: String
    let value: String

    var body: some View {
        VStack(spacing: 2) {
            Text(label).font(NeonFont.labelSmall).foregroundStyle(Color.textSecondary)
            Text(value).font(NeonFont.labelLarge).foregroundStyle(Color.textPrimary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 8)
        .tacticalCard(cornerRadius: 10, fill: .gunmetalElevated, border: .clear)
    }
}

private struct PilotBadge: View {
    let icon: String
    let label: String
    let value: String
    let color: Color

    var body: some View {
        VStack(alignment: .leading, spacing: 5) {
            Image(systemName: icon).foregroundStyle(color).font(.system(size: 16))
            Text(label).font(NeonFont.bodySmall).foregroundStyle(Color.textSecondary)
            Text(value).font(NeonFont.labelLarge).foregroundStyle(Color.textPrimary).lineLimit(1)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(10)
        .tacticalCard(cornerRadius: 12, fill: .gunmetalElevated, border: .clear)
    }
}
