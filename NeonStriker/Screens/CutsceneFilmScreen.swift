import SwiftUI

struct CutsceneFilmScreen: View {
    let film: CutsceneFilmSpec
    let hasDeployAction: Bool
    @ObservedObject var store: GameStore
    @State private var sceneIndex: Int = 0

    private var activeScene: CutsceneScene {
        film.scenes[min(max(sceneIndex, 0), max(0, film.scenes.count - 1))]
    }

    var body: some View {
        ZStack {
            LinearGradient(
                colors: [.voidBlack, activeScene.accent.opacity(0.20), .voidBlack],
                startPoint: .top,
                endPoint: .bottom
            )
            .ignoresSafeArea()

            // Subtle scanline overlay
            VStack(spacing: 6) {
                ForEach(0..<42, id: \.self) { _ in
                    Rectangle()
                        .fill(Color.white.opacity(0.025))
                        .frame(height: 1)
                }
            }
            .ignoresSafeArea()

            VStack(spacing: 18) {
                HStack {
                    Button {
                        store.selectTab(.missions)
                    } label: {
                        Image(systemName: "xmark")
                            .foregroundStyle(Color.textSecondary)
                            .frame(width: 42, height: 42)
                            .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                    }
                    VStack(alignment: .leading, spacing: 2) {
                        Text(film.title)
                            .font(NeonFont.titleMedium)
                            .foregroundStyle(Color.textPrimary)
                        Text(film.subtitle)
                            .font(NeonFont.labelSmall)
                            .foregroundStyle(activeScene.accent)
                    }
                    Spacer()
                    Button {
                        store.isAudioEnabled.toggle()
                    } label: {
                        Image(systemName: store.isAudioEnabled ? "speaker.wave.2.fill" : "speaker.slash.fill")
                            .foregroundStyle(store.isAudioEnabled ? .neonCyan : .textMuted)
                            .frame(width: 42, height: 42)
                            .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                    }
                }

                Spacer()

                // Cinematic Emblem
                ZStack {
                    Circle()
                        .strokeBorder(activeScene.accent.opacity(0.45), lineWidth: 2)
                        .frame(width: 140, height: 140)
                    Image(systemName: "waveform.path.ecg")
                        .font(.system(size: 52, weight: .bold))
                        .foregroundStyle(activeScene.accent)
                }

                Spacer()

                // Dialogue Card
                VStack(alignment: .leading, spacing: 10) {
                    HStack {
                        Text(activeScene.speaker)
                            .font(NeonFont.labelMedium)
                            .foregroundStyle(activeScene.accent)
                            .padding(.horizontal, 8)
                            .padding(.vertical, 4)
                            .tacticalCard(cornerRadius: 8, fill: activeScene.accent.opacity(0.18), border: activeScene.accent.opacity(0.5))
                        Spacer()
                        Text("\(sceneIndex + 1)/\(film.scenes.count)")
                            .font(NeonFont.labelSmall)
                            .foregroundStyle(Color.textMuted)
                    }
                    Text(activeScene.title)
                        .font(NeonFont.titleLarge)
                        .foregroundStyle(Color.textPrimary)
                    Text(activeScene.dialogue)
                        .font(NeonFont.bodyLarge)
                        .foregroundStyle(Color.textSecondary)

                    HStack(spacing: 10) {
                        Button("SKIP") {
                            store.selectTab(.missions)
                        }
                        .font(NeonFont.labelLarge)
                        .foregroundStyle(Color.textSecondary)
                        .padding(.horizontal, 16)
                        .padding(.vertical, 10)
                        .tacticalCard(cornerRadius: 12, fill: .gunmetalDark, border: .slateBorder)

                        Spacer()

                        if sceneIndex < film.scenes.count - 1 {
                            PrimaryNeonButton(title: "NEXT SCENE", icon: "arrow.right", background: activeScene.accent) {
                                withAnimation { sceneIndex += 1 }
                            }
                        } else {
                            PrimaryNeonButton(title: hasDeployAction ? "DEPLOY" : "FINISH", icon: "play.fill", background: activeScene.accent) {
                                store.selectTab(.missions)
                            }
                        }
                    }
                }
                .padding(18)
                .tacticalCard(cornerRadius: 20, fill: .gunmetalSurface, border: activeScene.accent.opacity(0.5))
            }
            .padding(18)
        }
    }
}
