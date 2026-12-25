import SwiftUI

@main
struct NeonStrikerApp: App {
    @StateObject private var store = GameStore()

    var body: some Scene {
        WindowGroup {
            NeonStrikerRootView(store: store)
                .preferredColorScheme(.dark)
        }
    }
}

struct NeonStrikerRootView: View {
    @ObservedObject var store: GameStore

    var body: some View {
        ZStack {
            Color.voidBlack.ignoresSafeArea()

            switch store.currentScreen {
            case .startupSplash:
                XincGrakSplashScreen {
                    store.completeSplash()
                }
            case .loading(let state):
                LoadingSceneScreen(
                    state: state,
                    onCycleTip: { store.cycleLoadingTip() },
                    onContinue: { store.continueFromLoading() },
                    onCancel: { store.selectTab(.missions) }
                )
            case .cutscene(let film, let hasDeployAction):
                CutsceneFilmScreen(film: film, hasDeployAction: hasDeployAction, store: store)
            case .roomEditor(let room):
                RoomEditorScreen(store: store, room: room)
            case .shop(let category, let showWheel, _):
                ZStack {
                    ShopScreen(store: store, selectedCategory: category)
                    if showWheel {
                        FortuneWheelDialog(store: store)
                    }
                }
            case .lanLobby:
                LanLobbyScreen(store: store)
            case .combat(let stage, let customRoom):
                CombatScreen(stage: stage, customRoom: customRoom, store: store)
            case .mainTabs(let activeTab):
                VStack(spacing: 0) {
                    Group {
                        switch activeTab {
                        case .mainMenu:
                            MainMenuScreen(store: store)
                        case .armory:
                            ArmoryScreen(store: store)
                        case .pilot:
                            PilotScreen(store: store)
                        case .missions:
                            MissionsScreen(store: store)
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity)

                    // Bottom Tactical Navigation Bar (matches Android NavigationBar)
                    HStack(spacing: 4) {
                        ForEach(AppTab.allCases) { tab in
                            let selected = activeTab == tab
                            Button {
                                store.selectTab(tab)
                            } label: {
                                VStack(spacing: 4) {
                                    ZStack {
                                        if selected {
                                            Capsule()
                                                .fill(Color.neonCyan)
                                                .frame(width: 52, height: 28)
                                        }
                                        Image(systemName: selected ? tab.selectedIcon : tab.unselectedIcon)
                                            .font(.system(size: 16, weight: .semibold))
                                            .foregroundStyle(selected ? Color.voidBlack : Color.textSecondary)
                                    }
                                    .frame(height: 28)
                                    Text(tab.label)
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(selected ? Color.neonCyan : Color.textSecondary)
                                }
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 6)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(.horizontal, 8)
                    .padding(.bottom, 6)
                    .background(Color.gunmetalDark.ignoresSafeArea(edges: .bottom))
                    .overlay(alignment: .top) {
                        Rectangle().fill(Color.slateBorder.opacity(0.6)).frame(height: 1)
                    }
                }
                .overlay {
                    if store.showSettingsDialog {
                        SettingsDialog(store: store)
                    }
                }
            }

            // Toast / Snackbar Banner
            if let banner = store.statusBanner {
                VStack {
                    Spacer()
                    HStack(spacing: 10) {
                        Text(banner)
                            .font(NeonFont.bodySmall)
                            .foregroundStyle(Color.textPrimary)
                        Spacer()
                        Button("OK") {
                            store.statusBanner = nil
                        }
                        .font(NeonFont.labelMedium)
                        .foregroundStyle(Color.neonCyan)
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 12)
                    .tacticalCard(cornerRadius: 14, fill: .gunmetalElevated, border: .neonCyan.opacity(0.45))
                    .padding(.horizontal, 16)
                    .padding(.bottom, 74)
                }
                .transition(.move(edge: .bottom).combined(with: .opacity))
                .animation(.easeOut(duration: 0.25), value: banner)
                .onAppear {
                    DispatchQueue.main.asyncAfter(deadline: .now() + 3.0) {
                        if store.statusBanner == banner {
                            store.statusBanner = nil
                        }
                    }
                }
            }
        }
    }
}
