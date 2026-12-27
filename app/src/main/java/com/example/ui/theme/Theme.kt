package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import com.example.applogger.ThemeMode

@Immutable
data class TelemetryColors(
    val opened: Color,
    val openedContainer: Color,
    val closed: Color,
    val closedContainer: Color,
    val screen: Color,
    val screenContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val terminalSurface: Color,
    val terminalBorder: Color,
    val chartPalette: List<Color>,
    val isDark: Boolean
)

private val DarkTelemetryColors = TelemetryColors(
    opened = EmeraldBright,
    openedContainer = EmeraldDarkContainer,
    closed = SlateBright,
    closedContainer = SlateDarkContainer,
    screen = AmberBright,
    screenContainer = AmberDarkContainer,
    danger = CoralBright,
    dangerContainer = CoralDarkContainer,
    terminalSurface = Color(0xFF080C10),
    terminalBorder = ObsidianOutline,
    chartPalette = listOf(TealBright, SkyBright, EmeraldBright, AmberBright, VioletBright, SlateBright),
    isDark = true
)

private val LightTelemetryColors = TelemetryColors(
    opened = EmeraldLight,
    openedContainer = EmeraldLightContainer,
    closed = SlateLight,
    closedContainer = SlateLightContainer,
    screen = AmberLight,
    screenContainer = AmberLightContainer,
    danger = CoralLight,
    dangerContainer = CoralLightContainer,
    terminalSurface = Color(0xFF101824),
    terminalBorder = Color(0xFF263345),
    chartPalette = listOf(TealPrimaryLight, SkyLight, EmeraldLight, AmberLight, VioletLight, SlateLight),
    isDark = false
)

val LocalTelemetryColors = staticCompositionLocalOf { DarkTelemetryColors }

private val DarkColorScheme = darkColorScheme(
    primary = TealBright,
    onPrimary = ObsidianBg,
    primaryContainer = TealDeepContainer,
    onPrimaryContainer = TealOnDeepContainer,
    secondary = SkyBright,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = ObsidianTextPrimary,
    tertiary = AmberBright,
    onTertiary = ObsidianBg,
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
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = CoralBright,
    errorContainer = CoralDarkContainer
)

private val LightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = PaperSurface,
    primaryContainer = TealLightContainer,
    onPrimaryContainer = TealOnLightContainer,
    secondary = SkyLight,
    onSecondary = PaperSurface,
    secondaryContainer = PaperSurfaceHigh,
    onSecondaryContainer = PaperTextPrimary,
    tertiary = AmberLight,
    onTertiary = PaperSurface,
    background = PaperBg,
    onBackground = PaperTextPrimary,
    surface = PaperSurface,
    onSurface = PaperTextPrimary,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = PaperTextSecondary,
    surfaceContainerLowest = PaperSurface,
    surfaceContainerLow = PaperSurface,
    surfaceContainer = PaperSurfaceHigh,
    surfaceContainerHigh = PaperSurfaceHighest,
    outline = PaperOutline,
    outlineVariant = PaperOutlineSubtle,
    error = CoralLight,
    errorContainer = CoralLightContainer
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AppLoggerTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val telemetryColors = if (useDark) DarkTelemetryColors else LightTelemetryColors

    CompositionLocalProvider(LocalTelemetryColors provides telemetryColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
