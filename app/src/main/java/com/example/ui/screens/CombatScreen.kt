package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.engine.CombatRenderState
import com.example.game.engine.CombatResult
import com.example.game.engine.PickupKind
import com.example.game.model.BulletPhysicsType
import com.example.game.model.EnemyKind
import com.example.game.model.PlayerShapeStyle
import com.example.game.model.PlayerUpgradeState
import com.example.game.model.StageCatalog
import com.example.lan.LanChatMessage
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.HealthGreen
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.StaminaSky
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.theme.WarningAmber
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

data class CombatErrorUiState(
    val title: String,
    val message: String,
    val isLanDisconnect: Boolean = false,
    val isReconnecting: Boolean = false,
    val canResume: Boolean = false,
    val canResumeSolo: Boolean = false,
    val canRetryConnection: Boolean = false,
    val canRestartStage: Boolean = false
)

@Composable
fun CombatScreen(
    state: CombatRenderState,
    isPaused: Boolean,
    isAudioEnabled: Boolean,
    isLanClient: Boolean = false,
    combatError: CombatErrorUiState? = null,
    chatMessages: List<LanChatMessage> = emptyList(),
    onSendChatMessage: (String) -> Unit = {},
    onToggleAudio: () -> Unit,
    onMoveInput: (Float, Float) -> Unit,
    onAimInput: (Float, Float, Boolean) -> Unit,
    onDash: () -> Unit,
    onOverdrive: () -> Unit = {},
    onReload: () -> Unit,
    onTogglePause: () -> Unit,
    onExtractInfinite: () -> Unit = {},
    onResumeFromError: () -> Unit = {},
    onRetryReconnectLan: () -> Unit = {},
    onResumeSoloFromLan: () -> Unit = {},
    onRetry: () -> Unit,
    onNextStage: (() -> Unit)? = null,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMultiplayer = state.remotePlayers.size > 1 || isLanClient
    var showRestartConfirm by remember { mutableStateOf(false) }
    var showChatOverlay by remember { mutableStateOf(false) }
    var chatDraft by remember { mutableStateOf("") }

    BackHandler {
        when {
            showRestartConfirm -> showRestartConfirm = false
            showChatOverlay -> showChatOverlay = false
            state.isFinished || combatError != null -> onExit()
            else -> onTogglePause()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onMoveInput(0f, 0f)
            onAimInput(0f, 0f, false)
        }
    }

    val floatingPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textSize = 28f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        val isLandscape = maxWidth > maxHeight
        val stickSize = if (isLandscape) 114.dp else 118.dp

        // Real-time Arena Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val viewW = size.width
            val viewH = size.height
            val shakeX = if (state.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * state.screenShake * 2f else 0f
            val shakeY = if (state.screenShake > 0.2f) (Random.nextFloat() - 0.5f) * state.screenShake * 2f else 0f

            val camX = state.playerX - viewW / 2f + shakeX
            val camY = state.playerY - viewH / 2f + shakeY
            val toScreen = { wx: Float, wy: Float -> Offset(wx - camX, wy - camY) }

            // Tactical grid floor
            val gridStep = 100f
            val startX = ((camX / gridStep).toInt() * gridStep).coerceAtLeast(0f)
            val endX = (camX + viewW + gridStep).coerceAtMost(StageCatalog.ARENA_WIDTH)
            val startY = ((camY / gridStep).toInt() * gridStep).coerceAtLeast(0f)
            val endY = (camY + viewH + gridStep).coerceAtMost(StageCatalog.ARENA_HEIGHT)

            var gx = startX
            while (gx <= endX) {
                drawLine(
                    color = SlateBorder.copy(alpha = 0.22f),
                    start = toScreen(gx, 0f),
                    end = toScreen(gx, StageCatalog.ARENA_HEIGHT),
                    strokeWidth = 1.5f
                )
                gx += gridStep
            }
            var gy = startY
            while (gy <= endY) {
                drawLine(
                    color = SlateBorder.copy(alpha = 0.22f),
                    start = toScreen(0f, gy),
                    end = toScreen(StageCatalog.ARENA_WIDTH, gy),
                    strokeWidth = 1.5f
                )
                gy += gridStep
            }

            // Arena Perimeter Border
            drawRect(
                color = state.arenaColor.copy(alpha = 0.7f),
                topLeft = toScreen(0f, 0f),
                size = Size(StageCatalog.ARENA_WIDTH, StageCatalog.ARENA_HEIGHT),
                style = Stroke(width = 6f)
            )

            // Arena Cover Obstacles
            state.obstacles.forEach { obs ->
                val topLeft = toScreen(obs.x, obs.y)
                drawRoundRect(
                    color = GunmetalSurface,
                    topLeft = topLeft,
                    size = Size(obs.width, obs.height),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = state.arenaColor.copy(alpha = 0.5f),
                    topLeft = topLeft,
                    size = Size(obs.width, obs.height),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 3f)
                )
            }

            // Shockwaves
            state.shockwaves.forEach { sw ->
                val t = 1f - (sw.life / sw.maxLife).coerceIn(0f, 1f)
                val r = sw.maxRadius * (0.25f + 0.75f * t)
                drawCircle(
                    color = sw.color.copy(alpha = (1f - t) * 0.75f),
                    radius = r,
                    center = toScreen(sw.x, sw.y),
                    style = Stroke(width = 5f * (1f - t) + 2f)
                )
            }

            // Pickups (Coins, Gems, Medkits)
            state.pickups.forEach { p ->
                val pos = toScreen(p.x, p.y)
                when (p.kind) {
                    PickupKind.COIN -> {
                        drawCircle(color = CoinGold.copy(alpha = 0.28f), radius = 15f, center = pos)
                        drawCircle(color = CoinGold, radius = 9f, center = pos)
                        drawCircle(color = VoidBlack, radius = 3.5f, center = pos)
                    }
                    PickupKind.GEM -> {
                        val diamond = Path().apply {
                            moveTo(pos.x, pos.y - 12f)
                            lineTo(pos.x + 10f, pos.y)
                            lineTo(pos.x, pos.y + 12f)
                            lineTo(pos.x - 10f, pos.y)
                            close()
                        }
                        drawCircle(color = GemEmerald.copy(alpha = 0.3f), radius = 18f, center = pos)
                        drawPath(diamond, GemEmerald)
                    }
                    PickupKind.MEDKIT -> {
                        drawRoundRect(
                            color = HealthGreen.copy(alpha = 0.25f),
                            topLeft = Offset(pos.x - 14f, pos.y - 14f),
                            size = Size(28f, 28f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawLine(HealthGreen, Offset(pos.x - 7f, pos.y), Offset(pos.x + 7f, pos.y), strokeWidth = 4.5f, cap = StrokeCap.Round)
                        drawLine(HealthGreen, Offset(pos.x, pos.y - 7f), Offset(pos.x, pos.y + 7f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                    }
                }
            }

            // Particles
            state.particles.forEach { pt ->
                val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                drawCircle(
                    color = pt.color.copy(alpha = alpha),
                    radius = pt.radius * (0.4f + 0.6f * alpha),
                    center = toScreen(pt.x, pt.y)
                )
            }

            // Enemies
            state.enemies.forEach { e ->
                val center = toScreen(e.x, e.y)
                val fillColor = if (e.hitFlashTimer > 0f) Color.White else e.color

                when (e.kind) {
                    EnemyKind.SWARMER -> {
                        val angle = kotlin.math.atan2(state.playerY - e.y, state.playerX - e.x)
                        val tip = Offset(center.x + cos(angle) * e.radius * 1.25f, center.y + sin(angle) * e.radius * 1.25f)
                        val left = Offset(center.x + cos(angle + 2.3f) * e.radius, center.y + sin(angle + 2.3f) * e.radius)
                        val right = Offset(center.x + cos(angle - 2.3f) * e.radius, center.y + sin(angle - 2.3f) * e.radius)
                        val tri = Path().apply { moveTo(tip.x, tip.y); lineTo(left.x, left.y); lineTo(right.x, right.y); close() }
                        drawPath(tri, fillColor)
                    }
                    EnemyKind.SHIELD_BRUTE -> {
                        drawCircle(color = fillColor.copy(alpha = 0.25f), radius = e.radius + 7f, center = center)
                        drawCircle(color = fillColor, radius = e.radius, center = center)
                        drawCircle(color = Color.White.copy(alpha = 0.65f), radius = e.radius + 3f, center = center, style = Stroke(width = 3.5f))
                    }
                    EnemyKind.APEX_BOSS -> {
                        drawCircle(color = DangerCrimson.copy(alpha = 0.24f), radius = e.radius + 14f, center = center)
                        val hex = Path().apply {
                            for (i in 0 until 6) {
                                val a = (i * PI / 3.0).toFloat()
                                val px = center.x + cos(a) * e.radius
                                val py = center.y + sin(a) * e.radius
                                if (i == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(hex, fillColor)
                        drawPath(hex, Color.White.copy(alpha = 0.8f), style = Stroke(width = 3f))
                    }
                    EnemyKind.WHITE_HOLE -> {
                        val spin = (state.frameTick * 0.08f)
                        val pulse = 1f + 0.14f * sin(state.frameTick * 0.15f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.16f),
                            radius = e.radius * 1.9f * pulse,
                            center = center
                        )
                        drawCircle(
                            color = NeonCyan.copy(alpha = 0.48f),
                            radius = e.radius * 1.5f * pulse,
                            center = center,
                            style = Stroke(width = 3.5f)
                        )
                        for (i in 0 until 4) {
                            val rayA = spin + (i * PI / 2.0).toFloat()
                            val inner = Offset(center.x + cos(rayA) * (e.radius * 0.9f), center.y + sin(rayA) * (e.radius * 0.9f))
                            val outer = Offset(center.x + cos(rayA) * (e.radius * 1.75f), center.y + sin(rayA) * (e.radius * 1.75f))
                            drawLine(Color.White.copy(alpha = 0.85f), inner, outer, strokeWidth = 3f, cap = StrokeCap.Round)
                        }
                        drawCircle(
                            color = if (e.hitFlashTimer > 0f) NeonCyan else Color.White,
                            radius = e.radius,
                            center = center
                        )
                        drawCircle(
                            color = NeonCyan,
                            radius = e.radius * 0.56f,
                            center = center,
                            style = Stroke(width = 4f)
                        )
                        drawCircle(Color.White, radius = e.radius * 0.25f, center = center)
                    }
                    else -> {
                        drawCircle(color = fillColor.copy(alpha = 0.22f), radius = e.radius + 6f, center = center)
                        drawCircle(color = fillColor, radius = e.radius, center = center)
                        drawCircle(color = VoidBlack, radius = e.radius * 0.4f, center = center)
                    }
                }

                if (e.hp < e.maxHp || e.kind == EnemyKind.APEX_BOSS) {
                    val barW = e.radius * 2.1f
                    val barH = if (e.kind == EnemyKind.APEX_BOSS) 7f else 4.5f
                    val hpFrac = (e.hp / e.maxHp).coerceIn(0f, 1f)
                    val bx = center.x - barW / 2f
                    val by = center.y - e.radius - 13f
                    drawRoundRect(VoidBlack.copy(alpha = 0.8f), Offset(bx, by), Size(barW, barH), CornerRadius(3f, 3f))
                    drawRoundRect(
                        if (e.kind == EnemyKind.APEX_BOSS) DangerCrimson else fillColor,
                        Offset(bx, by),
                        Size(barW * hpFrac, barH),
                        CornerRadius(3f, 3f)
                    )
                }
            }

            // Bullets
            state.bullets.forEach { b ->
                val pNow = toScreen(b.x, b.y)
                val pPrev = toScreen(b.prevX, b.prevY)

                when {
                    b.isInvisible -> {
                        val pulseA = 0.14f + 0.10f * sin((state.frameTick * 0.3f + b.x * 0.05f))
                        drawCircle(Color.White.copy(alpha = pulseA), b.radius * 1.15f, pNow)
                        drawCircle(NeonCyan.copy(alpha = pulseA + 0.12f), b.radius * 1.35f, pNow, style = Stroke(width = 1.5f))
                    }
                    b.electronicWaveAngle != 0f -> {
                        val speed = hypot(b.vx, b.vy).coerceAtLeast(1f)
                        val dirX = b.vx / speed
                        val dirY = b.vy / speed
                        val perpX = -dirY
                        val perpY = dirX
                        val wavePath = Path().apply {
                            moveTo(pNow.x, pNow.y)
                            val segs = 4
                            for (i in 1..segs) {
                                val back = i * 9f
                                val zig = if (i % 2 == 0) 6f else -6f
                                lineTo(pNow.x - dirX * back + perpX * zig, pNow.y - dirY * back + perpY * zig)
                            }
                        }
                        drawPath(wavePath, PlasmaViolet.copy(alpha = 0.85f), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
                        drawCircle(NeonCyan.copy(alpha = 0.9f), b.radius * 0.9f, pNow)
                        drawCircle(Color.White, b.radius * 0.4f, pNow)
                    }
                    b.physicsType == BulletPhysicsType.BLACK_HOLE_PULSE -> {
                        val spinR = b.radius * 1.85f + 2f * sin(state.frameTick * 0.25f)
                        drawCircle(PlasmaViolet.copy(alpha = 0.32f), spinR + 5f, pNow)
                        drawCircle(PlasmaViolet, spinR, pNow, style = Stroke(width = 3f))
                        drawCircle(VoidBlack, b.radius * 1.05f, pNow)
                        drawCircle(Color.White.copy(alpha = 0.7f), b.radius * 0.28f, pNow, style = Stroke(width = 1.5f))
                    }
                    b.physicsType == BulletPhysicsType.WORMHOLE_VORTEX -> {
                        val ring1 = b.radius * 1.9f
                        val ring2 = b.radius * 1.25f + 2.5f * cos(state.frameTick * 0.3f)
                        drawCircle(Color(0xFFFF4CE6).copy(alpha = 0.28f), ring1 + 5f, pNow)
                        drawCircle(Color(0xFFFF4CE6), ring1, pNow, style = Stroke(width = 2.8f))
                        drawCircle(NeonCyan.copy(alpha = 0.85f), ring2, pNow, style = Stroke(width = 2.2f))
                        drawCircle(VoidBlack.copy(alpha = 0.9f), b.radius * 0.65f, pNow)
                    }
                    b.physicsType == BulletPhysicsType.VORTEX_ENGINE_BEAM -> {
                        val speed = hypot(b.vx, b.vy).coerceAtLeast(1f)
                        val tailX = pNow.x - (b.vx / speed) * 62f
                        val tailY = pNow.y - (b.vy / speed) * 62f
                        drawLine(PlasmaViolet.copy(alpha = 0.45f), Offset(tailX, tailY), pNow, strokeWidth = 14f, cap = StrokeCap.Round)
                        drawLine(NeonCyan.copy(alpha = 0.9f), Offset(tailX, tailY), pNow, strokeWidth = 7f, cap = StrokeCap.Round)
                        drawLine(Color.White, Offset(pNow.x - (b.vx / speed) * 28f, pNow.y - (b.vy / speed) * 28f), pNow, strokeWidth = 3f, cap = StrokeCap.Round)
                    }
                    b.physicsType == BulletPhysicsType.PIERCING_RAIL -> {
                        val speed = hypot(b.vx, b.vy).coerceAtLeast(1f)
                        val tailX = pNow.x - (b.vx / speed) * 44f
                        val tailY = pNow.y - (b.vy / speed) * 44f
                        drawLine(b.color, Offset(tailX, tailY), pNow, strokeWidth = 6f, cap = StrokeCap.Round)
                        drawCircle(Color.White, b.radius * 0.6f, pNow)
                    }
                    else -> {
                        drawLine(b.color.copy(alpha = 0.55f), pPrev, pNow, strokeWidth = b.radius * 1.15f, cap = StrokeCap.Round)
                        drawCircle(b.color, b.radius, pNow)
                        drawCircle(Color.White.copy(alpha = 0.85f), b.radius * 0.45f, pNow)
                    }
                }
            }

            // Player Aim Sight & Recoil Spread Cone
            val playerScreen = toScreen(state.playerX, state.playerY)
            val weaponAccent = state.gunSkin.effectiveAccent(state.weapon)
            val sightLen = 190f
            val bloomRad = Math.toRadians((state.recoilBloomDegrees * 0.5f).toDouble()).toFloat()
            val leftConeAngle = state.playerAimAngle - bloomRad
            val rightConeAngle = state.playerAimAngle + bloomRad

            drawLine(
                color = weaponAccent.copy(alpha = 0.38f),
                start = playerScreen,
                end = Offset(playerScreen.x + cos(leftConeAngle) * sightLen, playerScreen.y + sin(leftConeAngle) * sightLen),
                strokeWidth = 2f
            )
            drawLine(
                color = weaponAccent.copy(alpha = 0.38f),
                start = playerScreen,
                end = Offset(playerScreen.x + cos(rightConeAngle) * sightLen, playerScreen.y + sin(rightConeAngle) * sightLen),
                strokeWidth = 2f
            )

            // Player Operative Ship/Avatar styled by equipped PlayerSkinSpec
            val playerAlpha = if (state.invulnTimer > 0f && !state.isDashing) 0.55f else 1f
            val skin = state.playerSkin
            val hullColor = if (state.overdriveActive) PlasmaViolet else skin.primaryColor.copy(alpha = playerAlpha)
            val auraColor = if (state.overdriveActive) PlasmaViolet else skin.auraColor

            if (state.overdriveActive) {
                drawCircle(
                    color = PlasmaViolet.copy(alpha = 0.28f),
                    radius = state.playerRadius + 20f,
                    center = playerScreen
                )
                drawCircle(
                    color = PlasmaViolet.copy(alpha = 0.78f),
                    radius = state.playerRadius + 16f,
                    center = playerScreen,
                    style = Stroke(width = 3f)
                )
            }
            drawCircle(auraColor.copy(alpha = 0.24f * playerAlpha), state.playerRadius + 10f, playerScreen)

            when (skin.shapeStyle) {
                PlayerShapeStyle.VANGUARD_RING -> {
                    drawCircle(hullColor, state.playerRadius, playerScreen)
                    drawCircle(auraColor.copy(alpha = 0.7f * playerAlpha), state.playerRadius + 1f, playerScreen, style = Stroke(width = 2.5f))
                }
                PlayerShapeStyle.DELTA_INTERCEPTOR -> {
                    val nose = Offset(
                        playerScreen.x + cos(state.playerAimAngle) * (state.playerRadius * 1.25f),
                        playerScreen.y + sin(state.playerAimAngle) * (state.playerRadius * 1.25f)
                    )
                    val wingL = Offset(
                        playerScreen.x + cos(state.playerAimAngle + 2.35f) * (state.playerRadius * 1.15f),
                        playerScreen.y + sin(state.playerAimAngle + 2.35f) * (state.playerRadius * 1.15f)
                    )
                    val tail = Offset(
                        playerScreen.x - cos(state.playerAimAngle) * (state.playerRadius * 0.65f),
                        playerScreen.y - sin(state.playerAimAngle) * (state.playerRadius * 0.65f)
                    )
                    val wingR = Offset(
                        playerScreen.x + cos(state.playerAimAngle - 2.35f) * (state.playerRadius * 1.15f),
                        playerScreen.y + sin(state.playerAimAngle - 2.35f) * (state.playerRadius * 1.15f)
                    )
                    val deltaPath = Path().apply {
                        moveTo(nose.x, nose.y); lineTo(wingL.x, wingL.y)
                        lineTo(tail.x, tail.y); lineTo(wingR.x, wingR.y); close()
                    }
                    drawPath(deltaPath, hullColor)
                    drawPath(deltaPath, auraColor.copy(alpha = 0.85f * playerAlpha), style = Stroke(width = 2.5f))
                }
                PlayerShapeStyle.HEX_AEGIS -> {
                    val hex = Path().apply {
                        for (i in 0 until 6) {
                            val a = state.playerAimAngle + (i * PI / 3.0).toFloat()
                            val px = playerScreen.x + cos(a) * state.playerRadius * 1.08f
                            val py = playerScreen.y + sin(a) * state.playerRadius * 1.08f
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(hex, hullColor)
                    drawPath(hex, auraColor.copy(alpha = 0.8f * playerAlpha), style = Stroke(width = 3f))
                }
                PlayerShapeStyle.TITAN_ARMOR -> {
                    val oct = Path().apply {
                        for (i in 0 until 8) {
                            val a = state.playerAimAngle + (i * PI / 4.0).toFloat()
                            val px = playerScreen.x + cos(a) * state.playerRadius * 1.06f
                            val py = playerScreen.y + sin(a) * state.playerRadius * 1.06f
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(oct, hullColor)
                    drawPath(oct, auraColor.copy(alpha = 0.9f * playerAlpha), style = Stroke(width = 3.5f))
                }
                PlayerShapeStyle.GENESIS_PRISM -> {
                    val star = Path().apply {
                        for (i in 0 until 8) {
                            val a = state.playerAimAngle + (i * PI / 4.0).toFloat()
                            val r = if (i % 2 == 0) state.playerRadius * 1.24f else state.playerRadius * 0.72f
                            val px = playerScreen.x + cos(a) * r
                            val py = playerScreen.y + sin(a) * r
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                    drawPath(star, hullColor)
                    drawPath(star, auraColor.copy(alpha = 0.9f * playerAlpha), style = Stroke(width = 2.5f))
                }
            }

            val barrelEnd = Offset(
                playerScreen.x + cos(state.playerAimAngle) * (state.playerRadius + 15f),
                playerScreen.y + sin(state.playerAimAngle) * (state.playerRadius + 15f)
            )
            drawLine(state.gunSkin.trimColor, playerScreen, barrelEnd, strokeWidth = 9f, cap = StrokeCap.Round)
            drawLine(weaponAccent, playerScreen, barrelEnd, strokeWidth = 5f, cap = StrokeCap.Round)
            drawCircle(skin.coreColor, 7f, playerScreen)

            // Remote LAN Squadmates
            state.remotePlayers
                .filter { it.playerId != state.localPlayerId }
                .forEach { mate ->
                    val mScreen = toScreen(mate.x, mate.y)
                    val mSkin = mate.playerSkin
                    val mAccent = mate.gunSkin.effectiveAccent(mate.weapon)
                    val mAlpha = if (!mate.alive) 0.30f else if (mate.invulnTimer > 0f && !mate.isDashing) 0.55f else 1f
                    val mHull = if (mate.overdriveActive) PlasmaViolet else mSkin.primaryColor.copy(alpha = mAlpha)
                    val mAura = if (mate.overdriveActive) PlasmaViolet else mSkin.auraColor

                    if (mate.alive) {
                        drawCircle(mAura.copy(alpha = 0.22f), state.playerRadius + 9f, mScreen)
                        when (mSkin.shapeStyle) {
                            PlayerShapeStyle.VANGUARD_RING -> {
                                drawCircle(mHull, state.playerRadius, mScreen)
                                drawCircle(mAura.copy(alpha = 0.7f), state.playerRadius + 1f, mScreen, style = Stroke(width = 2.5f))
                            }
                            PlayerShapeStyle.DELTA_INTERCEPTOR -> {
                                val nose = Offset(mScreen.x + cos(mate.aimAngle) * state.playerRadius * 1.25f, mScreen.y + sin(mate.aimAngle) * state.playerRadius * 1.25f)
                                val wingL = Offset(mScreen.x + cos(mate.aimAngle + 2.35f) * state.playerRadius * 1.15f, mScreen.y + sin(mate.aimAngle + 2.35f) * state.playerRadius * 1.15f)
                                val tail = Offset(mScreen.x - cos(mate.aimAngle) * state.playerRadius * 0.65f, mScreen.y - sin(mate.aimAngle) * state.playerRadius * 0.65f)
                                val wingR = Offset(mScreen.x + cos(mate.aimAngle - 2.35f) * state.playerRadius * 1.15f, mScreen.y + sin(mate.aimAngle - 2.35f) * state.playerRadius * 1.15f)
                                val delta = Path().apply { moveTo(nose.x, nose.y); lineTo(wingL.x, wingL.y); lineTo(tail.x, tail.y); lineTo(wingR.x, wingR.y); close() }
                                drawPath(delta, mHull)
                                drawPath(delta, mAura.copy(alpha = 0.85f), style = Stroke(width = 2.5f))
                            }
                            PlayerShapeStyle.HEX_AEGIS -> {
                                val hex = Path().apply {
                                    for (i in 0 until 6) {
                                        val a = mate.aimAngle + (i * PI / 3.0).toFloat()
                                        val px = mScreen.x + cos(a) * state.playerRadius * 1.08f
                                        val py = mScreen.y + sin(a) * state.playerRadius * 1.08f
                                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                }
                                drawPath(hex, mHull)
                                drawPath(hex, mAura.copy(alpha = 0.8f), style = Stroke(width = 3f))
                            }
                            PlayerShapeStyle.TITAN_ARMOR -> {
                                val oct = Path().apply {
                                    for (i in 0 until 8) {
                                        val a = mate.aimAngle + (i * PI / 4.0).toFloat()
                                        val px = mScreen.x + cos(a) * state.playerRadius * 1.06f
                                        val py = mScreen.y + sin(a) * state.playerRadius * 1.06f
                                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                }
                                drawPath(oct, mHull)
                                drawPath(oct, mAura.copy(alpha = 0.9f), style = Stroke(width = 3f))
                            }
                            PlayerShapeStyle.GENESIS_PRISM -> {
                                val star = Path().apply {
                                    for (i in 0 until 8) {
                                        val a = mate.aimAngle + (i * PI / 4.0).toFloat()
                                        val r = if (i % 2 == 0) state.playerRadius * 1.24f else state.playerRadius * 0.72f
                                        val px = mScreen.x + cos(a) * r
                                        val py = mScreen.y + sin(a) * r
                                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                    close()
                                }
                                drawPath(star, mHull)
                                drawPath(star, mAura.copy(alpha = 0.9f), style = Stroke(width = 2.5f))
                            }
                        }
                        val mBarrel = Offset(
                            mScreen.x + cos(mate.aimAngle) * (state.playerRadius + 15f),
                            mScreen.y + sin(mate.aimAngle) * (state.playerRadius + 15f)
                        )
                        drawLine(mate.gunSkin.trimColor, mScreen, mBarrel, strokeWidth = 8f, cap = StrokeCap.Round)
                        drawLine(mAccent, mScreen, mBarrel, strokeWidth = 4.5f, cap = StrokeCap.Round)
                        drawCircle(mSkin.coreColor, 6f, mScreen)

                        // Teammate mini HP bar
                        val hpFrac = (mate.hp / mate.maxHp).coerceIn(0f, 1f)
                        val barW = 42f
                        val bx = mScreen.x - barW / 2f
                        val by = mScreen.y - state.playerRadius - 14f
                        drawRoundRect(VoidBlack.copy(alpha = 0.75f), Offset(bx, by), Size(barW, 4.5f), CornerRadius(3f, 3f))
                        drawRoundRect(HealthGreen, Offset(bx, by), Size(barW * hpFrac, 4.5f), CornerRadius(3f, 3f))
                    } else {
                        drawCircle(DangerCrimson.copy(alpha = 0.4f), state.playerRadius, mScreen, style = Stroke(width = 3f))
                    }

                    drawContext.canvas.nativeCanvas.apply {
                        floatingPaint.color = (if (mate.alive) mAura else DangerCrimson).toArgb()
                        floatingPaint.alpha = 235
                        val tag = if (mate.alive) mate.displayName else "${mate.displayName} (DOWN)"
                        drawText(tag, mScreen.x, mScreen.y - state.playerRadius - 22f, floatingPaint)
                    }
                }

            drawContext.canvas.nativeCanvas.apply {
                state.floatingTexts.forEach { ft ->
                    val sp = toScreen(ft.x, ft.y)
                    val alpha = ((ft.life / ft.maxLife) * 255).toInt().coerceIn(0, 255)
                    floatingPaint.color = ft.color.toArgb()
                    floatingPaint.alpha = alpha
                    drawText(ft.text, sp.x, sp.y, floatingPaint)
                }
            }
        }

        // Top Tactical HUD (Safe drawing & landscape friendly)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .safeDrawingPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // HP & Stamina Bars
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalDark.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .width(if (isLandscape) 186.dp else 148.dp)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("HP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text(
                                "${state.playerHp.toInt()}/${state.playerMaxHp.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.playerHp < state.playerMaxHp * 0.3f) DangerCrimson else HealthGreen
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (state.playerHp / state.playerMaxHp).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (state.playerHp < state.playerMaxHp * 0.3f) DangerCrimson else HealthGreen,
                            trackColor = GunmetalElevated
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("STAMINA", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            Text("${state.playerStamina.toInt()}%", style = MaterialTheme.typography.labelSmall, color = StaminaSky)
                        }
                        LinearProgressIndicator(
                            progress = { (state.playerStamina / state.playerMaxStamina).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = StaminaSky,
                            trackColor = GunmetalElevated
                        )
                    }
                }

                // Wave Counter
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalDark.copy(alpha = 0.86f),
                    border = BorderStroke(1.dp, state.arenaColor.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (state.isInfiniteMode) "WAVE ${state.currentWave} • ∞" else "WAVE ${state.currentWave}/${state.totalWaves}",
                            style = MaterialTheme.typography.labelLarge,
                            color = state.arenaColor
                        )
                        Text(
                            text = "${state.remainingWaveEnemies} FOES",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                // Live Loot + Pause
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GunmetalDark.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.MonetizationOn, null, tint = CoinGold, modifier = Modifier.size(13.dp))
                                Text("${state.collectedCoins}", style = MaterialTheme.typography.labelSmall, color = CoinGold)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.Diamond, null, tint = GemEmerald, modifier = Modifier.size(13.dp))
                                Text("${state.collectedGems}", style = MaterialTheme.typography.labelSmall, color = GemEmerald)
                            }
                        }
                    }

                    if (isMultiplayer) {
                        Surface(
                            shape = CircleShape,
                            color = if (showChatOverlay) NeonCyan.copy(alpha = 0.25f) else GunmetalDark.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, if (showChatOverlay) NeonCyan else SlateBorder)
                        ) {
                            IconButton(
                                onClick = { showChatOverlay = !showChatOverlay },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("combat_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = "Multiplayer Chat",
                                    tint = if (showChatOverlay) NeonCyan else TextPrimary
                                )
                            }
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = GunmetalDark.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        IconButton(
                            onClick = onToggleAudio,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("combat_audio_button")
                        ) {
                            Icon(
                                imageVector = if (isAudioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (isAudioEnabled) "Mute Audio" else "Enable Audio",
                                tint = if (isAudioEnabled) NeonCyan else TextSecondary
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = GunmetalDark.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("combat_pause_button")
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = TextPrimary)
                        }
                    }
                }
            }

            // Live LAN Squad Score Strip
            if (state.remotePlayers.size > 1) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GunmetalDark.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.remotePlayers.forEach { p ->
                            Text(
                                text = "${p.displayName}: ${p.kills}K • ${p.score}",
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    !p.alive -> DangerCrimson
                                    p.playerId == state.localPlayerId -> NeonCyan
                                    else -> TextPrimary
                                }
                            )
                        }
                    }
                }
            }

            // Wave Transition Banner
            state.waveBannerText?.let { banner ->
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VoidBlack.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, state.arenaColor)
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.titleMedium,
                            color = state.arenaColor,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Floating Dual Touch Control Zones: Left side spawns MOVE stick at touch point, Right side spawns SHOOT stick at touch point
        Row(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .safeDrawingPadding()
                .padding(top = 84.dp)
        ) {
            FloatingVirtualStickZone(
                isLeftSide = true,
                label = "MOVE",
                accentColor = NeonCyan,
                stickRadiusDp = stickSize / 2f,
                onStickMoved = { dx, dy, _ -> onMoveInput(dx, dy) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("move_joystick")
            )
            FloatingVirtualStickZone(
                isLeftSide = false,
                label = "SHOOT",
                accentColor = state.weapon.accentColor,
                stickRadiusDp = stickSize / 2f,
                onStickMoved = { dx, dy, active -> onAimInput(dx, dy, active) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("aim_joystick")
            )
        }

        // Bottom Center Controls (drawn above floating stick zones so buttons intercept taps cleanly):
        // Ammo + BOOST + RESTART + RELOAD
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .safeDrawingPadding()
                .padding(bottom = 10.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = GunmetalDark.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, state.weapon.accentColor.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.weapon.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = state.weapon.accentColor
                        )
                        Text(
                            text = if (state.isReloading) {
                                "RLD ${(state.reloadProgress * 100).toInt()}%"
                            } else {
                                "${state.ammoInMag}/${state.magCapacity}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (state.ammoInMag <= 2 && !state.isReloading) DangerCrimson else TextPrimary
                        )
                    }
                }

                // Center Action Cluster: BOOST, OVERDRIVE, RESTART, RELOAD
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val boostReady = state.playerStamina >= state.boostCost
                    Surface(
                        modifier = Modifier
                            .size(width = 62.dp, height = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = boostReady, onClick = onDash)
                            .testTag("combat_boost_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (boostReady) StaminaSky.copy(alpha = 0.28f) else GunmetalDark.copy(alpha = 0.78f),
                        border = BorderStroke(1.5.dp, if (boostReady) StaminaSky else SlateBorder)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = "Boost",
                                tint = if (boostReady) StaminaSky else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "BOOST",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (boostReady) TextPrimary else TextSecondary
                            )
                        }
                    }

                    val charges = state.driveCharges
                    val onCooldown = !state.overdriveActive && state.overdriveCooldownRemainingSec > 0f
                    val overdriveReady = charges > 0 && !state.overdriveActive && !onCooldown
                    val overdriveBg = when {
                        state.overdriveActive -> PlasmaViolet.copy(alpha = 0.36f)
                        overdriveReady -> PlasmaViolet.copy(alpha = 0.24f)
                        onCooldown -> GunmetalDark.copy(alpha = 0.78f)
                        else -> GunmetalDark.copy(alpha = 0.72f)
                    }
                    val overdriveBorder = when {
                        state.overdriveActive || overdriveReady -> PlasmaViolet
                        else -> SlateBorder.copy(alpha = 0.7f)
                    }
                    val overdriveLabel = when {
                        state.overdriveActive -> "${"%.1f".format(state.overdriveRemainingSec)}s"
                        onCooldown -> "${"%.1f".format(state.overdriveCooldownRemainingSec)}s"
                        overdriveReady -> "DRIVE x$charges"
                        else -> "DRIVE x0"
                    }
                    Surface(
                        modifier = Modifier
                            .size(width = 68.dp, height = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(
                                enabled = !state.overdriveActive && !onCooldown,
                                onClick = onOverdrive
                            )
                            .testTag("combat_overdrive_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = overdriveBg,
                        border = BorderStroke(1.5.dp, overdriveBorder)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (state.overdriveActive || overdriveReady) {
                                    Icons.Filled.AutoAwesome
                                } else {
                                    Icons.Filled.Lock
                                },
                                contentDescription = when {
                                    state.overdriveActive -> "Drive Mode Active"
                                    onCooldown -> "Drive Mode Cooling Down"
                                    overdriveReady -> "Activate Drive Mode"
                                    else -> "No Drive Mode charges - Buy in the Shop for ${PlayerUpgradeState.DRIVE_MODE_CHARGE_GEMS} Gems"
                                },
                                tint = if (state.overdriveActive || overdriveReady) PlasmaViolet else TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = overdriveLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (state.overdriveActive || overdriveReady) TextPrimary else TextSecondary
                            )
                        }
                    }

                    if (state.remotePlayers.size <= 1 && !isLanClient) {
                        Surface(
                            modifier = Modifier
                                .size(width = 62.dp, height = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showRestartConfirm = true }
                                .testTag("combat_center_restart_button"),
                            shape = RoundedCornerShape(14.dp),
                            color = WarningAmber.copy(alpha = 0.22f),
                            border = BorderStroke(1.5.dp, WarningAmber.copy(alpha = 0.75f))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Replay,
                                    contentDescription = "Restart Stage",
                                    tint = WarningAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "RESTART",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !state.isReloading, onClick = onReload)
                            .testTag("combat_reload_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = GunmetalSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, state.weapon.accentColor.copy(alpha = 0.6f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reload",
                                tint = if (state.isReloading) TextSecondary else state.weapon.accentColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        // Combat Error & Connection Recovery Overlay
        if (combatError != null && !state.isFinished) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack.copy(alpha = 0.86f))
                    .testTag("combat_error_modal"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.5.dp, DangerCrimson.copy(alpha = 0.72f))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (combatError.isLanDisconnect) Icons.Filled.Wifi else Icons.Filled.Warning,
                            contentDescription = null,
                            tint = if (combatError.isLanDisconnect) WarningAmber else DangerCrimson,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = combatError.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = combatError.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        if (combatError.canRetryConnection) {
                            Button(
                                onClick = onRetryReconnectLan,
                                enabled = !combatError.isReconnecting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("combat_error_reconnect_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (combatError.isReconnecting) "RECONNECTING..." else "RETRY CONNECTION",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (combatError.canResume) {
                            Button(
                                onClick = onResumeFromError,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("combat_error_resume_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("RESUME FIGHT", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (combatError.canResumeSolo) {
                            Button(
                                onClick = onResumeSoloFromLan,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("combat_error_resume_solo_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = GemEmerald, contentColor = VoidBlack),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("RESUME SOLO (CONTINUE WAVE)", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        if (combatError.canRestartStage) {
                            OutlinedButton(
                                onClick = onRetry,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("combat_error_restart_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, tint = TextPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("RETRY STAGE", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }

                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("combat_error_exit_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.6f))
                        ) {
                            Text("BACK TO BASE", style = MaterialTheme.typography.labelLarge, color = DangerCrimson)
                        }
                    }
                }
            }
        } else if (isPaused && !state.isFinished) {
            // Pause Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = GunmetalSurface,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("OPERATION PAUSED", style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                        Button(
                            onClick = onTogglePause,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("RESUME", style = MaterialTheme.typography.labelLarge)
                        }
                        if (state.isInfiniteMode && !isLanClient) {
                            Button(
                                onClick = onExtractInfinite,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("combat_extract_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = GemEmerald, contentColor = VoidBlack),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("EXTRACT & CLAIM LOOT", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        if (state.remotePlayers.size <= 1 && !isLanClient) {
                            OutlinedButton(
                                onClick = { showRestartConfirm = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("combat_pause_restart_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, SlateBorder)
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = null, tint = TextPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("RESTART", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }
                        OutlinedButton(
                            onClick = onExit,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.6f))
                        ) {
                            Text("ABORT TO BASE", style = MaterialTheme.typography.labelLarge, color = DangerCrimson)
                        }
                    }
                }
            }
        }

        // In-Match Multiplayer Chat Overlay (#11)
        if (isMultiplayer && showChatOverlay && !state.isFinished) {
            val listState = rememberLazyListState()
            LaunchedEffect(chatMessages.size) {
                if (chatMessages.isNotEmpty()) {
                    listState.animateScrollToItem(chatMessages.lastIndex)
                }
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .safeDrawingPadding()
                    .padding(top = 72.dp, end = 12.dp, start = 12.dp)
                    .width(296.dp)
                    .height(260.dp)
                    .testTag("combat_chat_overlay"),
                shape = RoundedCornerShape(16.dp),
                color = GunmetalDark.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SQUAD CHAT",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { showChatOverlay = false },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("combat_chat_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Chat", tint = TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (chatMessages.isEmpty()) {
                            item {
                                Text(
                                    text = "No messages yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        } else {
                            items(chatMessages, key = { it.id }) { msg ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GunmetalSurface.copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = "${msg.senderDisplayName} #${msg.senderIdCode}: ${msg.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = chatDraft,
                            onValueChange = { if (it.length <= 160) chatDraft = it },
                            placeholder = { Text("Message...", style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = SlateBorder,
                                focusedContainerColor = VoidBlack,
                                unfocusedContainerColor = VoidBlack
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("combat_chat_input")
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NeonCyan.copy(alpha = if (chatDraft.isNotBlank()) 0.92f else 0.35f)
                        ) {
                            IconButton(
                                onClick = {
                                    val clean = chatDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        onSendChatMessage(clean)
                                        chatDraft = ""
                                    }
                                },
                                enabled = chatDraft.isNotBlank(),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("combat_chat_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = VoidBlack,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Stage Restart Confirmation Dialog (#24)
        if (showRestartConfirm) {
            AlertDialog(
                onDismissRequest = { showRestartConfirm = false },
                modifier = Modifier.testTag("restart_confirm_dialog"),
                containerColor = GunmetalElevated,
                titleContentColor = TextPrimary,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = stringResource(R.string.restart_confirm_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.restart_confirm_message),
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showRestartConfirm = false
                            onRetry()
                        },
                        modifier = Modifier.testTag("restart_confirm_yes_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = VoidBlack)
                    ) {
                        Text("RESTART", style = MaterialTheme.typography.labelLarge)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showRestartConfirm = false },
                        modifier = Modifier.testTag("restart_confirm_cancel_button")
                    ) {
                        Text("CANCEL", color = TextSecondary)
                    }
                }
            )
        }

        // Mission Summary Modal
        if (state.isFinished && state.result != null) {
            CombatSummaryModal(
                result = state.result,
                canRetry = state.remotePlayers.size <= 1 && !isLanClient,
                onRetry = onRetry,
                onNextStage = onNextStage,
                onExit = onExit
            )
        }
    }
}

@Composable
private fun FloatingVirtualStickZone(
    isLeftSide: Boolean,
    label: String,
    accentColor: Color,
    stickRadiusDp: Dp,
    onStickMoved: (Float, Float, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var anchorCenter by remember { mutableStateOf<Offset?>(null) }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }
    val currentOnStickMoved by rememberUpdatedState(onStickMoved)

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                val outerRadiusPx = stickRadiusDp.toPx()
                val maxDragRadius = outerRadiusPx * 0.85f
                val edgePad = 18.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val clampedAnchor = Offset(
                        x = down.position.x.coerceIn(edgePad, (size.width - edgePad).coerceAtLeast(edgePad)),
                        y = down.position.y.coerceIn(edgePad, (size.height - edgePad).coerceAtLeast(edgePad))
                    )
                    anchorCenter = clampedAnchor
                    isActive = true
                    knobOffset = Offset.Zero
                    currentOnStickMoved(0f, 0f, true)

                    fun emitFrom(pos: Offset) {
                        val dx = pos.x - clampedAnchor.x
                        val dy = pos.y - clampedAnchor.y
                        val dist = hypot(dx, dy)
                        val clamped = dist.coerceAtMost(maxDragRadius)
                        val nx = if (dist > 0.001f) dx / dist else 0f
                        val ny = if (dist > 0.001f) dy / dist else 0f
                        knobOffset = Offset(nx * clamped, ny * clamped)
                        val mag = (clamped / maxDragRadius).coerceIn(0f, 1f)
                        currentOnStickMoved(nx * mag, ny * mag, true)
                    }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            break
                        }
                        change.consume()
                        emitFrom(change.position)
                    }
                    isActive = false
                    anchorCenter = null
                    knobOffset = Offset.Zero
                    currentOnStickMoved(0f, 0f, false)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerR = stickRadiusDp.toPx() * 0.90f
            val sidePad = 20.dp.toPx()
            val bottomPad = 16.dp.toPx()
            val restingCenter = Offset(
                x = if (isLeftSide) sidePad + outerR else size.width - sidePad - outerR,
                y = (size.height - bottomPad - outerR).coerceAtLeast(outerR)
            )
            val center = anchorCenter ?: restingCenter
            drawCircle(
                color = GunmetalDark.copy(alpha = if (isActive) 0.72f else 0.50f),
                radius = outerR,
                center = center
            )
            drawCircle(
                color = if (isActive) accentColor else SlateBorder.copy(alpha = 0.75f),
                radius = outerR,
                center = center,
                style = Stroke(width = if (isActive) 3.5f else 2f)
            )
            drawCircle(
                color = if (isActive) accentColor.copy(alpha = 0.90f) else accentColor.copy(alpha = 0.42f),
                radius = 22.dp.toPx(),
                center = center + knobOffset
            )
        }
        if (!isActive) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier
                    .align(if (isLeftSide) Alignment.BottomStart else Alignment.BottomEnd)
                    .padding(
                        start = if (isLeftSide) 48.dp else 0.dp,
                        end = if (!isLeftSide) 48.dp else 0.dp,
                        bottom = 6.dp
                    )
            )
        }
    }
}

@Composable
private fun CombatSummaryModal(
    result: CombatResult,
    canRetry: Boolean = true,
    onRetry: () -> Unit,
    onNextStage: (() -> Unit)?,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.84f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(22.dp),
            color = GunmetalSurface,
            border = BorderStroke(
                1.5.dp,
                if (result.victory) GemEmerald.copy(alpha = 0.6f) else DangerCrimson.copy(alpha = 0.6f)
            )
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (result.victory) "SECTOR CLEARED" else "OPERATIVE DOWN",
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (result.victory) GemEmerald else DangerCrimson
                )
                Spacer(modifier = Modifier.height(8.dp))

                if (result.victory && result.stageId != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = if (s <= result.stars) CoinGold else SlateBorder,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = if (result.isInfiniteMode) {
                        "Waves Survived ${result.wavesCleared} (∞)  •  ${result.kills} Eliminations  •  Score ${result.score}"
                    } else {
                        "Waves ${result.wavesCleared}/${result.totalWaves}  •  ${result.kills} Eliminations  •  Score ${result.score}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalDark
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Battlefield + Bonus Coins", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("+${result.totalCoins} Coins", style = MaterialTheme.typography.labelLarge, color = CoinGold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Battlefield + Clear Gems", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text("+${result.totalGems} Gems", style = MaterialTheme.typography.labelLarge, color = GemEmerald)
                        }
                    }
                }

                if (result.lanScoreboard.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = GunmetalDark,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("LAN SQUAD PAYOUTS (KILLS & SCORE)", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            result.lanScoreboard.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${entry.displayName} (${entry.kills}K • ${entry.score})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "+${entry.earnedCoins}c  +${entry.earnedGems}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoinGold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                if (result.victory && onNextStage != null) {
                    Button(
                        onClick = onNextStage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("combat_next_stage_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = GemEmerald, contentColor = VoidBlack),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("NEXT SECTOR (DIALOG)", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (canRetry) {
                        OutlinedButton(
                            onClick = onRetry,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("combat_retry_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SlateBorder),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("RETRY", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                    Button(
                        onClick = onExit,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("combat_return_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoidBlack),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Text("BASE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
