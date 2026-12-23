package com.rabitar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Understated, native-feeling Light & Dark Palette
val RabitarLime = Color(0xFFD4F637)
val RabitarLimeSoft = Color(0xFFE7F98B)
val RabitarGreen = Color(0xFF34C759)
val RabitarDark = Color(0xFF141413)
val RabitarBackground = Color(0xFFF7F7F5)
val RabitarSurface = Color(0xFFFFFFFF)
val RabitarSurfaceMuted = Color(0xFFEBEBE8)
val RabitarTextPrimary = Color(0xFF141413)
val RabitarTextSecondary = Color(0xFF5D5F5A)

// Dark Mode Tokens (matches reference video, >=4.5:1 contrast)
val RabitarDarkBg = Color(0xFF151513)
val RabitarDarkSurface = Color(0xFF1E1F1D)
val RabitarDarkSurfaceMuted = Color(0xFF2B2C29)
val RabitarDarkTextPrimary = Color(0xFFF5F5F2)
val RabitarDarkTextSecondary = Color(0xFFA2A49E)

val RabitarFontFamily = FontFamily.SansSerif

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
    outline = Color(0xFFE2E2DE)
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

val RabitarTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = RabitarFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = RabitarFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = RabitarFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = RabitarFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    ),
    labelMedium = TextStyle(
        fontFamily = RabitarFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun RabitarTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) RabitarDarkColors else RabitarLightColors,
        typography = RabitarTypography,
        content = content
    )
}
