import SwiftUI

struct LoadingSceneScreen: View {
    let state: LoadingSceneState
    let onCycleTip: () -> Void
    let onContinue: () -> Void
    let onCancel: () -> Void

    @State private var sweepAngle: Double = 0

    var body: some View {
        ZStack {
            RadialGradient(
                colors: [state.accent.opacity(0.18), .gunmetalDark, .voidBlack],
                center: .center,
                startRadius: 20,
                endRadius: 360
            )
            .ignoresSafeArea()

            VStack(spacing: 22) {
                Spacer()

                // Tactical Radar Sweep
                ZStack {
                    Circle()
                        .strokeBorder(state.accent.opacity(0.25), lineWidth: 1.5)
                        .frame(width: 148, height: 148)
                    Circle()
                        .strokeBorder(state.accent.opacity(0.35), lineWidth: 1)
                        .frame(width: 98, height: 98)
                    Circle()
                        .trim(from: 0, to: 0.22)
                        .stroke(state.accent, style: StrokeStyle(lineWidth: 3, lineCap: .round))
                        .frame(width: 148, height: 148)
                        .rotationEffect(.degrees(sweepAngle))
                    Image(systemName: "dot.radiowaves.left.and.right")
                        .font(.system(size: 36, weight: .semibold))
                        .foregroundStyle(state.accent)
                }

                VStack(spacing: 6) {
                    Text(state.title)
                        .font(NeonFont.headlineMedium)
                        .foregroundStyle(Color.textPrimary)
                        .multilineTextAlignment(.center)
                    Text(state.subtitle)
                        .font(NeonFont.bodyMedium)
                        .foregroundStyle(Color.textSecondary)
                }

                // Progress bar
                VStack(spacing: 6) {
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            RoundedRectangle(cornerRadius: 6)
                                .fill(Color.gunmetalSurface)
                            RoundedRectangle(cornerRadius: 6)
                                .fill(state.accent)
                                .frame(width: max(12, geo.size.width * min(max(state.progress, 0), 1)))
                        }
                    }
                    .frame(height: 8)
                }
                .padding(.horizontal, 24)

                // Tactical Tip Card
                Button(action: onCycleTip) {
                    VStack(alignment: .leading, spacing: 6) {
                        HStack(spacing: 6) {
                            Image(systemName: "lightbulb.fill")
                                .foregroundStyle(Color.coinGold)
                            Text(state.tipTitle.uppercased())
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.coinGold)
                            Spacer()
                            Text("NEXT TIP →")
                                .font(NeonFont.labelSmall)
                                .foregroundStyle(Color.textMuted)
                        }
                        Text(state.tipDetail)
                            .font(NeonFont.bodySmall)
                            .foregroundStyle(Color.textSecondary)
                            .multilineTextAlignment(.leading)
                    }
                    .padding(14)
                    .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: state.accent.opacity(0.4))
                }
                .buttonStyle(.plain)
                .padding(.horizontal, 20)

                Spacer()

                HStack(spacing: 12) {
                    if state.mode == .deploy {
                        Button(action: onCancel) {
                            Text("CANCEL")
                                .font(NeonFont.labelLarge)
                                .foregroundStyle(Color.textSecondary)
                                .padding(.horizontal, 18)
                                .padding(.vertical, 12)
                                .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                        }
                    }
                    PrimaryNeonButton(title: "DEPLOY NOW", icon: "play.fill", background: state.accent, action: onContinue)
                }
                .padding(.bottom, 30)
            }
        }
        .onAppear {
            withAnimation(.linear(duration: 2.2).repeatForever(autoreverses: false)) {
                sweepAngle = 360
            }
        }
    }
}
