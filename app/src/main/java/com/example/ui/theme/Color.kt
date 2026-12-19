package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Pure OLED Black & Smoked Liquid Glass Palette
val OledBlack = Color(0xFF000000)
val GlassBase = Color(0xFF0E1014)
val GlassSurface = Color(0xFF151820)
val GlassElevated = Color(0xFF1E222D)
val GlassBorderTop = Color(0x5CFFFFFF)      // Crisp iOS liquid specular rim
val GlassBorderMid = Color(0x16FFFFFF)
val GlassBorderBottom = Color(0x30FFFFFF)

val TextPrimary = Color(0xFFF5F7FA)
val TextSecondary = Color(0xFFA0A8B8)
val TextMuted = Color(0xFF667085)

val LiquidWhite = Color(0xFFFFFFFF)
val LiquidIce = Color(0xFFD6EEFF)
val LiquidCyan = Color(0xFF5EE7FF)
val LiquidEmerald = Color(0xFF34D399)
val LiquidGold = Color(0xFFFFD86B)
val LiquidAmber = Color(0xFFFFA94D)
val LiquidRose = Color(0xFFFF6B8B)
val LiquidViolet = Color(0xFFA78BFA)
val LiquidSilver = Color(0xFFD7DEE8)
val DangerRed = Color(0xFFFF4D6D)

// Metallic Rank Brushes
val ObsidianMetalBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF94A3B8), Color(0xFF2D333F), Color(0xFFCBD5E1))
)
val BronzeMetalBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFF7C9A9), Color(0xFF9A5635), Color(0xFFFFDFC4))
)
val SilverMetalBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFF8E9AA8), Color(0xFFEBF2F7))
)
val GoldMetalBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFFF5C0), Color(0xFFC88A19), Color(0xFFFFE17D))
)
val PlatinumMetalBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFF8ECAE6), Color(0xFFD8B4FE), Color(0xFFE8F7FF))
)
val MythicMetalBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF7DF9FF), Color(0xFFFFFFFF), Color(0xFFC084FC), Color(0xFFFFD166))
)
