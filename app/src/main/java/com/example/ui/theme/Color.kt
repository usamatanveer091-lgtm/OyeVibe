package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Dark Obsidian & Deep Space Backgrounds
val VoidObsidian = Color(0xFF090714)
val DeepSpaceSurface = Color(0xFF120F24)
val ElevatedCardSurface = Color(0xFF1B1636)
val GlassSurface = Color(0x991C1738)
val GlassBorder = Color(0x3DFFFFFF)
val GlassSubtleBorder = Color(0x24A855F7)

// Neon Brand Accents
val NeonPurple = Color(0xFFA855F7)
val DeepViolet = Color(0xFF7C3AED)
val ElectricPink = Color(0xFFEC4899)
val HotMagenta = Color(0xFFF43F5E)
val CyberCyan = Color(0xFF06B6D4)
val BrightAqua = Color(0xFF22D3EE)

// Semantic Status & Currency Colors
val LiveCrimson = Color(0xFFFF2E63)
val EmeraldLive = Color(0xFF10B981)
val GoldCoin = Color(0xFFFBBF24)
val AmberWarm = Color(0xFFF59E0B)
val DiamondBlue = Color(0xFF38BDF8)

// Text Colors
val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFB4B1D1)
val TextMuted = Color(0xFF7B779C)

// Gradients
val NeonPrimaryGradient = Brush.horizontalGradient(
  colors = listOf(NeonPurple, ElectricPink)
)

val CyberTriGradient = Brush.linearGradient(
  colors = listOf(NeonPurple, ElectricPink, CyberCyan)
)

val CyanPurpleGradient = Brush.horizontalGradient(
  colors = listOf(CyberCyan, NeonPurple)
)

val GoldGradient = Brush.horizontalGradient(
  colors = listOf(GoldCoin, AmberWarm)
)
