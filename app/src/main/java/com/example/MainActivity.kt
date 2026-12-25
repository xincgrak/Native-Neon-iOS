package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.CutsceneTtsEngine
import com.example.audio.SoundEngine
import com.example.data.ScreenOrientationMode
import com.example.game.model.LoadingMode
import com.example.game.model.ShopCategory
import com.example.ui.AppScreen
import com.example.ui.AppTab
import com.example.ui.NeonStrikerViewModel
import com.example.ui.components.FortuneWheelDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.ArmoryScreen
import com.example.ui.screens.CombatScreen
import com.example.ui.screens.CutsceneFilmScreen
import com.example.ui.screens.LanLobbyScreen
import com.example.ui.screens.LoadingSceneScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionsScreen
import com.example.ui.screens.PilotScreen
import com.example.ui.screens.RoomEditorScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.XincGrakSplashScreen
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonStrikerTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NeonStrikerTheme {
                NeonStrikerApp()
            }
        }
    }
}

private data class NavTabItem(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navItems = listOf(
    NavTabItem(AppTab.MAIN_MENU, "Main Menu", Icons.Filled.Home, Icons.Outlined.Home),
    NavTabItem(AppTab.ARMORY, "Armory", Icons.Filled.Build, Icons.Outlined.Build),
    NavTabItem(AppTab.PILOT, "Pilot", Icons.Filled.Person, Icons.Outlined.Person),
    NavTabItem(AppTab.MISSIONS, "Missions", Icons.Filled.Flag, Icons.Outlined.Flag)
)

@Composable
fun NeonStrikerApp(
    viewModel: NeonStrikerViewModel = viewModel()
) {
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val inspectedWeaponId by viewModel.inspectedWeaponId.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val combatState by viewModel.combatState.collectAsStateWithLifecycle()
    val isCombatPaused by viewModel.isCombatPaused.collectAsStateWithLifecycle()
    val isAudioEnabled by viewModel.isAudioEnabled.collectAsStateWithLifecycle()
    val soundVolume by viewModel.soundVolume.collectAsStateWithLifecycle()
    val brightness by viewModel.brightness.collectAsStateWithLifecycle()
    val orientationMode by viewModel.orientationMode.collectAsStateWithLifecycle()
    val lacsEnabled by viewModel.lacsEnabled.collectAsStateWithLifecycle()
    val stageShareState by viewModel.stageShareState.collectAsStateWithLifecycle()
    val cloudSaveState by viewModel.cloudSaveState.collectAsStateWithLifecycle()
    val showSettingsDialog by viewModel.showSettingsDialog.collectAsStateWithLifecycle()
    val playerIdentity by viewModel.playerIdentity.collectAsStateWithLifecycle()
    val lanLobbyState by viewModel.lanLobbyState.collectAsStateWithLifecycle()
    val lanDiscoveredRooms by viewModel.lanDiscoveredRooms.collectAsStateWithLifecycle()
    val isLanClientCombat by viewModel.isLanClientCombat.collectAsStateWithLifecycle()
    val bootError by viewModel.bootError.collectAsStateWithLifecycle()
    val combatError by viewModel.combatError.collectAsStateWithLifecycle()
    val syncNotice by viewModel.syncNotice.collectAsStateWithLifecycle()
    val billingState by viewModel.billingState.collectAsStateWithLifecycle()
    val adUiState by viewModel.adUiState.collectAsStateWithLifecycle()
    val wheelUiState by viewModel.wheelUiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    LaunchedEffect(brightness, activity) {
        activity?.window?.let { win ->
            val attrs = win.attributes
            attrs.screenBrightness = brightness.coerceIn(0.15f, 1.0f)
            win.attributes = attrs
        }
    }

    LaunchedEffect(orientationMode, activity) {
        activity?.requestedOrientation = when (orientationMode) {
            ScreenOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            ScreenOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            ScreenOrientationMode.REVERSE_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            ScreenOrientationMode.REVERSE_PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    SoundEngine.setAppForeground(true)
                    CutsceneTtsEngine.setAppForeground(true)
                    viewModel.refreshSessionClock()
                    viewModel.onBillingResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    SoundEngine.setAppForeground(false)
                    CutsceneTtsEngine.setAppForeground(false)
                    viewModel.onAppPaused()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val statusBannerSeq by viewModel.statusBannerSeq.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner, statusBannerSeq) {
        statusBanner?.let { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = "OK",
                duration = SnackbarDuration.Short
            )
            viewModel.clearStatusBanner()
        }
    }

    var fadeMainTabsOnEntry by remember { mutableStateOf(false) }

    when (val screen = currentScreen) {
        is AppScreen.StartupSplash -> {
            XincGrakSplashScreen(
                isReady = screen.isReady,
                bootError = bootError,
                onRetryBoot = { viewModel.retryBootSequence() },
                onContinue = {
                    fadeMainTabsOnEntry = true
                    viewModel.completeStartupSplash()
                }
            )
        }
        is AppScreen.Loading -> {
            BackHandler(enabled = screen.sceneState.mode == LoadingMode.DEPLOY) {
                viewModel.cancelDeployLoading()
            }
            LoadingSceneScreen(
                state = screen.sceneState,
                onCycleTip = { viewModel.cycleLoadingTip() },
                onContinue = { viewModel.continueFromLoading() },
                onRetry = if (screen.sceneState.mode == LoadingMode.DEPLOY) {
                    { viewModel.retryDeployLoading() }
                } else null,
                onBack = if (screen.sceneState.mode == LoadingMode.DEPLOY) {
                    { viewModel.cancelDeployLoading() }
                } else null
            )
        }
        is AppScreen.Cutscene -> {
            CutsceneFilmScreen(
                film = screen.film,
                hasDeployAction = screen.pendingMission != null,
                isAudioEnabled = isAudioEnabled,
                onToggleAudio = { viewModel.toggleAudio() },
                onFinishFilm = { viewModel.completeCutscene() },
                onAbortFilm = { viewModel.abortCutscene() }
            )
        }
        is AppScreen.RoomEditor -> {
            RoomEditorScreen(
                initialRoom = screen.room,
                stageShareState = stageShareState,
                onSaveRoom = { room -> viewModel.saveCustomRoom(room) },
                onPlayRoom = { room -> viewModel.launchCustomRoom(room, saveBeforePlay = true) },
                onStartLanShare = { room -> viewModel.startLanStageShare(room) },
                onStopLanShare = { viewModel.stopLanStageShare() },
                onShowMessage = { msg -> viewModel.showBanner(msg) },
                onExit = { viewModel.exitRoomEditor() }
            )
        }
        is AppScreen.Shop -> {
            BackHandler {
                if (screen.showWheel) {
                    if (!wheelUiState.isSpinning) viewModel.closeFortuneWheel()
                } else {
                    viewModel.closeShop()
                }
            }
            Scaffold(
                containerColor = VoidBlack,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = GunmetalElevated,
                            contentColor = TextPrimary,
                            actionColor = NeonCyan
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ShopScreen(
                        profile = profile,
                        selectedCategory = screen.category,
                        billingState = billingState,
                        adUiState = adUiState,
                        wheelState = wheelUiState,
                        onSelectCategory = { viewModel.selectShopCategory(it) },
                        onPurchaseProduct = { product -> viewModel.purchaseShopProduct(activity, product) },
                        onWatchRewardedAd = { target -> viewModel.watchRewardedAd(activity, target) },
                        onRestorePurchases = { viewModel.restorePurchases() },
                        onOpenFortuneWheel = { viewModel.openFortuneWheel() },
                        onBuyDriveModeCharge = { viewModel.buyDriveModeCharge() },
                        onBack = { viewModel.closeShop() },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp)
                    )
                }
            }
            if (screen.showWheel) {
                FortuneWheelDialog(
                    spinsRemaining = profile.fortuneWheelSpins,
                    wheelState = wheelUiState,
                    onSpin = { viewModel.spinFortuneWheel() },
                    onBuyMoreSpins = {
                        viewModel.closeFortuneWheel()
                        viewModel.selectShopCategory(ShopCategory.MISCELLANEOUS)
                    },
                    onSpinAnimationFinished = { viewModel.onWheelAnimationFinished() },
                    onDismiss = { viewModel.closeFortuneWheel() }
                )
            }
        }
        is AppScreen.LanLobby -> {
            LanLobbyScreen(
                lobbyState = lanLobbyState,
                discoveredRooms = lanDiscoveredRooms,
                playerIdentity = playerIdentity,
                onRefreshDiscovery = { viewModel.refreshLanDiscovery() },
                onJoinRoom = { ip, port, sharedKey, username, idCode ->
                    viewModel.joinLanRoom(ip, port, sharedKey, username, idCode)
                },
                onSendChatMessage = { text -> viewModel.sendLanChatMessage(text) },
                onStartMatch = { viewModel.startLanMatch() },
                onRetryError = { viewModel.retryLanError() },
                onDismissError = { viewModel.dismissLanError() },
                onLeave = { viewModel.leaveLanLobby() }
            )
        }
        is AppScreen.Combat -> {
            val activeCombat = combatState
            if (activeCombat != null) {
                val clearedStageId = activeCombat.result
                    ?.takeIf { it.victory }
                    ?.stageId
                    ?.takeIf { id -> com.example.game.model.StageCatalog.stages.any { it.id == id + 1 } }
                CombatScreen(
                    state = activeCombat,
                    isPaused = isCombatPaused,
                    isAudioEnabled = isAudioEnabled,
                    isLanClient = isLanClientCombat,
                    combatError = combatError,
                    chatMessages = lanLobbyState.chatMessages,
                    onSendChatMessage = { text -> viewModel.sendLanChatMessage(text) },
                    onToggleAudio = { viewModel.toggleAudio() },
                    onMoveInput = { dx, dy ->
                        viewModel.inputMoveX = dx
                        viewModel.inputMoveY = dy
                    },
                    onAimInput = { dx, dy, firing ->
                        viewModel.inputAimX = dx
                        viewModel.inputAimY = dy
                        viewModel.inputFiring = firing
                    },
                    onDash = { viewModel.requestDash() },
                    onOverdrive = { viewModel.requestOverdrive() },
                    onReload = { viewModel.requestReload() },
                    onTogglePause = { viewModel.togglePause() },
                    onExtractInfinite = { viewModel.extractInfiniteMission() },
                    onResumeFromError = { viewModel.resumeCombatFromError() },
                    onRetryReconnectLan = { viewModel.retryLanReconnectFromCombat() },
                    onResumeSoloFromLan = { viewModel.resumeSoloFromLanDisconnect() },
                    onRetry = { viewModel.retryMission() },
                    onNextStage = clearedStageId?.let { nextFromId ->
                        { viewModel.advanceToNextStage(nextFromId) }
                    },
                    onExit = { viewModel.exitCombatToTab(AppTab.MISSIONS) }
                )
            }
        }
        is AppScreen.MainTabs -> {
            val entryAlpha = remember { Animatable(if (fadeMainTabsOnEntry) 0f else 1f) }
            LaunchedEffect(fadeMainTabsOnEntry) {
                if (fadeMainTabsOnEntry) {
                    entryAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
                    )
                    fadeMainTabsOnEntry = false
                }
            }

            if (screen.activeTab != AppTab.MAIN_MENU) {
                BackHandler {
                    viewModel.selectTab(AppTab.MAIN_MENU)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack)
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(entryAlpha.value)
                ) {
                    val isWideScreen = maxWidth >= 640.dp

                Scaffold(
                    containerColor = VoidBlack,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = GunmetalElevated,
                                contentColor = TextPrimary,
                                actionColor = NeonCyan
                            )
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen) {
                            NavigationBar(
                                containerColor = GunmetalDark,
                                tonalElevation = 0.dp
                            ) {
                                navItems.forEach { item ->
                                    val selected = screen.activeTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        modifier = Modifier.testTag("nav_${item.tab.name.lowercase()}"),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = VoidBlack,
                                            selectedTextColor = NeonCyan,
                                            indicatorColor = NeonCyan,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (isWideScreen) {
                            NavigationRail(containerColor = GunmetalDark) {
                                navItems.forEach { item ->
                                    val selected = screen.activeTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(item.tab) },
                                        modifier = Modifier.testTag("rail_${item.tab.name.lowercase()}"),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = VoidBlack,
                                            selectedTextColor = NeonCyan,
                                            indicatorColor = NeonCyan,
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        )
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 960.dp)
                            ) {
                                when (screen.activeTab) {
                                    AppTab.MAIN_MENU -> MainMenuScreen(
                                        profile = profile,
                                        playerIdentity = playerIdentity,
                                        isAudioEnabled = isAudioEnabled,
                                        onToggleAudio = { viewModel.toggleAudio() },
                                        isCloudSaveActive = cloudSaveState.enabled && cloudSaveState.isSignedIn,
                                        onOpenSettings = { viewModel.openSettings() },
                                        onDeployNextStage = { viewModel.launchNextUnlockedStage() },
                                        onClaimDailyReward = { viewModel.claimDailyReward() },
                                        onNavigateTab = { viewModel.selectTab(it) },
                                        onOpenShop = { cat, wheel -> viewModel.openShop(cat, wheel, screen.activeTab) }
                                    )
                                    AppTab.ARMORY -> ArmoryScreen(
                                        profile = profile,
                                        inspectedWeaponId = inspectedWeaponId,
                                        onInspectWeapon = { viewModel.inspectWeapon(it) },
                                        onEquipWeapon = { viewModel.equipWeapon(it) },
                                        onUnlockWeapon = { viewModel.unlockWeapon(it) },
                                        onUpgradeStat = { weaponId, stat -> viewModel.upgradeWeaponStat(weaponId, stat) },
                                        onSelectGunSkin = { weaponId, skinId ->
                                            viewModel.selectOrUnlockGunSkin(weaponId, skinId)
                                        },
                                        onOpenShop = { cat -> viewModel.openShop(cat, false, screen.activeTab) }
                                    )
                                    AppTab.PILOT -> PilotScreen(
                                        profile = profile,
                                        playerIdentity = playerIdentity,
                                        isCloudSaveActive = cloudSaveState.enabled && cloudSaveState.isSignedIn,
                                        onOpenSettings = { viewModel.openSettings() },
                                        onUpgradePlayerStat = { viewModel.upgradePlayerStat(it) },
                                        onSelectPlayerSkin = { viewModel.selectOrUnlockPlayerSkin(it) },
                                        onOpenShop = { cat -> viewModel.openShop(cat, false, screen.activeTab) }
                                    )
                                    AppTab.MISSIONS -> MissionsScreen(
                                        profile = profile,
                                        onLaunchStage = { viewModel.launchStage(it) },
                                        onWatchFilm = { viewModel.watchFilm(it) },
                                        onCreateNewRoom = { viewModel.openNewRoomEditor() },
                                        onEditRoom = { viewModel.openRoomEditor(it) },
                                        onDuplicateRoom = { viewModel.duplicateCustomRoom(it) },
                                        onDeleteRoom = { viewModel.deleteCustomRoom(it) },
                                        onPlayCustomRoom = { viewModel.launchCustomRoom(it) },
                                        onOpenLanBrowser = { viewModel.openLanBrowser() },
                                        onHostCustomRoomLan = { viewModel.hostCustomRoomLan(it) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            if (showSettingsDialog) {
                SettingsDialog(
                    localProfile = profile,
                    playerIdentity = playerIdentity,
                    isAudioEnabled = isAudioEnabled,
                    soundVolume = soundVolume,
                    brightness = brightness,
                    orientationMode = orientationMode,
                    lacsEnabled = lacsEnabled,
                    cloudState = cloudSaveState,
                    onDismiss = { viewModel.closeSettings() },
                    onSavePlayerProfile = { name, username, idCode ->
                        viewModel.savePlayerProfile(name, username, idCode)
                    },
                    onToggleAudio = { viewModel.toggleAudio() },
                    onSetSoundVolume = { viewModel.setSoundVolume(it) },
                    onSetBrightness = { viewModel.setBrightness(it) },
                    onSetOrientationMode = { viewModel.setOrientationMode(it) },
                    onSetLacsEnabled = { viewModel.setLacsEnabled(it) },
                    onSetCloudSaveEnabled = { enabled, ctx -> viewModel.setCloudSaveEnabled(enabled, ctx) },
                    onSignInGoogle = { ctx -> viewModel.signInWithGoogle(ctx) },
                    onUploadNow = { viewModel.uploadLocalSaveToCloud() },
                    onRestoreCloud = { viewModel.restoreCloudSaveToLocal() },
                    onClearLocalData = { viewModel.clearLocalDataOnly() },
                    onClearCloudData = { viewModel.clearCloudDataOnly() },
                    onResolveConflictKeepLocal = { viewModel.resolveCloudConflictKeepLocal() },
                    onResolveConflictUseCloud = { viewModel.resolveCloudConflictUseCloud() },
                    onSignOutGoogle = { viewModel.signOutGoogle() },
                    onRestorePurchases = { viewModel.restorePurchases() },
                    onRetryCloudError = { ctx -> viewModel.retryCloudError(ctx) },
                    onDismissCloudError = { viewModel.dismissCloudError() }
                )
            }
        }
    }

    syncNotice?.let { noticeText ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissSyncNotice() },
            modifier = Modifier.testTag("sync_notice_dialog"),
            containerColor = GunmetalElevated,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = com.example.ui.theme.DangerCrimson
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.sync_notice_title),
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = noticeText,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.dismissSyncNotice() },
                    modifier = Modifier.testTag("sync_notice_ack_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = com.example.ui.theme.DangerCrimson,
                        contentColor = TextPrimary
                    )
                ) {
                    Text(
                        text = stringResource(R.string.sync_notice_acknowledge).uppercase(),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
