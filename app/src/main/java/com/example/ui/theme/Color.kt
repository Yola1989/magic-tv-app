package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// MAGIC TV Brand Palette: Black, Dark Navy, Purple, Electric Blue
val MagicObsidian = Color(0xFF050712)
val MagicMidnight = Color(0xFF070B19)
val MagicDeepNavy = Color(0xFF0A0F24)
val MagicSurfaceNavy = Color(0xFF101730)
val MagicCardSlate = Color(0xFF151E3D)
val MagicCardElevated = Color(0xFF1C274E)
val MagicBorderSubtle = Color(0xFF26335E)

val MagicElectricBlue = Color(0xFF2D9CFF)
val MagicCyanGlow = Color(0xFF53C8FF)
val MagicPurple = Color(0xFF8B5CF6)
val MagicVividViolet = Color(0xFFA855F7)
val MagicSuccess = Color(0xFF22D39A)
val MagicWarning = Color(0xFFF5B749)

val MagicTextPrimary = Color(0xFFF4F7FF)
val MagicTextSecondary = Color(0xFFB1BCD8)
val MagicTextMuted = Color(0xFF7B88AC)

val MagicAccentGradient = Brush.linearGradient(
    colors = listOf(MagicElectricBlue, MagicPurple)
)

val MagicBrandSweep = Brush.horizontalGradient(
    colors = listOf(MagicCyanGlow, MagicElectricBlue, MagicPurple, MagicVividViolet)
)
