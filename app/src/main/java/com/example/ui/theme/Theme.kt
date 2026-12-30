package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = FixivoGoldRich,
    onPrimary = FixivoCharcoal,
    primaryContainer = FixivoGoldContainer,
    onPrimaryContainer = FixivoOnGoldContainer,
    secondary = FixivoCharcoal,
    onSecondary = Color.White,
    secondaryContainer = FixivoGoldSoft,
    onSecondaryContainer = FixivoCharcoal,
    tertiary = FixivoTeal,
    onTertiary = Color.White,
    tertiaryContainer = FixivoTealContainer,
    onTertiaryContainer = Color(0xFF065F46),
    background = SlateCanvasLight,
    onBackground = SlateInkLight,
    surface = SlateSurfaceLight,
    onSurface = SlateInkLight,
    surfaceVariant = SlateSurfaceVariantLight,
    onSurfaceVariant = SlateMutedLight,
    outline = SlateOutlineLight,
    outlineVariant = SlateOutlineVariantLight,
    error = FixivoCrimson,
    onError = Color.White,
    errorContainer = FixivoCrimsonContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = FixivoGold,
    onPrimary = FixivoCharcoal,
    primaryContainer = Color(0xFF423200),
    onPrimaryContainer = FixivoGoldContainer,
    secondary = FixivoGoldRich,
    onSecondary = FixivoCharcoal,
    secondaryContainer = Color(0xFF3A2E05),
    onSecondaryContainer = FixivoGoldContainer,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF064E3B),
    tertiaryContainer = Color(0xFF065F46),
    onTertiaryContainer = FixivoTealContainer,
    background = SlateCanvasDark,
    onBackground = SlateInkDark,
    surface = SlateSurfaceDark,
    onSurface = SlateInkDark,
    surfaceVariant = SlateSurfaceVariantDark,
    onSurfaceVariant = SlateMutedDark,
    outline = SlateOutlineDark,
    outlineVariant = SlateOutlineVariantDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val FixivoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FixivoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = FixivoTypography,
        shapes = FixivoShapes,
        content = content
    )
}
