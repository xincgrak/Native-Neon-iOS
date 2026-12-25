package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.audio.CutsceneTtsEngine
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.game.model.CutsceneFilmSpec
import com.example.game.model.DialogSpeaker
import com.example.game.model.FilmFxStyle
import com.example.game.model.StageCatalog
import com.example.game.model.StageSpec
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CutsceneFilmScreen(
    film: CutsceneFilmSpec,
    hasDeployAction: Boolean,
    isAudioEnabled: Boolean = true,
    onToggleAudio: () -> Unit = {},
    onFinishFilm: () -> Unit,
    onAbortFilm: () -> Unit = onFinishFilm,
    modifier: Modifier = Modifier
) {
    if (film.scenes.isEmpty()) {
        LaunchedEffect(film.id) {
            onAbortFilm()
        }
        return
    }
    val context = LocalContext.current
    var sceneIndex by remember(film.id) { mutableIntStateOf(0) }
    val scene = film.scenes.getOrElse(sceneIndex) { film.scenes.first() }
    var typedLength by remember(film.id, sceneIndex) { mutableIntStateOf(0) }
    val isTtsSpeaking by CutsceneTtsEngine.isSpeaking.collectAsStateWithLifecycle()
    val linkedStage = remember(film.linkedStageId) {
        film.linkedStageId?.let { id -> StageCatalog.stages.firstOrNull { it.id == id } }
    }

    val finishAndStopTts = {
        CutsceneTtsEngine.stop()
        onFinishFilm()
    }

    val abortAndStopTts = {
        CutsceneTtsEngine.stop()
        onAbortFilm()
    }

    BackHandler {
        abortAndStopTts()
    }

    DisposableEffect(film.id) {
        CutsceneTtsEngine.init(context)
        onDispose {
            CutsceneTtsEngine.stop()
        }
    }

    // Speak currently displayed cutscene text aloud via Android TextToSpeech
    LaunchedEffect(film.id, sceneIndex, isAudioEnabled) {
        if (isAudioEnabled) {
            CutsceneTtsEngine.speakScene(scene, context)
        } else {
            CutsceneTtsEngine.stop()
        }
    }

    // Typewriter dialogue progression (falls back to comms blips when TTS is inactive)
    LaunchedEffect(film.id, sceneIndex) {
        typedLength = 0
        val totalChars = scene.dialogue.length
        while (typedLength < totalChars) {
            delay(18L)
            typedLength = (typedLength + 2).coerceAtMost(totalChars)
            if (typedLength % 6 == 0 && !CutsceneTtsEngine.isSpeaking.value) {
                SoundEngine.playSfx(SoundEffect.DIALOG_BLIP)
            }
        }
    }

    val isTyping = typedLength < scene.dialogue.length
    val isVoiceActive = isTyping || isTtsSpeaking
    val infiniteTransition = rememberInfiniteTransition(label = "dialogFx")
    val fxPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fxPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        // Subtle procedural tactical background grid matching scene style
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val step = 48.dp.toPx()
            var gx = 0f
            while (gx < w) {
                drawLine(
                    color = scene.accentColor.copy(alpha = 0.05f),
                    start = Offset(gx, 0f),
                    end = Offset(gx, h),
                    strokeWidth = 1f
                )
                gx += step
            }
            var gy = 0f
            while (gy < h) {
                drawLine(
                    color = scene.accentColor.copy(alpha = 0.05f),
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1f
                )
                gy += step
            }

            when (scene.fxStyle) {
                FilmFxStyle.RAIN_STREAKS -> {
                    for (i in 0..16) {
                        val rx = (i * 113f + fxPhase * 210f) % w
                        val ry = (i * 149f + fxPhase * h) % h
                        drawLine(
                            color = scene.accentColor.copy(alpha = 0.16f),
                            start = Offset(rx, ry),
                            end = Offset(rx - 10f, ry + 26f),
                            strokeWidth = 2f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                FilmFxStyle.SCAN_GRID -> {
                    val scanY = fxPhase * h
                    drawLine(
                        color = scene.accentColor.copy(alpha = 0.22f),
                        start = Offset(0f, scanY),
                        end = Offset(w, scanY),
                        strokeWidth = 2.5f
                    )
                }
                FilmFxStyle.PLASMA_SPARKS -> {
                    for (i in 0..14) {
                        val px = (i * 137f) % w
                        val py = h - ((i * 89f + fxPhase * h * 0.7f) % h)
                        drawCircle(
                            color = scene.accentColor.copy(alpha = 0.24f),
                            radius = 3f,
                            center = Offset(px, py)
                        )
                    }
                }
                FilmFxStyle.LASER_HEIST -> {
                    for (i in 0..2) {
                        val ly = h * (0.28f + i * 0.18f) + sin(fxPhase * 6.28f + i) * 12f
                        drawLine(
                            color = scene.accentColor.copy(alpha = 0.18f),
                            start = Offset(0f, ly),
                            end = Offset(w, ly),
                            strokeWidth = 2f
                        )
                    }
                }
                FilmFxStyle.SINGULARITY_PULSE -> {
                    drawCircle(
                        color = scene.accentColor.copy(alpha = (1f - fxPhase) * 0.22f),
                        radius = fxPhase * minOf(w, h) * 0.55f,
                        center = Offset(w * 0.5f, h * 0.45f),
                        style = Stroke(width = 4f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Comms Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = scene.accentColor.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, scene.accentColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = scene.accentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "${film.tag} • ${scene.sceneCode}",
                                style = MaterialTheme.typography.labelMedium,
                                color = scene.accentColor
                            )
                        }
                    }
                    Text(
                        text = film.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GunmetalSurface,
                        border = BorderStroke(1.dp, if (isAudioEnabled) scene.accentColor.copy(alpha = 0.6f) else SlateBorder)
                    ) {
                        IconButton(
                            onClick = onToggleAudio,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("cutscene_audio_button")
                        ) {
                            Icon(
                                imageVector = if (isAudioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (isAudioEnabled) "Mute Voice & Audio" else "Enable Voice & Audio",
                                tint = if (isAudioEnabled) scene.accentColor else TextSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = finishAndStopTts,
                        modifier = Modifier.testTag("cutscene_skip_button"),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, SlateBorder),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (hasDeployAction) "SKIP & DEPLOY" else "CLOSE",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Middle: Speaker Comms Feed + Stage Tactical Radar Schematic (matches dialog content!)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val isWide = maxWidth >= 600.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpeakerCommsCard(
                            speaker = scene.speakerEnum,
                            accentColor = scene.accentColor,
                            isTalking = isVoiceActive,
                            phase = fxPhase,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        )
                        SectorSchematicPreview(
                            stage = linkedStage,
                            title = film.subtitle,
                            accentColor = scene.accentColor,
                            phase = fxPhase,
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxSize()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpeakerCommsCard(
                            speaker = scene.speakerEnum,
                            accentColor = scene.accentColor,
                            isTalking = isVoiceActive,
                            phase = fxPhase,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.95f)
                        )
                        SectorSchematicPreview(
                            stage = linkedStage,
                            title = film.subtitle,
                            accentColor = scene.accentColor,
                            phase = fxPhase,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1.05f)
                        )
                    }
                }
            }

            // Bottom Dialog Box
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LinearProgressIndicator(
                    progress = { (sceneIndex + 1).toFloat() / film.scenes.size.coerceAtLeast(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = scene.accentColor,
                    trackColor = GunmetalDark
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = GunmetalSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.2.dp, scene.accentColor.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = scene.speaker,
                                style = MaterialTheme.typography.labelMedium,
                                color = scene.accentColor
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = scene.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = scene.dialogue.take(typedLength),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        val isLastScene = sceneIndex >= film.scenes.lastIndex
                        Button(
                            onClick = {
                                SoundEngine.playSfx(SoundEffect.UI_CLICK)
                                if (typedLength < scene.dialogue.length) {
                                    typedLength = scene.dialogue.length
                                } else if (!isLastScene) {
                                    sceneIndex += 1
                                } else {
                                    finishAndStopTts()
                                }
                            },
                            modifier = Modifier.testTag("cutscene_next_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scene.accentColor,
                                contentColor = VoidBlack
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = when {
                                    typedLength < scene.dialogue.length -> "REVEAL"
                                    !isLastScene -> "NEXT"
                                    hasDeployAction -> "DEPLOY"
                                    else -> "DONE"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeakerCommsCard(
    speaker: DialogSpeaker,
    accentColor: Color,
    isTalking: Boolean,
    phase: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, speaker.color.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "INCOMING TRANSMISSION • ${speaker.roleLabel}",
                style = MaterialTheme.typography.labelSmall,
                color = speaker.color
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Custom Vector Speaker Portrait Avatar
            Canvas(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(GunmetalDark)
            ) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.42f
                drawCircle(speaker.color.copy(alpha = 0.14f), r, c)
                drawCircle(speaker.color.copy(alpha = 0.7f), r, c, style = Stroke(width = 3f))

                when (speaker) {
                    DialogSpeaker.OPERATIVE_K7 -> {
                        // Tactical Helmet & Glowing Visor
                        drawCircle(GunmetalElevated, r * 0.62f, c)
                        drawRoundRect(
                            color = speaker.color,
                            topLeft = Offset(c.x - r * 0.42f, c.y - r * 0.12f),
                            size = Size(r * 0.84f, r * 0.24f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                    DialogSpeaker.DIRECTOR_VEX -> {
                        // Command Winged Visor & Crown Crest
                        val shield = Path().apply {
                            moveTo(c.x, c.y - r * 0.6f)
                            lineTo(c.x + r * 0.5f, c.y - r * 0.15f)
                            lineTo(c.x + r * 0.35f, c.y + r * 0.5f)
                            lineTo(c.x - r * 0.35f, c.y + r * 0.5f)
                            lineTo(c.x - r * 0.5f, c.y - r * 0.15f)
                            close()
                        }
                        drawPath(shield, speaker.color.copy(alpha = 0.35f))
                        drawPath(shield, speaker.color, style = Stroke(width = 3f))
                        drawLine(
                            speaker.color,
                            Offset(c.x - r * 0.3f, c.y - r * 0.06f),
                            Offset(c.x + r * 0.3f, c.y - r * 0.06f),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                    }
                    DialogSpeaker.ARMORY_CORE -> {
                        // Hexagonal Ballistics Core
                        val hex = Path().apply {
                            for (i in 0..5) {
                                val a = (i * 60f - 30f) * (PI / 180.0).toFloat()
                                val px = c.x + kotlin.math.cos(a) * r * 0.58f
                                val py = c.y + sin(a) * r * 0.58f
                                if (i == 0) moveTo(px, py) else lineTo(px, py)
                            }
                            close()
                        }
                        drawPath(hex, speaker.color.copy(alpha = 0.25f))
                        drawPath(hex, speaker.color, style = Stroke(width = 3f))
                        drawCircle(speaker.color, r * 0.2f, c)
                    }
                    DialogSpeaker.BROKER_NYX -> {
                        // Cyber Undernet Dual-Optic Mask
                        drawCircle(speaker.color.copy(alpha = 0.25f), r * 0.54f, c)
                        drawCircle(speaker.color, r * 0.13f, Offset(c.x - r * 0.22f, c.y - r * 0.05f))
                        drawCircle(speaker.color, r * 0.13f, Offset(c.x + r * 0.22f, c.y - r * 0.05f))
                        drawLine(
                            speaker.color,
                            Offset(c.x - r * 0.26f, c.y + r * 0.26f),
                            Offset(c.x + r * 0.26f, c.y + r * 0.26f),
                            strokeWidth = 3f
                        )
                    }
                    DialogSpeaker.ORBITAL_RELAY -> {
                        // Radar Dish Arcs
                        drawArc(
                            color = speaker.color,
                            startAngle = -140f,
                            sweepAngle = 100f,
                            useCenter = false,
                            topLeft = Offset(c.x - r * 0.55f, c.y - r * 0.55f),
                            size = Size(r * 1.1f, r * 1.1f),
                            style = Stroke(width = 4f)
                        )
                        drawCircle(speaker.color, r * 0.18f, c)
                    }
                    DialogSpeaker.CORE_TELEMETRY -> {
                        // Alert Singularity Triangle
                        val tri = Path().apply {
                            moveTo(c.x, c.y - r * 0.56f)
                            lineTo(c.x + r * 0.52f, c.y + r * 0.42f)
                            lineTo(c.x - r * 0.52f, c.y + r * 0.42f)
                            close()
                        }
                        drawPath(tri, speaker.color.copy(alpha = 0.28f))
                        drawPath(tri, speaker.color, style = Stroke(width = 3f))
                        drawCircle(speaker.color, r * 0.12f, Offset(c.x, c.y + r * 0.12f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = speaker.codeName,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))

            // Voice Frequency Equalizer Bars
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.height(22.dp)
            ) {
                for (bar in 0..11) {
                    val wave = if (isTalking) {
                        0.28f + 0.72f * abs(sin(phase * 12.56f + bar * 0.85f))
                    } else {
                        0.22f
                    }
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height((20f * wave).dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accentColor.copy(alpha = if (isTalking) 0.9f else 0.35f))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SectorSchematicPreview(
    stage: StageSpec?,
    title: String,
    accentColor: Color,
    phase: Float,
    modifier: Modifier = Modifier
) {
    val enemyRoster = remember(stage) {
        stage?.waves
            ?.flatMap { it.spawns.keys }
            ?.distinct()
            ?: emptyList()
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = GunmetalSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (stage != null) "${stage.code} ARENA SCHEMATIC" else "EVENT RADAR INTEL",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
                Text(
                    text = if (stage != null) "${stage.waves.size} WAVES • ${"%.2f".format(stage.enemyHpMultiplier)}x HP" else title,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Live Tactical Arena Obstacle & Threat Radar
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(GunmetalDark)
            ) {
                val w = size.width
                val h = size.height

                // Radar sweep ring
                drawCircle(
                    color = accentColor.copy(alpha = 0.14f),
                    radius = minOf(w, h) * 0.42f,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 2f)
                )
                drawCircle(
                    color = accentColor.copy(alpha = (1f - phase) * 0.3f),
                    radius = minOf(w, h) * 0.42f * phase,
                    center = Offset(w * 0.5f, h * 0.5f),
                    style = Stroke(width = 2f)
                )

                if (stage != null) {
                    val scaleX = w / StageCatalog.ARENA_WIDTH
                    val scaleY = h / StageCatalog.ARENA_HEIGHT
                    stage.obstacles.forEach { obs ->
                        drawRoundRect(
                            color = accentColor.copy(alpha = 0.25f),
                            topLeft = Offset(obs.x * scaleX, obs.y * scaleY),
                            size = Size(obs.width * scaleX, obs.height * scaleY),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        drawRoundRect(
                            color = accentColor.copy(alpha = 0.7f),
                            topLeft = Offset(obs.x * scaleX, obs.y * scaleY),
                            size = Size(obs.width * scaleX, obs.height * scaleY),
                            cornerRadius = CornerRadius(4f, 4f),
                            style = Stroke(width = 1.5f)
                        )
                    }
                    // Player spawn marker in center
                    drawCircle(
                        color = Color(0xFF22D3EE),
                        radius = 6.dp.toPx(),
                        center = Offset(w * 0.5f, h * 0.5f)
                    )
                } else {
                    // Event pulsing target markers
                    for (i in 0..4) {
                        val angle = (i * 72f + phase * 90f) * (PI / 180.0).toFloat()
                        val ex = w * 0.5f + kotlin.math.cos(angle) * w * 0.28f
                        val ey = h * 0.5f + sin(angle) * h * 0.28f
                        drawCircle(accentColor, 5.dp.toPx(), Offset(ex, ey))
                    }
                }
            }

            // Enemy threat tags matching the exact stage waves
            if (enemyRoster.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    enemyRoster.forEach { enemy ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = GunmetalDark,
                            border = BorderStroke(1.dp, enemy.color.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = enemy.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = enemy.color,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
