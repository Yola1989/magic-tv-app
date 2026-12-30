package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MagicDarkColorScheme = darkColorScheme(
    primary = MagicElectricBlue,
    onPrimary = MagicObsidian,
    primaryContainer = MagicCardElevated,
    onPrimaryContainer = MagicCyanGlow,
    secondary = MagicPurple,
    onSecondary = MagicTextPrimary,
    secondaryContainer = ColorTokens.purpleContainer,
    onSecondaryContainer = MagicTextPrimary,
    tertiary = MagicVividViolet,
    onTertiary = MagicObsidian,
    background = MagicObsidian,
    onBackground = MagicTextPrimary,
    surface = MagicDeepNavy,
    onSurface = MagicTextPrimary,
    surfaceVariant = MagicSurfaceNavy,
    onSurfaceVariant = MagicTextSecondary,
    surfaceContainerLowest = MagicObsidian,
    surfaceContainerLow = MagicMidnight,
    surfaceContainer = MagicDeepNavy,
    surfaceContainerHigh = MagicSurfaceNavy,
    surfaceContainerHighest = MagicCardSlate,
    outline = MagicBorderSubtle,
    outlineVariant = MagicCardSlate
)

private object ColorTokens {
    val purpleContainer = MagicCardSlate
}

private val MagicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MagicTvTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MagicDarkColorScheme,
        typography = magicTypography(isArabic = isArabic),
        shapes = MagicShapes,
        content = content
    )
}
