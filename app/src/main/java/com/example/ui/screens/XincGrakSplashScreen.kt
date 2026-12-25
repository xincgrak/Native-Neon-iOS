package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private enum class SplashLogoStage {
    XINC_GRAK,
    GAME_GUN
}

private const val SPLASH_FADE_IN_MS = 750
private const val SPLASH_HOLD_MS = 2400L
private const val SPLASH_FADE_OUT_MS = 680
private const val SPLASH_INTER_BEAT_MS = 180L

@Composable
fun XincGrakSplashScreen(
    isReady: Boolean,
    bootError: String? = null,
    onRetryBoot: () -> Unit = {},
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeStage by remember { mutableStateOf(SplashLogoStage.XINC_GRAK) }
    val stageAlpha = remember { Animatable(0f) }
    val stageScale = remember { Animatable(0.86f) }
    val backdropAlpha = remember { Animatable(0f) }
    val tapSkipChannel = remember { Channel<Unit>(Channel.CONFLATED) }

    val latestIsReady by rememberUpdatedState(isReady)
    val latestBootError by rememberUpdatedState(bootError)
    val latestOnContinue by rememberUpdatedState(onContinue)

    LaunchedEffect(Unit) {
        // Stage 1: Xinc Grak Studio Logo (fade in -> hold longer -> fade out)
        activeStage = SplashLogoStage.XINC_GRAK
        stageAlpha.snapTo(0f)
        stageScale.snapTo(0.86f)
        coroutineScope {
            launch {
                backdropAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_IN_MS, easing = FastOutSlowInEasing)
                )
            }
            launch {
                stageAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_IN_MS, easing = FastOutSlowInEasing)
                )
            }
            launch {
                stageScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_IN_MS + 100, easing = FastOutSlowInEasing)
                )
            }
        }

        // Clear any early tap during fade-in, then hold on Xinc Grak logo
        tapSkipChannel.tryReceive()
        withTimeoutOrNull(SPLASH_HOLD_MS) {
            tapSkipChannel.receive()
        }

        coroutineScope {
            launch {
                stageAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_OUT_MS, easing = FastOutSlowInEasing)
                )
            }
            launch {
                stageScale.animateTo(
                    targetValue = 1.04f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_OUT_MS, easing = FastOutSlowInEasing)
                )
            }
        }

        delay(SPLASH_INTER_BEAT_MS)

        // Stage 2: Neon Striker Gun Emblem Logo (fade in -> hold longer -> fade out)
        activeStage = SplashLogoStage.GAME_GUN
        stageAlpha.snapTo(0f)
        stageScale.snapTo(0.86f)
        coroutineScope {
            launch {
                stageAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_IN_MS, easing = FastOutSlowInEasing)
                )
            }
            launch {
                stageScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_IN_MS + 100, easing = FastOutSlowInEasing)
                )
            }
        }

        tapSkipChannel.tryReceive()
        withTimeoutOrNull(SPLASH_HOLD_MS) {
            tapSkipChannel.receive()
        }

        while (!latestIsReady || latestBootError != null) {
            delay(60L)
        }

        coroutineScope {
            launch {
                stageAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_OUT_MS, easing = FastOutSlowInEasing)
                )
            }
            launch {
                stageScale.animateTo(
                    targetValue = 1.04f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_OUT_MS, easing = FastOutSlowInEasing)
                )
            }
            launch {
                backdropAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = SPLASH_FADE_OUT_MS, easing = FastOutSlowInEasing)
                )
            }
        }

        latestOnContinue()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splashGlow")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("xinc_grak_splash_screen")
            .background(VoidBlack)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { tapSkipChannel.trySend(Unit) }
            )
    ) {
        // Ambient radial gradient backdrop that fades in with Stage 1 and fades out with Stage 2
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(backdropAlpha.value)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = 0.16f * glowPulse),
                            PlasmaViolet.copy(alpha = 0.09f),
                            GunmetalDark,
                            VoidBlack
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .alpha(stageAlpha.value)
                    .scale(stageScale.value),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                when (activeStage) {
                    SplashLogoStage.XINC_GRAK -> {
                        XincGrakStudioCrest(glowPulse = glowPulse)

                        Spacer(modifier = Modifier.height(26.dp))

                        Text(
                            text = stringResource(R.string.splash_created_by),
                            style = MaterialTheme.typography.labelLarge.copy(
                                letterSpacing = 4.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = NeonCyan.copy(alpha = 0.88f)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.splash_studio_name),
                            style = MaterialTheme.typography.displaySmall.copy(
                                letterSpacing = 5.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = TextPrimary,
                            modifier = Modifier.testTag("xinc_grak_logo_title")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        GradientAccentDivider()
                    }

                    SplashLogoStage.GAME_GUN -> {
                        GunGameEmblemCrest(glowPulse = glowPulse)

                        Spacer(modifier = Modifier.height(26.dp))

                        Text(
                            text = stringResource(R.string.splash_game_subtitle),
                            style = MaterialTheme.typography.labelLarge.copy(
                                letterSpacing = 3.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = CoinGold.copy(alpha = 0.92f)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.app_name).uppercase(),
                            style = MaterialTheme.typography.displaySmall.copy(
                                letterSpacing = 4.5.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = TextPrimary,
                            modifier = Modifier.testTag("gun_game_logo_title")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        GradientAccentDivider()
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .alpha(stageAlpha.value)
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (bootError != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("splash_error_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = GunmetalSurface.copy(alpha = 0.96f),
                        border = BorderStroke(1.2.dp, DangerCrimson.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = bootError,
                                style = MaterialTheme.typography.bodySmall,
                                color = DangerCrimson
                            )
                            Button(
                                onClick = onRetryBoot,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("splash_retry_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DangerCrimson,
                                    contentColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("RETRY STARTUP", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.splash_tap_hint),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.5.sp),
                        color = TextSecondary.copy(alpha = 0.75f)
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .width(150.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (activeStage == SplashLogoStage.XINC_GRAK) NeonCyan else CoinGold,
                        trackColor = GunmetalSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun XincGrakStudioCrest(glowPulse: Float) {
    Box(
        modifier = Modifier.size(168.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val r = size.minDimension * 0.44f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.24f * glowPulse),
                        PlasmaViolet.copy(alpha = 0.10f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = r * 1.25f
                ),
                radius = r * 1.25f,
                center = Offset(cx, cy)
            )

            val framePath = Path().apply {
                moveTo(cx, cy - r)
                lineTo(cx + r * 0.74f, cy - r * 0.62f)
                lineTo(cx + r * 0.98f, cy + r * 0.08f)
                lineTo(cx + r * 0.56f, cy + r * 0.84f)
                lineTo(cx, cy + r)
                lineTo(cx - r * 0.56f, cy + r * 0.84f)
                lineTo(cx - r * 0.98f, cy + r * 0.08f)
                lineTo(cx - r * 0.74f, cy - r * 0.62f)
                close()
            }
            drawPath(
                path = framePath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        GunmetalSurface,
                        VoidBlack
                    )
                )
            )
            drawPath(
                path = framePath,
                brush = Brush.linearGradient(
                    colors = listOf(NeonCyan, PlasmaViolet, CoinGold)
                ),
                style = Stroke(width = 3.5.dp.toPx(), join = StrokeJoin.Round)
            )

            val bladeLeft = Path().apply {
                moveTo(cx - r * 0.48f, cy - r * 0.42f)
                lineTo(cx - r * 0.26f, cy - r * 0.42f)
                lineTo(cx + r * 0.34f, cy + r * 0.42f)
                lineTo(cx + r * 0.12f, cy + r * 0.42f)
                close()
            }
            val bladeRight = Path().apply {
                moveTo(cx + r * 0.26f, cy - r * 0.42f)
                lineTo(cx + r * 0.48f, cy - r * 0.42f)
                lineTo(cx - r * 0.12f, cy + r * 0.42f)
                lineTo(cx - r * 0.34f, cy + r * 0.42f)
                close()
            }
            drawPath(
                path = bladeLeft,
                brush = Brush.linearGradient(listOf(NeonCyan, PlasmaViolet))
            )
            drawPath(
                path = bladeRight,
                brush = Brush.linearGradient(listOf(TextPrimary, NeonCyan))
            )

            drawLine(
                color = CoinGold,
                start = Offset(cx - r * 0.54f, cy),
                end = Offset(cx - r * 0.24f, cy),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = CoinGold,
                start = Offset(cx + r * 0.24f, cy),
                end = Offset(cx + r * 0.54f, cy),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = CoinGold,
                radius = 4.5.dp.toPx(),
                center = Offset(cx, cy)
            )
        }
    }
}

@Composable
private fun GunGameEmblemCrest(glowPulse: Float) {
    Box(
        modifier = Modifier
            .size(182.dp)
            .testTag("gun_game_logo_emblem"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.28f * glowPulse),
                        CoinGold.copy(alpha = 0.14f * glowPulse),
                        Color.Transparent
                    )
                )
            )
        }
        Surface(
            modifier = Modifier.size(152.dp),
            shape = CircleShape,
            color = VoidBlack,
            border = BorderStroke(
                width = 3.dp,
                brush = Brush.linearGradient(listOf(NeonCyan, PlasmaViolet, CoinGold))
            ),
            shadowElevation = 12.dp
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_neon_striker_fg_1795784240833),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun GradientAccentDivider() {
    Box(
        modifier = Modifier
            .width(120.dp)
            .height(3.dp)
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        NeonCyan,
                        PlasmaViolet,
                        CoinGold
                    )
                )
            )
    )
}
