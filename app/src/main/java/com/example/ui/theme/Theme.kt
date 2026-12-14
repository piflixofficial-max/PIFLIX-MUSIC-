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
        canvasBg = ObsidianBg,
        backgroundDeep = ObsidianDeep,
        panelSurface = ObsidianPanel,
        cardSurface = ObsidianCard,
        cardElevated = ObsidianCardElevated,
        borderHighlight = ObsidianBorderLight,
        borderShadow = ObsidianBorderDark,
        accentCrimson = PiFlixCrimson,
        accentCopper = PiFlixCopper,
        accentCopperBright = PiFlixCopperBright,
        accentPrimary = PiFlixCopper,
        accentGreen = PiFlixEmerald,
        wordmarkTint = PiFlixCreamLogo,
        textPrimary = ObsidianTextPrimary,
        textMuted = ObsidianTextMuted,
        textDim = ObsidianTextDim,
        defaultGlow = DefaultGlowDominantDark,
        splashBg = SplashCreamBg,
        splashLogo = SplashMaroonLogo
    )
}

private val DarkExtended = PiFlixExtendedColors(
    isDark = true,
    canvasBg = ObsidianBg,
    backgroundDeep = ObsidianDeep,
    panelSurface = ObsidianPanel,
    cardSurface = ObsidianCard,
    cardElevated = ObsidianCardElevated,
    borderHighlight = ObsidianBorderLight,
    borderShadow = ObsidianBorderDark,
    accentCrimson = PiFlixCrimson,
    accentCopper = PiFlixCopper,
    accentCopperBright = PiFlixCopperBright,
    accentPrimary = PiFlixCopperBright,
    accentGreen = PiFlixEmerald,
    wordmarkTint = PiFlixCreamLogo,
    textPrimary = ObsidianTextPrimary,
    textMuted = ObsidianTextMuted,
    textDim = ObsidianTextDim,
    defaultGlow = DefaultGlowDominantDark,
    splashBg = SplashCreamBg,
    splashLogo = SplashMaroonLogo
)

private val LightExtended = PiFlixExtendedColors(
    isDark = false,
    canvasBg = ClayBg,
    backgroundDeep = ClayBgDeep,
    panelSurface = ClayBg,
    cardSurface = ClayCard,
    cardElevated = ClayElevated,
    borderHighlight = ClayBorderLight,
    borderShadow = ClayBorderDark,
    accentCrimson = ClayCherry,
    accentCopper = ClayCherry,
    accentCopperBright = ClayCherryHover,
    accentPrimary = ClayCherry,
    accentGreen = PiFlixSpotifyGreen,
    wordmarkTint = PiFlixMaroon,
    textPrimary = ClayTextPrimary,
    textMuted = ClayTextMuted,
    textDim = ClayTextDim,
    defaultGlow = DefaultGlowDominantLight,
    splashBg = SplashCreamBg,
    splashLogo = SplashMaroonLogo
)

private val PiFlixDarkScheme = darkColorScheme(
    primary = PiFlixCopper,
    onPrimary = Color.White,
    primaryContainer = PiFlixMaroon,
    onPrimaryContainer = PiFlixCreamLogo,
    secondary = PiFlixCrimson,
    onSecondary = Color.White,
    tertiary = PiFlixEmerald,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianPanel,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = ObsidianTextMuted,
    outline = ObsidianBorderLight,
    error = PiFlixCrimsonBright,
    onError = Color.White
)

private val PiFlixLightScheme = lightColorScheme(
    primary = ClayCherry,
    onPrimary = Color.White,
    primaryContainer = ClayBgDeep,
    onPrimaryContainer = PiFlixMaroon,
    secondary = PiFlixCopper,
    onSecondary = Color.White,
    tertiary = PiFlixSpotifyGreen,
    background = ClayBg,
    onBackground = ClayTextPrimary,
    surface = ClayCard,
    onSurface = ClayTextPrimary,
    surfaceVariant = ClayBgDeep,
    onSurfaceVariant = ClayTextMuted,
    outline = ClayBorderDark,
    error = ClayCherryHover,
    onError = Color.White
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
