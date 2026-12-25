import SwiftUI

// Exact 1:1 port of Android app/src/main/java/com/example/ui/theme/Color.kt
extension Color {
    init(hex: UInt32, alpha: Double = 1.0) {
        let r = Double((hex >> 16) & 0xFF) / 255.0
        let g = Double((hex >> 8) & 0xFF) / 255.0
        let b = Double(hex & 0xFF) / 255.0
        self.init(.sRGB, red: r, green: g, blue: b, opacity: alpha)
    }

    // Core Tactical Obsidian & Gunmetal Surfaces
    static let voidBlack = Color(hex: 0x090D16)
    static let gunmetalDark = Color(hex: 0x111827)
    static let gunmetalSurface = Color(hex: 0x172033)
    static let gunmetalElevated = Color(hex: 0x1F2B42)
    static let slateBorder = Color(hex: 0x2E3C57)

    // Primary Accents
    static let neonCyan = Color(hex: 0x22D3EE)
    static let neonCyanDim = Color(hex: 0x0E7490)
    static let plasmaViolet = Color(hex: 0xA855F7)
    static let plasmaVioletDim = Color(hex: 0x6B21A8)

    // Currencies & Gameplay Semantic Colors
    static let coinGold = Color(hex: 0xFBBF24)
    static let coinGoldDark = Color(hex: 0x78350F)
    static let gemEmerald = Color(hex: 0x10F4B2)
    static let gemEmeraldDark = Color(hex: 0x064E3B)
    static let diamondIce = Color(hex: 0x93C5FD)
    static let diamondSapphire = Color(hex: 0x3B82F6)
    static let dangerCrimson = Color(hex: 0xEF4444)
    static let healthGreen = Color(hex: 0x22C55E)
    static let staminaSky = Color(hex: 0x38BDF8)
    static let warningAmber = Color(hex: 0xF59E0B)

    // Text Colors
    static let textPrimary = Color(hex: 0xF8FAFC)
    static let textSecondary = Color(hex: 0x94A3B8)
    static let textMuted = Color(hex: 0x64748B)
}

extension ShapeStyle where Self == Color {
    static var voidBlack: Color { .voidBlack }
    static var gunmetalDark: Color { .gunmetalDark }
    static var gunmetalSurface: Color { .gunmetalSurface }
    static var gunmetalElevated: Color { .gunmetalElevated }
    static var slateBorder: Color { .slateBorder }
    static var neonCyan: Color { .neonCyan }
    static var neonCyanDim: Color { .neonCyanDim }
    static var plasmaViolet: Color { .plasmaViolet }
    static var plasmaVioletDim: Color { .plasmaVioletDim }
    static var coinGold: Color { .coinGold }
    static var coinGoldDark: Color { .coinGoldDark }
    static var gemEmerald: Color { .gemEmerald }
    static var gemEmeraldDark: Color { .gemEmeraldDark }
    static var diamondIce: Color { .diamondIce }
    static var diamondSapphire: Color { .diamondSapphire }
    static var dangerCrimson: Color { .dangerCrimson }
    static var healthGreen: Color { .healthGreen }
    static var staminaSky: Color { .staminaSky }
    static var warningAmber: Color { .warningAmber }
    static var textPrimary: Color { .textPrimary }
    static var textSecondary: Color { .textSecondary }
    static var textMuted: Color { .textMuted }
}

// Mirrors NeonStrikerTypography (Space Grotesk -> system rounded/bold, Plus Jakarta -> default, JetBrains Mono -> monospaced)
enum NeonFont {
    static let displaySmall = Font.system(size: 30, weight: .bold, design: .rounded)
    static let headlineMedium = Font.system(size: 24, weight: .bold, design: .rounded)
    static let headlineSmall = Font.system(size: 20, weight: .semibold, design: .rounded)
    static let titleLarge = Font.system(size: 18, weight: .bold, design: .rounded)
    static let titleMedium = Font.system(size: 16, weight: .semibold, design: .default)
    static let titleSmall = Font.system(size: 14, weight: .semibold, design: .default)
    static let bodyLarge = Font.system(size: 15, weight: .regular, design: .default)
    static let bodyMedium = Font.system(size: 13, weight: .regular, design: .default)
    static let bodySmall = Font.system(size: 12, weight: .regular, design: .default)
    static let labelLarge = Font.system(size: 13, weight: .bold, design: .monospaced)
    static let labelMedium = Font.system(size: 11, weight: .medium, design: .monospaced)
    static let labelSmall = Font.system(size: 10, weight: .medium, design: .monospaced)
}

struct TacticalSurfaceModifier: ViewModifier {
    var cornerRadius: CGFloat = 18
    var fill: Color = .gunmetalSurface
    var border: Color = .slateBorder
    var borderWidth: CGFloat = 1

    func body(content: Content) -> some View {
        content
            .background(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(fill)
            )
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .strokeBorder(border, lineWidth: borderWidth)
            )
    }
}

extension View {
    func tacticalCard(
        cornerRadius: CGFloat = 18,
        fill: Color = .gunmetalSurface,
        border: Color = .slateBorder,
        borderWidth: CGFloat = 1
    ) -> some View {
        modifier(TacticalSurfaceModifier(
            cornerRadius: cornerRadius,
            fill: fill,
            border: border,
            borderWidth: borderWidth
        ))
    }
}
