import SwiftUI

struct SettingsDialog: View {
    @ObservedObject var store: GameStore

    @State private var displayName: String = ""
    @State private var username: String = ""
    @State private var idCode: String = ""
    @State private var confirmReset: Bool = false

    var body: some View {
        ZStack {
            Color.black.opacity(0.72)
                .ignoresSafeArea()
                .onTapGesture { store.showSettingsDialog = false }

            ScrollView {
                VStack(alignment: .leading, spacing: 14) {
                    // Header
                    HStack {
                        HStack(spacing: 8) {
                            Image(systemName: "gearshape.fill")
                                .foregroundStyle(Color.neonCyan)
                            Text("SETTINGS & PROFILE")
                                .font(NeonFont.titleLarge)
                                .foregroundStyle(Color.textPrimary)
                        }
                        Spacer()
                        Button {
                            store.showSettingsDialog = false
                        } label: {
                            Image(systemName: "xmark")
                                .foregroundStyle(Color.textSecondary)
                                .frame(width: 36, height: 36)
                                .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                        }
                    }

                    // Pilot Profile Card (No LAN Host Password — rooms use 256-bit shared cryptographic keys)
                    VStack(alignment: .leading, spacing: 10) {
                        HStack(spacing: 6) {
                            Image(systemName: "person.badge.key.fill")
                                .foregroundStyle(Color.plasmaViolet)
                            Text("PILOT PROFILE")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.plasmaViolet)
                        }

                        TacticalField(label: "Display Name", text: $displayName)
                        HStack(spacing: 8) {
                            TacticalField(label: "Username", text: $username)
                            TacticalField(label: "3-Digit ID", text: $idCode)
                                .frame(width: 104)
                        }

                        Text("Hosted LAN rooms automatically generate a 256-bit shared cryptographic key verified via HMAC-SHA256—no room password is stored here.")
                            .font(NeonFont.bodySmall)
                            .foregroundStyle(Color.textSecondary)

                        PrimaryNeonButton(title: "SAVE PROFILE", icon: "checkmark.circle.fill", background: .plasmaViolet, foreground: .textPrimary) {
                            store.savePlayerProfile(displayName: displayName, username: username, idCode: idCode)
                        }
                    }
                    .padding(14)
                    .tacticalCard(cornerRadius: 16, fill: .gunmetalDark, border: .plasmaViolet.opacity(0.55))

                    // Audio, Brightness & Orientation
                    VStack(alignment: .leading, spacing: 12) {
                        Text("DISPLAY & AUDIO")
                            .font(NeonFont.labelMedium)
                            .foregroundStyle(Color.neonCyan)

                        Toggle("Sound Effects & Audio", isOn: $store.isAudioEnabled)
                            .font(NeonFont.bodyMedium)
                            .foregroundStyle(Color.textPrimary)
                            .tint(.neonCyan)

                        VStack(alignment: .leading, spacing: 4) {
                            HStack {
                                Text("Volume")
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                                Spacer()
                                Text("\(Int(store.soundVolume * 100))%")
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(Color.neonCyan)
                            }
                            Slider(value: $store.soundVolume, in: 0...1)
                                .tint(.neonCyan)
                        }

                        VStack(alignment: .leading, spacing: 4) {
                            HStack {
                                Text("Screen Brightness")
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                                Spacer()
                                Text("\(Int(store.brightness * 100))%")
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(Color.coinGold)
                            }
                            Slider(value: $store.brightness, in: 0.15...1)
                                .tint(.coinGold)
                        }

                        VStack(alignment: .leading, spacing: 6) {
                            Text("Orientation Preference")
                                .font(NeonFont.bodySmall)
                                .foregroundStyle(Color.textSecondary)
                            Picker("Orientation", selection: $store.orientationMode) {
                                ForEach(ScreenOrientationMode.allCases) { mode in
                                    Text(mode.rawValue).tag(mode)
                                }
                            }
                            .pickerStyle(.segmented)
                        }

                        Toggle("LACS Combat Assist", isOn: $store.lacsEnabled)
                            .font(NeonFont.bodyMedium)
                            .foregroundStyle(Color.textPrimary)
                            .tint(.gemEmerald)
                    }
                    .padding(14)
                    .tacticalCard(cornerRadius: 16, fill: .gunmetalDark, border: .slateBorder)

                    // Cloud Save & Store Actions
                    VStack(alignment: .leading, spacing: 10) {
                        Text("CLOUD SAVE & PURCHASES")
                            .font(NeonFont.labelMedium)
                            .foregroundStyle(Color.gemEmerald)

                        Toggle("iCloud / Cloud Save Sync", isOn: $store.isCloudSaveEnabled)
                            .font(NeonFont.bodyMedium)
                            .foregroundStyle(Color.textPrimary)
                            .tint(.gemEmerald)

                        HStack(spacing: 8) {
                            PrimaryNeonButton(title: "RESTORE IAP", icon: "arrow.counterclockwise", background: .neonCyan) {
                                store.restorePurchases()
                            }
                            Button {
                                confirmReset = true
                            } label: {
                                Text("RESET LOCAL")
                                    .font(NeonFont.labelMedium)
                                    .foregroundStyle(Color.dangerCrimson)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 10)
                                    .tacticalCard(cornerRadius: 12, fill: .dangerCrimson.opacity(0.12), border: .dangerCrimson.opacity(0.5))
                            }
                        }
                    }
                    .padding(14)
                    .tacticalCard(cornerRadius: 16, fill: .gunmetalDark, border: .gemEmerald.opacity(0.45))
                }
                .padding(18)
                .tacticalCard(cornerRadius: 22, fill: .gunmetalSurface, border: .neonCyan.opacity(0.45), borderWidth: 1.2)
                .padding(.horizontal, 18)
            }
            .onAppear {
                displayName = store.playerIdentity.displayName
                username = store.playerIdentity.username
                idCode = store.playerIdentity.idCode
            }
            .alert("Reset Local Save?", isPresented: $confirmReset) {
                Button("Cancel", role: .cancel) {}
                Button("Reset", role: .destructive) {
                    store.clearLocalData()
                    store.showSettingsDialog = false
                }
            } message: {
                Text("This resets local coins, gems, upgrades, and daily rewards back to the starter profile.")
            }
        }
    }
}

private struct TacticalField: View {
    let label: String
    @Binding var text: String

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label.uppercased())
                .font(NeonFont.labelSmall)
                .foregroundStyle(Color.textSecondary)
            TextField(label, text: $text)
                .font(NeonFont.bodyMedium)
                .foregroundStyle(Color.textPrimary)
                .padding(.horizontal, 10)
                .padding(.vertical, 8)
                .tacticalCard(cornerRadius: 10, fill: .gunmetalSurface, border: .slateBorder)
        }
    }
}
