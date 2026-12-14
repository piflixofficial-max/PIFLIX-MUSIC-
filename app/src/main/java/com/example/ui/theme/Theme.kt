package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PiFlixExtendedColors(
    val isDark: Boolean,
    val canvasBg: Color,
    val backgroundDeep: Color,
    val panelSurface: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val borderHighlight: Color,
    val borderShadow: Color,
    val accentCrimson: Color,
    val accentCopper: Color,
    val accentCopperBright: Color,
    val accentPrimary: Color,
    val accentGreen: Color,
    val wordmarkTint: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val textDim: Color,
    val defaultGlow: Color,
    val splashBg: Color,
    val splashLogo: Color
)

val LocalPiFlixColors = staticCompositionLocalOf {
    PiFlixExtendedColors(
        isDark = true,
        canvasBg = DarkObsidianBg,
        backgroundDeep = DarkObsidianDeep,
        panelSurface = DarkObsidianPanel,
        cardSurface = DarkObsidianCard,
        cardElevated = DarkObsidianElevated,
        borderHighlight = DarkBorderLight,
        borderShadow = DarkBorderDark,
        accentCrimson = DarkCopperAmber,
        accentCopper = DarkCopperAmber,
        accentCopperBright = DarkCopperAmberBright,
        accentPrimary = DarkCopperAmberBright,
        accentGreen = Color(0xFF1DB954),
        wordmarkTint = Color(0xFFF3EAD6),
        textPrimary = DarkObsidianTextPrimary,
        textMuted = DarkObsidianTextMuted,
        textDim = DarkObsidianTextDim,
        defaultGlow = DefaultGlowDark,
        splashBg = DarkObsidianBg,
        splashLogo = DarkCopperAmber
    )
}

private val DarkExtended = PiFlixExtendedColors(
    isDark = true,
    canvasBg = DarkObsidianBg,
    backgroundDeep = DarkObsidianDeep,
    panelSurface = DarkObsidianPanel,
    cardSurface = DarkObsidianCard,
    cardElevated = DarkObsidianElevated,
    borderHighlight = DarkBorderLight,
    borderShadow = DarkBorderDark,
    accentCrimson = DarkCopperAmber,
    accentCopper = DarkCopperAmber,
    accentCopperBright = DarkCopperAmberBright,
    accentPrimary = DarkCopperAmberBright,
    accentGreen = Color(0xFF1DB954),
    wordmarkTint = Color(0xFFF3EAD6),
    textPrimary = DarkObsidianTextPrimary,
    textMuted = DarkObsidianTextMuted,
    textDim = DarkObsidianTextDim,
    defaultGlow = DefaultGlowDark,
    splashBg = DarkObsidianBg,
    splashLogo = DarkCopperAmber
)

private val LightExtended = PiFlixExtendedColors(
    isDark = false,
    canvasBg = LightClayBg,
    backgroundDeep = LightClayBgDeep,
    panelSurface = LightClayCard,
    cardSurface = LightClayCard,
    cardElevated = LightClayElevated,
    borderHighlight = LightBorderLight,
    borderShadow = LightBorderDark,
    accentCrimson = LightCherryRed,
    accentCopper = LightCherryRed,
    accentCopperBright = LightCherryRedHover,
    accentPrimary = LightCherryRed,
    accentGreen = Color(0xFF1DB954),
    wordmarkTint = Color(0xFF720717),
    textPrimary = LightClayTextPrimary,
    textMuted = LightClayTextMuted,
    textDim = LightClayTextDim,
    defaultGlow = DefaultGlowLight,
    splashBg = LightClayBg,
    splashLogo = LightCherryRed
)

private val PiFlixDarkScheme = darkColorScheme(
    primary = DarkCopperAmber,
    onPrimary = DarkObsidianBg,
    primaryContainer = DarkObsidianElevated,
    onPrimaryContainer = DarkCopperAmberBright,
    secondary = DarkCopperAmber,
    onSecondary = DarkObsidianBg,
    tertiary = Color(0xFF1DB954),
    background = DarkObsidianBg,
    onBackground = DarkObsidianTextPrimary,
    surface = DarkObsidianPanel,
    onSurface = DarkObsidianTextPrimary,
    surfaceVariant = DarkObsidianCard,
    onSurfaceVariant = DarkObsidianTextMuted,
    outline = DarkBorderLight,
    error = DarkCopperAmberBright,
    onError = DarkObsidianBg
)

private val PiFlixLightScheme = lightColorScheme(
    primary = LightCherryRed,
    onPrimary = LightClayCard,
    primaryContainer = LightClayBgDeep,
    onPrimaryContainer = LightCherryRed,
    secondary = LightCherryRed,
    onSecondary = LightClayCard,
    tertiary = Color(0xFF1DB954),
    background = LightClayBg,
    onBackground = LightClayTextPrimary,
    surface = LightClayCard,
    onSurface = LightClayTextPrimary,
    surfaceVariant = LightClayBgDeep,
    onSurfaceVariant = LightClayTextMuted,
    outline = LightBorderDark,
    error = LightCherryRedHover,
    onError = LightClayCard
)

private val PiFlixShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp)
)

object PiFlixTheme {
    val colors: PiFlixExtendedColors
        @Composable
        get() = LocalPiFlixColors.current
}

@Composable
fun PiFlixMusicTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val extended = if (darkTheme) DarkExtended else LightExtended
    val scheme = if (darkTheme) PiFlixDarkScheme else PiFlixLightScheme

    CompositionLocalProvider(LocalPiFlixColors provides extended) {
        MaterialTheme(
            colorScheme = scheme,
            typography = PiFlixTypography,
            shapes = PiFlixShapes,
            content = content
        )
    }
}
