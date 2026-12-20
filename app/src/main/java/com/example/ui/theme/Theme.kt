package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BlockPuzzleColorScheme = darkColorScheme(
    primary = PlayGradientStart,
    onPrimary = MidnightBottom,
    secondary = GoldAccent,
    onSecondary = MidnightBottom,
    tertiary = PlayGradientEnd,
    onTertiary = TextPrimary,
    background = MidnightBottom,
    onBackground = TextPrimary,
    surface = BoardFrame,
    onSurface = TextPrimary,
    surfaceVariant = CellEmpty,
    onSurfaceVariant = TextSecondary,
    error = CoralAlert,
    onError = TextPrimary,
    outline = GlassCardBorder
)

private val BlockPuzzleShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BlockPuzzleTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BlockPuzzleColorScheme,
        typography = BlockPuzzleTypography,
        shapes = BlockPuzzleShapes,
        content = content
    )
}
