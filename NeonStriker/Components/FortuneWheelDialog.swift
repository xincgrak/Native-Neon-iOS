import SwiftUI

struct FortuneWheelDialog: View {
    @ObservedObject var store: GameStore
    @State private var rotationDeg: Double = 0
    @State private var animating: Bool = false

    var body: some View {
        ZStack {
            Color.black.opacity(0.72)
                .ignoresSafeArea()
                .onTapGesture {
                    if !animating { store.closeFortuneWheel() }
                }

            ScrollView {
                VStack(spacing: 16) {
                    // Header
                    HStack {
                        HStack(spacing: 8) {
                            Image(systemName: "dice.fill")
                                .foregroundStyle(Color.coinGold)
                            VStack(alignment: .leading, spacing: 2) {
                                Text("FORTUNE WHEEL")
                                    .font(NeonFont.titleLarge)
                                    .foregroundStyle(Color.textPrimary)
                                Text("Spins remaining: \(store.fortuneWheelSpins)")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(store.fortuneWheelSpins > 0 ? Color.gemEmerald : Color.textSecondary)
                            }
                        }
                        Spacer()
                        Button {
                            if !animating { store.closeFortuneWheel() }
                        } label: {
                            Image(systemName: "xmark")
                                .foregroundStyle(Color.textSecondary)
                                .frame(width: 36, height: 36)
                                .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                        }
                        .disabled(animating)
                    }

                    // Pointer + 8-Slice Wheel
                    ZStack(alignment: .top) {
                        ZStack {
                            FortuneWheelCanvas(rotationDeg: rotationDeg)
                                .frame(width: 248, height: 248)
                            Circle()
                                .fill(Color.gunmetalDark)
                                .frame(width: 44, height: 44)
                                .overlay(Circle().strokeBorder(Color.neonCyan, lineWidth: 2))
                                .overlay(Image(systemName: "sparkles").foregroundStyle(Color.coinGold))
                        }
                        .padding(.top, 12)

                        TrianglePointer()
                            .fill(Color.coinGold)
                            .frame(width: 22, height: 20)
                            .shadow(color: .coinGold.opacity(0.6), radius: 6)
                    }

                    if let landed = store.lastWheelOutcome, !animating {
                        HStack(spacing: 8) {
                            Image(systemName: landed.isNothing ? "xmark.circle" : "star.fill")
                                .foregroundStyle(landed.color)
                            Text("Last Prize: \(landed.label)")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.textPrimary)
                        }
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .tacticalCard(cornerRadius: 12, fill: landed.color.opacity(0.14), border: landed.color.opacity(0.5))
                    }

                    // Action Buttons
                    HStack(spacing: 10) {
                        PrimaryNeonButton(
                            title: animating ? "SPINNING..." : "SPIN WHEEL",
                            icon: "arrow.triangle.2.circlepath",
                            background: .coinGold,
                            foreground: .voidBlack,
                            disabled: animating || store.fortuneWheelSpins <= 0
                        ) {
                            store.spinFortuneWheel()
                        }
                        .frame(maxWidth: .infinity)

                        Button {
                            store.closeFortuneWheel()
                            store.selectShopCategory(.miscellaneous)
                        } label: {
                            Text("BUY x5")
                                .font(NeonFont.labelLarge)
                                .foregroundStyle(Color.neonCyan)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 10)
                                .tacticalCard(cornerRadius: 12, fill: .gunmetalDark, border: .neonCyan.opacity(0.6))
                        }
                        .disabled(animating)
                    }

                    // Odds Breakdown
                    VStack(alignment: .leading, spacing: 6) {
                        Text("PRIZE ODDS")
                            .font(NeonFont.labelSmall)
                            .foregroundStyle(Color.textSecondary)
                        LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 6) {
                            ForEach(FortuneWheelCatalog.outcomes) { item in
                                HStack(spacing: 6) {
                                    Circle().fill(item.color).frame(width: 8, height: 8)
                                    Text(item.shortValueLabel)
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(Color.textPrimary)
                                    Spacer()
                                    Text(String(format: "%.1f%%", Double(item.weightPermille) / 10.0))
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(Color.textSecondary)
                                }
                                .padding(.horizontal, 8)
                                .padding(.vertical, 5)
                                .tacticalCard(cornerRadius: 8, fill: .gunmetalDark, border: .slateBorder)
                            }
                        }
                    }
                }
                .padding(18)
                .background(
                    RoundedRectangle(cornerRadius: 22, style: .continuous)
                        .fill(Color.gunmetalSurface)
                )
                .overlay(
                    RoundedRectangle(cornerRadius: 22, style: .continuous)
                        .strokeBorder(
                            LinearGradient(colors: [.neonCyan, .plasmaViolet, .coinGold], startPoint: .leading, endPoint: .trailing),
                            lineWidth: 1.5
                        )
                )
                .padding(.horizontal, 18)
            }
            .onChange(of: store.wheelSpinSeq) { _, newSeq in
                guard newSeq > 0, let outcome = store.lastWheelOutcome else { return }
                let idx = Double(outcome.number - 1)
                let sliceDeg = 360.0 / Double(FortuneWheelCatalog.outcomes.count)
                let localCenter = idx * sliceDeg + sliceDeg / 2.0
                let targetMod = (270.0 - localCenter).truncatingRemainder(dividingBy: 360.0)
                let normalizedTarget = targetMod < 0 ? targetMod + 360.0 : targetMod
                let currentMod = rotationDeg.truncatingRemainder(dividingBy: 360.0)
                let normalizedCurrent = currentMod < 0 ? currentMod + 360.0 : currentMod
                var delta = normalizedTarget - normalizedCurrent
                if delta < 0 { delta += 360.0 }
                animating = true
                withAnimation(.timingCurve(0.14, 0.85, 0.24, 1.0, duration: 2.3)) {
                    rotationDeg += 5 * 360.0 + delta
                }
                DispatchQueue.main.asyncAfter(deadline: .now() + 2.35) {
                    animating = false
                    store.onWheelSpinAnimationFinished()
                }
            }
        }
    }
}

private struct FortuneWheelCanvas: View {
    let rotationDeg: Double

    var body: some View {
        Canvas { ctx, size in
            let center = CGPoint(x: size.width / 2, y: size.height / 2)
            let radius = min(size.width, size.height) / 2 - 4
            let sliceCount = FortuneWheelCatalog.outcomes.count
            let sliceAngle = 360.0 / Double(sliceCount)

            for (idx, item) in FortuneWheelCatalog.outcomes.enumerated() {
                let start = Angle.degrees(Double(idx) * sliceAngle + rotationDeg)
                let end = Angle.degrees(Double(idx + 1) * sliceAngle + rotationDeg)
                var path = Path()
                path.move(to: center)
                path.addArc(center: center, radius: radius, startAngle: start, endAngle: end, clockwise: false)
                path.closeSubpath()
                ctx.fill(path, with: .color(item.color.opacity(0.32)))
                ctx.stroke(path, with: .color(item.color), lineWidth: 1.5)

                let mid = Angle.degrees(Double(idx) * sliceAngle + sliceAngle / 2.0 + rotationDeg)
                let tx = center.x + cos(mid.radians) * radius * 0.65
                let ty = center.y + sin(mid.radians) * radius * 0.65
                let label = Text(item.shortValueLabel)
                    .font(NeonFont.labelSmall)
                    .foregroundColor(.textPrimary)
                ctx.draw(label, at: CGPoint(x: tx, y: ty))
            }

            let outer = Path(ellipseIn: CGRect(x: center.x - radius, y: center.y - radius, width: radius * 2, height: radius * 2))
            ctx.stroke(outer, with: .color(.neonCyan.opacity(0.75)), lineWidth: 3)
        }
    }
}

private struct TrianglePointer: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: rect.midX, y: rect.maxY))
        path.addLine(to: CGPoint(x: rect.minX, y: rect.minY))
        path.addLine(to: CGPoint(x: rect.maxX, y: rect.minY))
        path.closeSubpath()
        return path
    }
}
