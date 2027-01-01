package com.rabitar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

// Core Warm Tonal Monochrome Tokens (Hopin Design System)
val RabitarLime = Color(0xFFD4F637)
val RabitarLimeSoft = Color(0xFFE7F98B)
val RabitarGreen = Color(0xFF22C55E)
val RabitarAmber = Color(0xFFF59E0B)

// Light Mode Tokens (Borderless Warm Tonal Layering)
val RabitarDark = Color(0xFF141414)
val RabitarBackground = Color(0xFFF5F5F0)
val RabitarSurface = Color(0xFFECECE7)
val RabitarSurfaceMuted = Color(0xFFE0E0D9)
val RabitarSegmentedTrackLight = Color(0xFFE0E0D9)
val RabitarActivePillLight = Color(0xFFFFFFFF)
val RabitarLightDivider = Color(0xFFDADAD2)
val RabitarIconBoxLight = Color(0xFFE0E0D9)
val RabitarTextPrimary = Color(0xFF141414)
val RabitarTextSecondary = Color(0xFF6B6B66)
val RabitarLightSectionHeader = Color(0xFF8E8E89)
val RabitarDestructiveLightBg = Color(0xFFF5E6E6)
val RabitarDestructiveLightFg = Color(0xFFC63D3D)

// Dark Mode Tokens (Warm Charcoal Tonal Layering)
val RabitarDarkBg = Color(0xFF141414)
val RabitarDarkSurface = Color(0xFF1E1E1E)
val RabitarDarkSurfaceMuted = Color(0xFF2A2A2A)
val RabitarActivePillDark = Color(0xFF3A3A3A)
val RabitarDarkDivider = Color(0xFF2A2A2A)
val RabitarIconBoxDark = Color(0xFF2A2A2A)
val RabitarDarkTextPrimary = Color(0xFFF2F2ED)
val RabitarDarkTextSecondary = Color(0xFF9A9A95)
val RabitarSectionHeader = Color(0xFF8A8A85)
val RabitarTextMuted = Color(0xFF6E6E6A)
val RabitarDestructiveDarkBg = Color(0xFF331D1D)
val RabitarDestructiveDarkFg = Color(0xFFE56B6B)

private val LocalRabitarDarkTheme = compositionLocalOf { false }

object RabitarTokens {
    val isDark: Boolean
        @Composable get() = LocalRabitarDarkTheme.current
    val iconBoxBg: Color
        @Composable get() = if (LocalRabitarDarkTheme.current) RabitarIconBoxDark else RabitarIconBoxLight
    val segmentedTrackBg: Color
        @Composable get() = if (LocalRabitarDarkTheme.current) RabitarDarkSurfaceMuted else RabitarSegmentedTrackLight
    val segmentedActivePillBg: Color
        @Composable get() = if (LocalRabitarDarkTheme.current) RabitarActivePillDark else RabitarActivePillLight
    val sectionHeaderColor: Color
        @Composable get() = if (LocalRabitarDarkTheme.current) RabitarSectionHeader else RabitarLightSectionHeader
    val destructiveBg: Color
        @Composable get() = if (LocalRabitarDarkTheme.current) RabitarDestructiveDarkBg else RabitarDestructiveLightBg
    val destructiveFg: Color
        @Composable get() = if (LocalRabitarDarkTheme.current) RabitarDestructiveDarkFg else RabitarDestructiveLightFg
}

private val RabitarLightColors = lightColorScheme(
    primary = RabitarDark,
    onPrimary = Color.White,
    secondary = RabitarLime,
    onSecondary = RabitarDark,
    tertiary = RabitarActivePillLight,
    background = RabitarBackground,
    onBackground = RabitarTextPrimary,
    surface = RabitarSurface,
    onSurface = RabitarTextPrimary,
    surfaceVariant = RabitarSurfaceMuted,
    onSurfaceVariant = RabitarTextSecondary,
    outline = RabitarLightDivider
)

private val RabitarDarkColors = darkColorScheme(
    primary = RabitarDarkTextPrimary,
    onPrimary = RabitarDarkBg,
    secondary = RabitarLime,
    onSecondary = RabitarDarkBg,
    tertiary = RabitarActivePillDark,
    background = RabitarDarkBg,
    onBackground = RabitarDarkTextPrimary,
    surface = RabitarDarkSurface,
    onSurface = RabitarDarkTextPrimary,
    surfaceVariant = RabitarDarkSurfaceMuted,
    onSurfaceVariant = RabitarDarkTextSecondary,
    outline = RabitarDarkDivider
)

@Composable
fun RabitarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalRabitarDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) RabitarDarkColors else RabitarLightColors,
            typography = RabitarTypography,
            shapes = RabitarShapes,
            content = content
        )
    }
}
