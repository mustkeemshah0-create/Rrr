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
data class StudioExtendedColors(
    val accentCyan: Color,
    val accentCoral: Color,
    val accentAmber: Color,
    val accentViolet: Color,
    val accentMint: Color,
    val trackVideo: Color,
    val trackOverlay: Color,
    val trackText: Color,
    val trackAudio: Color,
    val trackMusic: Color,
    val surfaceGlass: Color,
    val hairlineBorder: Color
)

private val DarkExtended = StudioExtendedColors(
    accentCyan = CineCyan,
    accentCoral = SolarCoral,
    accentAmber = NeonGold,
    accentViolet = StudioViolet,
    accentMint = MintSignal,
    trackVideo = Color(0xFF174961),
    trackOverlay = Color(0xFF472C6B),
    trackText = Color(0xFF633B14),
    trackAudio = Color(0xFF165645),
    trackMusic = Color(0xFF5D223B),
    surfaceGlass = Color(0xCC161B28),
    hairlineBorder = ObsidianBorder
)

private val LightExtended = StudioExtendedColors(
    accentCyan = CineCyanDark,
    accentCoral = SolarCoralDark,
    accentAmber = Color(0xFFC47A00),
    accentViolet = StudioVioletDark,
    accentMint = Color(0xFF0A8F5D),
    trackVideo = Color(0xFFCDEEF8),
    trackOverlay = Color(0xFFE6DCFF),
    trackText = Color(0xFFFFECCE),
    trackAudio = Color(0xFFCBF3E4),
    trackMusic = Color(0xFFFFD8E3),
    surfaceGlass = Color(0xE6FFFFFF),
    hairlineBorder = DaylightBorder
)

val LocalStudioColors = staticCompositionLocalOf { DarkExtended }

private val ProCutDarkScheme = darkColorScheme(
    primary = CineCyan,
    onPrimary = ObsidianBg,
    primaryContainer = CineCyanContainer,
    onPrimaryContainer = Color(0xFFC0F4FF),
    secondary = SolarCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF521725),
    onSecondaryContainer = Color(0xFFFFD9DF),
    tertiary = StudioViolet,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF33205C),
    onTertiaryContainer = Color(0xFFE7DAFF),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1F2536),
    error = CrimsonError,
    onError = Color.White
)

private val ProCutLightScheme = lightColorScheme(
    primary = CineCyanDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCFF4FF),
    onPrimaryContainer = Color(0xFF002630),
    secondary = SolarCoralDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDCE2),
    onSecondaryContainer = Color(0xFF470011),
    tertiary = StudioVioletDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE9DDFF),
    onTertiaryContainer = Color(0xFF22005D),
    background = DaylightBg,
    onBackground = DaylightTextPrimary,
    surface = DaylightSurface,
    onSurface = DaylightTextPrimary,
    surfaceVariant = DaylightSurfaceHigh,
    onSurfaceVariant = DaylightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = DaylightBg,
    surfaceContainer = DaylightSurfaceHigh,
    surfaceContainerHigh = Color(0xFFDCE4F5),
    outline = DaylightBorder,
    outlineVariant = Color(0xFFE2E8F5),
    error = Color(0xFFC62828),
    onError = Color.White
)

val ProCutShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ProCutTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ProCutDarkScheme else ProCutLightScheme
    val extended = if (darkTheme) DarkExtended else LightExtended

    CompositionLocalProvider(LocalStudioColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ProCutTypography,
            shapes = ProCutShapes,
            content = content
        )
    }
}
