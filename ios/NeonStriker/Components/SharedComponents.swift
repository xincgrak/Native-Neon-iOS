import SwiftUI

struct CurrencyHeaderBar: View {
    let title: String
    let subtitle: String
    let coins: Int
    let gems: Int
    var isAudioEnabled: Bool? = nil
    var onToggleAudio: (() -> Void)? = nil
    var isCloudSaveActive: Bool = false
    var onOpenSettings: (() -> Void)? = nil
    var onOpenShop: ((ShopCategory) -> Void)? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(alignment: .center, spacing: 8) {
                VStack(alignment: .leading, spacing: 2) {
                    HStack(spacing: 6) {
                        Text(title)
                            .font(NeonFont.titleLarge)
                            .foregroundStyle(Color.textPrimary)
                        if isCloudSaveActive {
                            Image(systemName: "checkmark.icloud.fill")
                                .font(.system(size: 14))
                                .foregroundStyle(Color.gemEmerald)
                        }
                    }
                    Text(subtitle)
                        .font(NeonFont.bodySmall)
                        .foregroundStyle(Color.textSecondary)
                        .lineLimit(1)
                }
                Spacer()
                if let audioOn = isAudioEnabled, let toggle = onToggleAudio {
                    Button(action: toggle) {
                        Image(systemName: audioOn ? "speaker.wave.2.fill" : "speaker.slash.fill")
                            .font(.system(size: 15))
                            .foregroundStyle(audioOn ? Color.neonCyan : Color.textMuted)
                            .frame(width: 40, height: 40)
                            .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                    }
                }
                if let openSettings = onOpenSettings {
                    Button(action: openSettings) {
                        Image(systemName: "gearshape.fill")
                            .font(.system(size: 15))
                            .foregroundStyle(Color.textPrimary)
                            .frame(width: 40, height: 40)
                            .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                    }
                }
            }

            CurrencyPillsRow(coins: coins, gems: gems, onOpenShop: onOpenShop)
        }
        .padding(.horizontal, 16)
        .padding(.top, 12)
        .padding(.bottom, 10)
    }
}

struct CurrencyPillsRow: View {
    let coins: Int
    let gems: Int
    var onOpenShop: ((ShopCategory) -> Void)? = nil

    var body: some View {
        HStack(spacing: 10) {
            Button {
                onOpenShop?(.goldCoins)
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "circle.fill")
                        .font(.system(size: 10))
                        .foregroundStyle(Color.coinGold)
                        .overlay(
                            Image(systemName: "star.fill")
                                .font(.system(size: 5))
                                .foregroundStyle(Color.coinGoldDark)
                        )
                    Text("\(coins.formatted())")
                        .font(NeonFont.labelLarge)
                        .foregroundStyle(Color.coinGold)
                    if onOpenShop != nil {
                        Image(systemName: "plus.circle.fill")
                            .font(.system(size: 13))
                            .foregroundStyle(Color.coinGold.opacity(0.8))
                    }
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .tacticalCard(cornerRadius: 12, fill: .coinGold.opacity(0.12), border: .coinGold.opacity(0.45))
            }
            .buttonStyle(.plain)

            Button {
                onOpenShop?(.gems)
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "diamond.fill")
                        .font(.system(size: 11))
                        .foregroundStyle(Color.gemEmerald)
                    Text("\(gems.formatted())")
                        .font(NeonFont.labelLarge)
                        .foregroundStyle(Color.gemEmerald)
                    if onOpenShop != nil {
                        Image(systemName: "plus.circle.fill")
                            .font(.system(size: 13))
                            .foregroundStyle(Color.gemEmerald.opacity(0.8))
                    }
                }
                .padding(.horizontal, 12)
                .padding(.vertical, 7)
                .tacticalCard(cornerRadius: 12, fill: .gemEmerald.opacity(0.12), border: .gemEmerald.opacity(0.45))
            }
            .buttonStyle(.plain)

            Spacer()
        }
    }
}

struct SegmentedLevelBar: View {
    let level: Int
    let maxLevel: Int
    var activeColor: Color = .neonCyan
    var gemTierStart: Int = 6 // Lv 1->6 Coins, Lv 6->11 Gems

    var body: some View {
        let totalSegments = max(1, maxLevel - 1)
        HStack(spacing: 3) {
            ForEach(0..<totalSegments, id: \.self) { index in
                let filled = index < (level - 1)
                let color: Color = index >= (gemTierStart - 1) ? .gemEmerald : activeColor
                RoundedRectangle(cornerRadius: 2)
                    .fill(filled ? color : Color.gunmetalDark)
                    .frame(height: 6)
            }
        }
    }
}

struct WeaponSilhouetteView: View {
    let weapon: WeaponSpec
    var accentOverride: Color? = nil

    var body: some View {
        let color = accentOverride ?? weapon.accent
        Canvas { ctx, size in
            let w = size.width
            let h = size.height
            let cy = h * 0.48

            // Glow halo
            let halo = Path(ellipseIn: CGRect(x: w * 0.14, y: h * 0.15, width: w * 0.72, height: h * 0.7))
            ctx.fill(halo, with: .radialGradient(
                Gradient(colors: [color.opacity(0.28), .clear]),
                center: CGPoint(x: w * 0.5, y: h * 0.5),
                startRadius: 4,
                endRadius: w * 0.36
            ))

            // Weapon body silhouette tailored by category
            var body = Path()
            switch weapon.category {
            case .pistol:
                body.addRoundedRect(in: CGRect(x: w * 0.34, y: cy - 10, width: w * 0.34, height: 14), cornerSize: .init(width: 4, height: 4))
                body.addRoundedRect(in: CGRect(x: w * 0.35, y: cy + 2, width: w * 0.11, height: 22), cornerSize: .init(width: 3, height: 3))
            case .smg:
                body.addRoundedRect(in: CGRect(x: w * 0.25, y: cy - 11, width: w * 0.44, height: 16), cornerSize: .init(width: 4, height: 4))
                body.addRoundedRect(in: CGRect(x: w * 0.46, y: cy + 4, width: w * 0.09, height: 20), cornerSize: .init(width: 2, height: 2))
                body.addRoundedRect(in: CGRect(x: w * 0.28, y: cy + 3, width: w * 0.09, height: 16), cornerSize: .init(width: 2, height: 2))
            case .mg:
                body.addRoundedRect(in: CGRect(x: w * 0.15, y: cy - 13, width: w * 0.62, height: 18), cornerSize: .init(width: 4, height: 4))
                body.addRoundedRect(in: CGRect(x: w * 0.42, y: cy + 5, width: w * 0.15, height: 18), cornerSize: .init(width: 3, height: 3))
                body.addRect(CGRect(x: w * 0.77, y: cy - 7, width: w * 0.10, height: 6))
            case .shotgun:
                body.addRoundedRect(in: CGRect(x: w * 0.16, y: cy - 9, width: w * 0.62, height: 13), cornerSize: .init(width: 3, height: 3))
                body.addRoundedRect(in: CGRect(x: w * 0.42, y: cy + 4, width: w * 0.20, height: 9), cornerSize: .init(width: 2, height: 2))
                body.addRoundedRect(in: CGRect(x: w * 0.10, y: cy - 4, width: w * 0.16, height: 16), cornerSize: .init(width: 3, height: 3))
            case .rifle:
                body.addRoundedRect(in: CGRect(x: w * 0.14, y: cy - 10, width: w * 0.56, height: 15), cornerSize: .init(width: 4, height: 4))
                body.addRect(CGRect(x: w * 0.70, y: cy - 6, width: w * 0.16, height: 6))
                body.addRoundedRect(in: CGRect(x: w * 0.44, y: cy + 5, width: w * 0.08, height: 18), cornerSize: .init(width: 2, height: 2))
            case .sniper:
                body.addRoundedRect(in: CGRect(x: w * 0.12, y: cy - 8, width: w * 0.44, height: 13), cornerSize: .init(width: 3, height: 3))
                body.addRect(CGRect(x: w * 0.56, y: cy - 4, width: w * 0.34, height: 5))
                body.addRoundedRect(in: CGRect(x: w * 0.34, y: cy - 18, width: w * 0.18, height: 8), cornerSize: .init(width: 2, height: 2))
            }
            ctx.fill(body, with: .color(color.opacity(0.85)))
            ctx.stroke(body, with: .color(.white.opacity(0.45)), lineWidth: 1.2)

            // Energy rail line
            var rail = Path()
            rail.move(to: CGPoint(x: w * 0.22, y: cy - 3))
            rail.addLine(to: CGPoint(x: w * 0.78, y: cy - 3))
            ctx.stroke(rail, with: .color(.white.opacity(0.8)), lineWidth: 1.5)
        }
    }
}

struct PlayerAvatarView: View {
    let skin: SkinSpec

    var body: some View {
        ZStack {
            Circle()
                .fill(skin.secondaryColor)
            Circle()
                .strokeBorder(skin.primaryColor, lineWidth: 2)
            RoundedRectangle(cornerRadius: 6)
                .fill(skin.primaryColor.opacity(0.9))
                .frame(width: 18, height: 18)
                .rotationEffect(.degrees(45))
            Circle()
                .fill(Color.voidBlack)
                .frame(width: 7, height: 7)
        }
    }
}

struct RecoilPatternView: View {
    let color: Color

    var body: some View {
        Canvas { ctx, size in
            let w = size.width
            let h = size.height
            let points: [CGPoint] = [
                CGPoint(x: w * 0.5, y: h * 0.85),
                CGPoint(x: w * 0.48, y: h * 0.72),
                CGPoint(x: w * 0.53, y: h * 0.58),
                CGPoint(x: w * 0.46, y: h * 0.44),
                CGPoint(x: w * 0.55, y: h * 0.30),
                CGPoint(x: w * 0.50, y: h * 0.16)
            ]
            var line = Path()
            line.addLines(points)
            ctx.stroke(line, with: .color(color.opacity(0.45)), lineWidth: 1.5)
            for (idx, pt) in points.enumerated() {
                let r: CGFloat = idx == 0 ? 4 : 2.8
                let dot = Path(ellipseIn: CGRect(x: pt.x - r, y: pt.y - r, width: r * 2, height: r * 2))
                ctx.fill(dot, with: .color(idx == points.count - 1 ? .white : color))
            }
        }
    }
}

struct QuickActionCard: View {
    let icon: String
    let title: String
    let subtitle: String
    let accent: Color
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 6) {
                Image(systemName: icon)
                    .font(.system(size: 19, weight: .semibold))
                    .foregroundStyle(accent)
                Text(title)
                    .font(NeonFont.titleSmall)
                    .foregroundStyle(Color.textPrimary)
                    .lineLimit(1)
                Text(subtitle)
                    .font(NeonFont.bodySmall)
                    .foregroundStyle(Color.textSecondary)
                    .lineLimit(2)
                    .multilineTextAlignment(.leading)
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(12)
            .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: accent.opacity(0.4))
        }
        .buttonStyle(.plain)
    }
}

struct PrimaryNeonButton: View {
    let title: String
    var icon: String? = nil
    var background: Color = .neonCyan
    var foreground: Color = .voidBlack
    var disabled: Bool = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 6) {
                if let icon {
                    Image(systemName: icon)
                        .font(.system(size: 13, weight: .bold))
                }
                Text(title)
                    .font(NeonFont.labelLarge)
            }
            .foregroundStyle(disabled ? Color.textMuted : foreground)
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(disabled ? Color.gunmetalElevated : background)
            )
        }
        .disabled(disabled)
        .buttonStyle(.plain)
    }
}
