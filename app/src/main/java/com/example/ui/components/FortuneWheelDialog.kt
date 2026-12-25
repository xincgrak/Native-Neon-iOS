package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.game.model.FortuneWheelCatalog
import com.example.game.model.FortuneWheelOutcome
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalDark
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.PlasmaViolet
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class FortuneWheelUiState(
    val isSpinning: Boolean = false,
    val spinSequenceId: Long = 0L,
    val lastOutcome: FortuneWheelOutcome? = null
)

@Composable
fun FortuneWheelDialog(
    spinsRemaining: Int,
    wheelState: FortuneWheelUiState,
    onSpin: () -> Unit,
    onBuyMoreSpins: () -> Unit,
    onSpinAnimationFinished: () -> Unit,
    onDismiss: () -> Unit
) {
    val rotation = remember { Animatable(0f) }
    var animating by remember { mutableStateOf(false) }
    val textMeasurer = rememberTextMeasurer()

    LaunchedEffect(wheelState.spinSequenceId) {
        val landed = wheelState.lastOutcome
        if (wheelState.spinSequenceId > 0L && landed != null) {
            animating = true
            val idx = (landed.number - 1).coerceIn(0, FortuneWheelCatalog.outcomes.lastIndex)
            val sliceDeg = 360f / FortuneWheelCatalog.outcomes.size
            val localCenter = idx * sliceDeg + (sliceDeg / 2f)
            val targetMod = ((270f - localCenter) % 360f + 360f) % 360f
            val currentMod = ((rotation.value % 360f) + 360f) % 360f
            val deltaMod = ((targetMod - currentMod) + 360f) % 360f
            val targetAngle = rotation.value + (5f * 360f) + deltaMod
            rotation.animateTo(
                targetValue = targetAngle,
                animationSpec = tween(
                    durationMillis = 2400,
                    easing = CubicBezierEasing(0.14f, 0.85f, 0.24f, 1f)
                )
            )
            animating = false
            onSpinAnimationFinished()
        }
    }

    Dialog(
        onDismissRequest = { if (!animating) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            shape = RoundedCornerShape(22.dp),
            color = GunmetalSurface,
            border = BorderStroke(1.5.dp, Brush.horizontalGradient(listOf(NeonCyan, PlasmaViolet, CoinGold)))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Casino,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.fortune_wheel_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Spins Ready: $spinsRemaining • Individual 1-spin drops",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (spinsRemaining > 0) NeonCyan else TextSecondary
                            )
                        }
                    }
                    IconButton(
                        onClick = { if (!animating) onDismiss() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("wheel_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Fortune Wheel",
                            tint = TextSecondary
                        )
                    }
                }

                // Wheel Canvas with per-sector item image + value (#7) and Top Indicator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(274.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(252.dp)) {
                        val diameter = size.minDimension
                        val radius = diameter / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val sliceSweep = 360f / FortuneWheelCatalog.outcomes.size

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(NeonCyan.copy(alpha = 0.24f), Color.Transparent),
                                center = center,
                                radius = radius * 1.12f
                            ),
                            radius = radius * 1.12f,
                            center = center
                        )

                        rotate(degrees = rotation.value, pivot = center) {
                            FortuneWheelCatalog.outcomes.forEachIndexed { index, outcome ->
                                val startDeg = index * sliceSweep
                                val midDeg = startDeg + sliceSweep / 2f
                                val midRad = midDeg * (PI / 180.0).toFloat()
                                val fillColor = if (outcome.isJackpot) {
                                    PlasmaViolet.copy(alpha = 0.42f)
                                } else {
                                    outcome.accentColor.copy(alpha = 0.26f)
                                }
                                drawArc(
                                    color = fillColor,
                                    startAngle = startDeg,
                                    sweepAngle = sliceSweep,
                                    useCenter = true,
                                    topLeft = Offset(center.x - radius, center.y - radius),
                                    size = Size(diameter, diameter)
                                )
                                drawArc(
                                    color = outcome.accentColor.copy(alpha = 0.92f),
                                    startAngle = startDeg,
                                    sweepAngle = sliceSweep,
                                    useCenter = true,
                                    topLeft = Offset(center.x - radius, center.y - radius),
                                    size = Size(diameter, diameter),
                                    style = Stroke(width = 2.2f)
                                )

                                // Draw item icon & value oriented inside the sector (#7)
                                val iconDist = radius * 0.72f
                                val iconCenter = Offset(
                                    center.x + cos(midRad) * iconDist,
                                    center.y + sin(midRad) * iconDist
                                )
                                drawWheelSectorIcon(outcome, iconCenter, radius * 0.085f)

                                val valueLabel = wheelSectorValueLabel(outcome)
                                val textDist = radius * 0.49f
                                val textCenter = Offset(
                                    center.x + cos(midRad) * textDist,
                                    center.y + sin(midRad) * textDist
                                )
                                rotate(degrees = midDeg + 90f, pivot = textCenter) {
                                    drawSectorValueLabel(
                                        textMeasurer = textMeasurer,
                                        text = valueLabel,
                                        center = textCenter,
                                        color = if (outcome.isJackpot) CoinGold else TextPrimary
                                    )
                                }
                            }
                            drawCircle(
                                color = GunmetalDark,
                                radius = radius * 0.20f,
                                center = center
                            )
                            drawCircle(
                                color = NeonCyan,
                                radius = radius * 0.20f,
                                center = center,
                                style = Stroke(width = 3f)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GunmetalElevated,
                        border = BorderStroke(1.dp, NeonCyan)
                    ) {
                        Text(
                            text = if (animating) "..." else "$spinsRemaining",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(width = 28.dp, height = 22.dp)
                    ) {
                        val pointer = Path().apply {
                            moveTo(size.width * 0.12f, 0f)
                            lineTo(size.width * 0.88f, 0f)
                            lineTo(size.width * 0.50f, size.height)
                            close()
                        }
                        drawPath(pointer, CoinGold)
                        drawPath(pointer, VoidBlack, style = Stroke(width = 2f))
                    }
                }

                // Result Banner when available and animation completed
                val landedOutcome = wheelState.lastOutcome
                if (landedOutcome != null && !animating) {
                    val accent = if (landedOutcome.isJackpot) CoinGold else landedOutcome.accentColor
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wheel_last_result_card"),
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "RESULT #${landedOutcome.number} (${landedOutcome.probabilityLabel})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                                Text(
                                    text = landedOutcome.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = landedOutcome.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Spin / Buy More Spins Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSpin,
                        enabled = spinsRemaining > 0 && !animating && !wheelState.isSpinning,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("wheel_spin_now_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (spinsRemaining > 0) NeonCyan else SlateBorder,
                            contentColor = VoidBlack
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(Icons.Filled.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (animating) "SPINNING..." else "${stringResource(R.string.fortune_wheel_spin)} ($spinsRemaining)",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (spinsRemaining == 0) {
                        OutlinedButton(
                            onClick = { if (!animating) onBuyMoreSpins() },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wheel_get_spins_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CoinGold)
                        ) {
                            Icon(Icons.Filled.ShoppingBag, contentDescription = null, tint = CoinGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("x5 ($5.99)", style = MaterialTheme.typography.labelMedium, color = CoinGold)
                        }
                    }
                }

                // Exact 8-Outcome Odds Table
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = GunmetalDark,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "FORTUNE WHEEL OUTCOMES (100%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan
                        )
                        FortuneWheelCatalog.outcomes.forEach { outcome ->
                            val isActiveWin = landedOutcome?.number == outcome.number && !animating
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isActiveWin -> outcome.accentColor.copy(alpha = 0.22f)
                                            outcome.isJackpot -> PlasmaViolet.copy(alpha = 0.20f)
                                            else -> GunmetalElevated.copy(alpha = 0.55f)
                                        }
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    when {
                                        outcome.spinsGranted > 0 -> Icon(Icons.Filled.Casino, null, tint = NeonCyan, modifier = Modifier.size(15.dp))
                                        outcome.gemsGranted > 0 -> Icon(Icons.Filled.Diamond, null, tint = GemEmerald, modifier = Modifier.size(15.dp))
                                        outcome.coinsGranted > 0 -> Icon(Icons.Filled.MonetizationOn, null, tint = CoinGold, modifier = Modifier.size(15.dp))
                                        else -> Icon(Icons.Filled.Close, null, tint = TextMuted, modifier = Modifier.size(15.dp))
                                    }
                                    Text(
                                        text = outcome.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (outcome.isJackpot) CoinGold else TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = outcome.probabilityLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (outcome.isJackpot) NeonCyan else CoinGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun wheelSectorValueLabel(outcome: FortuneWheelOutcome): String = when {
    outcome.spinsGranted > 0 -> "+${outcome.spinsGranted}S +${outcome.gemsGranted}G"
    outcome.coinsGranted > 0 && outcome.gemsGranted > 0 -> "${formatCompact(outcome.coinsGranted)}C +${outcome.gemsGranted}G"
    outcome.coinsGranted > 0 -> "${formatCompact(outcome.coinsGranted)}C"
    outcome.gemsGranted > 0 -> "+${outcome.gemsGranted}G"
    else -> "0"
}

private fun formatCompact(value: Int): String = if (value >= 1000) {
    val k = value / 1000
    if (value % 1000 == 0) "${k}K" else "${"%.1f".format(value / 1000f)}K"
} else {
    value.toString()
}

private fun DrawScope.drawWheelSectorIcon(
    outcome: FortuneWheelOutcome,
    center: Offset,
    r: Float
) {
    when {
        outcome.spinsGranted > 0 -> {
            // Wheel/jackpot star badge
            drawCircle(color = NeonCyan, radius = r, center = center)
            drawCircle(color = VoidBlack, radius = r * 0.45f, center = center)
            drawCircle(color = CoinGold, radius = r * 0.25f, center = center)
        }
        outcome.gemsGranted > 0 -> {
            // Gem diamond polygon
            val path = Path().apply {
                moveTo(center.x, center.y - r * 1.1f)
                lineTo(center.x + r * 0.9f, center.y)
                lineTo(center.x, center.y + r * 1.1f)
                lineTo(center.x - r * 0.9f, center.y)
                close()
            }
            drawPath(path, GemEmerald)
            drawPath(path, VoidBlack, style = Stroke(width = 1.6f))
            drawCircle(Color.White.copy(alpha = 0.7f), r * 0.22f, Offset(center.x - r * 0.2f, center.y - r * 0.25f))
        }
        outcome.coinsGranted > 0 -> {
            // Gold coin emblem
            drawCircle(color = CoinGold, radius = r * 0.98f, center = center)
            drawCircle(color = Color(0xFFB45309), radius = r * 0.68f, center = center, style = Stroke(width = 1.8f))
        }
        else -> {
            // Nothing X mark
            val d = r * 0.65f
            drawLine(TextMuted, Offset(center.x - d, center.y - d), Offset(center.x + d, center.y + d), strokeWidth = 2.6f)
            drawLine(TextMuted, Offset(center.x + d, center.y - d), Offset(center.x - d, center.y + d), strokeWidth = 2.6f)
        }
    }
}

private fun DrawScope.drawSectorValueLabel(
    textMeasurer: TextMeasurer,
    text: String,
    center: Offset,
    color: Color
) {
    val result = textMeasurer.measure(
        text = text,
        style = TextStyle(
            color = color,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold
        )
    )
    drawText(
        textLayoutResult = result,
        topLeft = Offset(
            center.x - result.size.width / 2f,
            center.y - result.size.height / 2f
        )
    )
}
