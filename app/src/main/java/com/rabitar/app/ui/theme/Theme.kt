package com.rabitar.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rabitar.app.R

// Rabitar Brand Palette (Dribbble + Screenshot Unified)
val RabitarLime = Color(0xFFD4F637)
val RabitarLimeSoft = Color(0xFFE7F98B)
val RabitarDark = Color(0xFF121310)
val RabitarBackground = Color(0xFFF6F6F2)
val RabitarSurface = Color(0xFFFFFFFF)
val RabitarSurfaceMuted = Color(0xFFEBECE7)
val RabitarTextPrimary = Color(0xFF121310)
val RabitarTextSecondary = Color(0xFF6E706B)

// Dark Mode Tokens (from screenshots)
val RabitarDarkBg = Color(0xFF111210)
val RabitarDarkSurface = Color(0xFF1B1C19)
val RabitarDarkSurfaceMuted = Color(0xFF272824)
val RabitarDarkTextPrimary = Color(0xFFF4F5F0)
val RabitarDarkTextSecondary = Color(0xFF9EA09A)

val RabitarFontFamily = FontFamily(
    Font(R.font.jakarta_regular, weight = FontWeight.Normal),
    Font(R.font.jakarta_medium, weight = FontWeight.Medium),
    Font(R.font.jakarta_semibold, weight = FontWeight.SemiBold),
    Font(R.font.jakarta_bold, weight = FontWeight.Bold)
)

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
    outline = Color(0xFFE0E1DC)
)

private val RabitarDarkColors = darkColorScheme(
    primary = RabitarLime,
    onPrimary = RabitarDark,
    secondary = RabitarLime,
    onSecondary = RabitarDark,
    tertiary = Color(0xFF2A2E1A),
    background = RabitarDarkBg,
    onBackground = RabitarDarkTextPrimary,
    surface = RabitarDarkSurface,
    onSurface = RabitarDarkTextPrimary,
    surfaceVariant = RabitarDarkSurfaceMuted,
    onSurfaceVariant = RabitarDarkTextSecondary,
    outline = Color(0xFF2E302B)
)

val RabitarTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = RabitarFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = RabitarFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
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
        lineHeight = 20.sp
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
