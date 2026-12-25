import SwiftUI

struct ShopScreen: View {
    @ObservedObject var store: GameStore
    let selectedCategory: ShopCategory

    var body: some View {
        VStack(spacing: 0) {
            // Header
            VStack(spacing: 10) {
                HStack(spacing: 10) {
                    Button {
                        store.closeShop()
                    } label: {
                        Image(systemName: "arrow.left")
                            .foregroundStyle(Color.neonCyan)
                            .frame(width: 42, height: 42)
                            .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                    }
                    VStack(alignment: .leading, spacing: 2) {
                        Text("SUPPLY EXCHANGE")
                            .font(NeonFont.titleLarge)
                            .foregroundStyle(Color.textPrimary)
                        Text("Coins • Gems • Special Weapons • Fortune Wheel")
                            .font(NeonFont.bodySmall)
                            .foregroundStyle(Color.textSecondary)
                            .lineLimit(1)
                    }
                    Spacer()
                    Button {
                        store.restorePurchases()
                    } label: {
                        HStack(spacing: 4) {
                            Image(systemName: "arrow.counterclockwise")
                            Text("RESTORE")
                        }
                        .font(NeonFont.labelMedium)
                        .foregroundStyle(Color.neonCyan)
                        .padding(.horizontal, 10)
                        .padding(.vertical, 9)
                        .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .neonCyan.opacity(0.6))
                    }
                    .disabled(store.isStoreBusy)
                }

                CurrencyPillsRow(coins: store.coins, gems: store.gems)
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 10)

            ScrollView {
                VStack(spacing: 12) {
                    // StoreKit 2 & Ad Status Card
                    HStack {
                        HStack(spacing: 8) {
                            Circle()
                                .fill(Color.gemEmerald)
                                .frame(width: 8, height: 8)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(store.storeStatusMessage)
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(Color.textPrimary)
                                Text(store.permanentNoAds ? "Permanent No Ads Active" : "Apple In-App Purchase (StoreKit 2 & Apple Pay)")
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                            }
                        }
                        Spacer()
                    }
                    .padding(12)
                    .tacticalCard(cornerRadius: 14, fill: .gunmetalSurface, border: .slateBorder)

                    // Fortune Wheel Promo Card
                    Button { store.openFortuneWheel() } label: {
                        HStack {
                            Image(systemName: "dice.fill")
                                .font(.system(size: 24))
                                .foregroundStyle(Color.coinGold)
                            VStack(alignment: .leading, spacing: 2) {
                                Text("FORTUNE WHEEL • \(store.fortuneWheelSpins) SPIN(S)")
                                    .font(NeonFont.titleSmall)
                                    .foregroundStyle(Color.coinGold)
                                Text("Win bonus spins, Gems, and Gold Coins")
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                            }
                            Spacer()
                            Image(systemName: "chevron.right")
                                .foregroundStyle(Color.coinGold)
                        }
                        .padding(14)
                        .tacticalCard(cornerRadius: 16, fill: .coinGold.opacity(0.10), border: .coinGold.opacity(0.55))
                    }
                    .buttonStyle(.plain)

                    // Drive Mode Consumable Card (Shop-Only — 50 Gems, 5.0s duration, 2.5s post-use cooldown)
                    HStack(spacing: 12) {
                        Image(systemName: "bolt.shield.fill")
                            .font(.system(size: 26))
                            .foregroundStyle(Color.plasmaViolet)
                        VStack(alignment: .leading, spacing: 2) {
                            Text("Drive Mode Charge (x\(store.playerStats.driveCharges))")
                                .font(NeonFont.titleSmall)
                                .foregroundStyle(Color.textPrimary)
                            Text("5.0s burst • 2.5s cooldown • Shop exclusive")
                                .font(NeonFont.bodySmall)
                                .foregroundStyle(Color.textSecondary)
                        }
                        Spacer()
                        PrimaryNeonButton(title: "50 GEMS", background: .plasmaViolet, foreground: .textPrimary) {
                            store.buyDriveModeCharge()
                        }
                    }
                    .padding(14)
                    .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: .plasmaViolet.opacity(0.6))

                    // Category Tabs
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(ShopCategory.allCases) { cat in
                                FilterChipButton(
                                    title: cat.title,
                                    selected: selectedCategory == cat,
                                    color: cat == .goldCoins ? .coinGold : (cat == .gems ? .gemEmerald : (cat == .specialWeapons ? .plasmaViolet : .neonCyan))
                                ) {
                                    store.selectShopCategory(cat)
                                }
                            }
                        }
                    }

                    // Products List
                    ForEach(ShopCatalog.products(for: selectedCategory)) { product in
                        let ownedWeapon = product.grantedWeaponId.map { store.levels(for: $0).unlocked } ?? false
                        let ownedNoAds = product.grantsPermanentNoAds && store.permanentNoAds
                        let owned = ownedWeapon || ownedNoAds
                        let priceLabel = store.storePrices[product.productId] ?? product.fallbackPriceLabel

                        HStack(spacing: 12) {
                            Image(systemName: iconForProduct(product))
                                .font(.system(size: 22))
                                .foregroundStyle(colorForProduct(product))
                                .frame(width: 44, height: 44)
                                .tacticalCard(cornerRadius: 12, fill: colorForProduct(product).opacity(0.14), border: colorForProduct(product).opacity(0.45))

                            VStack(alignment: .leading, spacing: 3) {
                                Text(product.name)
                                    .font(NeonFont.titleSmall)
                                    .foregroundStyle(Color.textPrimary)
                                Text(product.benefitSummary)
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                            }
                            Spacer()
                            if owned {
                                Text("OWNED")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(Color.gemEmerald)
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 8)
                                    .tacticalCard(cornerRadius: 10, fill: .gemEmerald.opacity(0.14), border: .gemEmerald.opacity(0.5))
                            } else {
                                PrimaryNeonButton(
                                    title: priceLabel,
                                    icon: product.isRealMoneyIap ? nil : "play.tv.fill",
                                    background: colorForProduct(product),
                                    disabled: store.isStoreBusy
                                ) {
                                    store.purchaseProduct(product)
                                }
                            }
                        }
                        .padding(14)
                        .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: colorForProduct(product).opacity(0.35))
                    }
                }
                .padding(.horizontal, 16)
                .padding(.bottom, 28)
            }
        }
    }

    private func iconForProduct(_ p: ShopProductSpec) -> String {
        if !p.isRealMoneyIap { return "play.rectangle.fill" }
        switch p.category {
        case .goldCoins: return "circle.fill"
        case .gems: return "diamond.fill"
        case .specialWeapons: return "scope"
        case .miscellaneous: return p.grantsPermanentNoAds ? "nosign" : "dice.fill"
        }
    }

    private func colorForProduct(_ p: ShopProductSpec) -> Color {
        switch p.category {
        case .goldCoins: return .coinGold
        case .gems: return .gemEmerald
        case .specialWeapons: return .plasmaViolet
        case .miscellaneous: return .neonCyan
        }
    }
}
