import SwiftUI

struct ArmoryScreen: View {
    @ObservedObject var store: GameStore
    @State private var selectedCategory: WeaponCategory? = nil

    private var filteredWeapons: [WeaponSpec] {
        guard let selectedCategory else { return WeaponCatalog.weapons }
        return WeaponCatalog.weapons.filter { $0.category == selectedCategory }
    }

    var body: some View {
        let weapon = WeaponCatalog.byId(store.inspectedWeaponId)
        let levels = store.levels(for: weapon.id)
        let isEquipped = store.selectedWeaponId == weapon.id

        VStack(spacing: 0) {
            CurrencyHeaderBar(
                title: "WEAPONS & UPGRADES",
                subtitle: "\(WeaponCatalog.weapons.count) Firearms • Tactical Arsenal",
                coins: store.coins,
                gems: store.gems,
                onOpenShop: { cat in store.openShop(category: cat, returnTab: .armory) }
            )

            ScrollView {
                VStack(spacing: 12) {
                    // Category Filter Chips
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            FilterChipButton(title: "All", selected: selectedCategory == nil, color: .neonCyan) {
                                selectedCategory = nil
                            }
                            ForEach(WeaponCategory.allCases) { cat in
                                FilterChipButton(title: cat.rawValue, selected: selectedCategory == cat, color: .neonCyan) {
                                    selectedCategory = cat
                                    if let first = WeaponCatalog.weapons.first(where: { $0.category == cat }) {
                                        store.inspectedWeaponId = first.id
                                    }
                                }
                            }
                        }
                        .padding(.horizontal, 16)
                    }

                    // Horizontal Weapon Selector Strip
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 10) {
                            ForEach(filteredWeapons) { item in
                                let itemLevels = store.levels(for: item.id)
                                let isSelected = item.id == weapon.id
                                let itemEquipped = item.id == store.selectedWeaponId
                                Button {
                                    store.inspectedWeaponId = item.id
                                } label: {
                                    VStack(alignment: .leading, spacing: 6) {
                                        HStack {
                                            Text(item.category.rawValue.uppercased())
                                                .font(NeonFont.labelSmall)
                                                .foregroundStyle(item.tier.color)
                                            Spacer()
                                            if itemEquipped {
                                                Image(systemName: "checkmark.circle.fill")
                                                    .font(.system(size: 12))
                                                    .foregroundStyle(Color.gemEmerald)
                                            } else if !itemLevels.unlocked {
                                                Image(systemName: "lock.fill")
                                                    .font(.system(size: 11))
                                                    .foregroundStyle(Color.textMuted)
                                            }
                                        }
                                        WeaponSilhouetteView(weapon: item)
                                            .frame(height: 44)
                                        Text(item.name)
                                            .font(NeonFont.titleSmall)
                                            .foregroundStyle(Color.textPrimary)
                                            .lineLimit(1)
                                        Text(itemLevels.unlocked ? "Lv \(itemLevels.totalLevel)/\(WeaponUpgradeLevels.maxTotalLevel)" : (item.isRealMoneyWeapon ? "Store Pack" : "\(item.unlockCost) \(item.unlockCurrency.rawValue)"))
                                            .font(NeonFont.labelSmall)
                                            .foregroundStyle(itemLevels.unlocked ? Color.textSecondary : Color.coinGold)
                                    }
                                    .frame(width: 146)
                                    .padding(10)
                                    .tacticalCard(
                                        cornerRadius: 14,
                                        fill: isSelected ? item.accent.opacity(0.14) : .gunmetalSurface,
                                        border: isSelected ? item.accent : .slateBorder,
                                        borderWidth: isSelected ? 1.5 : 1
                                    )
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(.horizontal, 16)
                    }

                    // Selected Weapon Showcase Card
                    VStack(alignment: .leading, spacing: 12) {
                        HStack {
                            HStack(spacing: 6) {
                                Text(weapon.tier.rawValue.uppercased())
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(weapon.tier.color)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 3)
                                    .tacticalCard(cornerRadius: 6, fill: weapon.tier.color.opacity(0.18), border: .clear)
                                Text(weapon.category.rawValue.uppercased())
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(weapon.accent)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 3)
                                    .tacticalCard(cornerRadius: 6, fill: .gunmetalDark, border: .slateBorder)
                            }
                            Spacer()
                            Text(levels.isFullyUpgraded ? "MAXED \(WeaponUpgradeLevels.maxTotalLevel)" : "Lv \(levels.totalLevel)/\(WeaponUpgradeLevels.maxTotalLevel)")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.textSecondary)
                        }

                        HStack(spacing: 12) {
                            WeaponSilhouetteView(weapon: weapon)
                                .frame(height: 92)
                                .tacticalCard(cornerRadius: 14, fill: .gunmetalDark, border: .slateBorder.opacity(0.6))
                            VStack(spacing: 4) {
                                RecoilPatternView(color: weapon.accent)
                                    .frame(width: 68, height: 68)
                                    .tacticalCard(cornerRadius: 12, fill: .gunmetalDark, border: .slateBorder.opacity(0.6))
                                Text("RECOIL")
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(Color.textMuted)
                            }
                        }

                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(weapon.name)
                                    .font(NeonFont.headlineSmall)
                                    .foregroundStyle(Color.textPrimary)
                                Text("\(weapon.physicsName) • \(weapon.recoilPatternName)")
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                            }
                            Spacer()
                            if levels.unlocked {
                                PrimaryNeonButton(
                                    title: isEquipped ? "EQUIPPED" : "EQUIP",
                                    icon: isEquipped ? "checkmark" : "bolt.fill",
                                    background: isEquipped ? .gunmetalElevated : .neonCyan,
                                    foreground: isEquipped ? .gemEmerald : .voidBlack,
                                    disabled: isEquipped
                                ) {
                                    store.selectedWeaponId = weapon.id
                                    store.showBanner("Equipped \(weapon.name)")
                                }
                            } else if weapon.isRealMoneyWeapon {
                                PrimaryNeonButton(title: "OPEN SHOP", icon: "cart.fill", background: .plasmaViolet, foreground: .textPrimary) {
                                    store.openShop(category: .specialWeapons, returnTab: .armory)
                                }
                            } else {
                                PrimaryNeonButton(
                                    title: "UNLOCK \(weapon.unlockCost) \(weapon.unlockCurrency == .coins ? "C" : "G")",
                                    icon: "lock.open.fill",
                                    background: weapon.unlockCurrency == .coins ? .coinGold : .gemEmerald
                                ) {
                                    store.unlockWeapon(weapon)
                                }
                            }
                        }

                        // Per-weapon Skins Strip
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                ForEach(SkinCatalog.gunSkins) { skin in
                                    let activeSkinId = store.selectedGunSkinByWeapon[weapon.id] ?? "default"
                                    let key = "\(weapon.id)::\(skin.id)"
                                    let unlocked = skin.cost == 0 || store.unlockedGunSkinKeys.contains(key)
                                    Button {
                                        store.selectOrUnlockGunSkin(weaponId: weapon.id, skin: skin)
                                    } label: {
                                        HStack(spacing: 6) {
                                            Circle().fill(skin.primaryColor).frame(width: 12, height: 12)
                                            Text(unlocked ? skin.name : "\(skin.name) • \(skin.cost)\(skin.currency == .coins ? "C" : "G")")
                                                .font(NeonFont.labelSmall)
                                                .foregroundStyle(activeSkinId == skin.id ? Color.neonCyan : Color.textSecondary)
                                        }
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 6)
                                        .tacticalCard(
                                            cornerRadius: 10,
                                            fill: activeSkinId == skin.id ? skin.primaryColor.opacity(0.16) : .gunmetalDark,
                                            border: activeSkinId == skin.id ? skin.primaryColor : .slateBorder
                                        )
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                    }
                    .padding(16)
                    .tacticalCard(cornerRadius: 20, fill: .gunmetalSurface, border: weapon.accent.opacity(0.5))
                    .padding(.horizontal, 16)

                    // 11 Weapon Stat Upgrade Rows (5-Coins Lv 1->6 / 5-Gems Lv 6->11)
                    if levels.unlocked {
                        VStack(spacing: 8) {
                            ForEach(WeaponStatType.allCases) { stat in
                                let lvl = levels.level(for: stat)
                                let cost = weapon.upgradeCost(level: lvl)
                                HStack(spacing: 12) {
                                    VStack(alignment: .leading, spacing: 6) {
                                        HStack {
                                            Text(stat.rawValue)
                                                .font(NeonFont.titleSmall)
                                                .foregroundStyle(Color.textPrimary)
                                            Spacer()
                                            Text("Lv \(lvl)/\(WeaponUpgradeLevels.maxStatLevel)")
                                                .font(NeonFont.labelSmall)
                                                .foregroundStyle(lvl > 5 ? Color.gemEmerald : Color.neonCyan)
                                        }
                                        SegmentedLevelBar(level: lvl, maxLevel: WeaponUpgradeLevels.maxStatLevel, activeColor: weapon.accent)
                                    }
                                    if lvl >= WeaponUpgradeLevels.maxStatLevel {
                                        Text("MAX")
                                            .font(NeonFont.labelMedium)
                                            .foregroundStyle(Color.gemEmerald)
                                            .frame(width: 78)
                                    } else {
                                        PrimaryNeonButton(
                                            title: "\(cost.amount) \(cost.currency == .coins ? "C" : "G")",
                                            background: cost.currency == .coins ? .coinGold : .gemEmerald
                                        ) {
                                            store.upgradeWeaponStat(weapon: weapon, stat: stat)
                                        }
                                        .frame(width: 90)
                                    }
                                }
                                .padding(12)
                                .tacticalCard(cornerRadius: 14, fill: .gunmetalSurface, border: .slateBorder)
                            }
                        }
                        .padding(.horizontal, 16)
                    }
                }
                .padding(.bottom, 28)
            }
        }
    }
}

struct FilterChipButton: View {
    let title: String
    let selected: Bool
    let color: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(NeonFont.labelMedium)
                .foregroundStyle(selected ? color : Color.textSecondary)
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .tacticalCard(cornerRadius: 10, fill: selected ? color.opacity(0.2) : .gunmetalSurface, border: selected ? color : .slateBorder)
        }
        .buttonStyle(.plain)
    }
}
