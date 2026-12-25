package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.PlayerIdentityProfile
import com.example.game.model.SkinCatalog
import com.example.game.model.WeaponCatalog
import com.example.lan.LAN_MAX_PLAYERS
import com.example.lan.LanCryptoAuth
import com.example.lan.LanDiscoveredRoom
import com.example.lan.LanLobbyUiState
import com.example.lan.LanPlayerLoadout
import com.example.lan.LanRole
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun LanLobbyScreen(
    lobbyState: LanLobbyUiState,
    discoveredRooms: List<LanDiscoveredRoom>,
    playerIdentity: PlayerIdentityProfile,
    onRefreshDiscovery: () -> Unit,
    onJoinRoom: (hostAddress: String, port: Int, sharedKey: String, username: String, idCode: String) -> Unit,
    onSendChatMessage: (String) -> Unit = {},
    onStartMatch: () -> Unit,
    onRetryError: () -> Unit = {},
    onDismissError: () -> Unit = {},
    onLeave: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onLeave() }
    val clipboard = LocalClipboardManager.current

    var directIp by remember { mutableStateOf("") }
    var directPort by remember { mutableStateOf("") }
    var directSharedKey by remember { mutableStateOf("") }
    var showDirectKey by remember { mutableStateOf(false) }

    var joinUsername by remember(playerIdentity.username) { mutableStateOf(playerIdentity.username) }
    var joinIdCode by remember(playerIdentity.idCode) { mutableStateOf(playerIdentity.idCode) }
    var identityError by remember { mutableStateOf<String?>(null) }
    var chatDraft by remember { mutableStateOf("") }

    var pendingKeyRoom by remember { mutableStateOf<LanDiscoveredRoom?>(null) }
    var modalKeyInput by remember { mutableStateOf("") }
    var keyCopied by remember(lobbyState.sharedKey) { mutableStateOf(false) }

    val tryJoin: (String, Int, String) -> Unit = { host, port, rawKey ->
        val cleanUser = joinUsername.trim().removePrefix("@")
        val cleanCode = joinIdCode.filter { it.isDigit() }
        if (cleanUser.isBlank() || cleanCode.length != 3) {
            identityError = "Enter your username and an exact 3-digit ID code (000–999)."
        } else if (!LanCryptoAuth.isValidKeyFormat(rawKey)) {
            identityError = "Enter the host's valid 256-bit shared cryptographic key (64 hex characters)."
        } else {
            identityError = null
            onJoinRoom(host, port, rawKey, cleanUser, cleanCode)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    IconButton(
                        onClick = onLeave,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lan_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                }
                Column {
                    Text("LAN CO-OP ARENA", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Text(
                        text = "${playerIdentity.displayName} • ${playerIdentity.fullTag} • Max $LAN_MAX_PLAYERS",
                        style = MaterialTheme.typography.bodySmall,
                        color = NeonCyan
                    )
                }
            }

            if (lobbyState.role == LanRole.NONE) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    IconButton(
                        onClick = onRefreshDiscovery,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("lan_refresh_button")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Scan LAN Rooms", tint = NeonCyan)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        lobbyState.errorText?.let { err ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
                    .testTag("lan_error_banner"),
                shape = RoundedCornerShape(14.dp),
                color = DangerCrimson.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerCrimson
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (lobbyState.canRetry) {
                            Button(
                                onClick = onRetryError,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lan_error_retry_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson, contentColor = TextPrimary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("RETRY", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        OutlinedButton(
                            onClick = onDismissError,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lan_error_dismiss_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            Text("DISMISS", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        }
                    }
                }
            }
        }

        if (lobbyState.role == LanRole.NONE) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Wifi, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                                Text("JOIN VIA IP ADDRESS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            }
                            Text(
                                text = "Verify your username and 3-digit ID code before joining a room on the same Wi-Fi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = joinUsername,
                                    onValueChange = {
                                        joinUsername = it.removePrefix("@").replace(" ", "").take(20)
                                        identityError = null
                                    },
                                    label = { Text("Username") },
                                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null, tint = PlasmaViolet) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.6f).testTag("lan_join_username_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = PlasmaViolet,
                                        unfocusedBorderColor = SlateBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                                OutlinedTextField(
                                    value = joinIdCode,
                                    onValueChange = {
                                        joinIdCode = it.filter { c -> c.isDigit() }.take(3)
                                        identityError = null
                                    },
                                    label = { Text("3-Digit ID") },
                                    prefix = { Text("#", color = CoinGold) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f).testTag("lan_join_id_code_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = CoinGold,
                                        unfocusedBorderColor = SlateBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                            }
                            identityError?.let { msg ->
                                Text(text = msg, style = MaterialTheme.typography.labelSmall, color = DangerCrimson)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = directIp,
                                    onValueChange = { directIp = it },
                                    label = { Text("Host IP (e.g. 192.168.1.5)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1.7f)
                                        .testTag("lan_ip_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = SlateBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                                OutlinedTextField(
                                    value = directPort,
                                    onValueChange = { directPort = it.filter { c -> c.isDigit() }.take(5) },
                                    label = { Text("Port") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("lan_port_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = SlateBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                            }
                            OutlinedTextField(
                                value = directSharedKey,
                                onValueChange = { directSharedKey = it },
                                label = { Text("Shared Cryptographic Key (Required)") },
                                placeholder = { Text("Paste 256-bit key from host", color = TextSecondary) },
                                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = CoinGold) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                visualTransformation = if (showDirectKey) VisualTransformation.None else PasswordVisualTransformation(),
                                trailingIcon = {
                                    IconButton(onClick = { showDirectKey = !showDirectKey }) {
                                        Icon(
                                            imageVector = if (showDirectKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                            contentDescription = "Toggle key visibility",
                                            tint = TextSecondary
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lan_direct_key_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CoinGold,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            val parsedPort = directPort.toIntOrNull()
                            val hasValidKey = LanCryptoAuth.isValidKeyFormat(directSharedKey)
                            Button(
                                onClick = {
                                    if (directIp.isNotBlank() && parsedPort != null && parsedPort in 1..65535) {
                                        tryJoin(directIp.trim(), parsedPort, directSharedKey)
                                    }
                                },
                                enabled = directIp.isNotBlank() && parsedPort != null && parsedPort in 1..65535 && hasValidKey && !lobbyState.isConnecting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lan_direct_join_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = if (lobbyState.isConnecting) "VERIFYING KEY..." else "VERIFY KEY & CONNECT",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("NEARBY WI-FI ROOMS", style = MaterialTheme.typography.labelLarge, color = GemEmerald)
                        Text("${discoveredRooms.size} found", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }

                if (discoveredRooms.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = GunmetalDark,
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Text(
                                text = "Scanning Wi-Fi for active Trials & Custom Stages... Ask a friend on the same network to tap HOST LAN, or enter their IP & Port above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(discoveredRooms, key = { "${it.hostAddress}:${it.port}" }) { room ->
                        DiscoveredLanRoomCard(
                            room = room,
                            onJoin = {
                                modalKeyInput = ""
                                pendingKeyRoom = room
                            }
                        )
                    }
                }
            }
        } else {
            // Active Host / Client Lobby Roster
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                lobbyState.mission?.let { mission ->
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = GunmetalSurface,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = mission.categoryLabel.uppercase(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonCyan
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (mission.isInfiniteWaves) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = PlasmaViolet.copy(alpha = 0.22f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Filled.AllInclusive, null, tint = PlasmaViolet, modifier = Modifier.size(14.dp))
                                                    Text("ENDLESS", style = MaterialTheme.typography.labelSmall, color = PlasmaViolet)
                                                }
                                            }
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.Key,
                                            contentDescription = "Shared Cryptographic Key Required",
                                            tint = CoinGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(mission.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                if (mission.subtitle.isNotBlank()) {
                                    Text(mission.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    color = GunmetalDark
                                ) {
                                    Text(
                                        text = if (lobbyState.hostAddress.isNotBlank() && lobbyState.port > 0) {
                                            "IP: ${lobbyState.hostAddress}  •  PORT: ${lobbyState.port}"
                                        } else {
                                            lobbyState.statusText
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CoinGold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                if (lobbyState.role == LanRole.HOST && lobbyState.sharedKey.isNotBlank()) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("lan_host_shared_key_card"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = GunmetalDark,
                                        border = BorderStroke(1.dp, CoinGold.copy(alpha = 0.6f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(Icons.Filled.Key, contentDescription = null, tint = CoinGold, modifier = Modifier.size(16.dp))
                                                    Text(
                                                        text = "SHARED CRYPTOGRAPHIC KEY (HMAC-SHA256)",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = CoinGold
                                                    )
                                                }
                                                IconButton(
                                                    onClick = {
                                                        clipboard.setText(AnnotatedString(lobbyState.sharedKey))
                                                        keyCopied = true
                                                    },
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .testTag("lan_copy_shared_key_button")
                                                ) {
                                                    Icon(
                                                        imageVector = if (keyCopied) Icons.Filled.CheckCircle else Icons.Filled.ContentCopy,
                                                        contentDescription = "Copy shared key",
                                                        tint = if (keyCopied) GemEmerald else NeonCyan,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = lobbyState.sharedKey,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                                color = NeonCyan
                                            )
                                            Text(
                                                text = "Share this key only with players you trust. Every player must enter it to verify and join (never sent over the network).",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = GunmetalDark,
                        border = BorderStroke(1.dp, GemEmerald.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Shared Fair Rewards: Every player uses the exact same reward formula, earning Coins based directly on their own Kills & Score.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Groups, null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = "CONNECTED SQUAD (${lobbyState.players.size}/$LAN_MAX_PLAYERS)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }
                }

                items(lobbyState.players, key = { it.playerId }) { player ->
                    LanSquadPlayerCard(player = player, isLocal = player.playerId == lobbyState.localPlayerId)
                }

                // Lobby Chat Panel (#11)
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("SQUAD CHAT", style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                            if (lobbyState.chatMessages.isEmpty()) {
                                Text(
                                    text = "No messages yet. Say hello to your squad!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                lobbyState.chatMessages.takeLast(8).forEach { msg ->
                                    Text(
                                        text = "${msg.senderDisplayName} #${msg.senderIdCode}: ${msg.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = chatDraft,
                                    onValueChange = { chatDraft = it.take(140) },
                                    placeholder = { Text("Send message...") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("lan_lobby_chat_input"),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = SlateBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    )
                                )
                                IconButton(
                                    onClick = {
                                        val trimmed = chatDraft.trim()
                                        if (trimmed.isNotEmpty()) {
                                            onSendChatMessage(trimmed)
                                            chatDraft = ""
                                        }
                                    },
                                    modifier = Modifier.size(48.dp).testTag("lan_lobby_chat_send")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message", tint = NeonCyan)
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Actions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (lobbyState.role == LanRole.HOST) {
                    Button(
                        onClick = onStartMatch,
                        enabled = lobbyState.players.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lan_start_match_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GemEmerald, contentColor = VoidBlack),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 13.dp)
                    ) {
                        Icon(Icons.Filled.PlayArrow, null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("START FIGHT (${lobbyState.players.size}/$LAN_MAX_PLAYERS)", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = NeonCyan, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(lobbyState.statusText, style = MaterialTheme.typography.labelMedium, color = NeonCyan)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onLeave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lan_leave_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = if (lobbyState.role == LanRole.HOST) "CLOSE LAN ROOM" else "LEAVE LOBBY",
                        style = MaterialTheme.typography.labelLarge,
                        color = DangerCrimson
                    )
                }
            }
        }
    }

    pendingKeyRoom?.let { targetRoom ->
        val validModalKey = LanCryptoAuth.isValidKeyFormat(modalKeyInput)
        AlertDialog(
            onDismissRequest = { pendingKeyRoom = null },
            containerColor = GunmetalSurface,
            title = {
                Text("Verify Shared Cryptographic Key", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter the 256-bit shared key from ${targetRoom.hostDisplayName} #${targetRoom.hostIdCode} to join ${targetRoom.missionTitle}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = modalKeyInput,
                        onValueChange = { modalKeyInput = it },
                        label = { Text("Shared Key (64 hex chars)") },
                        singleLine = false,
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lan_modal_key_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CoinGold,
                            unfocusedBorderColor = SlateBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    if (modalKeyInput.isNotBlank() && !validModalKey) {
                        Text(
                            text = "Key must contain 64 hexadecimal characters (dashes and spaces allowed).",
                            style = MaterialTheme.typography.labelSmall,
                            color = DangerCrimson
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingKeyRoom = null
                        tryJoin(targetRoom.hostAddress, targetRoom.port, modalKeyInput)
                    },
                    enabled = validModalKey,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack)
                ) {
                    Text("VERIFY & JOIN", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingKeyRoom = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DiscoveredLanRoomCard(
    room: LanDiscoveredRoom,
    onJoin: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Key, contentDescription = "Shared Key Required", tint = CoinGold, modifier = Modifier.size(15.dp))
                    Text(room.missionTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    if (room.isInfiniteWaves) {
                        Text("• ∞", style = MaterialTheme.typography.labelSmall, color = PlasmaViolet)
                    }
                }
                Text(
                    text = "${room.missionCategory} • Host: ${room.hostDisplayName} #${room.hostIdCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "${room.hostAddress}:${room.port} • ${room.playerCount}/${room.maxPlayers} Players",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }

            Button(
                onClick = onJoin,
                enabled = room.playerCount < room.maxPlayers,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(if (room.playerCount >= room.maxPlayers) "FULL" else "JOIN", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun LanSquadPlayerCard(
    player: LanPlayerLoadout,
    isLocal: Boolean
) {
    val weaponName = WeaponCatalog.byId(player.weaponId).name
    val skinSpec = SkinCatalog.playerSkinById(player.playerSkinId)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = GunmetalElevated,
        border = BorderStroke(
            1.dp,
            if (isLocal) NeonCyan.copy(alpha = 0.65f) else SlateBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "${player.displayName} #${player.idCode}",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    if (player.isHost) {
                        Surface(shape = RoundedCornerShape(6.dp), color = CoinGold.copy(alpha = 0.2f)) {
                            Text("HOST", style = MaterialTheme.typography.labelSmall, color = CoinGold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                    if (isLocal) {
                        Surface(shape = RoundedCornerShape(6.dp), color = NeonCyan.copy(alpha = 0.2f)) {
                            Text("YOU", style = MaterialTheme.typography.labelSmall, color = NeonCyan, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
                Text(
                    text = "$weaponName • Suit: ${skinSpec.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
