package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AuraRankDarkScheme = darkColorScheme(
    primary = LiquidWhite,
    onPrimary = OledBlack,
    primaryContainer = GlassElevated,
    onPrimaryContainer = TextPrimary,
    secondary = LiquidCyan,
    onSecondary = OledBlack,
    secondaryContainer = ColorTokens.CyanGlass,
    onSecondaryContainer = LiquidIce,
    tertiary = LiquidGold,
    onTertiary = OledBlack,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = GlassBase,
    onSurface = TextPrimary,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = GlassBase,
    surfaceContainer = GlassSurface,
    surfaceContainerHigh = GlassElevated,
    surfaceContainerHighest = ColorTokens.GlassHighlight,
    outline = GlassBorderBottom,
    outlineVariant = GlassBorderMid,
    error = DangerRed,
    onError = OledBlack,
)

private object ColorTokens {
    val CyanGlass = androidx.compose.ui.graphics.Color(0xFF102A33)
    val GlassHighlight = androidx.compose.ui.graphics.Color(0xFF282D3B)
}

val AuraRankShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun AuraRankTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AuraRankDarkScheme,
        typography = AuraRankTypography,
        shapes = AuraRankShapes,
        content = content,
    )
}
