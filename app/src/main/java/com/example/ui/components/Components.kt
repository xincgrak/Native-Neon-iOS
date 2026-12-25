package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.game.model.CurrencyType
import com.example.game.model.GunSkinSpec
import com.example.game.model.PlayerShapeStyle
import com.example.game.model.PlayerSkinSpec
import com.example.game.model.RecoilPatternType
import com.example.game.model.ShopCategory
import com.example.game.model.SkinCatalog
import com.example.game.model.WeaponSpec
import com.example.ui.theme.CoinGold
import com.example.ui.theme.GemEmerald
import com.example.ui.theme.GunmetalSurface
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CurrencyHeaderBar(
    title: String,
    subtitle: String,
    coins: Int,
    gems: Int,
    modifier: Modifier = Modifier,
    isAudioEnabled: Boolean? = null,
    onToggleAudio: (() -> Unit)? = null,
    isCloudSaveActive: Boolean = false,
    onOpenSettings: (() -> Unit)? = null
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        val isWideHeader = maxWidth >= 600.dp
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isWideHeader) {
                        CurrencyPillsRow(
                            coins = coins,
                            gems = gems
                        )
                    }
                    if (isAudioEnabled != null && onToggleAudio != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GunmetalSurface,
                            border = BorderStroke(1.dp, if (isAudioEnabled) NeonCyan.copy(alpha = 0.5f) else SlateBorder)
                        ) {
                            IconButton(
                                onClick = onToggleAudio,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAudioEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = if (isAudioEnabled) "Mute Audio" else "Enable Audio",
                                    tint = if (isAudioEnabled) NeonCyan else TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    if (onOpenSettings != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = GunmetalSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isCloudSaveActive) GemEmerald.copy(alpha = 0.65f) else SlateBorder
                            )
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("open_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Settings,
                                    contentDescription = "Open Game Settings",
                                    tint = if (isCloudSaveActive) GemEmerald else TextPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (!isWideHeader) {
                CurrencyPillsRow(
                    coins = coins,
                    gems = gems
                )
            }
        }
    }
}

@Composable
fun CurrencyPillsRow(
    coins: Int,
    gems: Int,
    onOpenShop: ((ShopCategory) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CurrencyPill(
            amount = coins,
            currencyType = CurrencyType.COINS,
            onClick = onOpenShop?.let { cb -> { cb(ShopCategory.GOLD_COINS) } },
            modifier = Modifier.testTag("currency_pill_coins")
        )
        CurrencyPill(
            amount = gems,
            currencyType = CurrencyType.GEMS,
            onClick = onOpenShop?.let { cb -> { cb(ShopCategory.GEMS) } },
            modifier = Modifier.testTag("currency_pill_gems")
        )
    }
}

@Composable
fun CurrencyPill(
    amount: Int,
    currencyType: CurrencyType,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val accentColor = when (currencyType) {
        CurrencyType.COINS -> CoinGold
        CurrencyType.GEMS -> GemEmerald
    }

    Surface(
        modifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier,
        shape = RoundedCornerShape(50),
        color = GunmetalSurface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            when (currencyType) {
                CurrencyType.COINS -> Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = "Gold Coins",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
                CurrencyType.GEMS -> Icon(
                    imageVector = Icons.Filled.Diamond,
                    contentDescription = "Gems",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = amount.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun SegmentedLevelBar(
    currentLevel: Int,
    maxLevel: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
    coinTierSegments: Int = 0
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (i in 1..maxLevel) {
            val active = i <= currentLevel
            val barColor = when {
                coinTierSegments > 0 && i in 2..(1 + coinTierSegments) ->
                    if (active) CoinGold else CoinGold.copy(alpha = 0.18f)
                coinTierSegments > 0 && i > (1 + coinTierSegments) ->
                    if (active) GemEmerald else GemEmerald.copy(alpha = 0.18f)
                active -> accentColor
                else -> SlateBorder.copy(alpha = 0.45f)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun WeaponSilhouetteCanvas(
    weapon: WeaponSpec,
    gunSkin: GunSkinSpec = SkinCatalog.defaultGunSkin,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f
        val accent = gunSkin.effectiveAccent(weapon)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.25f), Color.Transparent),
                center = Offset(w * 0.52f, cy),
                radius = w * 0.48f
            ),
            radius = w * 0.48f,
            center = Offset(w * 0.52f, cy)
        )

        val bodyColor = gunSkin.bodyColor
        val trimColor = gunSkin.trimColor

        when (weapon.id) {
            "pulse_pistol", "vector_sidearm", "burst_beretta", "arc_deagle" -> {
                drawRoundRect(bodyColor, Offset(w * 0.24f, cy - h * 0.16f), Size(w * 0.48f, h * 0.18f), CornerRadius(6f, 6f))
                val grip = Path().apply {
                    moveTo(w * 0.27f, cy + h * 0.01f); lineTo(w * 0.40f, cy + h * 0.01f)
                    lineTo(w * 0.35f, cy + h * 0.28f); lineTo(w * 0.22f, cy + h * 0.28f); close()
                }
                drawPath(grip, trimColor)
                if (weapon.id == "vector_sidearm" || weapon.id == "arc_deagle") {
                    drawRoundRect(trimColor, Offset(w * 0.70f, cy - h * 0.14f), Size(w * 0.14f, h * 0.12f), CornerRadius(4f, 4f))
                }
                drawRoundRect(accent, Offset(w * 0.35f, cy - h * 0.11f), Size(w * 0.34f, h * 0.06f), CornerRadius(4f, 4f))
            }
            "executioner_revolver" -> {
                drawRoundRect(bodyColor, Offset(w * 0.28f, cy - h * 0.16f), Size(w * 0.56f, h * 0.12f), CornerRadius(4f, 4f))
                drawCircle(trimColor, radius = h * 0.14f, center = Offset(w * 0.38f, cy - h * 0.02f))
                drawCircle(accent, radius = h * 0.06f, center = Offset(w * 0.38f, cy - h * 0.02f))
                val grip = Path().apply {
                    moveTo(w * 0.22f, cy + h * 0.02f); lineTo(w * 0.33f, cy + h * 0.02f)
                    lineTo(w * 0.26f, cy + h * 0.28f); lineTo(w * 0.15f, cy + h * 0.25f); close()
                }
                drawPath(grip, trimColor)
                drawLine(accent, Offset(w * 0.45f, cy - h * 0.10f), Offset(w * 0.84f, cy - h * 0.10f), strokeWidth = 4f, cap = StrokeCap.Round)
            }
            "viper_smg", "specter_pdw", "cobra_micro", "lynx_vector_smg", "tempest_dual", "quantum_smg" -> {
                drawRoundRect(bodyColor, Offset(w * 0.20f, cy - h * 0.15f), Size(w * 0.52f, h * 0.18f), CornerRadius(6f, 6f))
                drawRoundRect(trimColor, Offset(w * 0.68f, cy - h * 0.10f), Size(w * 0.16f, h * 0.09f), CornerRadius(3f, 3f))
                val mag = Path().apply {
                    moveTo(w * 0.48f, cy + h * 0.02f); lineTo(w * 0.56f, cy + h * 0.02f)
                    lineTo(w * 0.61f, cy + h * 0.31f); lineTo(w * 0.53f, cy + h * 0.31f); close()
                }
                drawPath(mag, accent.copy(alpha = 0.8f))
                drawRoundRect(trimColor, Offset(w * 0.24f, cy + h * 0.02f), Size(w * 0.11f, h * 0.23f), CornerRadius(4f, 4f))
                drawLine(accent, Offset(w * 0.26f, cy - h * 0.06f), Offset(w * 0.72f, cy - h * 0.06f), strokeWidth = 5f, cap = StrokeCap.Round)
                if (weapon.id == "tempest_dual" || weapon.id == "quantum_smg") {
                    drawLine(accent.copy(alpha = 0.7f), Offset(w * 0.26f, cy - h * 0.13f), Offset(w * 0.78f, cy - h * 0.13f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                }
            }
            "breacher_shotgun", "jackhammer_auto" -> {
                drawRoundRect(trimColor, Offset(w * 0.10f, cy - h * 0.08f), Size(w * 0.24f, h * 0.16f), CornerRadius(6f, 6f))
                drawRoundRect(bodyColor, Offset(w * 0.30f, cy - h * 0.14f), Size(w * 0.54f, h * 0.15f), CornerRadius(5f, 5f))
                drawRoundRect(accent.copy(alpha = 0.85f), Offset(w * 0.48f, cy + h * 0.02f), Size(w * 0.28f, h * 0.09f), CornerRadius(4f, 4f))
                if (weapon.id == "jackhammer_auto") {
                    drawCircle(accent.copy(alpha = 0.8f), radius = h * 0.15f, center = Offset(w * 0.48f, cy + h * 0.12f))
                }
                drawLine(accent, Offset(w * 0.34f, cy - h * 0.07f), Offset(w * 0.82f, cy - h * 0.07f), strokeWidth = 4f)
            }
            "aegis_rifle", "kestrel_carbine" -> {
                drawRoundRect(trimColor, Offset(w * 0.09f, cy - h * 0.10f), Size(w * 0.20f, h * 0.17f), CornerRadius(5f, 5f))
                drawRoundRect(bodyColor, Offset(w * 0.26f, cy - h * 0.15f), Size(w * 0.45f, h * 0.18f), CornerRadius(5f, 5f))
                drawRoundRect(trimColor, Offset(w * 0.70f, cy - h * 0.10f), Size(w * 0.20f, h * 0.07f), CornerRadius(3f, 3f))
                drawRoundRect(accent, Offset(w * 0.38f, cy - h * 0.25f), Size(w * 0.16f, h * 0.09f), CornerRadius(4f, 4f))
                val mag = Path().apply {
                    moveTo(w * 0.46f, cy + h * 0.03f); lineTo(w * 0.56f, cy + h * 0.03f)
                    lineTo(w * 0.59f, cy + h * 0.28f); lineTo(w * 0.49f, cy + h * 0.28f); close()
                }
                drawPath(mag, accent.copy(alpha = 0.75f))
            }
            "vulcan_saw", "maelstrom_lmg", "behemoth_hmg", "valkyrie_plasma_mg" -> {
                drawRoundRect(trimColor, Offset(w * 0.08f, cy - h * 0.10f), Size(w * 0.18f, h * 0.18f), CornerRadius(5f, 5f))
                drawRoundRect(bodyColor, Offset(w * 0.24f, cy - h * 0.16f), Size(w * 0.46f, h * 0.20f), CornerRadius(6f, 6f))
                drawCircle(accent.copy(alpha = 0.85f), radius = h * 0.17f, center = Offset(w * 0.48f, cy + h * 0.15f))
                drawCircle(bodyColor, radius = h * 0.08f, center = Offset(w * 0.48f, cy + h * 0.15f))
                drawLine(trimColor, Offset(w * 0.70f, cy - h * 0.07f), Offset(w * 0.92f, cy - h * 0.07f), strokeWidth = 7f, cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.28f, cy - h * 0.07f), Offset(w * 0.88f, cy - h * 0.07f), strokeWidth = 3f)
            }
            "hydracore_minigun" -> {
                drawRoundRect(bodyColor, Offset(w * 0.12f, cy - h * 0.18f), Size(w * 0.38f, h * 0.26f), CornerRadius(8f, 8f))
                for (offsetY in listOf(-0.14f, -0.05f, 0.04f)) {
                    drawLine(trimColor, Offset(w * 0.50f, cy + h * offsetY), Offset(w * 0.92f, cy + h * offsetY), strokeWidth = 5f, cap = StrokeCap.Round)
                }
                drawRoundRect(accent, Offset(w * 0.24f, cy - h * 0.11f), Size(w * 0.16f, h * 0.12f), CornerRadius(4f, 4f))
                drawRoundRect(accent.copy(alpha = 0.7f), Offset(w * 0.72f, cy - h * 0.18f), Size(w * 0.06f, h * 0.26f), CornerRadius(3f, 3f))
            }
            "titan_sniper", "spectre_dmr", "solar_beam" -> {
                drawRoundRect(trimColor, Offset(w * 0.06f, cy - h * 0.09f), Size(w * 0.20f, h * 0.16f), CornerRadius(4f, 4f))
                drawRoundRect(bodyColor, Offset(w * 0.23f, cy - h * 0.14f), Size(w * 0.36f, h * 0.18f), CornerRadius(5f, 5f))
                drawLine(accent, Offset(w * 0.58f, cy - h * 0.11f), Offset(w * 0.94f, cy - h * 0.11f), strokeWidth = 6f, cap = StrokeCap.Round)
                drawLine(accent.copy(alpha = 0.7f), Offset(w * 0.58f, cy - h * 0.02f), Offset(w * 0.92f, cy - h * 0.02f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawRoundRect(trimColor, Offset(w * 0.30f, cy - h * 0.26f), Size(w * 0.26f, h * 0.09f), CornerRadius(4f, 4f))
            }
            "ricochet_ion", "cryo_shard", "chrono_saw" -> {
                drawRoundRect(bodyColor, Offset(w * 0.18f, cy - h * 0.16f), Size(w * 0.54f, h * 0.22f), CornerRadius(10f, 10f))
                drawCircle(accent, radius = h * 0.13f, center = Offset(w * 0.45f, cy - h * 0.05f), style = Stroke(width = 5f))
                drawCircle(accent, radius = h * 0.055f, center = Offset(w * 0.45f, cy - h * 0.05f))
                drawLine(accent, Offset(w * 0.70f, cy - h * 0.12f), Offset(w * 0.88f, cy - h * 0.12f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(accent, Offset(w * 0.70f, cy + h * 0.01f), Offset(w * 0.88f, cy + h * 0.01f), strokeWidth = 5f, cap = StrokeCap.Round)
            }
            "plasma_launcher", "aether_vortex", "omega_singularity" -> {
                drawRoundRect(bodyColor, Offset(w * 0.14f, cy - h * 0.20f), Size(w * 0.62f, h * 0.28f), CornerRadius(12f, 12f))
                for (i in 0..2) {
                    val cx = w * (0.36f + i * 0.12f)
                    drawRoundRect(accent, Offset(cx, cy - h * 0.17f), Size(w * 0.06f, h * 0.22f), CornerRadius(4f, 4f))
                }
                drawRoundRect(trimColor, Offset(w * 0.73f, cy - h * 0.17f), Size(w * 0.14f, h * 0.22f), CornerRadius(6f, 6f))
            }
            else -> {
                drawRoundRect(bodyColor, Offset(w * 0.12f, cy - h * 0.18f), Size(w * 0.40f, h * 0.26f), CornerRadius(10f, 10f))
                for (offsetY in listOf(-0.14f, -0.05f, 0.04f)) {
                    drawLine(accent, Offset(w * 0.52f, cy + h * offsetY), Offset(w * 0.90f, cy + h * offsetY), strokeWidth = 5f, cap = StrokeCap.Round)
                }
                drawCircle(accent, radius = h * 0.09f, center = Offset(w * 0.32f, cy - h * 0.05f))
            }
        }
    }
}

@Composable
fun RecoilPatternVisualizer(
    weapon: WeaponSpec,
    modifier: Modifier = Modifier
) {
    var visibleShotCount by remember(weapon.id) { mutableIntStateOf(1) }

    LaunchedEffect(weapon.id) {
        visibleShotCount = 1
        while (true) {
            delay(210L)
            visibleShotCount = if (visibleShotCount >= 12) 1 else visibleShotCount + 1
        }
    }

    val progress by animateFloatAsState(
        targetValue = visibleShotCount.toFloat(),
        animationSpec = tween(150),
        label = "recoilAnim"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(VoidBlack)
            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxR = minOf(size.width, size.height) * 0.40f

            drawCircle(SlateBorder.copy(alpha = 0.45f), maxR, Offset(cx, cy), style = Stroke(width = 1.5f))
            drawCircle(SlateBorder.copy(alpha = 0.35f), maxR * 0.5f, Offset(cx, cy), style = Stroke(width = 1.2f))
            drawLine(SlateBorder.copy(alpha = 0.35f), Offset(cx - maxR, cy), Offset(cx + maxR, cy), strokeWidth = 1f)
            drawLine(SlateBorder.copy(alpha = 0.35f), Offset(cx, cy - maxR), Offset(cx, cy + maxR), strokeWidth = 1f)

            val count = progress.toInt().coerceIn(1, 12)
            var prevPt: Offset? = null
            for (shot in 1..count) {
                val pt = when (weapon.recoilPattern) {
                    RecoilPatternType.TIGHT_VERTICAL -> {
                        val xOff = if (shot % 2 == 0) 6f else -6f
                        val yOff = -(shot * 2.2f)
                        Offset(cx + xOff, cy + yOff)
                    }
                    RecoilPatternType.HORIZONTAL_ZIGZAG -> {
                        val xOff = sin(shot * 1.15f) * maxR * 0.72f
                        val yOff = -shot * 1.8f
                        Offset(cx + xOff, cy + yOff)
                    }
                    RecoilPatternType.WIDE_BLOOM -> {
                        val angle = shot * 1.95f
                        val r = ((shot % 4) + 1) * maxR * 0.22f
                        Offset(cx + cos(angle) * r, cy + sin(angle) * r)
                    }
                    RecoilPatternType.DIAGONAL_CLIMB -> {
                        val frac = (shot - 1) / 11f
                        Offset(cx + frac * maxR * 0.65f, cy - frac * maxR * 0.75f)
                    }
                    RecoilPatternType.HEAVY_SNAP -> {
                        if (shot == 1) Offset(cx, cy)
                        else Offset(cx + sin(shot * 2.2f) * maxR * 0.28f, cy - (shot * 3.0f).coerceAtMost(maxR * 0.85f))
                    }
                    RecoilPatternType.SPIRAL_ORBIT -> {
                        val angle = shot * 0.85f
                        val r = (shot / 12f) * maxR * 0.78f
                        Offset(cx + cos(angle) * r, cy + sin(angle) * r)
                    }
                }
                prevPt?.let { prev ->
                    drawLine(weapon.accentColor.copy(alpha = 0.35f), prev, pt, strokeWidth = 2f)
                }
                drawCircle(
                    color = if (shot == count) NeonCyan else weapon.accentColor,
                    radius = if (shot == count) 5.5f else 3.8f,
                    center = pt
                )
                prevPt = pt
            }
        }
    }
}

@Composable
fun PlayerAvatarPreviewCanvas(
    skin: PlayerSkinSpec,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.34f
        drawCircle(skin.auraColor.copy(alpha = 0.22f), radius * 1.45f, center)
        when (skin.shapeStyle) {
            PlayerShapeStyle.VANGUARD_RING -> {
                drawCircle(skin.primaryColor, radius, center)
                drawCircle(skin.auraColor.copy(alpha = 0.75f), radius + 1.5f, center, style = Stroke(width = 2.5f))
            }
            PlayerShapeStyle.DELTA_INTERCEPTOR -> {
                val p = Path().apply {
                    moveTo(center.x + radius * 1.25f, center.y)
                    lineTo(center.x - radius * 0.85f, center.y + radius * 0.95f)
                    lineTo(center.x - radius * 0.45f, center.y)
                    lineTo(center.x - radius * 0.85f, center.y - radius * 0.95f)
                    close()
                }
                drawPath(p, skin.primaryColor)
                drawPath(p, skin.auraColor, style = Stroke(width = 2.5f))
            }
            PlayerShapeStyle.HEX_AEGIS -> {
                val hex = Path().apply {
                    for (i in 0 until 6) {
                        val a = (i * PI / 3.0).toFloat()
                        val px = center.x + cos(a) * radius * 1.08f
                        val py = center.y + sin(a) * radius * 1.08f
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(hex, skin.primaryColor)
                drawPath(hex, skin.auraColor, style = Stroke(width = 2.5f))
            }
            PlayerShapeStyle.TITAN_ARMOR -> {
                val oct = Path().apply {
                    for (i in 0 until 8) {
                        val a = (i * PI / 4.0).toFloat()
                        val px = center.x + cos(a) * radius * 1.05f
                        val py = center.y + sin(a) * radius * 1.05f
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(oct, skin.primaryColor)
                drawPath(oct, skin.auraColor, style = Stroke(width = 3f))
            }
            PlayerShapeStyle.GENESIS_PRISM -> {
                val star = Path().apply {
                    for (i in 0 until 8) {
                        val a = (i * PI / 4.0).toFloat()
                        val r = if (i % 2 == 0) radius * 1.22f else radius * 0.72f
                        val px = center.x + cos(a) * r
                        val py = center.y + sin(a) * r
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(star, skin.primaryColor)
                drawPath(star, skin.auraColor, style = Stroke(width = 2.5f))
            }
        }
        drawCircle(skin.coreColor, radius * 0.36f, center)
    }
}
