package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OyeVibeDarkColorScheme =
  darkColorScheme(
    primary = NeonPurple,
    onPrimary = Color.White,
    primaryContainer = DeepViolet,
    onPrimaryContainer = Color.White,
    secondary = ElectricPink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF4A154B),
    onSecondaryContainer = Color(0xFFFFD8EC),
    tertiary = CyberCyan,
    onTertiary = VoidObsidian,
    tertiaryContainer = Color(0xFF0A3A4A),
    onTertiaryContainer = Color(0xFFBDF4FF),
    background = VoidObsidian,
    onBackground = TextPrimary,
    surface = DeepSpaceSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCardSurface,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorder,
    outlineVariant = GlassSubtleBorder,
    error = LiveCrimson,
    onError = Color.White,
  )

private val OyeVibeShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun OyeVibeTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = OyeVibeDarkColorScheme,
    typography = Typography,
    shapes = OyeVibeShapes,
    content = content,
  )
}
