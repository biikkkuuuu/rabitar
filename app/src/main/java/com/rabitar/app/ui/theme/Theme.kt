package com.rabitar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.rabitar.app.data.repository.JobRepository

// Core Warm Tonal Monochrome Tokens (Hopin Design System)
val RabitarLime = Color(0xFFD4F637)
val RabitarLimeSoft = Color(0xFFE7F98B)
val RabitarGreen = Color(0xFF22C55E)
val RabitarAmber = Color(0xFFF59E0B)

// Light Mode Tokens (Borderless Warm Tonal Layering)
val RabitarDark = Color(0xFF1C1C1A)
val RabitarBackground = Color(0xFFF6F5F0)
val RabitarSurface = Color(0xFFECECE7)
val RabitarSurfaceMuted = Color(0xFFE3E3DC)
val RabitarSegmentedTrackLight = Color(0xFFE4E4DD)
val RabitarActivePillLight = Color(0xFFFFFFFF)
val RabitarLightDivider = Color(0xFFE0E0DA)
val RabitarIconBoxLight = Color(0xFFDFDFD9)
val RabitarTextPrimary = Color(0xFF1A1A18)
val RabitarTextSecondary = Color(0xFF7A7A75)
val RabitarLightSectionHeader = Color(0xFF8E8E89)
val RabitarDestructiveLightBg = Color(0xFFF5E6E6)
val RabitarDestructiveLightFg = Color(0xFFC63D3D)

// Dark Mode Tokens (Warm Charcoal Tonal Layering)
val RabitarDarkBg = Color(0xFF141414)
val RabitarDarkSurface = Color(0xFF1E1E1E)
val RabitarDarkSurfaceMuted = Color(0xFF262626)
val RabitarActivePillDark = Color(0xFF3A3A3A)
val RabitarDarkDivider = Color(0xFF2A2A2A)
val RabitarIconBoxDark = Color(0xFF2A2A2A)
val RabitarDarkTextPrimary = Color(0xFFF5F5F0)
val RabitarDarkTextSecondary = Color(0xFF9A9A95)
val RabitarSectionHeader = Color(0xFF8A8A85)
val RabitarTextMuted = Color(0xFF6E6E6A)
val RabitarDestructiveDarkBg = Color(0xFF331D1D)
val RabitarDestructiveDarkFg = Color(0xFFE56B6B)

object RabitarTokens {
    val iconBoxBg: Color
        @Composable get() = if (JobRepository.isDarkMode) RabitarIconBoxDark else RabitarIconBoxLight
    val segmentedTrackBg: Color
        @Composable get() = if (JobRepository.isDarkMode) RabitarDarkSurfaceMuted else RabitarSegmentedTrackLight
    val segmentedActivePillBg: Color
        @Composable get() = if (JobRepository.isDarkMode) RabitarActivePillDark else RabitarActivePillLight
    val sectionHeaderColor: Color
        @Composable get() = if (JobRepository.isDarkMode) RabitarSectionHeader else RabitarLightSectionHeader
    val destructiveBg: Color
        @Composable get() = if (JobRepository.isDarkMode) RabitarDestructiveDarkBg else RabitarDestructiveLightBg
    val destructiveFg: Color
        @Composable get() = if (JobRepository.isDarkMode) RabitarDestructiveDarkFg else RabitarDestructiveLightFg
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
    primary = Color(0xFFF2F2ED),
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
    MaterialTheme(
        colorScheme = if (darkTheme) RabitarDarkColors else RabitarLightColors,
        typography = RabitarTypography,
        shapes = RabitarShapes,
        content = content
    )
}
