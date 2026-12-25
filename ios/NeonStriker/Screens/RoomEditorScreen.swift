import SwiftUI

struct RoomEditorScreen: View {
    @ObservedObject var store: GameStore
    @State var room: CustomRoomSpec
    @State private var tool: EditorTool = .block

    enum EditorTool: String, CaseIterable, Identifiable {
        case block = "Wall"
        case portal = "Portal"
        case spawn = "Spawn"
        case erase = "Erase"
        var id: String { rawValue }
    }

    private let cols = 16
    private let rows = 10

    var body: some View {
        VStack(spacing: 12) {
            // Top bar
            HStack {
                Button {
                    store.selectTab(.missions)
                } label: {
                    Image(systemName: "arrow.left")
                        .foregroundStyle(Color.textPrimary)
                        .frame(width: 42, height: 42)
                        .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                }
                TextField("Room Name", text: $room.name)
                    .font(NeonFont.titleLarge)
                    .foregroundStyle(Color.textPrimary)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 8)
                    .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                PrimaryNeonButton(title: "SAVE", background: .gemEmerald) {
                    store.saveCustomRoom(room)
                }
            }

            // Tool & Theme Pickers
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(EditorTool.allCases) { t in
                        FilterChipButton(title: t.rawValue, selected: tool == t, color: .neonCyan) {
                            tool = t
                        }
                    }
                    Divider().frame(height: 24).background(Color.slateBorder)
                    ForEach(RoomThemePreset.allCases) { preset in
                        FilterChipButton(title: preset.rawValue, selected: room.theme == preset, color: preset.accent) {
                            room.theme = preset
                        }
                    }
                }
            }

            // Interactive Arena Grid
            GeometryReader { geo in
                let cellSize = min(geo.size.width / CGFloat(cols), geo.size.height / CGFloat(rows))
                VStack(spacing: 2) {
                    ForEach(0..<rows, id: \.self) { r in
                        HStack(spacing: 2) {
                            ForEach(0..<cols, id: \.self) { c in
                                let pt = GridPoint(col: c, row: r)
                                let isSpawn = room.playerSpawn == pt
                                let isBlock = room.blocks.contains(pt)
                                let isPortal = room.portals.contains(pt)
                                RoundedRectangle(cornerRadius: 3)
                                    .fill(
                                        isSpawn ? Color.neonCyan :
                                        isPortal ? Color.dangerCrimson :
                                        isBlock ? room.theme.accent.opacity(0.65) :
                                        Color.gunmetalDark
                                    )
                                    .frame(width: max(8, cellSize - 2), height: max(8, cellSize - 2))
                                    .onTapGesture {
                                        applyTool(at: pt)
                                    }
                            }
                        }
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .padding(8)
                .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: room.theme.accent.opacity(0.5))
            }

            // Wave Controls
            VStack(spacing: 10) {
                Toggle("Infinite Waves Mode", isOn: $room.isInfiniteWaves)
                    .font(NeonFont.bodyMedium)
                    .foregroundStyle(Color.textPrimary)
                    .tint(room.theme.accent)

                HStack {
                    Stepper("Waves: \(room.waveCount)", value: $room.waveCount, in: 1...25)
                        .font(NeonFont.labelMedium)
                        .foregroundStyle(Color.textPrimary)
                }
                HStack {
                    Stepper("Enemies / Wave: \(room.enemiesPerWave)", value: $room.enemiesPerWave, in: 2...20)
                        .font(NeonFont.labelMedium)
                        .foregroundStyle(Color.textPrimary)
                }
                HStack(spacing: 10) {
                    PrimaryNeonButton(title: "PLAY ROOM", icon: "play.fill", background: room.theme.accent) {
                        store.saveCustomRoom(room)
                        store.launchCustomRoom(room)
                    }
                    .frame(maxWidth: .infinity)
                    PrimaryNeonButton(title: "HOST LAN", icon: "key.fill", background: .gemEmerald) {
                        store.saveCustomRoom(room)
                        store.hostCustomRoomLan(room)
                    }
                }
            }
            .padding(14)
            .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: .slateBorder)
        }
        .padding(16)
        .background(Color.voidBlack.ignoresSafeArea())
    }

    private func applyTool(at pt: GridPoint) {
        switch tool {
        case .block:
            if pt != room.playerSpawn {
                room.portals.remove(pt)
                room.blocks.insert(pt)
            }
        case .portal:
            if pt != room.playerSpawn {
                room.blocks.remove(pt)
                room.portals.insert(pt)
            }
        case .spawn:
            room.blocks.remove(pt)
            room.portals.remove(pt)
            room.playerSpawn = pt
        case .erase:
            room.blocks.remove(pt)
            room.portals.remove(pt)
        }
    }
}
