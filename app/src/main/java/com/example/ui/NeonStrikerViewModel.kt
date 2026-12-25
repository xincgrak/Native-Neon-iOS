package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.RewardedAdManager
import com.example.audio.CutsceneTtsEngine
import com.example.audio.MusicMode
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.audio.dsp.ShaderFrameClock
import com.example.billing.PlayBillingManager
import com.example.data.AdRewardGrantResult
import com.example.data.AppDatabase
import com.example.data.CloudSavePreferences
import com.example.data.CloudSaveRecord
import com.example.data.CloudSaveRepository
import com.example.data.DailyRewardClaimResult
import com.example.data.FortuneWheelSpinResult
import com.example.data.GameProfileSnapshot
import com.example.data.GameRepository
import com.example.data.GoogleAuthManager
import com.example.data.GoogleSignInOutcome
import com.example.data.IapGrantResult
import com.example.data.PlayerIdentityProfile
import com.example.data.ScreenOrientationMode
import com.example.game.engine.CombatEngine
import com.example.game.engine.CombatRenderState
import com.example.game.engine.CombatSoundEvent
import com.example.game.engine.MissionLaunchConfig
import com.example.lan.LanCombatInput
import com.example.lan.LanMissionDescriptor
import com.example.lan.LanMultiplayerManager
import com.example.lan.LanPlayerLoadout
import com.example.lan.LanRole
import com.example.lan.LanStageShareServer
import com.example.lan.StageShareState
import com.example.game.model.ChallengeMutator
import com.example.game.model.CurrencyType
import com.example.game.model.CustomChallengeConfig
import com.example.game.model.CustomRoomSpec
import com.example.game.model.CutsceneFilmSpec
import com.example.game.model.LiveEventSpec
import com.example.game.model.LoadingMode
import com.example.game.model.LoadingSceneState
import com.example.game.model.LoadingTipCatalog
import com.example.game.model.PlayerStatType
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.PresetChallengeSpec
import com.example.game.model.RewardedAdTarget
import com.example.game.model.RoomTemplatePreset
import com.example.game.model.ShopCategory
import com.example.game.model.ShopProductSpec
import com.example.game.model.SkinCatalog
import com.example.game.model.StageCatalog
import com.example.game.model.StageSpec
import com.example.game.model.StoryFilmCatalog
import com.example.game.model.UpgradeStatType
import com.example.game.model.WeaponCatalog
import com.example.ui.components.CloudSaveUiState
import com.example.ui.components.FortuneWheelUiState
import com.example.ui.screens.CombatErrorUiState
import com.example.ui.theme.NeonCyan
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.hypot

enum class AppTab {
    MAIN_MENU,
    ARMORY,
    PILOT,
    MISSIONS
}

sealed interface AppScreen {
    data class StartupSplash(val isReady: Boolean = false) : AppScreen
    data class Loading(
        val sceneState: LoadingSceneState,
        val pendingMission: MissionLaunchConfig? = null,
        val preparedEngine: CombatEngine? = null
    ) : AppScreen
    data class MainTabs(val activeTab: AppTab = AppTab.MAIN_MENU) : AppScreen
    data class Cutscene(
        val film: CutsceneFilmSpec,
        val pendingMission: MissionLaunchConfig? = null
    ) : AppScreen
    data class RoomEditor(val room: CustomRoomSpec) : AppScreen
    data class Shop(
        val category: ShopCategory = ShopCategory.GOLD_COINS,
        val showWheel: Boolean = false,
        val returnTab: AppTab = AppTab.MAIN_MENU
    ) : AppScreen
    data object LanLobby : AppScreen
    data object Combat : AppScreen
}

class NeonStrikerViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: GameRepository = GameRepository(
        dao = AppDatabase.getInstance(application).gameDao(),
        frameClock = ShaderFrameClock.create(application),
        onSyncMismatch = { handleClockMismatch() }
    )
    private val cloudPreferences = CloudSavePreferences(application)
    private val cloudSaveRepository = CloudSaveRepository(application)
    private val rewardedAdManager = RewardedAdManager(application)

    private val billingManager = PlayBillingManager(
        context = application,
        repository = repository,
        scope = viewModelScope,
        onGrantSuccess = { _, summary ->
            SoundEngine.playSfx(SoundEffect.VICTORY)
            showBanner("Purchase verified: $summary")
            scheduleCloudAutoSync()
        },
        onUiMessage = { message ->
            showBanner(message)
        }
    )

    val billingState = billingManager.uiState
    val adUiState = rewardedAdManager.uiState

    private val _wheelUiState = MutableStateFlow(FortuneWheelUiState())
    val wheelUiState: StateFlow<FortuneWheelUiState> = _wheelUiState.asStateFlow()

    val profile: StateFlow<GameProfileSnapshot> = repository.profileSnapshot
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GameProfileSnapshot(
                coins = ShaderFrameClock.defaultPitchStride(),
                gems = ShaderFrameClock.defaultGainStride()
            )
        )

    private val _currentScreen = MutableStateFlow<AppScreen>(
        AppScreen.StartupSplash(isReady = false)
    )
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _inspectedWeaponId = MutableStateFlow("pulse_pistol")
    val inspectedWeaponId: StateFlow<String> = _inspectedWeaponId.asStateFlow()

    private val _customChallenge = MutableStateFlow(CustomChallengeConfig())
    val customChallenge: StateFlow<CustomChallengeConfig> = _customChallenge.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _statusBannerSeq = MutableStateFlow(0L)
    val statusBannerSeq: StateFlow<Long> = _statusBannerSeq.asStateFlow()

    // Combat runtime state
    private val _combatState = MutableStateFlow<CombatRenderState?>(null)
    val combatState: StateFlow<CombatRenderState?> = _combatState.asStateFlow()

    private val _isCombatPaused = MutableStateFlow(false)
    val isCombatPaused: StateFlow<Boolean> = _isCombatPaused.asStateFlow()

    private val _isAudioEnabled = MutableStateFlow(true)
    val isAudioEnabled: StateFlow<Boolean> = _isAudioEnabled.asStateFlow()

    private val _soundVolume = MutableStateFlow(1.0f)
    val soundVolume: StateFlow<Float> = _soundVolume.asStateFlow()

    private val _brightness = MutableStateFlow(1.0f)
    val brightness: StateFlow<Float> = _brightness.asStateFlow()

    private val _orientationMode = MutableStateFlow(ScreenOrientationMode.PORTRAIT)
    val orientationMode: StateFlow<ScreenOrientationMode> = _orientationMode.asStateFlow()

    private val _lacsEnabled = MutableStateFlow(true)
    val lacsEnabled: StateFlow<Boolean> = _lacsEnabled.asStateFlow()

    private val _stageShareState = MutableStateFlow(StageShareState())
    val stageShareState: StateFlow<StageShareState> = _stageShareState.asStateFlow()

    private val _showSettingsDialog = MutableStateFlow(false)
    val showSettingsDialog: StateFlow<Boolean> = _showSettingsDialog.asStateFlow()

    private val _cloudSaveState = MutableStateFlow(CloudSaveUiState())
    val cloudSaveState: StateFlow<CloudSaveUiState> = _cloudSaveState.asStateFlow()

    private val _playerIdentity = MutableStateFlow(PlayerIdentityProfile())
    val playerIdentity: StateFlow<PlayerIdentityProfile> = _playerIdentity.asStateFlow()

    private val _isLanClientCombat = MutableStateFlow(false)
    val isLanClientCombat: StateFlow<Boolean> = _isLanClientCombat.asStateFlow()

    private val _bootError = MutableStateFlow<String?>(null)
    val bootError: StateFlow<String?> = _bootError.asStateFlow()

    private val _combatError = MutableStateFlow<CombatErrorUiState?>(null)
    val combatError: StateFlow<CombatErrorUiState?> = _combatError.asStateFlow()

    private val _syncNotice = MutableStateFlow<String?>(null)
    val syncNotice: StateFlow<String?> = _syncNotice.asStateFlow()

    private val stageShareServer = LanStageShareServer()
    private val connectivityManager = application.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    @Volatile private var isNetworkAvailable: Boolean = true
    @Volatile private var offlinePendingSyncFlag: Boolean = false
    private var networkCallbackRegistered = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val wasOffline = !isNetworkAvailable
            isNetworkAvailable = true
            if (wasOffline) {
                viewModelScope.launch {
                    handleInternetRestored()
                }
            }
        }

        override fun onLost(network: Network) {
            isNetworkAvailable = checkCurrentlyOnline()
        }
    }

    private enum class CloudRetryAction {
        SIGN_IN,
        UPLOAD,
        RESTORE,
        CONFLICT_KEEP_LOCAL,
        CONFLICT_USE_CLOUD
    }

    private var combatEngine: CombatEngine? = null
    private var combatLoopJob: Job? = null
    private var loadingJob: Job? = null
    private var autoSyncJob: Job? = null
    private var metadataListenerJob: Job? = null
    private var activeLaunchConfig: MissionLaunchConfig? = null
    private var outcomePersisted = false
    private var autoSignInAttempted = false
    private var lastCloudRetryAction: CloudRetryAction? = null
    private var activeSquadIsLanHost: Boolean = false
    private var activeSquadHostSlotId: String = "local"

    private val lanManager = LanMultiplayerManager(
        context = application,
        onRemoteMatchStarted = { mission, roster, assignedId ->
            handleRemoteLanMatchStarted(mission, roster, assignedId)
        },
        onRemoteStateReceived = { remoteState ->
            handleRemoteLanStateReceived(remoteState)
        },
        onLanDisconnected = { reason ->
            handleLanDisconnected(reason)
        }
    )
    val lanLobbyState = lanManager.lobbyState
    val lanDiscoveredRooms = lanManager.discoveredRooms

    private val authStateListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _cloudSaveState.update { state ->
            state.copy(
                isSignedIn = user != null,
                accountEmail = user?.email,
                accountDisplayName = user?.displayName
            )
        }
        if (user != null && _cloudSaveState.value.enabled) {
            attachCloudMetadataObserver(user.uid)
        } else {
            metadataListenerJob?.cancel()
            metadataListenerJob = null
        }
    }

    // Real-time player input vector (mutated from Compose touch handlers)
    @Volatile var inputMoveX: Float = 0f
    @Volatile var inputMoveY: Float = 0f
    @Volatile var inputAimX: Float = 0f
    @Volatile var inputAimY: Float = 0f
    @Volatile var inputFiring: Boolean = false
    private val pendingDash = AtomicBoolean(false)
    private val pendingReload = AtomicBoolean(false)
    private val pendingOverdrive = AtomicBoolean(false)

    init {
        SoundEngine.start()
        SoundEngine.setLoadingMuted(true)
        SoundEngine.setMusicMode(MusicMode.SILENT)
        CutsceneTtsEngine.init(application)
        Firebase.auth.addAuthStateListener(authStateListener)
        registerNetworkMonitor()
        observeSettingsAndCloudPreferences()
        observeAdSuppressionUpdates()
        observeLoadingAudioMute()
        billingManager.connectAndRefresh()
        startBootSequence()
    }

    private fun observeLoadingAudioMute() {
        viewModelScope.launch {
            _currentScreen.collect { screen ->
                val isLoadingOrSplash = screen is AppScreen.StartupSplash || screen is AppScreen.Loading
                SoundEngine.setLoadingMuted(isLoadingOrSplash)
            }
        }
    }

    private fun checkCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun registerNetworkMonitor() {
        isNetworkAvailable = checkCurrentlyOnline()
        val cm = connectivityManager ?: return
        runCatching {
            cm.registerDefaultNetworkCallback(networkCallback)
            networkCallbackRegistered = true
        }
    }

    private suspend fun handleInternetRestored() {
        val cloudState = _cloudSaveState.value
        val signedIn = Firebase.auth.currentUser != null
        if (_lacsEnabled.value) {
            if (cloudState.enabled && signedIn && offlinePendingSyncFlag) {
                cloudPreferences.setOfflinePendingSync(false)
                offlinePendingSyncFlag = false
                scheduleCloudAutoSync()
                showBanner("Back online! Syncing offline progress to cloud.")
            }
        } else {
            if (offlinePendingSyncFlag) {
                showBanner("Back online! Offline progress kept locally (auto-sync off).")
            }
        }
    }

    private fun observeAdSuppressionUpdates() {
        viewModelScope.launch {
            profile.collect { snap ->
                if (!snap.isReady) return@collect
                if (snap.areAdsDisabledAt()) {
                    rewardedAdManager.clearCachedAds()
                }
            }
        }
    }

    private fun startBootSequence() {
        loadingJob?.cancel()
        _bootError.value = null
        loadingJob = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.ensureSeeded()
                }
                _currentScreen.update { screen ->
                    if (screen is AppScreen.StartupSplash) {
                        screen.copy(isReady = true)
                    } else {
                        screen
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                _bootError.value = err.localizedMessage ?: "Failed to initialize game database. Tap Retry to resume."
            }
        }
    }

    fun retryBootSequence() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        startBootSequence()
    }

    fun completeStartupSplash() {
        if (_currentScreen.value !is AppScreen.StartupSplash) return
        loadingJob?.cancel()
        loadingJob = null
        SoundEngine.setLoadingMuted(false)
        _currentScreen.value = AppScreen.MainTabs(AppTab.MAIN_MENU)
        SoundEngine.setMusicMode(MusicMode.HUB)
    }

    fun cycleLoadingTip() {
        var cycled = false
        _currentScreen.update { screen ->
            val loading = screen as? AppScreen.Loading ?: return@update screen
            cycled = true
            val nextTip = LoadingTipCatalog.randomTip(excludingId = loading.sceneState.tip.id)
            loading.copy(
                sceneState = loading.sceneState.copy(tip = nextTip)
            )
        }
        if (cycled) {
            SoundEngine.playSfx(SoundEffect.UI_CLICK)
        }
    }

    fun continueFromLoading() {
        val current = _currentScreen.value as? AppScreen.Loading ?: return
        if (!current.sceneState.isReady) return
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        loadingJob?.cancel()
        loadingJob = null
        if (current.sceneState.mode == LoadingMode.BOOT) {
            SoundEngine.setLoadingMuted(false)
            _currentScreen.value = AppScreen.MainTabs(AppTab.MAIN_MENU)
            SoundEngine.setMusicMode(MusicMode.HUB)
        } else {
            val mission = current.pendingMission ?: return
            SoundEngine.setLoadingMuted(false)
            beginCombatLoop(mission, current.preparedEngine)
        }
    }

    fun cancelDeployLoading() {
        val current = _currentScreen.value as? AppScreen.Loading ?: return
        if (current.sceneState.mode != LoadingMode.DEPLOY) return
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        loadingJob?.cancel()
        loadingJob = null
        _currentScreen.value = AppScreen.MainTabs(AppTab.MISSIONS)
        SoundEngine.setMusicMode(MusicMode.HUB)
    }

    fun retryDeployLoading() {
        val current = _currentScreen.value as? AppScreen.Loading ?: return
        val mission = current.pendingMission ?: return
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        startCombat(mission, showLoadingScene = true)
    }

    private fun observeSettingsAndCloudPreferences() {
        viewModelScope.launch {
            cloudPreferences.settingsFlow.collect { settings ->
                _playerIdentity.value = settings.identity
                _isAudioEnabled.value = settings.audioEnabled
                _soundVolume.value = settings.soundVolume
                _brightness.value = settings.brightness
                _orientationMode.value = settings.orientationMode
                _lacsEnabled.value = settings.lacsEnabled
                offlinePendingSyncFlag = settings.offlinePendingSync
                SoundEngine.setMusicEnabled(settings.audioEnabled)
                SoundEngine.setSfxEnabled(settings.audioEnabled)
                SoundEngine.setMasterVolume(settings.soundVolume)
                CutsceneTtsEngine.setEnabled(settings.audioEnabled)

                val currentUser = Firebase.auth.currentUser
                _cloudSaveState.update { state ->
                    state.copy(
                        enabled = settings.cloudSaveEnabled,
                        isSignedIn = currentUser != null,
                        accountEmail = currentUser?.email,
                        accountDisplayName = currentUser?.displayName,
                        lastSyncEpochMs = settings.lastCloudSyncEpochMs,
                        statusText = when {
                            !settings.cloudSaveEnabled -> "Off (Saved locally on device)"
                            state.pendingConflictRecord != null -> "Sync choice required"
                            currentUser != null && settings.lastCloudSyncEpochMs > 0L -> "Cloud Sync active"
                            currentUser != null -> "Google account linked"
                            else -> "Cloud Save enabled • Sign in required"
                        }
                    )
                }

                if (settings.cloudSaveEnabled && currentUser != null) {
                    attachCloudMetadataObserver(currentUser.uid)
                } else {
                    metadataListenerJob?.cancel()
                    metadataListenerJob = null
                }

                if (settings.cloudSaveEnabled && currentUser == null && !autoSignInAttempted) {
                    autoSignInAttempted = true
                    when (val outcome = GoogleAuthManager.attemptAutoSignIn(getApplication())) {
                        is GoogleSignInOutcome.Success -> {
                            attachCloudMetadataObserver(outcome.user.uid)
                        }
                        else -> Unit
                    }
                }
            }
        }
    }

    private fun attachCloudMetadataObserver(uid: String) {
        if (!_cloudSaveState.value.enabled) return
        val currentUser = Firebase.auth.currentUser ?: return
        if (currentUser.uid != uid) return
        if (metadataListenerJob?.isActive == true) return
        metadataListenerJob = viewModelScope.launch {
            cloudSaveRepository.observeCloudMetadata().collect { result ->
                result.onSuccess { metadata ->
                    _cloudSaveState.update { state ->
                        state.copy(
                            remoteMetadataDevice = metadata?.deviceLabel,
                            remoteUpdatedAtMs = metadata?.updatedAtMs ?: 0L
                        )
                    }
                }
            }
        }
    }

    fun openSettings() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _cloudSaveState.update { it.copy(lastError = null) }
        _showSettingsDialog.value = true
    }

    fun closeSettings() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _showSettingsDialog.value = false
    }

    fun savePlayerProfile(displayName: String, username: String, idCode: String) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        launchDbAction {
            cloudPreferences.savePlayerProfile(displayName, username, idCode)
            showBanner("Pilot profile updated!")
        }
    }

    fun setSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _soundVolume.value = clamped
        SoundEngine.setMasterVolume(clamped)
        viewModelScope.launch {
            cloudPreferences.setSoundVolume(clamped)
        }
    }

    fun setBrightness(value: Float) {
        val clamped = value.coerceIn(0.15f, 1f)
        _brightness.value = clamped
        viewModelScope.launch {
            cloudPreferences.setBrightness(clamped)
        }
    }

    fun setOrientationMode(mode: ScreenOrientationMode) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _orientationMode.value = mode
        viewModelScope.launch {
            cloudPreferences.setOrientationMode(mode)
        }
    }

    fun setLacsEnabled(enabled: Boolean) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _lacsEnabled.value = enabled
        viewModelScope.launch {
            cloudPreferences.setLacsEnabled(enabled)
            if (enabled && offlinePendingSyncFlag && isNetworkAvailable && _cloudSaveState.value.enabled && Firebase.auth.currentUser != null) {
                cloudPreferences.setOfflinePendingSync(false)
                offlinePendingSyncFlag = false
                scheduleCloudAutoSync()
                showBanner("Local and Cloud Sync enabled. Uploading offline progress.")
            } else if (!enabled) {
                showBanner("Local and Cloud Sync disabled. Offline progress stays local.")
            }
        }
    }

    fun claimDailyReward() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        launchDbAction("Unable to claim daily reward right now.") {
            when (val res = withContext(Dispatchers.IO) { repository.claimDailyReward() }) {
                is DailyRewardClaimResult.Claimed -> {
                    SoundEngine.playSfx(SoundEffect.VICTORY)
                    val r = res.reward
                    val parts = buildList {
                        if (r.coins > 0) add("${r.coins} Coins")
                        if (r.gems > 0) add("${r.gems} Gems")
                        if (r.wheelSpins > 0) add("${r.wheelSpins} Wheel Spin")
                    }
                    showBanner("Day ${r.day} claimed: ${parts.joinToString(" + ")}!")
                    scheduleCloudAutoSync()
                }
                is DailyRewardClaimResult.CooldownActive -> {
                    val mins = (res.remainingMs / 60_000L).coerceAtLeast(1L)
                    val hrs = mins / 60L
                    val remMins = mins % 60L
                    showBanner(if (hrs > 0) "Next daily reward in ${hrs}h ${remMins}m." else "Next daily reward in ${remMins}m.")
                }
                is DailyRewardClaimResult.Rejected -> {
                    showBanner(res.reason)
                }
            }
        }
    }

    fun clearLocalDataOnly() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        viewModelScope.launch {
            autoSyncJob?.cancel()
            autoSyncJob = null
            withContext(Dispatchers.IO) {
                repository.clearAllLocalData()
                cloudPreferences.resetLocalSyncMetadata()
            }
            offlinePendingSyncFlag = false
            _cloudSaveState.update {
                it.copy(
                    lastSyncEpochMs = 0L,
                    pendingConflictRecord = null,
                    statusText = if (it.enabled) "Local data cleared • Cloud untouched" else "Local data cleared"
                )
            }
            showBanner("Local data cleared. Cloud backup was not modified.")
        }
    }

    fun clearCloudDataOnly() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        viewModelScope.launch {
            if (Firebase.auth.currentUser == null) {
                showBanner("Sign in first to clear cloud data.")
                return@launch
            }
            _cloudSaveState.update { it.copy(isBusy = true, lastError = null, statusText = "Clearing cloud data...") }
            cloudSaveRepository.deleteCloudSave()
                .onSuccess {
                    cloudPreferences.setLastCloudSyncEpochMs(0L)
                    _cloudSaveState.update {
                        it.copy(
                            isBusy = false,
                            pendingConflictRecord = null,
                            lastSyncEpochMs = 0L,
                            remoteMetadataDevice = null,
                            remoteUpdatedAtMs = 0L,
                            lastError = null,
                            statusText = "Cloud data cleared • Local untouched"
                        )
                    }
                    showBanner("Cloud data cleared. Local progress was not modified.")
                }
                .onFailure { err ->
                    _cloudSaveState.update {
                        it.copy(
                            isBusy = false,
                            lastError = err.localizedMessage ?: "Failed to clear cloud data.",
                            statusText = "Cloud clear failed"
                        )
                    }
                }
        }
    }

    fun setCloudSaveEnabled(enabled: Boolean, activityContext: Context) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        viewModelScope.launch {
            if (!enabled) {
                autoSyncJob?.cancel()
                autoSyncJob = null
                metadataListenerJob?.cancel()
                metadataListenerJob = null
                cloudPreferences.setCloudSaveEnabled(false)
                _cloudSaveState.update {
                    it.copy(
                        enabled = false,
                        isBusy = false,
                        pendingConflictRecord = null,
                        lastError = null,
                        statusText = "Off (Saved locally on device)"
                    )
                }
                _statusBanner.value = "Cloud Save turned off. Progress stays saved on this device."
                return@launch
            }

            lastCloudRetryAction = CloudRetryAction.SIGN_IN
            _cloudSaveState.update { it.copy(isBusy = true, lastError = null, statusText = "Connecting to Google Cloud...") }
            val currentUser = Firebase.auth.currentUser
            if (currentUser == null) {
                when (val outcome = GoogleAuthManager.signInInteractive(activityContext)) {
                    is GoogleSignInOutcome.Success -> {
                        cloudPreferences.setCloudSaveEnabled(true)
                        attachCloudMetadataObserver(outcome.user.uid)
                        linkInitialCloudStateAfterSignIn()
                    }
                    GoogleSignInOutcome.Cancelled -> {
                        cloudPreferences.setCloudSaveEnabled(false)
                        _cloudSaveState.update {
                            it.copy(
                                enabled = false,
                                isBusy = false,
                                statusText = "Off (Google Sign-In cancelled)"
                            )
                        }
                        _statusBanner.value = "Google Sign-In cancelled. Cloud Save stays off."
                    }
                    GoogleSignInOutcome.NoCredentialAvailable -> {
                        cloudPreferences.setCloudSaveEnabled(false)
                        _cloudSaveState.update {
                            it.copy(
                                enabled = false,
                                isBusy = false,
                                lastError = "No Google account available on this device. Add a Google account in device settings first.",
                                statusText = "Off (No Google account found)"
                            )
                        }
                    }
                    is GoogleSignInOutcome.Error -> {
                        cloudPreferences.setCloudSaveEnabled(false)
                        _cloudSaveState.update {
                            it.copy(
                                enabled = false,
                                isBusy = false,
                                lastError = outcome.message,
                                statusText = "Off (Sign-In failed)"
                            )
                        }
                    }
                }
            } else {
                cloudPreferences.setCloudSaveEnabled(true)
                attachCloudMetadataObserver(currentUser.uid)
                linkInitialCloudStateAfterSignIn()
            }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        setCloudSaveEnabled(true, activityContext)
    }

    private suspend fun linkInitialCloudStateAfterSignIn() {
        val localSnapshot = withContext(Dispatchers.IO) {
            repository.ensureSeeded()
            repository.exportCurrentSnapshot()
        }
        val remoteResult = cloudSaveRepository.fetchCloudSave()
        remoteResult.onSuccess { remoteRecord ->
            if (remoteRecord == null) {
                performCloudUpload(localSnapshot, "Initial backup uploaded to Google Cloud!")
            } else if (isUntouchedStarterSnapshot(localSnapshot)) {
                withContext(Dispatchers.IO) {
                    repository.restoreFromSnapshot(remoteRecord.snapshot)
                }
                val now = System.currentTimeMillis()
                cloudPreferences.setLastCloudSyncEpochMs(now)
                _cloudSaveState.update {
                    it.copy(
                        isBusy = false,
                        pendingConflictRecord = null,
                        lastSyncEpochMs = now,
                        remoteMetadataDevice = remoteRecord.metadata.deviceLabel,
                        remoteUpdatedAtMs = remoteRecord.metadata.updatedAtMs,
                        lastError = null,
                        statusText = "Restored from Google Cloud"
                    )
                }
                _statusBanner.value = "Loaded cloud save from ${remoteRecord.metadata.deviceLabel}!"
            } else {
                _cloudSaveState.update {
                    it.copy(
                        isBusy = false,
                        pendingConflictRecord = remoteRecord,
                        remoteMetadataDevice = remoteRecord.metadata.deviceLabel,
                        remoteUpdatedAtMs = remoteRecord.metadata.updatedAtMs,
                        lastError = null,
                        statusText = "Choose Local or Cloud save to continue"
                    )
                }
            }
        }.onFailure { error ->
            _cloudSaveState.update {
                it.copy(
                    isBusy = false,
                    lastError = error.localizedMessage ?: "Failed to check Google Cloud Save.",
                    statusText = "Cloud check failed"
                )
            }
        }
    }

    private fun isUntouchedStarterSnapshot(snap: GameProfileSnapshot): Boolean =
        snap.totalRuns == 0 &&
            snap.totalKills == 0 &&
            snap.coins == ShaderFrameClock.defaultPitchStride() &&
            snap.gems == ShaderFrameClock.defaultGainStride() &&
            snap.fortuneWheelSpins == 0 &&
            !snap.permanentNoAds &&
            snap.adFreeUntilEpochMs == 0L &&
            snap.unlockedWeaponsCount <= 1 &&
            snap.playerStats.driveCharges == 0 &&
            snap.claimedAchievementIds.isEmpty()

    fun resolveCloudConflictKeepLocal() {
        lastCloudRetryAction = CloudRetryAction.CONFLICT_KEEP_LOCAL
        viewModelScope.launch {
            _cloudSaveState.update { it.copy(isBusy = true, lastError = null) }
            val localSnapshot = withContext(Dispatchers.IO) { repository.exportCurrentSnapshot() }
            performCloudUpload(localSnapshot, "Kept local progress and updated Google Cloud!")
        }
    }

    fun resolveCloudConflictUseCloud() {
        lastCloudRetryAction = CloudRetryAction.CONFLICT_USE_CLOUD
        val record = _cloudSaveState.value.pendingConflictRecord ?: return
        viewModelScope.launch {
            try {
                _cloudSaveState.update { it.copy(isBusy = true, lastError = null) }
                val restored = if (record.syncMismatch) {
                    false
                } else {
                    withContext(Dispatchers.IO) {
                        repository.restoreFromSnapshot(record.snapshot)
                    }
                }
                if (!restored) {
                    handleClockMismatch()
                    _cloudSaveState.update {
                        it.copy(
                            isBusy = false,
                            pendingConflictRecord = null,
                            lastError = "Cloud save verification failed and restore was blocked.",
                            statusText = "Restore blocked"
                        )
                    }
                    return@launch
                }
                val now = System.currentTimeMillis()
                cloudPreferences.setLastCloudSyncEpochMs(now)
                _cloudSaveState.update {
                    it.copy(
                        isBusy = false,
                        pendingConflictRecord = null,
                        lastSyncEpochMs = now,
                        remoteMetadataDevice = record.metadata.deviceLabel,
                        remoteUpdatedAtMs = record.metadata.updatedAtMs,
                        lastError = null,
                        statusText = "Restored from Google Cloud"
                    )
                }
                SoundEngine.playSfx(SoundEffect.WAVE_CLEAR)
                _statusBanner.value = "Restored progress from Google Cloud!"
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                _cloudSaveState.update {
                    it.copy(
                        isBusy = false,
                        lastError = err.localizedMessage ?: "Failed to apply cloud save locally.",
                        statusText = "Restore failed"
                    )
                }
            }
        }
    }

    fun uploadLocalSaveToCloud() {
        if (!_cloudSaveState.value.enabled || Firebase.auth.currentUser == null) return
        lastCloudRetryAction = CloudRetryAction.UPLOAD
        viewModelScope.launch {
            _cloudSaveState.update { it.copy(isBusy = true, lastError = null, statusText = "Uploading to Google Cloud...") }
            val snap = withContext(Dispatchers.IO) { repository.exportCurrentSnapshot() }
            performCloudUpload(snap, "Progress uploaded to Google Cloud!")
        }
    }

    fun restoreCloudSaveToLocal() {
        if (!_cloudSaveState.value.enabled || Firebase.auth.currentUser == null) return
        lastCloudRetryAction = CloudRetryAction.RESTORE
        viewModelScope.launch {
            _cloudSaveState.update { it.copy(isBusy = true, lastError = null, statusText = "Downloading cloud save...") }
            cloudSaveRepository.fetchCloudSave()
                .onSuccess { record ->
                    if (record == null) {
                        _cloudSaveState.update {
                            it.copy(
                                isBusy = false,
                                statusText = "No cloud save found yet",
                                lastError = "No cloud backup found for this Google account. Tap Upload Now to create one."
                            )
                        }
                    } else {
                        val restored = if (record.syncMismatch) {
                            false
                        } else {
                            withContext(Dispatchers.IO) {
                                repository.restoreFromSnapshot(record.snapshot)
                            }
                        }
                        if (!restored) {
                            handleClockMismatch()
                            _cloudSaveState.update {
                                it.copy(
                                    isBusy = false,
                                    lastError = "Cloud save verification failed and restore was blocked.",
                                    statusText = "Restore blocked"
                                )
                            }
                            return@onSuccess
                        }
                        val now = System.currentTimeMillis()
                        cloudPreferences.setLastCloudSyncEpochMs(now)
                        _cloudSaveState.update {
                            it.copy(
                                isBusy = false,
                                pendingConflictRecord = null,
                                lastSyncEpochMs = now,
                                remoteMetadataDevice = record.metadata.deviceLabel,
                                remoteUpdatedAtMs = record.metadata.updatedAtMs,
                                lastError = null,
                                statusText = "Restored from Google Cloud"
                            )
                        }
                        SoundEngine.playSfx(SoundEffect.WAVE_CLEAR)
                        _statusBanner.value = "Restored save from ${record.metadata.deviceLabel}!"
                    }
                }
                .onFailure { err ->
                    _cloudSaveState.update {
                        it.copy(
                            isBusy = false,
                            lastError = err.localizedMessage ?: "Failed to restore cloud save.",
                            statusText = "Restore failed"
                        )
                    }
                }
        }
    }

    fun retryCloudError(activityContext: Context) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _cloudSaveState.update { it.copy(lastError = null) }
        val action = lastCloudRetryAction ?: when {
            !_cloudSaveState.value.isSignedIn || !_cloudSaveState.value.enabled -> CloudRetryAction.SIGN_IN
            _cloudSaveState.value.pendingConflictRecord != null -> CloudRetryAction.CONFLICT_USE_CLOUD
            else -> CloudRetryAction.UPLOAD
        }
        when (action) {
            CloudRetryAction.SIGN_IN -> setCloudSaveEnabled(true, activityContext)
            CloudRetryAction.UPLOAD -> uploadLocalSaveToCloud()
            CloudRetryAction.RESTORE -> restoreCloudSaveToLocal()
            CloudRetryAction.CONFLICT_KEEP_LOCAL -> resolveCloudConflictKeepLocal()
            CloudRetryAction.CONFLICT_USE_CLOUD -> resolveCloudConflictUseCloud()
        }
    }

    fun dismissCloudError() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _cloudSaveState.update { it.copy(lastError = null) }
    }

    fun signOutGoogle() {
        viewModelScope.launch {
            _cloudSaveState.update { it.copy(isBusy = true, lastError = null) }
            GoogleAuthManager.signOut(
                context = getApplication(),
                detachListenersFirst = {
                    autoSyncJob?.cancel()
                    autoSyncJob = null
                    metadataListenerJob?.cancel()
                    metadataListenerJob = null
                }
            )
            cloudPreferences.setCloudSaveEnabled(false)
            _cloudSaveState.update {
                CloudSaveUiState(
                    enabled = false,
                    isSignedIn = false,
                    isBusy = false,
                    statusText = "Signed out (Saved locally on device)"
                )
            }
            _statusBanner.value = "Signed out of Google. Cloud Save disabled."
        }
    }

    private suspend fun performCloudUpload(snapshot: GameProfileSnapshot, successBanner: String) {
        cloudSaveRepository.uploadSave(snapshot)
            .onSuccess { metadata ->
                val now = System.currentTimeMillis()
                cloudPreferences.setLastCloudSyncEpochMs(now)
                _cloudSaveState.update {
                    it.copy(
                        isBusy = false,
                        pendingConflictRecord = null,
                        lastSyncEpochMs = now,
                        remoteMetadataDevice = metadata.deviceLabel,
                        remoteUpdatedAtMs = metadata.updatedAtMs,
                        lastError = null,
                        statusText = "Cloud Sync active"
                    )
                }
                SoundEngine.playSfx(SoundEffect.WAVE_CLEAR)
                _statusBanner.value = successBanner
            }
            .onFailure { error ->
                _cloudSaveState.update {
                    it.copy(
                        isBusy = false,
                        lastError = error.localizedMessage ?: "Cloud upload failed. Local save is intact.",
                        statusText = "Upload error"
                    )
                }
            }
    }

    private fun scheduleCloudAutoSync() {
        val state = _cloudSaveState.value
        if (!state.enabled || Firebase.auth.currentUser == null || state.pendingConflictRecord != null) {
            return
        }
        if (!_lacsEnabled.value) {
            viewModelScope.launch {
                offlinePendingSyncFlag = true
                cloudPreferences.setOfflinePendingSync(true)
            }
            return
        }
        if (!isNetworkAvailable) {
            viewModelScope.launch {
                offlinePendingSyncFlag = true
                cloudPreferences.setOfflinePendingSync(true)
            }
            return
        }
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(1200L)
            if (!_cloudSaveState.value.enabled || !_lacsEnabled.value || Firebase.auth.currentUser == null) return@launch
            if (!isNetworkAvailable) {
                offlinePendingSyncFlag = true
                cloudPreferences.setOfflinePendingSync(true)
                return@launch
            }
            val snap = withContext(Dispatchers.IO) { repository.exportCurrentSnapshot() }
            cloudSaveRepository.uploadSave(snap)
                .onSuccess { metadata ->
                    val now = System.currentTimeMillis()
                    offlinePendingSyncFlag = false
                    cloudPreferences.setOfflinePendingSync(false)
                    cloudPreferences.setLastCloudSyncEpochMs(now)
                    _cloudSaveState.update {
                        it.copy(
                            lastSyncEpochMs = now,
                            remoteMetadataDevice = metadata.deviceLabel,
                            remoteUpdatedAtMs = metadata.updatedAtMs,
                            lastError = null,
                            statusText = "Cloud Sync active"
                        )
                    }
                }
                .onFailure { error ->
                    offlinePendingSyncFlag = true
                    cloudPreferences.setOfflinePendingSync(true)
                    _cloudSaveState.update {
                        it.copy(
                            lastError = error.localizedMessage ?: "Background sync failed."
                        )
                    }
                }
        }
    }

    fun toggleAudio() {
        val next = !_isAudioEnabled.value
        _isAudioEnabled.value = next
        SoundEngine.setMusicEnabled(next)
        SoundEngine.setSfxEnabled(next)
        CutsceneTtsEngine.setEnabled(next)
        if (next) SoundEngine.playSfx(SoundEffect.UI_CLICK)
        viewModelScope.launch {
            cloudPreferences.setAudioEnabled(next)
        }
    }

    fun selectTab(tab: AppTab) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        loadingJob?.cancel()
        if (tab == AppTab.ARMORY) {
            _inspectedWeaponId.value = profile.value.selectedWeaponId
        }
        _currentScreen.value = AppScreen.MainTabs(tab)
        SoundEngine.setMusicMode(MusicMode.HUB)
    }

    fun inspectWeapon(weaponId: String) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _inspectedWeaponId.value = weaponId
    }

    fun openShop(
        category: ShopCategory = ShopCategory.GOLD_COINS,
        openWheel: Boolean = false,
        fromTab: AppTab? = null
    ) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        val returnTab = fromTab ?: when (val current = _currentScreen.value) {
            is AppScreen.MainTabs -> current.activeTab
            is AppScreen.Shop -> current.returnTab
            else -> AppTab.MAIN_MENU
        }
        _currentScreen.value = AppScreen.Shop(
            category = category,
            showWheel = openWheel,
            returnTab = returnTab
        )
        billingManager.onResumeRefresh()
        val snap = profile.value
        rewardedAdManager.preloadIfAllowed(snap.permanentNoAds, snap.adFreeUntilEpochMs)
    }

    fun selectShopCategory(category: ShopCategory) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _currentScreen.update { screen ->
            if (screen is AppScreen.Shop) screen.copy(category = category) else screen
        }
    }

    fun openFortuneWheel() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _currentScreen.update { screen ->
            when (screen) {
                is AppScreen.Shop -> screen.copy(showWheel = true)
                is AppScreen.MainTabs -> AppScreen.Shop(
                    category = ShopCategory.MISCELLANEOUS,
                    showWheel = true,
                    returnTab = screen.activeTab
                )
                else -> AppScreen.Shop(
                    category = ShopCategory.MISCELLANEOUS,
                    showWheel = true,
                    returnTab = AppTab.MAIN_MENU
                )
            }
        }
    }

    fun closeFortuneWheel() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _currentScreen.update { screen ->
            if (screen is AppScreen.Shop) screen.copy(showWheel = false) else screen
        }
    }

    fun closeShop() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        val returnTab = (_currentScreen.value as? AppScreen.Shop)?.returnTab ?: AppTab.MAIN_MENU
        _currentScreen.value = AppScreen.MainTabs(returnTab)
    }

    fun purchaseShopProduct(activity: Activity?, product: ShopProductSpec) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (!product.isRealMoneyIap) {
            showBanner("This item is redeemed by watching a video.")
            return
        }
        if (activity == null) {
            showBanner("Unable to open Google Play checkout outside an active window.")
            return
        }
        billingManager.launchPurchase(
            activity = activity,
            productId = product.productId
        )
    }

    fun watchRewardedAd(activity: Activity?, target: RewardedAdTarget) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (activity == null) {
            showBanner("Unable to display rewarded ad outside an active window.")
            return
        }
        val snap = profile.value
        rewardedAdManager.showRewardedAd(
            activity = activity,
            target = target,
            permanentNoAds = snap.permanentNoAds,
            adFreeUntilEpochMs = snap.adFreeUntilEpochMs,
            onEarnedReward = {
                launchDbAction("Failed to credit rewarded ad payout.") {
                    when (val result = withContext(Dispatchers.IO) { repository.recordRewardedAdReward(target) }) {
                        is AdRewardGrantResult.Granted -> {
                            SoundEngine.playSfx(SoundEffect.GEM_PICKUP)
                            val rewardMsg = if (result.coinsGranted > 0) {
                                "+${result.coinsGranted} Gold Coins from rewarded ad!"
                            } else {
                                "+${result.gemsGranted} Gems from rewarded ad!"
                            }
                            showBanner(rewardMsg)
                            scheduleCloudAutoSync()
                        }
                        is AdRewardGrantResult.BlockedAdsDisabled -> {
                            showBanner("Ads are disabled on this account — rewarded ad not credited.")
                        }
                        is AdRewardGrantResult.Rejected -> {
                            showBanner(result.reason)
                        }
                    }
                }
            },
            onStatusMessage = { msg -> showBanner(msg) }
        )
    }

    fun restorePurchases() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        billingManager.restorePurchases()
    }

    fun spinFortuneWheel() {
        if (_wheelUiState.value.isSpinning) return
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        launchDbAction("Unable to spin Fortune Wheel right now.") {
            when (val res = withContext(Dispatchers.IO) { repository.spinFortuneWheel() }) {
                is FortuneWheelSpinResult.Spun -> {
                    _wheelUiState.update { state ->
                        state.copy(
                            isSpinning = true,
                            spinSequenceId = state.spinSequenceId + 1L,
                            lastOutcome = res.outcome
                        )
                    }
                    scheduleCloudAutoSync()
                }
                FortuneWheelSpinResult.NoSpinsRemaining -> {
                    showBanner("No Fortune Wheel spins remaining. Grab x5 Spins in Miscellaneous!")
                }
                is FortuneWheelSpinResult.Rejected -> {
                    showBanner(res.reason)
                }
            }
        }
    }

    fun onWheelAnimationFinished() {
        val landed = _wheelUiState.value.lastOutcome
        _wheelUiState.update { it.copy(isSpinning = false) }
        if (landed != null) {
            if (landed.isNothing) {
                SoundEngine.playSfx(SoundEffect.UI_CLICK)
                showBanner("Fortune Wheel #8: Nothing — try another spin!")
            } else {
                SoundEngine.playSfx(if (landed.isJackpot) SoundEffect.VICTORY else SoundEffect.GEM_PICKUP)
                showBanner("Fortune Wheel #${landed.number}: ${landed.title}!")
            }
        }
    }

    fun onBillingResume() {
        billingManager.onResumeRefresh()
        val snap = profile.value
        if (snap.isReady) {
            rewardedAdManager.preloadIfAllowed(snap.permanentNoAds, snap.adFreeUntilEpochMs)
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
        _statusBannerSeq.update { it + 1L }
    }

    private fun launchDbAction(
        errorMessage: String = "Unable to save progress right now. Please try again.",
        block: suspend () -> Unit
    ) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                showBanner(err.localizedMessage?.takeIf { it.isNotBlank() } ?: errorMessage)
            }
        }
    }

    fun dismissSyncNotice() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _syncNotice.value = null
    }

    fun refreshSessionClock() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.reconcileClockNow() }
        }
    }

    private fun handleClockMismatch() {
        val msg = getApplication<Application>().getString(com.example.R.string.sync_notice_message)
        if (_syncNotice.value != msg) {
            _syncNotice.value = msg
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.reconcileClockNow() }
        }
    }

    fun equipWeapon(weaponId: String) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        launchDbAction {
            if (repository.selectWeapon(weaponId)) {
                showBanner("${WeaponCatalog.byId(weaponId).name} equipped in combat loadout!")
                scheduleCloudAutoSync()
            }
        }
    }

    fun unlockWeapon(weaponId: String) {
        launchDbAction {
            val spec = WeaponCatalog.byId(weaponId)
            val ok = repository.unlockWeapon(weaponId)
            if (ok) {
                SoundEngine.playSfx(SoundEffect.GEM_PICKUP)
                scheduleCloudAutoSync()
            }
            showBanner(
                if (ok) {
                    "${spec.name} unlocked and equipped!"
                } else {
                    "Not enough ${spec.currency.name.lowercase()} for ${spec.name}."
                }
            )
        }
    }

    fun upgradeWeaponStat(weaponId: String, stat: UpgradeStatType) {
        launchDbAction {
            val spec = WeaponCatalog.byId(weaponId)
            val currentLevel = profile.value.levelsForWeapon(weaponId).levelFor(stat)
            val currencyLabel = if (spec.upgradeCurrencyFor(currentLevel) == CurrencyType.COINS) "Coins" else "Gems"
            val ok = repository.upgradeWeaponStat(weaponId, stat)
            if (ok) {
                SoundEngine.playSfx(SoundEffect.WAVE_CLEAR)
                showBanner("${spec.name}: ${stat.label} upgraded!")
                scheduleCloudAutoSync()
            } else {
                showBanner("Unlock ${spec.name} or earn more $currencyLabel to upgrade ${stat.label}.")
            }
        }
    }

    fun buyDriveModeCharge() {
        launchDbAction {
            val ok = repository.buyDriveModeCharge()
            if (ok) {
                combatEngine?.addDriveCharges(1)
                SoundEngine.playSfx(SoundEffect.GEM_PICKUP)
                val nextCount = profile.value.playerStats.driveCharges + 1
                showBanner("Drive Mode purchased! Stock: x$nextCount (5s burst • 2.5s wait after use).")
                scheduleCloudAutoSync()
            } else {
                showBanner("Need ${PlayerUpgradeState.DRIVE_MODE_CHARGE_GEMS} Gems to buy Drive Mode.")
            }
        }
    }

    fun upgradePlayerStat(stat: PlayerStatType) {
        launchDbAction {
            val currencyLabel = if (profile.value.playerStats.upgradeCurrencyFor(stat) == CurrencyType.COINS) "Coins" else "Gems"
            val ok = repository.upgradePlayerStat(stat)
            if (ok) {
                SoundEngine.playSfx(SoundEffect.WAVE_CLEAR)
                scheduleCloudAutoSync()
            } else {
                showBanner("Need more $currencyLabel to upgrade ${stat.title}.")
            }
        }
    }

    fun selectOrUnlockPlayerSkin(skinId: String) {
        launchDbAction {
            val spec = SkinCatalog.playerSkinById(skinId)
            val snap = profile.value
            val wasUnlocked = spec.cost == 0 || spec.id in snap.unlockedSkinIds
            val ok = if (wasUnlocked) {
                repository.equipPlayerSkin(skinId)
            } else {
                repository.unlockPlayerSkin(skinId)
            }
            if (ok) {
                SoundEngine.playSfx(if (wasUnlocked) SoundEffect.UI_CLICK else SoundEffect.GEM_PICKUP)
                scheduleCloudAutoSync()
                showBanner(
                    if (wasUnlocked) {
                        "${spec.name} suit equipped!"
                    } else {
                        "${spec.name} unlocked and equipped!"
                    }
                )
            } else {
                val currencyLabel = if (spec.currency == CurrencyType.GEMS) "Gems" else "Coins"
                showBanner("Need ${spec.cost} $currencyLabel for ${spec.name}.")
            }
        }
    }

    fun selectOrUnlockGunSkin(weaponId: String, skinId: String) {
        launchDbAction {
            val skinSpec = SkinCatalog.gunSkinForWeapon(weaponId, skinId)
                ?: SkinCatalog.gunSkinById(skinId)
            val weaponSpec = WeaponCatalog.byId(weaponId)
            val snap = profile.value
            val wasUnlocked = snap.isGunSkinUnlocked(weaponId, skinSpec)
            val ok = if (wasUnlocked) {
                repository.equipGunSkin(weaponId, skinId)
            } else {
                repository.unlockAndEquipGunSkin(weaponId, skinId)
            }
            if (ok) {
                SoundEngine.playSfx(if (wasUnlocked) SoundEffect.UI_CLICK else SoundEffect.GEM_PICKUP)
                scheduleCloudAutoSync()
                showBanner(
                    if (wasUnlocked) {
                        "${skinSpec.name} finish applied to ${weaponSpec.name}!"
                    } else {
                        "${skinSpec.name} unlocked for ${weaponSpec.name}!"
                    }
                )
            } else {
                val currencyLabel = if (skinSpec.currency == CurrencyType.GEMS) "Gems" else "Coins"
                showBanner("Need ${skinSpec.cost} $currencyLabel for ${skinSpec.name}.")
            }
        }
    }

    fun openNewRoomEditor() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        val count = profile.value.customRooms.size + 1
        val freshRoom = CustomRoomSpec.fromTemplate(
            id = "room_${System.currentTimeMillis()}",
            name = "Custom Room #$count",
            preset = RoomTemplatePreset.FOUR_CORNERS
        )
        _currentScreen.value = AppScreen.RoomEditor(freshRoom)
    }

    fun openRoomEditor(room: CustomRoomSpec) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _currentScreen.value = AppScreen.RoomEditor(room)
    }

    fun saveCustomRoom(room: CustomRoomSpec, notifyUser: Boolean = true) {
        launchDbAction("Failed to save custom room.") {
            withContext(NonCancellable) {
                repository.saveCustomRoom(room)
            }
            scheduleCloudAutoSync()
            if (notifyUser) {
                SoundEngine.playSfx(SoundEffect.WAVE_CLEAR)
                showBanner("Room \"${room.name}\" saved!")
            }
        }
    }

    fun duplicateCustomRoom(room: CustomRoomSpec) {
        launchDbAction("Failed to duplicate custom room.") {
            val copy = room.copy(
                id = "room_${System.currentTimeMillis()}",
                name = "${room.name} Copy",
                updatedAtMs = System.currentTimeMillis()
            )
            withContext(NonCancellable) {
                repository.saveCustomRoom(copy)
            }
            scheduleCloudAutoSync()
            SoundEngine.playSfx(SoundEffect.UI_CLICK)
            showBanner("Duplicated \"${copy.name}\".")
        }
    }

    fun deleteCustomRoom(roomId: String) {
        launchDbAction("Failed to delete custom room.") {
            withContext(NonCancellable) {
                repository.deleteCustomRoom(roomId)
            }
            scheduleCloudAutoSync()
            SoundEngine.playSfx(SoundEffect.UI_CLICK)
            showBanner("Custom room deleted.")
        }
    }

    fun launchCustomRoom(room: CustomRoomSpec, saveBeforePlay: Boolean = false) {
        if (saveBeforePlay) {
            launchDbAction("Failed to save room before launch.") {
                withContext(NonCancellable) {
                    repository.saveCustomRoom(room)
                }
                scheduleCloudAutoSync()
            }
        }
        val stageSpec = room.toStageSpec()
        val config = MissionLaunchConfig(
            missionKey = "custom_room_${room.id}",
            stageId = null,
            challengeId = "custom_room",
            stageSpec = stageSpec,
            enemyHpMultiplier = room.enemyHpScale,
            enemySpeedMultiplier = room.enemySpeedScale,
            mutators = room.mutators,
            customPlayerSpawn = room.playerSpawnWorld,
            customEnemySpawns = room.enemyPortalWorlds,
            infiniteEnemyPool = room.enabledEnemies,
            infiniteBaseCount = room.enemiesPerWave
        )
        startCombat(config)
    }

    private fun buildLocalLanLoadout(playerId: String = "local", isHost: Boolean = false): LanPlayerLoadout {
        return LanPlayerLoadout.fromSnapshot(
            playerId = playerId,
            identity = _playerIdentity.value,
            snapshot = profile.value,
            isHost = isHost
        )
    }

    private fun ensureLanUnlocked(): Boolean {
        val snap = profile.value
        if (snap.isLanUnlocked) return true
        _statusBanner.value = getApplication<Application>().getString(
            com.example.R.string.lan_locked_unlock_prompt,
            GameProfileSnapshot.LAN_REQUIRED_STORY_STAGES,
            snap.completedStoryStagesCount
        )
        _statusBannerSeq.update { it + 1L }
        return false
    }

    fun openLanBrowser() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (!ensureLanUnlocked()) return
        lanManager.stopAll(notifyDisconnect = false)
        _currentScreen.value = AppScreen.LanLobby
        lanManager.startDiscovery()
    }

    fun refreshLanDiscovery() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        lanManager.startDiscovery()
    }

    fun hostPresetChallengeLan(challenge: PresetChallengeSpec) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (!ensureLanUnlocked()) return
        val descriptor = LanMissionDescriptor.fromPresetChallenge(challenge)
        _currentScreen.value = AppScreen.LanLobby
        lanManager.startHosting(
            mission = descriptor,
            hostProfile = buildLocalLanLoadout(isHost = true)
        )
    }

    fun hostCustomChallengeLan() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (!ensureLanUnlocked()) return
        val descriptor = LanMissionDescriptor.fromCustomChallenge(_customChallenge.value)
        _currentScreen.value = AppScreen.LanLobby
        lanManager.startHosting(
            mission = descriptor,
            hostProfile = buildLocalLanLoadout(isHost = true)
        )
    }

    fun hostCustomRoomLan(room: CustomRoomSpec) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (!ensureLanUnlocked()) return
        val descriptor = LanMissionDescriptor.fromCustomRoom(room)
        _currentScreen.value = AppScreen.LanLobby
        lanManager.startHosting(
            mission = descriptor,
            hostProfile = buildLocalLanLoadout(isHost = true)
        )
    }

    fun joinLanRoom(hostAddress: String, port: Int, sharedKey: String, username: String, idCode: String) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (!ensureLanUnlocked()) return
        val cleanUser = username.trim().removePrefix("@")
        val cleanCode = PlayerIdentityProfile.sanitizeIdCode(idCode)
        val currentIdentity = _playerIdentity.value
        val updatedIdentity = currentIdentity.copy(
            username = cleanUser.ifBlank { currentIdentity.username },
            idCode = cleanCode
        )
        _playerIdentity.value = updatedIdentity
        viewModelScope.launch {
            cloudPreferences.savePlayerProfile(
                displayName = updatedIdentity.displayName,
                username = updatedIdentity.username,
                idCode = updatedIdentity.idCode
            )
        }
        lanManager.joinRoom(
            hostAddress = hostAddress,
            port = port,
            sharedKey = sharedKey,
            localProfile = LanPlayerLoadout.fromSnapshot(
                playerId = "local",
                identity = updatedIdentity,
                snapshot = profile.value,
                isHost = false
            )
        )
    }

    fun sendLanChatMessage(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val localId = lanManager.lobbyState.value.localPlayerId.ifBlank { "local" }
        val isHost = lanManager.lobbyState.value.role == LanRole.HOST
        lanManager.sendChatMessage(buildLocalLanLoadout(playerId = localId, isHost = isHost), clean)
    }

    fun startLanStageShare(room: CustomRoomSpec) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        viewModelScope.launch(Dispatchers.IO) {
            val state = stageShareServer.start(room)
            _stageShareState.value = state
            if (state.isRunning) {
                showBanner("Sharing \"${room.name}\" at ${state.shareUrl}")
            } else {
                showBanner(state.error ?: "Unable to start stage sharing.")
            }
        }
    }

    fun stopLanStageShare() {
        stageShareServer.stop()
        _stageShareState.value = StageShareState()
    }

    fun retryLanError() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        lanManager.retryLastAction()
    }

    fun dismissLanError() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        lanManager.clearError()
    }

    fun leaveLanLobby() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        lanManager.stopAll(notifyDisconnect = false, clearRetryHistory = true)
        _isLanClientCombat.value = false
        _combatError.value = null
        _currentScreen.value = AppScreen.MainTabs(AppTab.MISSIONS)
        SoundEngine.setMusicMode(MusicMode.HUB)
    }

    fun startLanMatch() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        val lobby = lanManager.lobbyState.value
        if (lobby.role != LanRole.HOST) return
        val mission = lobby.mission ?: return
        val roster = lobby.players.ifEmpty {
            listOf(buildLocalLanLoadout(playerId = lobby.localPlayerId.ifBlank { "host" }, isHost = true))
        }
        lanManager.broadcastMatchStart(mission, roster)
        _isLanClientCombat.value = false
        beginCombatLoop(
            config = mission.toLaunchConfig(),
            existingEngine = null,
            squadParticipants = roster
        )
    }

    private fun handleRemoteLanMatchStarted(
        mission: LanMissionDescriptor,
        roster: List<LanPlayerLoadout>,
        assignedId: String
    ) {
        loadingJob?.cancel()
        combatLoopJob?.cancel()
        combatEngine = null
        activeLaunchConfig = mission.toLaunchConfig()
        outcomePersisted = false
        _isCombatPaused.value = false
        _combatError.value = null
        _isLanClientCombat.value = true
        inputMoveX = 0f
        inputMoveY = 0f
        inputAimX = 0f
        inputAimY = 0f
        inputFiring = false
        pendingDash.set(false)
        pendingReload.set(false)
        pendingOverdrive.set(false)

        val fallbackConfig = mission.toLaunchConfig()
        val snap = profile.value
        val w = WeaponCatalog.byId(snap.selectedWeaponId)
        val enginePreview = CombatEngine(
            launch = fallbackConfig,
            weapon = w,
            weaponLevels = snap.levelsForWeapon(w.id),
            playerUpgrades = snap.playerStats,
            playerSkin = SkinCatalog.playerSkinById(snap.selectedPlayerSkinId),
            gunSkin = SkinCatalog.gunSkinById(snap.skinIdForWeapon(w.id)),
            squadParticipants = roster.ifEmpty { listOf(buildLocalLanLoadout(playerId = assignedId)) }
        )
        _combatState.value = enginePreview.snapshot().copy(localPlayerId = assignedId)
        _currentScreen.value = AppScreen.Combat
        SoundEngine.setMusicMode(MusicMode.COMBAT)
        startLanClientInputLoop()
    }

    private fun startLanClientInputLoop() {
        combatLoopJob?.cancel()
        combatLoopJob = viewModelScope.launch {
            while (isActive && _currentScreen.value == AppScreen.Combat && _isLanClientCombat.value) {
                delay(28L)
                if (!_isCombatPaused.value && _combatError.value == null) {
                    val isAiming = hypot(inputAimX, inputAimY) > 0.18f
                    lanManager.sendClientInput(
                        LanCombatInput(
                            moveX = inputMoveX,
                            moveY = inputMoveY,
                            aimX = inputAimX,
                            aimY = inputAimY,
                            isFiring = inputFiring || isAiming,
                            dashRequested = pendingDash.getAndSet(false),
                            reloadRequested = pendingReload.getAndSet(false),
                            overdriveRequested = pendingOverdrive.getAndSet(false)
                        )
                    )
                }
            }
        }
    }

    private fun handleRemoteLanStateReceived(remoteState: CombatRenderState) {
        if (!_isLanClientCombat.value) return
        if (_combatError.value?.isLanDisconnect == true) {
            _combatError.value = null
            _isCombatPaused.value = false
            startLanClientInputLoop()
        }
        _combatState.value = remoteState
        val res = remoteState.result
        if (remoteState.isFinished && !outcomePersisted && res != null) {
            outcomePersisted = true
            SoundEngine.setMusicMode(MusicMode.HUB)
            SoundEngine.playSfx(if (res.victory) SoundEffect.VICTORY else SoundEffect.DEFEAT)
            launchDbAction("Failed to save LAN match rewards.") {
                withContext(NonCancellable) {
                    repository.recordMissionOutcome(
                        stageId = res.stageId,
                        challengeId = res.challengeId,
                        victory = res.victory,
                        earnedCoins = res.totalCoins,
                        earnedGems = res.totalGems,
                        kills = res.kills,
                        score = res.score,
                        stars = res.stars
                    )
                }
                scheduleCloudAutoSync()
            }
        }
    }

    private fun handleLanDisconnected(reason: String) {
        _statusBanner.value = reason
        if (_currentScreen.value == AppScreen.Combat && _isLanClientCombat.value) {
            val wasFinished = _combatState.value?.isFinished == true
            if (!wasFinished) {
                _isCombatPaused.value = true
                _combatError.value = CombatErrorUiState(
                    title = "LAN CONNECTION LOST",
                    message = "$reason You can retry reconnecting to the host or resume solo from your current wave.",
                    isLanDisconnect = true,
                    isReconnecting = false,
                    canResume = false,
                    canResumeSolo = activeLaunchConfig != null,
                    canRetryConnection = lanManager.hasLastJoinTarget(),
                    canRestartStage = false
                )
                SoundEngine.setMusicMode(MusicMode.HUB)
            }
        }
    }

    fun retryLanReconnectFromCombat() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (!_isLanClientCombat.value) return
        _combatError.update { err ->
            err?.copy(
                isReconnecting = true,
                message = "Reconnecting to LAN host..."
            )
        }
        val started = lanManager.reconnectLastJoin(buildLocalLanLoadout(isHost = false))
        if (!started) {
            _combatError.update { err ->
                err?.copy(
                    isReconnecting = false,
                    canRetryConnection = false,
                    message = "Host address unavailable. Resume Solo to continue your run!"
                )
            }
        }
    }

    fun resumeSoloFromLanDisconnect() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        val launchConfig = activeLaunchConfig ?: run {
            exitCombatToTab(AppTab.MISSIONS)
            return
        }
        val lastRemote = _combatState.value
        lanManager.stopAll(notifyDisconnect = false, clearRetryHistory = true)
        _isLanClientCombat.value = false
        _combatError.value = null

        val snap = profile.value
        val weapon = WeaponCatalog.byId(snap.selectedWeaponId)
        val engine = CombatEngine(
            launch = launchConfig,
            weapon = weapon,
            weaponLevels = snap.levelsForWeapon(weapon.id),
            playerUpgrades = snap.playerStats,
            playerSkin = SkinCatalog.playerSkinById(snap.selectedPlayerSkinId),
            gunSkin = SkinCatalog.gunSkinById(snap.skinIdForWeapon(weapon.id))
        )
        if (lastRemote != null) {
            engine.restoreSoloContinuationState(
                waveNumber = lastRemote.currentWave,
                hp = lastRemote.playerHp,
                previousKills = lastRemote.kills,
                previousScore = lastRemote.score,
                coins = lastRemote.collectedCoins,
                gems = lastRemote.collectedGems
            )
        }
        beginCombatLoop(
            config = launchConfig,
            existingEngine = engine,
            squadParticipants = emptyList()
        )
        _statusBanner.value = "Resumed combat solo from Wave ${lastRemote?.currentWave ?: 1}!"
    }

    fun exitRoomEditor() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        stopLanStageShare()
        _currentScreen.value = AppScreen.MainTabs(AppTab.MISSIONS)
        SoundEngine.setMusicMode(MusicMode.HUB)
    }

    fun updateCustomChallenge(transform: (CustomChallengeConfig) -> CustomChallengeConfig) {
        _customChallenge.update(transform)
    }

    fun toggleCustomMutator(mutator: ChallengeMutator) {
        _customChallenge.update { current ->
            val updated = current.mutators.toMutableSet()
            if (mutator in updated) updated.remove(mutator) else updated.add(mutator)
            current.copy(mutators = updated)
        }
    }

    fun launchStage(stage: StageSpec, forceDialog: Boolean = false) {
        val snap = profile.value
        val progress = snap.stageProgress[stage.id]
        if (!forceDialog && progress != null && !progress.unlocked) {
            _statusBanner.value = "Clear previous stage to unlock ${stage.code}."
            return
        }
        val config = MissionLaunchConfig(
            missionKey = "stage_${stage.id}",
            stageId = stage.id,
            challengeId = null,
            stageSpec = stage,
            enemyHpMultiplier = stage.enemyHpMultiplier,
            enemySpeedMultiplier = stage.enemySpeedMultiplier,
            mutators = emptySet(),
            isFirstStageClear = progress?.completed != true
        )
        val cutsceneId = stage.introCutsceneId
        val film = if (cutsceneId != null && (forceDialog || cutsceneId !in snap.watchedFilmIds)) {
            StoryFilmCatalog.filmById(cutsceneId)
        } else {
            null
        }
        if (film != null) {
            _currentScreen.value = AppScreen.Cutscene(film = film, pendingMission = config)
            SoundEngine.setMusicMode(MusicMode.DIALOG)
        } else {
            startCombat(config)
        }
    }

    fun advanceToNextStage(currentStageId: Int) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        val nextStage = StageCatalog.stages.firstOrNull { it.id == currentStageId + 1 }
        if (nextStage == null) {
            exitCombatToTab(AppTab.MISSIONS)
            return
        }
        combatLoopJob?.cancel()
        combatLoopJob = null
        combatEngine = null
        _combatState.value = null
        _isCombatPaused.value = false
        launchStage(nextStage, forceDialog = true)
    }

    fun launchNextUnlockedStage() {
        val snap = profile.value
        val nextStage = StageCatalog.stages.lastOrNull {
            snap.stageProgress[it.id]?.unlocked == true
        } ?: StageCatalog.stages.first()
        launchStage(nextStage)
    }

    fun launchLiveEvent(event: LiveEventSpec) {
        val snap = profile.value
        val stageSpec = StageCatalog.buildMissionFromCustom(
            title = event.title,
            subtitle = event.subtitle,
            hpMult = event.enemyHpMultiplier,
            speedMult = event.enemySpeedMultiplier,
            waveCount = event.waveCount,
            mutators = event.mutators,
            coinReward = event.coinReward,
            gemReward = event.gemReward,
            themeColor = event.accentColor
        ).copy(code = event.code, chapter = event.scheduleBadge)

        val config = MissionLaunchConfig(
            missionKey = event.id,
            stageId = null,
            challengeId = event.id,
            stageSpec = stageSpec,
            enemyHpMultiplier = event.enemyHpMultiplier,
            enemySpeedMultiplier = event.enemySpeedMultiplier,
            mutators = event.mutators
        )

        val film = if (event.filmId !in snap.watchedFilmIds) {
            StoryFilmCatalog.filmById(event.filmId)
        } else {
            null
        }
        if (film != null) {
            _currentScreen.value = AppScreen.Cutscene(film = film, pendingMission = config)
            SoundEngine.setMusicMode(MusicMode.DIALOG)
        } else {
            startCombat(config)
        }
    }

    fun watchFilm(film: CutsceneFilmSpec) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _currentScreen.value = AppScreen.Cutscene(film = film, pendingMission = null)
        SoundEngine.setMusicMode(MusicMode.DIALOG)
    }

    fun completeCutscene() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        val screen = _currentScreen.value as? AppScreen.Cutscene ?: return
        launchDbAction {
            withContext(NonCancellable) {
                repository.markFilmWatched(screen.film.id)
            }
            scheduleCloudAutoSync()
        }
        if (screen.pendingMission != null) {
            startCombat(screen.pendingMission)
        } else {
            _currentScreen.value = AppScreen.MainTabs(AppTab.MISSIONS)
            SoundEngine.setMusicMode(MusicMode.HUB)
        }
    }

    fun abortCutscene() {
        if (_currentScreen.value !is AppScreen.Cutscene) return
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _currentScreen.value = AppScreen.MainTabs(AppTab.MISSIONS)
        SoundEngine.setMusicMode(MusicMode.HUB)
    }

    fun launchPresetChallenge(challenge: PresetChallengeSpec) {
        val stageSpec = StageCatalog.buildMissionFromCustom(
            title = challenge.title,
            subtitle = challenge.subtitle,
            hpMult = challenge.enemyHpMultiplier,
            speedMult = challenge.enemySpeedMultiplier,
            waveCount = challenge.waveCount,
            mutators = challenge.mutators,
            coinReward = challenge.coinBounty,
            gemReward = challenge.gemBounty,
            themeColor = challenge.accentColor
        )
        val config = MissionLaunchConfig(
            missionKey = challenge.id,
            stageId = null,
            challengeId = challenge.id,
            stageSpec = stageSpec,
            enemyHpMultiplier = challenge.enemyHpMultiplier,
            enemySpeedMultiplier = challenge.enemySpeedMultiplier,
            mutators = challenge.mutators
        )
        startCombat(config)
    }

    fun launchCustomChallenge() {
        val cfg = _customChallenge.value
        val stageSpec = StageCatalog.buildMissionFromCustom(
            title = "Custom Operation",
            subtitle = "${cfg.waveCount} waves • ${"%.2f".format(cfg.enemyHpScale)}x HP • ${"%.2f".format(cfg.enemySpeedScale)}x Speed",
            hpMult = cfg.enemyHpScale,
            speedMult = cfg.enemySpeedScale,
            waveCount = cfg.waveCount,
            mutators = cfg.mutators,
            coinReward = cfg.estimatedCoins,
            gemReward = cfg.estimatedGems,
            themeColor = NeonCyan
        )
        val config = MissionLaunchConfig(
            missionKey = "custom_challenge",
            stageId = null,
            challengeId = "custom_challenge",
            stageSpec = stageSpec,
            enemyHpMultiplier = cfg.enemyHpScale,
            enemySpeedMultiplier = cfg.enemySpeedScale,
            mutators = cfg.mutators
        )
        startCombat(config)
    }

    private fun startCombat(config: MissionLaunchConfig, showLoadingScene: Boolean = true) {
        loadingJob?.cancel()
        combatLoopJob?.cancel()
        _combatError.value = null
        if (!showLoadingScene) {
            beginCombatLoop(config)
            return
        }

        val snap = profile.value
        val equippedWeapon = WeaponCatalog.byId(snap.selectedWeaponId)
        val weaponLevels = snap.levelsForWeapon(equippedWeapon.id)
        val equippedPlayerSkin = SkinCatalog.playerSkinById(snap.selectedPlayerSkinId)
        val equippedGunSkin = SkinCatalog.gunSkinById(snap.skinIdForWeapon(equippedWeapon.id))
        val initialTip = LoadingTipCatalog.randomTip()
        val subtitleText = if (config.stageSpec.isInfiniteWaves) {
            "∞ ENDLESS WAVES • ${config.stageSpec.subtitle}"
        } else {
            "${config.stageSpec.waves.size} WAVES • ${config.stageSpec.subtitle}"
        }
        _currentScreen.value = AppScreen.Loading(
            sceneState = LoadingSceneState(
                mode = LoadingMode.DEPLOY,
                badgeText = config.stageSpec.code,
                headline = config.stageSpec.title.uppercase(),
                subtitle = subtitleText,
                accentColor = config.stageSpec.themeColor,
                equippedWeaponName = equippedWeapon.name,
                tip = initialTip,
                progress = 0.25f,
                statusLine = "BUILDING SECTOR ARENA...",
                isReady = false,
                errorMessage = null
            ),
            pendingMission = config
        )
        SoundEngine.setMusicMode(MusicMode.DIALOG)

        loadingJob = viewModelScope.launch {
            try {
                val startNanos = System.nanoTime()
                val preparedEngine = withContext(Dispatchers.Default) {
                    CombatEngine(
                        launch = config,
                        weapon = equippedWeapon,
                        weaponLevels = weaponLevels,
                        playerUpgrades = snap.playerStats,
                        playerSkin = equippedPlayerSkin,
                        gunSkin = equippedGunSkin
                    ).also { it.snapshot() }
                }
                val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                _currentScreen.update { screen ->
                    val loading = screen as? AppScreen.Loading ?: return@update screen
                    if (loading.sceneState.mode != LoadingMode.DEPLOY) return@update screen
                    loading.copy(
                        sceneState = loading.sceneState.copy(
                            progress = 1f,
                            statusLine = "SECTOR READY • ${elapsedMs}ms",
                            isReady = true,
                            loadDurationMs = elapsedMs,
                            errorMessage = null
                        ),
                        preparedEngine = preparedEngine
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                _currentScreen.update { screen ->
                    val loading = screen as? AppScreen.Loading ?: return@update screen
                    loading.copy(
                        sceneState = loading.sceneState.copy(
                            statusLine = "DEPLOYMENT ERROR",
                            isReady = false,
                            errorMessage = err.localizedMessage ?: "Failed to build mission arena."
                        )
                    )
                }
            }
        }
    }

    private fun beginCombatLoop(
        config: MissionLaunchConfig,
        existingEngine: CombatEngine? = null,
        squadParticipants: List<LanPlayerLoadout> = emptyList()
    ) {
        combatLoopJob?.cancel()
        _combatError.value = null
        val snap = profile.value
        val weapon = WeaponCatalog.byId(snap.selectedWeaponId)
        val weaponLevels = snap.levelsForWeapon(weapon.id)
        val equippedPlayerSkin = SkinCatalog.playerSkinById(snap.selectedPlayerSkinId)
        val equippedGunSkin = SkinCatalog.gunSkinById(snap.skinIdForWeapon(weapon.id))

        val engine = existingEngine ?: CombatEngine(
            launch = config,
            weapon = weapon,
            weaponLevels = weaponLevels,
            playerUpgrades = snap.playerStats,
            playerSkin = equippedPlayerSkin,
            gunSkin = equippedGunSkin,
            squadParticipants = squadParticipants
        )
        combatEngine = engine
        activeLaunchConfig = config
        outcomePersisted = false
        _isCombatPaused.value = false
        _isLanClientCombat.value = false
        inputMoveX = 0f
        inputMoveY = 0f
        inputAimX = 0f
        inputAimY = 0f
        inputFiring = false
        pendingDash.set(false)
        pendingReload.set(false)
        pendingOverdrive.set(false)

        _combatState.value = engine.snapshot()
        _currentScreen.value = AppScreen.Combat
        SoundEngine.setMusicMode(MusicMode.COMBAT)

        val isLanHostMatch = squadParticipants.size > 1
        val hostSlotId = squadParticipants.firstOrNull()?.playerId ?: "local"
        activeSquadIsLanHost = isLanHostMatch
        activeSquadHostSlotId = hostSlotId

        runCombatEngineLoop(isLanHostMatch, hostSlotId)
    }

    private fun runCombatEngineLoop(isLanHostMatch: Boolean, hostSlotId: String) {
        combatLoopJob?.cancel()
        combatLoopJob = viewModelScope.launch {
            var lastNanos = System.nanoTime()
            try {
                while (isActive) {
                    delay(16L)
                    val nowNanos = System.nanoTime()
                    val dt = ((nowNanos - lastNanos) / 1_000_000_000.0).toFloat()
                    lastNanos = nowNanos

                    val currentEngine = combatEngine ?: continue
                    if (!_isCombatPaused.value || isLanHostMatch) {
                        val isAiming = hypot(inputAimX, inputAimY) > 0.18f
                        if (isLanHostMatch) {
                            val hostInput = if (_isCombatPaused.value) {
                                LanCombatInput()
                            } else {
                                LanCombatInput(
                                    moveX = inputMoveX,
                                    moveY = inputMoveY,
                                    aimX = inputAimX,
                                    aimY = inputAimY,
                                    isFiring = inputFiring || isAiming,
                                    dashRequested = pendingDash.getAndSet(false),
                                    reloadRequested = pendingReload.getAndSet(false),
                                    overdriveRequested = pendingOverdrive.getAndSet(false)
                                )
                            }
                            val inputsMap = buildMap {
                                put(hostSlotId, hostInput)
                                lanManager.activePeerIds().forEach { peerId ->
                                    put(peerId, lanManager.consumePeerInput(peerId))
                                }
                            }
                            currentEngine.stepSquad(dt, inputsMap)
                        } else {
                            currentEngine.step(
                                dtRaw = dt,
                                moveX = inputMoveX,
                                moveY = inputMoveY,
                                aimX = inputAimX,
                                aimY = inputAimY,
                                isFiring = inputFiring || isAiming,
                                dashRequested = pendingDash.getAndSet(false),
                                reloadRequested = pendingReload.getAndSet(false),
                                overdriveRequested = pendingOverdrive.getAndSet(false)
                            )
                        }
                        dispatchCombatSounds(currentEngine.drainSoundEvents())
                        val usedDrives = currentEngine.drainDriveChargesUsed()
                        if (usedDrives > 0) {
                            launchDbAction("Failed to save Drive Mode charge usage.") {
                                withContext(NonCancellable) {
                                    repeat(usedDrives) {
                                        repository.consumeDriveModeCharge()
                                    }
                                }
                                scheduleCloudAutoSync()
                            }
                        }
                        val snapState = currentEngine.snapshot()
                        _combatState.value = snapState

                        if (isLanHostMatch && (snapState.frameTick % 2L == 0L || snapState.isFinished)) {
                            lanManager.broadcastCombatState(snapState)
                        }

                        if (snapState.isFinished && !outcomePersisted && snapState.result != null) {
                            outcomePersisted = true
                            SoundEngine.setMusicMode(MusicMode.HUB)
                            val res = snapState.result
                            launchDbAction("Failed to save mission rewards.") {
                                withContext(NonCancellable) {
                                    repository.recordMissionOutcome(
                                        stageId = res.stageId,
                                        challengeId = res.challengeId,
                                        victory = res.victory,
                                        earnedCoins = res.totalCoins,
                                        earnedGems = res.totalGems,
                                        kills = res.kills,
                                        score = res.score,
                                        stars = res.stars
                                    )
                                }
                                scheduleCloudAutoSync()
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (err: Exception) {
                _isCombatPaused.value = true
                _combatError.value = CombatErrorUiState(
                    title = "COMBAT INTERRUPTED",
                    message = err.localizedMessage ?: "An unexpected error paused the arena. Your progress is preserved.",
                    isLanDisconnect = false,
                    canResume = combatEngine != null,
                    canRestartStage = !isLanHostMatch && !_isLanClientCombat.value
                )
                SoundEngine.setMusicMode(MusicMode.HUB)
            }
        }
    }

    fun resumeCombatFromError() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (_combatError.value == null) return
        if (_isLanClientCombat.value) {
            _combatError.value = null
            _isCombatPaused.value = false
            SoundEngine.setMusicMode(MusicMode.COMBAT)
            startLanClientInputLoop()
            return
        }
        val existing = combatEngine
        if (existing == null) {
            activeLaunchConfig?.let { startCombat(it, showLoadingScene = false) }
            return
        }
        _combatError.value = null
        _isCombatPaused.value = false
        SoundEngine.setMusicMode(MusicMode.COMBAT)
        runCombatEngineLoop(activeSquadIsLanHost, activeSquadHostSlotId)
    }

    private fun dispatchCombatSounds(events: List<CombatSoundEvent>) {
        events.forEach { ev ->
            val sfx = when (ev) {
                CombatSoundEvent.SHOT_LIGHT -> SoundEffect.SHOT_LIGHT
                CombatSoundEvent.SHOT_HEAVY -> SoundEffect.SHOT_HEAVY
                CombatSoundEvent.SHOT_ENERGY -> SoundEffect.SHOT_ENERGY
                CombatSoundEvent.RELOAD -> SoundEffect.RELOAD
                CombatSoundEvent.BOOST -> SoundEffect.BOOST
                CombatSoundEvent.OVERDRIVE -> SoundEffect.OVERDRIVE
                CombatSoundEvent.ENEMY_HIT -> SoundEffect.ENEMY_HIT
                CombatSoundEvent.ENEMY_KILL -> SoundEffect.ENEMY_KILL
                CombatSoundEvent.EXPLOSION -> SoundEffect.EXPLOSION
                CombatSoundEvent.COIN_PICKUP -> SoundEffect.COIN_PICKUP
                CombatSoundEvent.GEM_PICKUP -> SoundEffect.GEM_PICKUP
                CombatSoundEvent.MEDKIT_PICKUP -> SoundEffect.MEDKIT_PICKUP
                CombatSoundEvent.PLAYER_HIT -> SoundEffect.PLAYER_HIT
                CombatSoundEvent.WAVE_CLEAR -> SoundEffect.WAVE_CLEAR
                CombatSoundEvent.VICTORY -> SoundEffect.VICTORY
                CombatSoundEvent.DEFEAT -> SoundEffect.DEFEAT
            }
            SoundEngine.playSfx(sfx)
        }
    }

    fun requestDash() {
        pendingDash.set(true)
    }

    fun requestReload() {
        pendingReload.set(true)
    }

    fun requestOverdrive() {
        val current = _combatState.value ?: return
        if (current.overdriveActive || current.overdriveCooldownRemainingSec > 0f) return
        if (current.driveCharges > 0) {
            pendingOverdrive.set(true)
        } else {
            showBanner("No Drive Mode charges left — buy one in the Shop for ${PlayerUpgradeState.DRIVE_MODE_CHARGE_GEMS} Gems.")
        }
    }

    fun onAppPaused() {
        inputMoveX = 0f
        inputMoveY = 0f
        inputAimX = 0f
        inputAimY = 0f
        inputFiring = false
        pendingDash.set(false)
        pendingReload.set(false)
        pendingOverdrive.set(false)

        if (_currentScreen.value == AppScreen.Combat &&
            !_isLanClientCombat.value &&
            !activeSquadIsLanHost &&
            _combatState.value?.isFinished != true &&
            _combatError.value == null &&
            !_isCombatPaused.value
        ) {
            _isCombatPaused.value = true
            SoundEngine.setMusicMode(MusicMode.HUB)
        }
    }

    fun togglePause() {
        if (_combatState.value?.isFinished == true || _combatError.value != null) return
        val nextPaused = !_isCombatPaused.value
        _isCombatPaused.value = nextPaused
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        SoundEngine.setMusicMode(if (nextPaused) MusicMode.HUB else MusicMode.COMBAT)
    }

    fun retryMission() {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        if (_isLanClientCombat.value || lanManager.lobbyState.value.role != LanRole.NONE) return
        _combatError.value = null
        activeLaunchConfig?.let { startCombat(it, showLoadingScene = false) }
    }

    fun extractInfiniteMission() {
        val engine = combatEngine ?: return
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        _isCombatPaused.value = false
        _combatError.value = null
        engine.extractInfiniteRun()
        val snapState = engine.snapshot()
        _combatState.value = snapState
        if (lanManager.lobbyState.value.role == LanRole.HOST) {
            lanManager.broadcastCombatState(snapState)
        }
    }

    fun exitCombatToTab(tab: AppTab = AppTab.MAIN_MENU) {
        SoundEngine.playSfx(SoundEffect.UI_CLICK)
        loadingJob?.cancel()
        loadingJob = null
        combatLoopJob?.cancel()
        combatLoopJob = null
        combatEngine = null
        _combatState.value = null
        _combatError.value = null
        _isCombatPaused.value = false
        _isLanClientCombat.value = false
        if (lanManager.lobbyState.value.role != LanRole.NONE || lanManager.hasLastJoinTarget()) {
            lanManager.stopAll(notifyDisconnect = false, clearRetryHistory = true)
        }
        _currentScreen.value = AppScreen.MainTabs(tab)
        SoundEngine.setMusicMode(MusicMode.HUB)
    }

    override fun onCleared() {
        Firebase.auth.removeAuthStateListener(authStateListener)
        if (networkCallbackRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            networkCallbackRegistered = false
        }
        stageShareServer.stop()
        billingManager.destroy()
        lanManager.stopAll(notifyDisconnect = false)
        autoSyncJob?.cancel()
        metadataListenerJob?.cancel()
        loadingJob?.cancel()
        combatLoopJob?.cancel()
        SoundEngine.release()
        CutsceneTtsEngine.release()
        super.onCleared()
    }
}
