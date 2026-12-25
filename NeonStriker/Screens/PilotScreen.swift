import SwiftUI

struct PilotScreen: View {
    @ObservedObject var store: GameStore

    var body: some View {
        let stats = store.playerStats
        let boostCycle = stats.boostStaminaCost / stats.staminaRecoveryPerSec
        let equippedSkin = SkinCatalog.playerSkins.first { $0.id == store.selectedPlayerSkinId } ?? SkinCatalog.playerSkins[0]

        VStack(spacing: 0) {
            CurrencyHeaderBar(
                title: "PLAYER UPGRADES",
                subtitle: "\(store.playerIdentity.displayName) (@\(store.playerIdentity.username))",
                coins: store.coins,
                gems: store.gems,
                isCloudSaveActive: store.isCloudSaveEnabled,
                onOpenSettings: { store.showSettingsDialog = true },
                onOpenShop: { cat in store.openShop(category: cat, returnTab: .pilot) }
            )

            ScrollView {
                VStack(spacing: 12) {
                    // Operative Combat Vitals Overview
                    VStack(alignment: .leading, spacing: 10) {
                        Text("OPERATIVE COMBAT VITALS & BIO-MODS")
                            .font(NeonFont.labelMedium)
                            .foregroundStyle(Color.neonCyan)
                        Text("Upgrade plating, thrusters, Boost, Nano-Repair regen, and Optic Crit modules. Drive Mode charges are sold exclusively in the Shop.")
                            .font(NeonFont.bodySmall)
                            .foregroundStyle(Color.textSecondary)

                        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible()), GridItem(.flexible())], spacing: 8) {
                            MetricTile(label: "Max HP", value: "\(Int(stats.maxHealth))", color: .healthGreen)
                            MetricTile(label: "Boost Cycle", value: String(format: "%.2fs", boostCycle), color: .staminaSky)
                            MetricTile(label: "Nano Regen", value: String(format: "+%.1f/s", stats.hpRegenPerSec), color: .gemEmerald)
                            MetricTile(label: "Move Speed", value: "\(Int(stats.moveSpeed)) u/s", color: .neonCyan)
                            MetricTile(label: "Drive Mode", value: "x\(stats.driveCharges)", color: stats.driveCharges > 0 ? .plasmaViolet : .textSecondary)
                            MetricTile(label: "Crit Chance", value: "\(Int(stats.critChance * 100))%", color: .coinGold)
                            MetricTile(label: "Armor", value: "-\(Int(stats.armorReduction * 100))%", color: .neonCyan)
                            MetricTile(label: "DMG Bonus", value: "+\(Int((stats.globalDamageMultiplier - 1) * 100))%", color: .warningAmber)
                            MetricTile(label: "Evasion", value: "\(Int(stats.evasionChance * 100))%", color: .plasmaViolet)
                        }

                        // Shortcut to Shop for Drive Mode (Shop-Only consumable)
                        Button {
                            store.openShop(category: .goldCoins, returnTab: .pilot)
                        } label: {
                            HStack {
                                Image(systemName: "bolt.circle.fill")
                                    .foregroundStyle(Color.plasmaViolet)
                                Text("Buy Drive Mode Charges in Shop (50 Gems)")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(Color.textPrimary)
                                Spacer()
                                Image(systemName: "arrow.right")
                                    .foregroundStyle(Color.plasmaViolet)
                            }
                            .padding(10)
                            .tacticalCard(cornerRadius: 12, fill: .plasmaViolet.opacity(0.12), border: .plasmaViolet.opacity(0.5))
                        }
                        .buttonStyle(.plain)
                    }
                    .padding(16)
                    .tacticalCard(cornerRadius: 18, fill: .gunmetalSurface, border: .neonCyan.opacity(0.35))

                    // Player Chassis Skins Wardrobe
                    VStack(alignment: .leading, spacing: 10) {
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text("PLAYER CHASSIS SKINS")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(equippedSkin.primaryColor)
                                Text("Equipped: \(equippedSkin.name) (\(equippedSkin.styleLabel))")
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                            }
                            Spacer()
                            PlayerAvatarView(skin: equippedSkin)
                                .frame(width: 44, height: 44)
                        }

                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 10) {
                                ForEach(SkinCatalog.playerSkins) { skin in
                                    let unlocked = skin.cost == 0 || store.unlockedPlayerSkinIds.contains(skin.id)
                                    let selected = skin.id == store.selectedPlayerSkinId
                                    Button {
                                        store.selectOrUnlockPlayerSkin(skin)
                                    } label: {
                                        VStack(spacing: 6) {
                                            PlayerAvatarView(skin: skin)
                                                .frame(width: 38, height: 38)
                                            Text(skin.name)
                                                .font(NeonFont.labelSmall)
                                                .foregroundStyle(Color.textPrimary)
                                                .lineLimit(1)
                                            Text(selected ? "EQUIPPED" : (unlocked ? "OWNED" : "\(skin.cost) \(skin.currency == .coins ? "C" : "G")"))
                                                .font(NeonFont.labelSmall)
                                                .foregroundStyle(selected ? .neonCyan : (unlocked ? .gemEmerald : .coinGold))
                                        }
                                        .frame(width: 104)
                                        .padding(10)
                                        .tacticalCard(
                                            cornerRadius: 12,
                                            fill: selected ? skin.primaryColor.opacity(0.14) : .gunmetalDark,
                                            border: selected ? skin.primaryColor : .slateBorder
                                        )
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                    }
                    .padding(14)
                    .tacticalCard(cornerRadius: 18, fill: .gunmetalSurface, border: equippedSkin.primaryColor.opacity(0.45))

                    // 12 Upgrade Rows (5-Coins Lv 1->6 / 5-Gems Lv 6->11)
                    ForEach(PlayerStatType.allCases) { stat in
                        let lvl = stats.level(for: stat)
                        let cost = stats.upgradeCost(for: stat)
                        HStack(spacing: 12) {
                            Image(systemName: stat.icon)
                                .font(.system(size: 18))
                                .foregroundStyle(stat.accent)
                                .frame(width: 40, height: 40)
                                .tacticalCard(cornerRadius: 12, fill: stat.accent.opacity(0.14), border: stat.accent.opacity(0.4))

                            VStack(alignment: .leading, spacing: 5) {
                                HStack {
                                    Text(stat.title)
                                        .font(NeonFont.titleSmall)
                                        .foregroundStyle(Color.textPrimary)
                                    Spacer()
                                    Text("Lv \(lvl)/\(PlayerUpgradeState.maxLevel)")
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(lvl > 5 ? .gemEmerald : stat.accent)
                                }
                                Text(stat.description)
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                                    .lineLimit(2)
                                SegmentedLevelBar(level: lvl, maxLevel: PlayerUpgradeState.maxLevel, activeColor: stat.accent)
                            }

                            if lvl >= PlayerUpgradeState.maxLevel {
                                Text("MAX")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(Color.gemEmerald)
                                    .frame(width: 72)
                            } else {
                                PrimaryNeonButton(
                                    title: "\(cost.amount) \(cost.currency == .coins ? "C" : "G")",
                                    background: cost.currency == .coins ? .coinGold : .gemEmerald
                                ) {
                                    store.upgradePlayerStat(stat)
                                }
                            }
                        }
                        .padding(12)
                        .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: .slateBorder)
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 28)
            }
        }
    }
}

private struct MetricTile: View {
    let label: String
    let value: String
    let color: Color

    var body: some View {
        VStack(spacing: 3) {
            Text(label).font(NeonFont.labelSmall).foregroundStyle(Color.textSecondary)
            Text(value).font(NeonFont.labelLarge).foregroundStyle(color).lineLimit(1)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 8)
        .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder.opacity(0.6))
    }
}
