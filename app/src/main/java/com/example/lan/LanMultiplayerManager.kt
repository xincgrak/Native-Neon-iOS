package com.example.lan

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.util.Log
import com.example.game.engine.CombatRenderState
import com.example.game.model.ArenaObstacle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

class LanMultiplayerManager(
    context: Context,
    private val onRemoteMatchStarted: (LanMissionDescriptor, List<LanPlayerLoadout>, String) -> Unit,
    private val onRemoteStateReceived: (CombatRenderState) -> Unit,
    private val onLanDisconnected: (String) -> Unit
) {
    companion object {
        private const val TAG = "LanMultiplayer"
    }

    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _lobbyState = MutableStateFlow(LanLobbyUiState())
    val lobbyState: StateFlow<LanLobbyUiState> = _lobbyState.asStateFlow()

    private val _discoveredRooms = MutableStateFlow<List<LanDiscoveredRoom>>(emptyList())
    val discoveredRooms: StateFlow<List<LanDiscoveredRoom>> = _discoveredRooms.asStateFlow()

    // Host-side runtime state
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var hostSharedKey: String = ""
    private var hostSharedKeyBytes: ByteArray? = null
    private var hostId: String = ""
    private val connectedClients = CopyOnWriteArrayList<ClientPeer>()
    private val latestPeerInputs = ConcurrentHashMap<String, LanCombatInput>()
    private val peerPendingDash = ConcurrentHashMap<String, Boolean>()
    private val peerPendingReload = ConcurrentHashMap<String, Boolean>()
    private val peerPendingOverdrive = ConcurrentHashMap<String, Boolean>()

    // Client-side runtime state
    private val discoverySessionId = AtomicLong(0L)
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var nsdResolveChannel: Channel<Pair<Long, NsdServiceInfo>>? = null
    private var nsdResolveJob: Job? = null
    private val clientSessionSeq = AtomicLong(0L)
    @Volatile private var clientSocket: Socket? = null
    @Volatile private var clientWriter: BufferedWriter? = null
    private var clientReadJob: Job? = null
    private var clientWriterJob: Job? = null
    @Volatile private var clientLocalPlayerId: String = ""
    @Volatile private var clientMissionObstacles: List<ArenaObstacle> = emptyList()
    @Volatile private var clientFallbackWeaponId: String = "pulse_pistol"
    private val clientPendingInput = AtomicReference<LanCombatInput?>(null)
    private val clientPendingDash = AtomicBoolean(false)
    private val clientPendingReload = AtomicBoolean(false)
    private val clientPendingOverdrive = AtomicBoolean(false)
    private var clientInputWake = Channel<Unit>(Channel.CONFLATED)

    // Retry & mid-match reconnect tracking
    private enum class LastLanAction { HOST, JOIN, DISCOVERY }
    @Volatile private var lastLanAction: LastLanAction? = null
    @Volatile private var lastHostMission: LanMissionDescriptor? = null
    @Volatile private var lastHostProfile: LanPlayerLoadout? = null
    @Volatile private var lastJoinAddress: String = ""
    @Volatile private var lastJoinPort: Int = 0
    @Volatile private var lastJoinSharedKey: String = ""
    @Volatile private var lastJoinProfile: LanPlayerLoadout? = null
    @Volatile private var matchStartedForCurrentHost: Boolean = false
    @Volatile private var activeMatchRoster: List<LanPlayerLoadout> = emptyList()

    private class ClientPeer(
        val playerId: String,
        val loadout: LanPlayerLoadout,
        val socket: Socket,
        val writer: BufferedWriter
    ) {
        val controlQueue = ConcurrentLinkedQueue<JSONObject>()
        val latestState = AtomicReference<JSONObject?>(null)
        val wakeSignal = Channel<Unit>(Channel.CONFLATED)
        var writerJob: Job? = null

        fun enqueueControl(msg: JSONObject) {
            controlQueue.offer(msg)
            wakeSignal.trySend(Unit)
        }

        fun enqueueState(stateMsg: JSONObject) {
            latestState.set(stateMsg)
            wakeSignal.trySend(Unit)
        }

        fun close() {
            writerJob?.cancel()
            wakeSignal.close()
            controlQueue.clear()
            latestState.set(null)
        }
    }

    fun startHosting(
        mission: LanMissionDescriptor,
        hostProfile: LanPlayerLoadout
    ) {
        stopAll(notifyDisconnect = false, clearRetryHistory = false)
        lastLanAction = LastLanAction.HOST
        lastHostMission = mission
        lastHostProfile = hostProfile
        matchStartedForCurrentHost = false
        activeMatchRoster = emptyList()

        val generatedKey = LanCryptoAuth.generateSharedKey()
        hostSharedKey = generatedKey
        hostSharedKeyBytes = LanCryptoAuth.decodeKeyBytes(generatedKey)
        val assignedHostId = "host_${UUID.randomUUID().toString().take(8)}"
        hostId = assignedHostId
        val hostEntry = hostProfile.copy(playerId = assignedHostId, isHost = true)
        val localIp = resolveLocalIpv4Address() ?: "127.0.0.1"

        try {
            val srv = ServerSocket(0)
            serverSocket = srv
            val port = srv.localPort

            _lobbyState.value = LanLobbyUiState(
                role = LanRole.HOST,
                localPlayerId = assignedHostId,
                hostAddress = localIp,
                port = port,
                sharedKey = generatedKey,
                mission = mission,
                players = listOf(hostEntry),
                statusText = "Hosting on $localIp:$port (1/$LAN_MAX_PLAYERS players)",
                errorText = null,
                canRetry = false
            )

            acquireMulticastLock()
            registerNsdService(mission, hostEntry, port)

            acceptJob = scope.launch {
                while (isActive && !srv.isClosed) {
                    val socket = runCatching { srv.accept() }.getOrNull() ?: break
                    launch { handleIncomingClient(socket, mission, hostEntry) }
                }
            }
        } catch (err: Exception) {
            Log.e(TAG, "Failed to host LAN room", err)
            _lobbyState.value = LanLobbyUiState(
                role = LanRole.NONE,
                errorText = "Unable to open LAN server socket: ${err.localizedMessage ?: "Network error"}",
                canRetry = true
            )
        }
    }

    private suspend fun handleIncomingClient(
        socket: Socket,
        mission: LanMissionDescriptor,
        hostEntry: LanPlayerLoadout
    ) {
        try {
            socket.tcpNoDelay = true
            socket.soTimeout = 12_000
            val reader = BufferedReader(InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))

            val challengeNonce = LanCryptoAuth.generateChallengeNonce()
            sendLine(writer, JSONObject().apply {
                put("type", "AUTH_CHALLENGE")
                put("algo", LanCryptoAuth.ALGORITHM_LABEL)
                put("nonce", challengeNonce)
            })

            val joinLine = reader.readLine() ?: run {
                socket.close()
                return
            }
            val joinObj = runCatching { JSONObject(joinLine) }.getOrNull()
            if (joinObj == null || joinObj.optString("type") != "JOIN_REQ") {
                sendLine(writer, JSONObject().apply {
                    put("type", "JOIN_REJECTED")
                    put("reason", "Invalid handshake packet.")
                })
                socket.close()
                return
            }

            if (1 + connectedClients.size >= LAN_MAX_PLAYERS) {
                sendLine(writer, JSONObject().apply {
                    put("type", "JOIN_REJECTED")
                    put("reason", "Room is full ($LAN_MAX_PLAYERS/$LAN_MAX_PLAYERS players).")
                })
                socket.close()
                return
            }

            val rawLoadoutJson = joinObj.optJSONObject("loadout") ?: run {
                sendLine(writer, JSONObject().apply {
                    put("type", "JOIN_REJECTED")
                    put("reason", "Missing player loadout.")
                })
                socket.close()
                return
            }
            val rawIncoming = LanPlayerLoadout.fromJson(rawLoadoutJson)
            val incomingUser = rawIncoming.username.trim()
            val incomingCode = rawLoadoutJson.optString("idc", "").trim()
            if (incomingUser.isBlank() || !incomingCode.matches(Regex("\\d{3}"))) {
                sendLine(writer, JSONObject().apply {
                    put("type", "JOIN_REJECTED")
                    put("reason", "Enter a valid username and 3-digit ID code (000–999) to join.")
                })
                socket.close()
                return
            }

            val keyBytes = hostSharedKeyBytes
            val keyProof = joinObj.optString("keyProof", "")
            val verified = keyBytes != null && LanCryptoAuth.verifyProof(
                keyBytes = keyBytes,
                challengeNonceHex = challengeNonce,
                username = incomingUser,
                idCode = incomingCode,
                candidateProofHex = keyProof
            )
            if (!verified) {
                sendLine(writer, JSONObject().apply {
                    put("type", "JOIN_REJECTED")
                    put("reason", "Cryptographic key verification failed. Enter the host's shared key.")
                })
                socket.close()
                return
            }

            // Prevent impersonating host or another player with the exact same username#idCode
            val conflictsWithHost = hostEntry.identityKey == rawIncoming.identityKey
            val conflictsWithConnected = connectedClients.any { it.loadout.identityKey == rawIncoming.identityKey }
            val existingMatchSlot = if (matchStartedForCurrentHost) {
                activeMatchRoster.firstOrNull {
                    !it.isHost &&
                        it.username.equals(incomingUser, ignoreCase = true) &&
                        it.idCode == incomingCode
                }
            } else {
                null
            }
            if (conflictsWithHost || (conflictsWithConnected && existingMatchSlot == null)) {
                sendLine(writer, JSONObject().apply {
                    put("type", "JOIN_REJECTED")
                    put("reason", "Player ID $incomingUser#$incomingCode is already in this room.")
                })
                socket.close()
                return
            }

            val peerId = existingMatchSlot?.playerId ?: "peer_${UUID.randomUUID().toString().take(8)}"
            val rawLoadout = rawIncoming.copy(playerId = peerId, isHost = false)

            // Replace stale socket for same peerId if reconnecting
            connectedClients.filter { it.playerId == peerId }.forEach { oldPeer ->
                connectedClients.remove(oldPeer)
                runCatching { oldPeer.socket.close() }
            }

            val peer = ClientPeer(peerId, rawLoadout, socket, writer)
            peer.writerJob = scope.launch {
                for (@Suppress("UNUSED_VARIABLE") signal in peer.wakeSignal) {
                    if (!isActive || peer.socket.isClosed) break
                    var failed = false
                    while (true) {
                        val ctrl = peer.controlQueue.poll() ?: break
                        if (!sendLine(peer.writer, ctrl)) {
                            failed = true
                            break
                        }
                    }
                    if (failed) {
                        runCatching { peer.socket.close() }
                        break
                    }
                    val stateMsg = peer.latestState.getAndSet(null)
                    if (stateMsg != null && !sendLine(peer.writer, stateMsg)) {
                        runCatching { peer.socket.close() }
                        break
                    }
                }
            }
            connectedClients.add(peer)
            socket.soTimeout = 0

            peer.enqueueControl(JSONObject().apply {
                put("type", "JOIN_ACCEPTED")
                put("assignedId", peerId)
                put("mission", mission.toJson())
            })

            if (matchStartedForCurrentHost && activeMatchRoster.isNotEmpty()) {
                peer.enqueueControl(JSONObject().apply {
                    put("type", "MATCH_START")
                    put("mission", mission.toJson())
                    put("players", JSONArray(activeMatchRoster.map { it.toJson() }))
                })
            } else {
                broadcastLobbyRoster(mission, hostEntry)
            }

            while (!socket.isClosed) {
                val line = reader.readLine() ?: break
                val msg = runCatching { JSONObject(line) }.getOrNull() ?: continue
                when (msg.optString("type")) {
                    "INPUT" -> {
                        val input = LanCombatInput.fromJson(msg)
                        latestPeerInputs[peerId] = input
                        if (input.dashRequested) peerPendingDash[peerId] = true
                        if (input.reloadRequested) peerPendingReload[peerId] = true
                        if (input.overdriveRequested) peerPendingOverdrive[peerId] = true
                    }
                    "CHAT" -> {
                        val cleanText = msg.optString("txt").trim().take(160)
                        if (cleanText.isNotEmpty()) {
                            val chat = LanChatMessage(
                                id = UUID.randomUUID().toString().take(8),
                                senderId = peerId,
                                senderDisplayName = rawLoadout.displayName,
                                senderIdCode = rawLoadout.idCode,
                                text = cleanText,
                                timestampMs = System.currentTimeMillis()
                            )
                            appendAndBroadcastChat(chat)
                        }
                    }
                }
            }
        } catch (err: Exception) {
            Log.w(TAG, "Peer socket closed: ${err.message}")
        } finally {
            val removed = connectedClients.filter { it.socket === socket }
            if (removed.isNotEmpty()) {
                connectedClients.removeAll(removed.toSet())
                removed.forEach { peer ->
                    peer.close()
                    latestPeerInputs.remove(peer.playerId)
                    peerPendingDash.remove(peer.playerId)
                    peerPendingReload.remove(peer.playerId)
                    peerPendingOverdrive.remove(peer.playerId)
                }
                val currentMission = _lobbyState.value.mission
                val currentHost = _lobbyState.value.players.firstOrNull { it.isHost }
                if (currentMission != null && currentHost != null && !matchStartedForCurrentHost) {
                    broadcastLobbyRoster(currentMission, currentHost)
                }
            }
            runCatching { socket.close() }
        }
    }

    private fun broadcastLobbyRoster(mission: LanMissionDescriptor, hostEntry: LanPlayerLoadout) {
        val roster = listOf(hostEntry) + connectedClients.map { it.loadout }
        val lobbyMsg = JSONObject().apply {
            put("type", "LOBBY_SYNC")
            put("mission", mission.toJson())
            put("players", JSONArray(roster.map { it.toJson() }))
        }
        _lobbyState.update { state ->
            state.copy(
                players = roster,
                statusText = "Hosting on ${state.hostAddress}:${state.port} (${roster.size}/$LAN_MAX_PLAYERS players)"
            )
        }
        connectedClients.forEach { peer ->
            peer.enqueueControl(lobbyMsg)
        }
    }

    fun broadcastMatchStart(mission: LanMissionDescriptor, roster: List<LanPlayerLoadout>) {
        // Stop NSD broadcast during active fight so new joins don't arrive mid-match
        unregisterNsdService()
        matchStartedForCurrentHost = true
        activeMatchRoster = roster
        val msg = JSONObject().apply {
            put("type", "MATCH_START")
            put("mission", mission.toJson())
            put("players", JSONArray(roster.map { it.toJson() }))
        }
        connectedClients.forEach { peer ->
            peer.enqueueControl(msg)
        }
    }

    fun consumePeerInput(playerId: String): LanCombatInput {
        val base = latestPeerInputs[playerId] ?: LanCombatInput()
        val dash = peerPendingDash.remove(playerId) == true
        val reload = peerPendingReload.remove(playerId) == true
        val overdrive = peerPendingOverdrive.remove(playerId) == true
        return base.copy(
            dashRequested = dash,
            reloadRequested = reload,
            overdriveRequested = overdrive
        )
    }

    fun activePeerIds(): Set<String> = connectedClients.map { it.playerId }.toSet()

    fun broadcastCombatState(state: CombatRenderState) {
        if (connectedClients.isEmpty()) return
        val payload = LanStateSerializer.encodeState(state)
        connectedClients.forEach { peer ->
            peer.enqueueState(payload)
        }
    }

    fun startDiscovery() {
        stopDiscovery()
        acquireMulticastLock()
        _discoveredRooms.value = emptyList()
        if (_lobbyState.value.role == LanRole.NONE) {
            lastLanAction = LastLanAction.DISCOVERY
            _lobbyState.update { it.copy(errorText = null, canRetry = false) }
        }
        val manager = nsdManager ?: run {
            _lobbyState.update {
                it.copy(
                    errorText = "Network service discovery unavailable on this device. Join using Host IP & Port instead.",
                    canRetry = true
                )
            }
            return
        }

        val sessionGen = discoverySessionId.incrementAndGet()
        val resolveCh = Channel<Pair<Long, NsdServiceInfo>>(Channel.UNLIMITED)
        nsdResolveChannel = resolveCh
        nsdResolveJob = scope.launch {
            for ((gen, serviceInfo) in resolveCh) {
                if (!isActive || discoverySessionId.get() != gen) continue
                val done = CompletableDeferred<Unit>()
                val started = runCatching {
                    @Suppress("DEPRECATION")
                    manager.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                            Log.w(TAG, "NSD resolve failed: $errorCode")
                            done.complete(Unit)
                        }

                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            if (discoverySessionId.get() == gen) {
                                @Suppress("DEPRECATION")
                                val hostIp = resolved.host?.hostAddress
                                val port = resolved.port
                                if (!hostIp.isNullOrBlank() && port > 0) {
                                    val attrs = resolved.attributes
                                    fun attr(key: String, default: String): String =
                                        attrs[key]?.toString(StandardCharsets.UTF_8) ?: default

                                    val room = LanDiscoveredRoom(
                                        serviceName = resolved.serviceName,
                                        hostAddress = hostIp,
                                        port = port,
                                        hostDisplayName = attr("host", "Host"),
                                        hostUsername = attr("user", "player"),
                                        hostIdCode = attr("idc", "100"),
                                        missionTitle = attr("title", "LAN Room"),
                                        missionCategory = attr("cat", "Custom Stage"),
                                        playerCount = attr("cnt", "1").toIntOrNull() ?: 1,
                                        maxPlayers = LAN_MAX_PLAYERS,
                                        isInfiniteWaves = attr("inf", "0") == "1"
                                    )
                                    _discoveredRooms.update { existing ->
                                        (existing.filterNot { it.hostAddress == hostIp && it.port == port } + room)
                                            .sortedBy { it.missionTitle }
                                    }
                                }
                            }
                            done.complete(Unit)
                        }
                    })
                }.isSuccess
                if (started) {
                    withTimeoutOrNull(2500L) { done.await() }
                }
            }
        }

        val targetType = LAN_SERVICE_TYPE.trimEnd('.')
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {
                Log.d(TAG, "NSD discovery started for $serviceType")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (serviceInfo.serviceType.trimEnd('.') != targetType) return
                if (discoverySessionId.get() != sessionGen) return
                nsdResolveChannel?.trySend(sessionGen to serviceInfo)
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                if (discoverySessionId.get() != sessionGen) return
                _discoveredRooms.update { list ->
                    list.filterNot { it.serviceName == serviceInfo.serviceName }
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                Log.w(TAG, "NSD startDiscovery failed: $errorCode")
                if (discoverySessionId.get() == sessionGen) {
                    _lobbyState.update {
                        it.copy(
                            errorText = "Wi-Fi room scan failed (code $errorCode). Tap Retry or join by IP.",
                            canRetry = true
                        )
                    }
                }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        discoveryListener = listener
        runCatching {
            manager.discoverServices(LAN_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }.onFailure { err ->
            _lobbyState.update {
                it.copy(
                    errorText = "Unable to start Wi-Fi room scan: ${err.localizedMessage ?: "Network error"}",
                    canRetry = true
                )
            }
        }
    }

    fun stopDiscovery() {
        discoverySessionId.incrementAndGet()
        nsdResolveJob?.cancel()
        nsdResolveJob = null
        nsdResolveChannel?.close()
        nsdResolveChannel = null
        val listener = discoveryListener ?: return
        discoveryListener = null
        runCatching {
            nsdManager?.stopServiceDiscovery(listener)
        }
    }

    fun joinRoom(
        hostAddress: String,
        port: Int,
        sharedKey: String,
        localProfile: LanPlayerLoadout
    ) {
        stopAll(notifyDisconnect = false, clearRetryHistory = false)
        val trimmedHost = hostAddress.trim()
        val keyBytes = LanCryptoAuth.decodeKeyBytes(sharedKey)
        if (keyBytes == null) {
            _lobbyState.value = LanLobbyUiState(
                role = LanRole.NONE,
                errorText = "Enter the host's valid 256-bit shared cryptographic key (64 hex characters).",
                canRetry = false
            )
            return
        }
        lastLanAction = LastLanAction.JOIN
        lastJoinAddress = trimmedHost
        lastJoinPort = port
        lastJoinSharedKey = LanCryptoAuth.formatKey(sharedKey)
        lastJoinProfile = localProfile

        _lobbyState.value = LanLobbyUiState(
            role = LanRole.CLIENT,
            hostAddress = trimmedHost,
            port = port,
            isConnecting = true,
            statusText = "Verifying shared key with $trimmedHost:$port...",
            errorText = null,
            canRetry = false
        )

        clientFallbackWeaponId = localProfile.weaponId
        val mySessionId = clientSessionSeq.incrementAndGet()
        clientPendingInput.set(null)
        clientPendingDash.set(false)
        clientPendingReload.set(false)
        clientPendingOverdrive.set(false)
        clientInputWake.close()
        clientInputWake = Channel(Channel.CONFLATED)

        clientReadJob = scope.launch {
            var socket: Socket? = null
            var matchFinishedNormally = false
            try {
                val s = Socket()
                s.connect(InetSocketAddress(trimmedHost, port), 4500)
                s.tcpNoDelay = true
                socket = s
                if (clientSessionSeq.get() != mySessionId) {
                    runCatching { s.close() }
                    return@launch
                }
                clientSocket = s

                val reader = BufferedReader(InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8))
                clientWriter = writer

                val challengeLine = reader.readLine()
                    ?: throw IllegalStateException("Host closed the connection before authentication.")
                val challengeObj = JSONObject(challengeLine)
                if (challengeObj.optString("type") != "AUTH_CHALLENGE" ||
                    challengeObj.optString("algo") != LanCryptoAuth.ALGORITHM_LABEL
                ) {
                    throw IllegalStateException("Host did not provide a valid HMAC-SHA256 challenge.")
                }
                val nonce = challengeObj.optString("nonce", "")
                if (!LanCryptoAuth.isValidNonceFormat(nonce)) {
                    throw IllegalStateException("Host sent an invalid authentication challenge.")
                }

                val keyProof = LanCryptoAuth.computeProof(
                    keyBytes = keyBytes,
                    challengeNonceHex = nonce,
                    username = localProfile.username,
                    idCode = localProfile.idCode
                )
                sendLine(writer, JSONObject().apply {
                    put("type", "JOIN_REQ")
                    put("keyProof", keyProof)
                    put("loadout", localProfile.toJson())
                })

                val firstLine = reader.readLine()
                    ?: throw IllegalStateException("Host closed the connection.")
                val firstObj = JSONObject(firstLine)
                if (firstObj.optString("type") == "JOIN_REJECTED") {
                    val reason = firstObj.optString("reason", "Connection rejected by host.")
                    if (clientSessionSeq.get() == mySessionId) {
                        _lobbyState.value = LanLobbyUiState(
                            role = LanRole.NONE,
                            errorText = reason,
                            canRetry = true
                        )
                        runCatching { s.close() }
                        withContext(Dispatchers.Main) {
                            if (clientSessionSeq.get() == mySessionId) {
                                onLanDisconnected(reason)
                            }
                        }
                    }
                    return@launch
                }
                if (firstObj.optString("type") != "JOIN_ACCEPTED") {
                    throw IllegalStateException("Unexpected response from host.")
                }

                val assignedId = firstObj.optString("assignedId")
                clientLocalPlayerId = assignedId
                val mission = LanMissionDescriptor.fromJson(firstObj.getJSONObject("mission"))
                clientMissionObstacles = mission.toLaunchConfig().stageSpec.obstacles

                _lobbyState.value = LanLobbyUiState(
                    role = LanRole.CLIENT,
                    localPlayerId = assignedId,
                    hostAddress = trimmedHost,
                    port = port,
                    mission = mission,
                    isConnecting = false,
                    statusText = "Connected! Waiting for host to start..."
                )

                clientWriterJob?.cancel()
                val wakeChannel = clientInputWake
                clientWriterJob = scope.launch {
                    var lastContinuousSentMs = 0L
                    for (@Suppress("UNUSED_VARIABLE") wake in wakeChannel) {
                        if (!isActive || clientSessionSeq.get() != mySessionId || s.isClosed) break
                        val dash = clientPendingDash.getAndSet(false)
                        val reload = clientPendingReload.getAndSet(false)
                        val overdrive = clientPendingOverdrive.getAndSet(false)
                        val baseInput = clientPendingInput.get() ?: LanCombatInput()
                        val hasAction = dash || reload || overdrive
                        if (!hasAction) {
                            val now = System.currentTimeMillis()
                            val elapsed = now - lastContinuousSentMs
                            if (elapsed < 26L) {
                                kotlinx.coroutines.delay(26L - elapsed)
                            }
                        }
                        if (!isActive || clientSessionSeq.get() != mySessionId || s.isClosed) break
                        val finalInput = (clientPendingInput.get() ?: baseInput).copy(
                            dashRequested = dash || clientPendingDash.getAndSet(false),
                            reloadRequested = reload || clientPendingReload.getAndSet(false),
                            overdriveRequested = overdrive || clientPendingOverdrive.getAndSet(false)
                        ).sanitized()
                        lastContinuousSentMs = System.currentTimeMillis()
                        val payload = finalInput.toJson().apply { put("type", "INPUT") }
                        if (!sendLine(writer, payload)) {
                            runCatching { s.close() }
                            break
                        }
                    }
                }

                var disconnectReason = "Disconnected from LAN host."
                while (isActive && !s.isClosed && clientSessionSeq.get() == mySessionId) {
                    val line = reader.readLine() ?: break
                    val msg = runCatching { JSONObject(line) }.getOrNull() ?: continue
                    when (msg.optString("type")) {
                        "LOBBY_SYNC" -> {
                            val syncedMission = LanMissionDescriptor.fromJson(msg.getJSONObject("mission"))
                            clientMissionObstacles = syncedMission.toLaunchConfig().stageSpec.obstacles
                            val playersArr = msg.optJSONArray("players") ?: JSONArray()
                            val roster = buildList {
                                for (i in 0 until playersArr.length()) {
                                    playersArr.optJSONObject(i)?.let { add(LanPlayerLoadout.fromJson(it)) }
                                }
                            }
                            _lobbyState.update {
                                it.copy(
                                    mission = syncedMission,
                                    players = roster,
                                    statusText = "In Lobby (${roster.size}/$LAN_MAX_PLAYERS) • Waiting for Host"
                                )
                            }
                        }
                        "MATCH_START" -> {
                            val startMission = LanMissionDescriptor.fromJson(msg.getJSONObject("mission"))
                            clientMissionObstacles = startMission.toLaunchConfig().stageSpec.obstacles
                            val playersArr = msg.optJSONArray("players") ?: JSONArray()
                            val roster = buildList {
                                for (i in 0 until playersArr.length()) {
                                    playersArr.optJSONObject(i)?.let { add(LanPlayerLoadout.fromJson(it)) }
                                }
                            }
                            withContext(Dispatchers.Main) {
                                if (clientSessionSeq.get() == mySessionId) {
                                    onRemoteMatchStarted(startMission, roster, assignedId)
                                }
                            }
                        }
                        "STATE" -> {
                            val combatState = LanStateSerializer.decodeState(
                                obj = msg,
                                localPlayerId = clientLocalPlayerId,
                                obstacles = clientMissionObstacles,
                                fallbackWeaponId = clientFallbackWeaponId
                            )
                            if (combatState.isFinished) {
                                matchFinishedNormally = true
                            }
                            withContext(Dispatchers.Main) {
                                if (clientSessionSeq.get() == mySessionId) {
                                    onRemoteStateReceived(combatState)
                                }
                            }
                        }
                        "CHAT" -> {
                            val chat = LanChatMessage.fromJson(msg)
                            if (chat.text.isNotBlank()) {
                                _lobbyState.update { state ->
                                    state.copy(chatMessages = (state.chatMessages + chat).takeLast(50))
                                }
                            }
                        }
                        "HOST_CLOSED" -> {
                            disconnectReason = msg.optString("reason", "Host closed the LAN session.")
                            break
                        }
                    }
                }

                if (clientSessionSeq.get() == mySessionId && !matchFinishedNormally) {
                    _lobbyState.value = LanLobbyUiState(
                        role = LanRole.NONE,
                        errorText = disconnectReason,
                        canRetry = true
                    )
                    withContext(Dispatchers.Main) {
                        if (clientSessionSeq.get() == mySessionId) {
                            onLanDisconnected(disconnectReason)
                        }
                    }
                }
            } catch (err: Exception) {
                if (clientSessionSeq.get() == mySessionId && !matchFinishedNormally) {
                    Log.w(TAG, "LAN client error: ${err.message}")
                    val message = when {
                        err is java.net.SocketTimeoutException -> "Timed out reaching host at $trimmedHost:$port."
                        err is java.net.ConnectException -> "Could not reach host at $trimmedHost:$port. Verify IP and Wi-Fi."
                        else -> err.localizedMessage ?: "Could not connect to LAN room."
                    }
                    _lobbyState.value = LanLobbyUiState(
                        role = LanRole.NONE,
                        errorText = message,
                        canRetry = true
                    )
                    withContext(Dispatchers.Main) {
                        if (clientSessionSeq.get() == mySessionId) {
                            onLanDisconnected(message)
                        }
                    }
                }
            } finally {
                runCatching { socket?.close() }
                if (clientSessionSeq.get() == mySessionId) {
                    clientWriterJob?.cancel()
                    clientWriterJob = null
                    if (clientSocket === socket) {
                        clientSocket = null
                        clientWriter = null
                    }
                }
            }
        }
    }

    fun sendClientInput(input: LanCombatInput) {
        if (clientWriter == null) return
        val safe = input.sanitized()
        clientPendingInput.set(safe)
        if (safe.dashRequested) clientPendingDash.set(true)
        if (safe.reloadRequested) clientPendingReload.set(true)
        if (safe.overdriveRequested) clientPendingOverdrive.set(true)
        clientInputWake.trySend(Unit)
    }

    fun sendChatMessage(sender: LanPlayerLoadout, text: String) {
        val clean = text.trim().take(160)
        if (clean.isEmpty()) return
        val role = _lobbyState.value.role
        if (role == LanRole.HOST) {
            val chat = LanChatMessage(
                id = UUID.randomUUID().toString().take(8),
                senderId = hostId.ifBlank { sender.playerId },
                senderDisplayName = sender.displayName,
                senderIdCode = sender.idCode,
                text = clean,
                timestampMs = System.currentTimeMillis()
            )
            appendAndBroadcastChat(chat)
        } else if (role == LanRole.CLIENT) {
            val writer = clientWriter ?: return
            scope.launch {
                val payload = JSONObject().apply {
                    put("type", "CHAT")
                    put("txt", clean)
                }
                sendLine(writer, payload)
            }
        }
    }

    private fun appendAndBroadcastChat(chat: LanChatMessage) {
        _lobbyState.update { state ->
            state.copy(chatMessages = (state.chatMessages + chat).takeLast(50))
        }
        val packet = chat.toJson().apply { put("type", "CHAT") }
        connectedClients.forEach { peer ->
            peer.enqueueControl(packet)
        }
    }

    fun clearError() {
        _lobbyState.update { it.copy(errorText = null, canRetry = false) }
    }

    fun hasLastJoinTarget(): Boolean = lastJoinAddress.isNotBlank() && lastJoinPort in 1..65535

    fun reconnectLastJoin(localProfile: LanPlayerLoadout): Boolean {
        if (!hasLastJoinTarget() || !LanCryptoAuth.isValidKeyFormat(lastJoinSharedKey)) return false
        joinRoom(
            hostAddress = lastJoinAddress,
            port = lastJoinPort,
            sharedKey = lastJoinSharedKey,
            localProfile = localProfile
        )
        return true
    }

    fun retryLastAction() {
        when (lastLanAction) {
            LastLanAction.HOST -> {
                val mission = lastHostMission
                val profile = lastHostProfile
                if (mission != null && profile != null) {
                    startHosting(mission, profile)
                }
            }
            LastLanAction.JOIN -> {
                val profile = lastJoinProfile
                if (lastJoinAddress.isNotBlank() &&
                    lastJoinPort in 1..65535 &&
                    LanCryptoAuth.isValidKeyFormat(lastJoinSharedKey) &&
                    profile != null
                ) {
                    joinRoom(lastJoinAddress, lastJoinPort, lastJoinSharedKey, profile)
                } else {
                    startDiscovery()
                }
            }
            LastLanAction.DISCOVERY, null -> startDiscovery()
        }
    }

    fun stopAll(notifyDisconnect: Boolean = false, clearRetryHistory: Boolean = false) {
        stopDiscovery()
        unregisterNsdService()
        acceptJob?.cancel()
        acceptJob = null

        clientSessionSeq.incrementAndGet()
        clientWriterJob?.cancel()
        clientWriterJob = null
        clientReadJob?.cancel()
        clientReadJob = null
        clientInputWake.close()
        clientPendingInput.set(null)
        clientPendingDash.set(false)
        clientPendingReload.set(false)
        clientPendingOverdrive.set(false)

        runCatching { serverSocket?.close() }
        serverSocket = null
        hostSharedKey = ""
        hostSharedKeyBytes = null
        matchStartedForCurrentHost = false
        activeMatchRoster = emptyList()

        if (connectedClients.isNotEmpty()) {
            val closedNotice = JSONObject().apply {
                put("type", "HOST_CLOSED")
                put("reason", "Host closed the LAN session.")
            }
            connectedClients.forEach { peer ->
                peer.close()
                scope.launch {
                    sendLine(peer.writer, closedNotice)
                    runCatching { peer.socket.close() }
                }
            }
            connectedClients.clear()
        }
        latestPeerInputs.clear()
        peerPendingDash.clear()
        peerPendingReload.clear()
        peerPendingOverdrive.clear()

        runCatching { clientSocket?.close() }
        clientSocket = null
        clientWriter = null
        clientLocalPlayerId = ""

        if (clearRetryHistory) {
            lastLanAction = null
            lastHostMission = null
            lastHostProfile = null
            lastJoinAddress = ""
            lastJoinPort = 0
            lastJoinSharedKey = ""
            lastJoinProfile = null
        }

        releaseMulticastLock()
        _lobbyState.value = LanLobbyUiState()
        if (notifyDisconnect) {
            onLanDisconnected("LAN session closed.")
        }
    }

    private fun registerNsdService(
        mission: LanMissionDescriptor,
        hostEntry: LanPlayerLoadout,
        port: Int
    ) {
        unregisterNsdService()
        val manager = nsdManager ?: return
        val info = NsdServiceInfo().apply {
            serviceName = "NeonStriker-${hostEntry.username.take(8)}"
            serviceType = LAN_SERVICE_TYPE
            setPort(port)
            setAttribute("host", hostEntry.displayName.take(18))
            setAttribute("user", hostEntry.username.take(16))
            setAttribute("idc", hostEntry.idCode.take(3))
            setAttribute("title", mission.title.take(24))
            setAttribute("cat", mission.categoryLabel.take(14))
            setAttribute("cnt", "1")
            setAttribute("auth", "hmac256")
            setAttribute("inf", if (mission.isInfiniteWaves) "1" else "0")
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(nsdServiceInfo: NsdServiceInfo) {
                Log.d(TAG, "Registered LAN service: ${nsdServiceInfo.serviceName}")
            }

            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                Log.w(TAG, "NSD registration failed: $errorCode")
                _lobbyState.update {
                    it.copy(
                        errorText = "Wi-Fi broadcast failed (code $errorCode), but friends can still join via your IP & Port.",
                        canRetry = false
                    )
                }
            }

            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
        }
        registrationListener = listener
        runCatching {
            manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun unregisterNsdService() {
        val listener = registrationListener ?: return
        registrationListener = null
        runCatching {
            nsdManager?.unregisterService(listener)
        }
    }

    private fun acquireMulticastLock() {
        runCatching {
            if (multicastLock == null) {
                multicastLock = wifiManager?.createMulticastLock("NeonStrikerLanLock")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (multicastLock?.isHeld == false) {
                multicastLock?.acquire()
            }
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
    }

    private fun sendLine(writer: BufferedWriter, json: JSONObject): Boolean {
        return synchronized(writer) {
            runCatching {
                writer.write(json.toString())
                writer.newLine()
                writer.flush()
                true
            }.getOrDefault(false)
        }
    }

    private fun resolveLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            interfaces
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { addr -> addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
    }
}
