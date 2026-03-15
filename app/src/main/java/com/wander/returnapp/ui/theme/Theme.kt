package com.wander.returnapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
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

private val ReturnLightScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFFAA5C2C),
    onPrimary = Color(0xFFFFF8F3),
    secondary = Color(0xFF3C8F84),
    onSecondary = Color(0xFFF8FFFD),
    tertiary = Color(0xFFF0A35A),
    background = Color(0xFFFFF8EE),
    onBackground = Color(0xFF2D221C),
    surface = Color(0xFFFFFCF8),
    onSurface = Color(0xFF2B221C),
    surfaceVariant = Color(0xFFF7E6D0),
    onSurfaceVariant = Color(0xFF5D4A3E),
    outline = Color(0xFFD8BDA3),
)

private val ReturnDarkScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFF5B07A),
    onPrimary = Color(0xFF4D2605),
    secondary = Color(0xFF82D0C5),
    onSecondary = Color(0xFF073730),
    tertiary = Color(0xFFFFC788),
    background = Color(0xFF1A1410),
    onBackground = Color(0xFFF4E5D8),
    surface = Color(0xFF241C16),
    onSurface = Color(0xFFF6E6D8),
    surfaceVariant = Color(0xFF413226),
    onSurfaceVariant = Color(0xFFE8CCB4),
    outline = Color(0xFF8D725E),
)

private val ReturnTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
)

@Composable
fun ReturnTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) ReturnDarkScheme else ReturnLightScheme,
        typography = ReturnTypography,
        content = content,
    )
}
