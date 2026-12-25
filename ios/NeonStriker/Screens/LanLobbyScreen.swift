import SwiftUI
import UIKit

struct LanLobbyScreen: View {
    @ObservedObject var store: GameStore

    @State private var directHost: String = "192.168.1."
    @State private var directPort: String = "47890"
    @State private var directSharedKey: String = ""
    @State private var showDirectKey: Bool = false
    @State private var joinUsername: String = ""
    @State private var joinIdCode: String = ""
    @State private var chatDraft: String = ""
    @State private var selectedRoomForJoin: LanDiscoveredRoom? = nil
    @State private var modalKeyInput: String = ""

    var body: some View {
        VStack(spacing: 12) {
            // Header
            HStack {
                Button {
                    store.leaveLanLobby()
                } label: {
                    Image(systemName: "arrow.left")
                        .foregroundStyle(Color.textPrimary)
                        .frame(width: 44, height: 44)
                        .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text("LAN CO-OP ARENA")
                        .font(NeonFont.titleLarge)
                        .foregroundStyle(Color.textPrimary)
                    Text("\(store.playerIdentity.displayName) • \(store.playerIdentity.fullTag) • Max 4")
                        .font(NeonFont.bodySmall)
                        .foregroundStyle(Color.neonCyan)
                }
                Spacer()
                if store.lanRole == .none {
                    Button {
                        store.showBanner("Scanning local Wi-Fi for HMAC-SHA256 rooms...")
                    } label: {
                        Image(systemName: "arrow.clockwise")
                            .foregroundStyle(Color.neonCyan)
                            .frame(width: 44, height: 44)
                            .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .neonCyan.opacity(0.5))
                    }
                }
            }

            if let err = store.lanErrorText {
                HStack {
                    Image(systemName: "exclamationmark.triangle.fill")
                        .foregroundStyle(Color.dangerCrimson)
                    Text(err)
                        .font(NeonFont.bodySmall)
                        .foregroundStyle(Color.dangerCrimson)
                    Spacer()
                    Button("Dismiss") { store.lanErrorText = nil }
                        .font(NeonFont.labelSmall)
                        .foregroundStyle(Color.textSecondary)
                }
                .padding(12)
                .tacticalCard(cornerRadius: 12, fill: .dangerCrimson.opacity(0.14), border: .dangerCrimson.opacity(0.6))
            }

            if store.lanRole == .none {
                ScrollView {
                    VStack(spacing: 12) {
                        // Direct Join Card with required 256-bit shared cryptographic key
                        VStack(alignment: .leading, spacing: 10) {
                            Text("DIRECT CONNECT (SHARED CRYPTO KEY)")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.neonCyan)
                            HStack(spacing: 8) {
                                TextField("Host IP", text: $directHost)
                                    .font(NeonFont.bodyMedium)
                                    .foregroundStyle(Color.textPrimary)
                                    .padding(10)
                                    .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                                TextField("Port", text: $directPort)
                                    .font(NeonFont.bodyMedium)
                                    .foregroundStyle(Color.textPrimary)
                                    .frame(width: 84)
                                    .padding(10)
                                    .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                            }
                            HStack {
                                if showDirectKey {
                                    TextField("64-hex shared key (dashes optional)", text: $directSharedKey)
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(Color.textPrimary)
                                } else {
                                    SecureField("64-hex shared key (dashes optional)", text: $directSharedKey)
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(Color.textPrimary)
                                }
                                Button {
                                    showDirectKey.toggle()
                                } label: {
                                    Image(systemName: showDirectKey ? "eye.slash.fill" : "eye.fill")
                                        .foregroundStyle(Color.neonCyan)
                                }
                            }
                            .padding(10)
                            .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .neonCyan.opacity(0.45))

                            HStack(spacing: 8) {
                                TextField("Username", text: $joinUsername)
                                    .font(NeonFont.bodyMedium)
                                    .foregroundStyle(Color.textPrimary)
                                    .padding(10)
                                    .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                                TextField("ID", text: $joinIdCode)
                                    .font(NeonFont.bodyMedium)
                                    .foregroundStyle(Color.textPrimary)
                                    .frame(width: 72)
                                    .padding(10)
                                    .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                            }

                            PrimaryNeonButton(
                                title: "VERIFY KEY & CONNECT",
                                icon: "key.fill",
                                disabled: !LanCryptoAuth.isValidKeyFormat(directSharedKey)
                            ) {
                                store.joinLanRoom(
                                    host: directHost,
                                    port: Int(directPort) ?? 47890,
                                    sharedKey: directSharedKey,
                                    username: joinUsername.isEmpty ? store.playerIdentity.username : joinUsername,
                                    idCode: joinIdCode.isEmpty ? store.playerIdentity.idCode : joinIdCode
                                )
                            }
                        }
                        .padding(14)
                        .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: .neonCyan.opacity(0.45))

                        // Nearby Wi-Fi Rooms (Every room requires key verification)
                        VStack(alignment: .leading, spacing: 8) {
                            Text("NEARBY WI-FI ROOMS")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.textSecondary)
                            ForEach(store.discoveredRooms) { room in
                                HStack {
                                    Image(systemName: "key.fill")
                                        .foregroundStyle(Color.gemEmerald)
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(room.roomName)
                                            .font(NeonFont.titleSmall)
                                            .foregroundStyle(Color.textPrimary)
                                        Text("\(room.hostName) • \(room.playerCount)/\(room.maxPlayers) • HMAC-SHA256")
                                            .font(NeonFont.bodySmall)
                                            .foregroundStyle(Color.textSecondary)
                                    }
                                    Spacer()
                                    PrimaryNeonButton(title: "JOIN", background: .gemEmerald) {
                                        modalKeyInput = ""
                                        selectedRoomForJoin = room
                                    }
                                }
                                .padding(12)
                                .tacticalCard(cornerRadius: 14, fill: .gunmetalSurface, border: .slateBorder)
                            }
                        }
                    }
                }
            } else {
                ScrollView {
                    VStack(spacing: 12) {
                        if store.lanRole == .host {
                            // Copyable 256-Bit Shared Cryptographic Key Card
                            VStack(alignment: .leading, spacing: 8) {
                                HStack {
                                    HStack(spacing: 6) {
                                        Image(systemName: "lock.shield.fill")
                                            .foregroundStyle(Color.gemEmerald)
                                        Text("HOST SHARED CRYPTO KEY (256-BIT)")
                                            .font(NeonFont.labelMedium)
                                            .foregroundStyle(Color.gemEmerald)
                                    }
                                    Spacer()
                                    Button {
                                        UIPasteboard.general.string = store.lanHostSharedKey
                                        store.showBanner("Copied 256-bit shared key.")
                                    } label: {
                                        HStack(spacing: 4) {
                                            Image(systemName: "doc.on.doc.fill")
                                            Text("COPY")
                                        }
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(Color.voidBlack)
                                        .padding(.horizontal, 10)
                                        .padding(.vertical, 6)
                                        .background(RoundedRectangle(cornerRadius: 8).fill(Color.gemEmerald))
                                    }
                                }
                                Text(store.lanHostSharedKey)
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(Color.textPrimary)
                                    .textSelection(.enabled)
                                    .padding(10)
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .gemEmerald.opacity(0.45))
                                Text("Share privately with joining players. Never broadcast via Wi-Fi discovery or sent raw on join.")
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textSecondary)
                            }
                            .padding(14)
                            .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: .gemEmerald.opacity(0.55))
                        }

                        // Players List
                        VStack(alignment: .leading, spacing: 6) {
                            Text("VERIFIED SQUAD (\(store.lanPlayers.count)/4)")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.neonCyan)
                            ForEach(store.lanPlayers, id: \.self) { p in
                                HStack {
                                    Circle().fill(Color.gemEmerald).frame(width: 8, height: 8)
                                    Text(p).font(NeonFont.bodyMedium).foregroundStyle(Color.textPrimary)
                                    Spacer()
                                    Text("VERIFIED").font(NeonFont.labelSmall).foregroundStyle(Color.gemEmerald)
                                }
                                .padding(8)
                                .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                            }
                        }
                        .padding(14)
                        .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: .slateBorder)

                        // Chat Box
                        VStack(alignment: .leading, spacing: 8) {
                            Text("SQUAD CHAT")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.textSecondary)
                            ForEach(store.lanChatMessages) { msg in
                                HStack(alignment: .top, spacing: 6) {
                                    Text("\(msg.sender):")
                                        .font(NeonFont.labelSmall)
                                        .foregroundStyle(msg.isSystem ? .coinGold : .neonCyan)
                                    Text(msg.text)
                                        .font(NeonFont.bodySmall)
                                        .foregroundStyle(Color.textPrimary)
                                    Spacer()
                                }
                            }
                            HStack(spacing: 8) {
                                TextField("Send message...", text: $chatDraft)
                                    .font(NeonFont.bodySmall)
                                    .foregroundStyle(Color.textPrimary)
                                    .padding(9)
                                    .tacticalCard(cornerRadius: 10, fill: .gunmetalDark, border: .slateBorder)
                                PrimaryNeonButton(title: "SEND") {
                                    store.sendLanChat(chatDraft)
                                    chatDraft = ""
                                }
                            }
                        }
                        .padding(14)
                        .tacticalCard(cornerRadius: 16, fill: .gunmetalSurface, border: .slateBorder)

                        if store.lanRole == .host {
                            PrimaryNeonButton(title: "START MATCH", icon: "play.fill", background: .neonCyan) {
                                store.launchCustomRoom(store.customRooms.first ?? CustomRoomSpec(name: store.lanHostRoomName))
                            }
                        }
                    }
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .background(Color.voidBlack.ignoresSafeArea())
        .onAppear {
            joinUsername = store.playerIdentity.username
            joinIdCode = store.playerIdentity.idCode
        }
        .sheet(item: $selectedRoomForJoin) { room in
            VStack(alignment: .leading, spacing: 14) {
                Text("Verify Shared Cryptographic Key")
                    .font(NeonFont.titleLarge)
                    .foregroundStyle(Color.textPrimary)
                Text("Enter the host's 256-bit shared key to join \(room.roomName). Verified via HMAC-SHA256 challenge-response.")
                    .font(NeonFont.bodySmall)
                    .foregroundStyle(Color.textSecondary)
                TextField("Paste 64-hex shared key", text: $modalKeyInput)
                    .font(NeonFont.labelSmall)
                    .foregroundStyle(Color.textPrimary)
                    .padding(12)
                    .tacticalCard(cornerRadius: 12, fill: .gunmetalDark, border: .neonCyan.opacity(0.5))
                HStack(spacing: 10) {
                    Button("Cancel") { selectedRoomForJoin = nil }
                        .font(NeonFont.labelLarge)
                        .foregroundStyle(Color.textSecondary)
                        .frame(maxWidth: .infinity)
                        .padding(.vertical, 12)
                        .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface, border: .slateBorder)
                    PrimaryNeonButton(
                        title: "VERIFY & JOIN",
                        background: .gemEmerald,
                        disabled: !LanCryptoAuth.isValidKeyFormat(modalKeyInput)
                    ) {
                        store.joinLanRoom(
                            host: room.hostAddress,
                            port: room.port,
                            sharedKey: modalKeyInput,
                            username: joinUsername.isEmpty ? store.playerIdentity.username : joinUsername,
                            idCode: joinIdCode.isEmpty ? store.playerIdentity.idCode : joinIdCode
                        )
                        selectedRoomForJoin = nil
                    }
                }
                Spacer()
            }
            .padding(20)
            .background(Color.voidBlack.ignoresSafeArea())
            .presentationDetents([.medium])
        }
    }
}
