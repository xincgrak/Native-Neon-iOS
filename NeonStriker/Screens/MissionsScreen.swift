import SwiftUI

struct MissionsScreen: View {
    @ObservedObject var store: GameStore
    @State private var modeTab: Int = 0 // 0 = Stages, 1 = Room Builder
    @State private var selectedChapter: String? = nil

    private var chapters: [String] {
        var seen: [String] = []
        for s in StageCatalog.stages where !seen.contains(s.chapter) { seen.append(s.chapter) }
        return seen
    }

    var body: some View {
        VStack(spacing: 0) {
            CurrencyHeaderBar(
                title: "MISSIONS",
                subtitle: "\(StageCatalog.stages.count) Story Stages • Room Builder",
                coins: store.coins,
                gems: store.gems,
                onOpenShop: { cat in store.openShop(category: cat, returnTab: .missions) }
            )

            // Segmented Stages / Room Builder switch
            HStack(spacing: 4) {
                SegmentTabButton(title: "\(StageCatalog.stages.count) Stages", selected: modeTab == 0) {
                    modeTab = 0
                }
                SegmentTabButton(title: "Room Builder", selected: modeTab == 1) {
                    modeTab = 1
                }
            }
            .padding(4)
            .tacticalCard(cornerRadius: 14, fill: .gunmetalSurface, border: .clear)
            .padding(.horizontal, 16)
            .padding(.bottom, 8)

            if modeTab == 0 {
                ScrollView {
                    VStack(spacing: 12) {
                        ScrollView(.horizontal, showsIndicators: false) {
                            HStack(spacing: 8) {
                                FilterChipButton(title: "ALL \(chapters.count) ACTS", selected: selectedChapter == nil, color: .neonCyan) {
                                    selectedChapter = nil
                                }
                                ForEach(chapters, id: \.self) { ch in
                                    FilterChipButton(title: String(ch.prefix { $0 != "—" }).trimmingCharacters(in: .whitespaces), selected: selectedChapter == ch, color: .neonCyan) {
                                        selectedChapter = (selectedChapter == ch) ? nil : ch
                                    }
                                }
                            }
                            .padding(.horizontal, 16)
                        }

                        ForEach(chapters.filter { selectedChapter == nil || $0 == selectedChapter }, id: \.self) { chapter in
                            VStack(alignment: .leading, spacing: 10) {
                                Text(chapter.uppercased())
                                    .font(NeonFont.labelLarge)
                                    .foregroundStyle(Color.neonCyan)
                                    .padding(.horizontal, 16)
                                ForEach(StageCatalog.stages.filter { $0.chapter == chapter }) { stage in
                                    let prog = store.stageProgress[stage.id] ?? StageProgress(unlocked: stage.id == 1)
                                    StageCard(stage: stage, progress: prog) {
                                        store.launchStage(stage)
                                    } onWatchFilm: {
                                        if let film = stage.introFilm { store.watchFilm(film) }
                                    }
                                    .padding(.horizontal, 16)
                                }
                            }
                        }
                    }
                    .padding(.bottom, 28)
                }
            } else {
                ScrollView {
                    VStack(spacing: 12) {
                        // LAN Co-op Access Banner
                        VStack(alignment: .leading, spacing: 8) {
                            HStack {
                                HStack(spacing: 8) {
                                    Image(systemName: store.isLanUnlocked ? "wifi" : "lock.fill")
                                        .foregroundStyle(store.isLanUnlocked ? .gemEmerald : .warningAmber)
                                    Text(store.isLanUnlocked ? "LAN CO-OP READY" : "LAN CO-OP LOCKED")
                                        .font(NeonFont.titleSmall)
                                        .foregroundStyle(store.isLanUnlocked ? .gemEmerald : .warningAmber)
                                }
                                Spacer()
                                Text("\(store.completedStagesCount)/5 STAGES")
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(Color.textSecondary)
                            }
                            Text("Hosted LAN rooms use a 256-bit shared cryptographic key verified via HMAC-SHA256. No room passwords.")
                                .font(NeonFont.bodySmall)
                                .foregroundStyle(Color.textSecondary)
                            HStack(spacing: 8) {
                                PrimaryNeonButton(title: "JOIN LAN ROOM", icon: "dot.radiowaves.left.and.right", background: .neonCyan) {
                                    store.openLanBrowser()
                                }
                                PrimaryNeonButton(title: "NEW ROOM", icon: "plus", background: .plasmaViolet, foreground: .textPrimary) {
                                    store.currentScreen = .roomEditor(CustomRoomSpec())
                                }
                            }
                        }
                        .padding(14)
                        .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: store.isLanUnlocked ? .gemEmerald.opacity(0.5) : .warningAmber.opacity(0.5))

                        ForEach(store.customRooms) { room in
                            VStack(alignment: .leading, spacing: 10) {
                                HStack {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(room.name)
                                            .font(NeonFont.titleMedium)
                                            .foregroundStyle(Color.textPrimary)
                                        Text("\(room.theme.rawValue) • \(room.isInfiniteWaves ? "Infinite Waves" : "\(room.waveCount) Waves") • \(room.enemiesPerWave)/wave")
                                            .font(NeonFont.bodySmall)
                                            .foregroundStyle(Color.textSecondary)
                                    }
                                    Spacer()
                                    if room.isInfiniteWaves {
                                        Image(systemName: "infinity")
                                            .foregroundStyle(room.theme.accent)
                                    }
                                }
                                HStack(spacing: 8) {
                                    PrimaryNeonButton(title: "PLAY", icon: "play.fill", background: room.theme.accent) {
                                        store.launchCustomRoom(room)
                                    }
                                    Button {
                                        store.hostCustomRoomLan(room)
                                    } label: {
                                        HStack(spacing: 4) {
                                            Image(systemName: "key.fill")
                                            Text("HOST LAN")
                                        }
                                        .font(NeonFont.labelMedium)
                                        .foregroundStyle(Color.gemEmerald)
                                        .padding(.horizontal, 12)
                                        .padding(.vertical, 10)
                                        .tacticalCard(cornerRadius: 12, fill: .gemEmerald.opacity(0.12), border: .gemEmerald.opacity(0.5))
                                    }
                                    Spacer()
                                    Button {
                                        store.currentScreen = .roomEditor(room)
                                    } label: {
                                        Image(systemName: "pencil")
                                            .foregroundStyle(Color.textSecondary)
                                            .frame(width: 36, height: 36)
                                            .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                                    }
                                    Button {
                                        store.customRooms.removeAll { $0.id == room.id }
                                    } label: {
                                        Image(systemName: "trash")
                                            .foregroundStyle(Color.dangerCrimson)
                                            .frame(width: 36, height: 36)
                                            .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                                    }
                                }
                            }
                            .padding(14)
                            .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: room.theme.accent.opacity(0.4))
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.bottom, 28)
                }
            }
        }
    }
}

private struct SegmentTabButton: View {
    let title: String
    let selected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(NeonFont.labelMedium)
                .foregroundStyle(selected ? Color.voidBlack : Color.textSecondary)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 10)
                .background(
                    RoundedRectangle(cornerRadius: 10, style: .continuous)
                        .fill(selected ? Color.neonCyan : Color.clear)
                )
        }
        .buttonStyle(.plain)
    }
}

private struct StageCard: View {
    let stage: StageSpec
    let progress: StageProgress
    let onLaunch: () -> Void
    let onWatchFilm: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text(stage.code)
                    .font(NeonFont.labelMedium)
                    .foregroundStyle(stage.themeColor)
                    .padding(.horizontal, 8)
                    .padding(.vertical, 3)
                    .tacticalCard(cornerRadius: 6, fill: stage.themeColor.opacity(0.18), border: .clear)
                HStack(spacing: 2) {
                    ForEach(0..<3, id: \.self) { i in
                        Image(systemName: i < progress.bestStars ? "star.fill" : "star")
                            .font(.system(size: 11))
                            .foregroundStyle(i < progress.bestStars ? .coinGold : .textMuted)
                    }
                }
                Spacer()
                Text("+\(stage.coinReward)C  •  +\(progress.completed ? stage.repeatGemReward : stage.firstClearGemReward)G")
                    .font(NeonFont.labelSmall)
                    .foregroundStyle(Color.coinGold)
            }
            Text(stage.title)
                .font(NeonFont.titleMedium)
                .foregroundStyle(progress.unlocked ? Color.textPrimary : Color.textMuted)
            Text(stage.loreBriefing)
                .font(NeonFont.bodySmall)
                .foregroundStyle(Color.textSecondary)
                .lineLimit(2)
            HStack(spacing: 8) {
                if progress.unlocked {
                    PrimaryNeonButton(title: progress.completed ? "REPLAY" : "DEPLOY", icon: "play.fill", background: stage.themeColor, action: onLaunch)
                } else {
                    Text("LOCKED")
                        .font(NeonFont.labelMedium)
                        .foregroundStyle(Color.textMuted)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 8)
                        .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                }
                if stage.introFilm != nil {
                    Button(action: onWatchFilm) {
                        HStack(spacing: 4) {
                            Image(systemName: "film.fill")
                            Text("BRIEFING")
                        }
                        .font(NeonFont.labelMedium)
                        .foregroundStyle(Color.textSecondary)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 10)
                        .tacticalCard(cornerRadius: 12, fill: .gunmetalDark, border: .slateBorder)
                    }
                }
                Spacer()
            }
        }
        .padding(14)
        .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: progress.unlocked ? stage.themeColor.opacity(0.45) : .slateBorder)
    }
}
