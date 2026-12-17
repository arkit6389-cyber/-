package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AetheriaDarkColorScheme = darkColorScheme(
    primary = AetherGold,
    onPrimary = MidnightVoid,
    primaryContainer = DeepGold,
    onPrimaryContainer = TextPrimary,
    secondary = ArcaneCyan,
    onSecondary = MidnightVoid,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = TextPrimary,
    tertiary = MysticPurple,
    onTertiary = MidnightVoid,
    background = MidnightVoid,
    onBackground = TextPrimary,
    surface = DeepObsidian,
    onSurface = TextPrimary,
    surfaceVariant = ArcaneSlate,
    onSurfaceVariant = TextSecondary,
    outline = ArcaneBorder,
    error = CrimsonDanger,
    onError = TextPrimary
)

private val AetheriaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun AetheriaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AetheriaDarkColorScheme,
        typography = AppTypography,
        shapes = AetheriaShapes,
        content = content
    )
}
