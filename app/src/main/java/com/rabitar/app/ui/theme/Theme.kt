package com.rabitar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Existing Light & Dark Palette (preserved)
val RabitarLime = Color(0xFFD4F637)
val RabitarLimeSoft = Color(0xFFE7F98B)
val RabitarGreen = Color(0xFF34C759)
val RabitarDark = Color(0xFF141413)
val RabitarBackground = Color(0xFFF5F4F0)
val RabitarSurface = Color(0xFFFFFFFF)
val RabitarSurfaceMuted = Color(0xFFECEBE6)
val RabitarTextPrimary = Color(0xFF141413)
val RabitarTextSecondary = Color(0xFF6B6A65)

val RabitarDarkBg = Color(0xFF151513)
val RabitarDarkSurface = Color(0xFF1E1F1D)
val RabitarDarkSurfaceMuted = Color(0xFF2B2C29)
val RabitarDarkTextPrimary = Color(0xFFF5F5F2)
val RabitarDarkTextSecondary = Color(0xFFA2A49E)

private val RabitarLightColors = lightColorScheme(
    primary = RabitarDark,
    onPrimary = Color.White,
    secondary = RabitarLime,
    onSecondary = RabitarDark,
    tertiary = RabitarLimeSoft,
    background = RabitarBackground,
    onBackground = RabitarTextPrimary,
    surface = RabitarSurface,
    onSurface = RabitarTextPrimary,
    surfaceVariant = RabitarSurfaceMuted,
    onSurfaceVariant = RabitarTextSecondary,
    outline = Color(0xFFE5E4DF)
)

private val RabitarDarkColors = darkColorScheme(
    primary = Color(0xFFF2F2EE),
    onPrimary = RabitarDark,
    secondary = RabitarLime,
    onSecondary = RabitarDark,
    tertiary = Color(0xFF26291A),
    background = RabitarDarkBg,
    onBackground = RabitarDarkTextPrimary,
    surface = RabitarDarkSurface,
    onSurface = RabitarDarkTextPrimary,
    surfaceVariant = RabitarDarkSurfaceMuted,
    onSurfaceVariant = RabitarDarkTextSecondary,
    outline = Color(0xFF2E302C)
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
