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

private val DarkExtended = PiFlixExtendedColors(
    isDark = true,
    canvasBg = DarkBackground,
    backgroundDeep = Color(0xFF1A171A),
    panelSurface = DarkSurface,
    cardSurface = DarkSurfaceCard,
    cardElevated = DarkSurfaceElevated,
    borderHighlight = DarkOutline,
    borderShadow = Color(0xA6000000),
    accentCrimson = PiFlixCrimson,
    accentCopper = PiFlixCopper,
    accentCopperBright = PiFlixCopperHover,
    accentPrimary = PiFlixCrimson,
    accentGreen = DarkLiveGreen,
    wordmarkTint = PiFlixCreamLogo,
    textPrimary = DarkInk,
    textMuted = DarkMutedInk,
    textDim = DarkDimInk,
    defaultGlow = DefaultGlowDark,
    splashBg = DarkBackground,
    splashLogo = PiFlixCreamLogo
)

private val LightExtended = PiFlixExtendedColors(
    isDark = false,
    canvasBg = LightBackground,
    backgroundDeep = LightSurfaceElevated,
    panelSurface = LightSurface,
    cardSurface = LightSurfaceCard,
    cardElevated = LightSurfaceElevated,
    borderHighlight = LightOutline,
    borderShadow = Color(0x4DB8A795),
    accentCrimson = PiFlixCherry,
    accentCopper = PiFlixCopperLight,
    accentCopperBright = PiFlixCopperLightHover,
    accentPrimary = PiFlixCherry,
    accentGreen = LightLiveGreen,
    wordmarkTint = PiFlixMaroonLogo,
    textPrimary = LightInk,
    textMuted = LightMutedInk,
    textDim = LightDimInk,
    defaultGlow = DefaultGlowLight,
    splashBg = LightBackground,
    splashLogo = PiFlixMaroonLogo
)

val LocalPiFlixColors = staticCompositionLocalOf { DarkExtended }

private val PiFlixDarkScheme = darkColorScheme(
    primary = PiFlixCrimson,
    onPrimary = Color.White,
    primaryContainer = PiFlixCopperContainer,
    onPrimaryContainer = PiFlixCopperSoft,
    secondary = PiFlixCopper,
    onSecondary = PiFlixCopperInk,
    tertiary = DarkLiveGreen,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkMutedInk,
    outline = DarkOutline,
    error = PiFlixCrimsonBright,
    onError = Color.White
)

private val PiFlixLightScheme = lightColorScheme(
    primary = PiFlixCherry,
    onPrimary = Color.White,
    primaryContainer = PiFlixCherrySoft,
    onPrimaryContainer = PiFlixMaroonLogo,
    secondary = PiFlixCopperLight,
    onSecondary = Color.White,
    tertiary = LightLiveGreen,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightMutedInk,
    outline = LightOutline,
    error = PiFlixCherryHover,
    onError = Color.White
)

private val PiFlixShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp)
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
