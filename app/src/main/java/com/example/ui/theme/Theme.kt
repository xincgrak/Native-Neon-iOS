package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TacticalDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoidBlack,
    primaryContainer = GunmetalElevated,
    onPrimaryContainer = NeonCyan,
    secondary = PlasmaViolet,
    onSecondary = TextPrimary,
    secondaryContainer = PlasmaVioletDim,
    onSecondaryContainer = TextPrimary,
    tertiary = CoinGold,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = GunmetalDark,
    onSurface = TextPrimary,
    surfaceVariant = GunmetalSurface,
    onSurfaceVariant = TextSecondary,
    outline = SlateBorder,
    error = DangerCrimson,
    onError = TextPrimary
)

private val TacticalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun NeonStrikerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TacticalDarkColorScheme,
        typography = NeonStrikerTypography,
        shapes = TacticalShapes,
        content = content
    )
}
