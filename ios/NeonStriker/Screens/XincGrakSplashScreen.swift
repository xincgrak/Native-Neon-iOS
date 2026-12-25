import SwiftUI

struct XincGrakSplashScreen: View {
    let onContinue: () -> Void
    @State private var stage: Int = 0
    @State private var logoScale: CGFloat = 0.86
    @State private var logoOpacity: Double = 0.0

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [.voidBlack, .gunmetalDark, .voidBlack],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            .ignoresSafeArea()

            // Subtle radial glow
            RadialGradient(
                colors: [(stage == 0 ? Color.plasmaViolet : Color.neonCyan).opacity(0.22), .clear],
                center: .center,
                startRadius: 20,
                endRadius: 260
            )
            .ignoresSafeArea()

            VStack(spacing: 22) {
                Spacer()

                if stage == 0 {
                    VStack(spacing: 14) {
                        ZStack {
                            Circle()
                                .strokeBorder(Color.plasmaViolet.opacity(0.6), lineWidth: 2)
                                .frame(width: 112, height: 112)
                            Image(systemName: "sparkles")
                                .font(.system(size: 46, weight: .bold))
                                .foregroundStyle(
                                    LinearGradient(colors: [.neonCyan, .plasmaViolet], startPoint: .topLeading, endPoint: .bottomTrailing)
                                )
                        }
                        Text("XINC GRAK")
                            .font(NeonFont.displaySmall)
                            .foregroundStyle(Color.textPrimary)
                            .tracking(4)
                        Text("INTERACTIVE STUDIOS")
                            .font(NeonFont.labelMedium)
                            .foregroundStyle(Color.plasmaViolet)
                            .tracking(2.5)
                    }
                    .scaleEffect(logoScale)
                    .opacity(logoOpacity)
                } else {
                    VStack(spacing: 14) {
                        ZStack {
                            RoundedRectangle(cornerRadius: 28, style: .continuous)
                                .fill(Color.gunmetalSurface)
                                .frame(width: 120, height: 120)
                                .overlay(
                                    RoundedRectangle(cornerRadius: 28, style: .continuous)
                                        .strokeBorder(Color.neonCyan, lineWidth: 2)
                                )
                            Image(systemName: "scope")
                                .font(.system(size: 56, weight: .bold))
                                .foregroundStyle(Color.neonCyan)
                        }
                        Text("NEON STRIKER")
                            .font(NeonFont.displaySmall)
                            .foregroundStyle(Color.textPrimary)
                            .tracking(3)
                        Text("TACTICAL ARENA COMBAT")
                            .font(NeonFont.labelMedium)
                            .foregroundStyle(Color.neonCyan)
                            .tracking(2)
                    }
                    .scaleEffect(logoScale)
                    .opacity(logoOpacity)
                }

                Spacer()

                VStack(spacing: 10) {
                    ProgressView()
                        .tint(.neonCyan)
                    PrimaryNeonButton(title: "TAP TO ENTER", icon: "play.fill", action: onContinue)
                }
                .padding(.bottom, 36)
            }
            .padding(.horizontal, 24)
        }
        .contentShape(Rectangle())
        .onTapGesture {
            if stage == 0 {
                transitionToStage1()
            } else {
                onContinue()
            }
        }
        .onAppear {
            withAnimation(.easeOut(duration: 0.7)) {
                logoOpacity = 1.0
                logoScale = 1.0
            }
            DispatchQueue.main.asyncAfter(deadline: .now() + 2.0) {
                if stage == 0 { transitionToStage1() }
            }
            DispatchQueue.main.asyncAfter(deadline: .now() + 4.4) {
                onContinue()
            }
        }
    }

    private func transitionToStage1() {
        withAnimation(.easeIn(duration: 0.25)) {
            logoOpacity = 0.0
            logoScale = 1.06
        }
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.28) {
            stage = 1
            logoScale = 0.86
            withAnimation(.easeOut(duration: 0.6)) {
                logoOpacity = 1.0
                logoScale = 1.0
            }
        }
    }
}
