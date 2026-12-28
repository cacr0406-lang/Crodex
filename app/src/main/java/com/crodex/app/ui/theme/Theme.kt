package com.crodex.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object CrodexColors {
    val Background = Color(0xFF0B0D12)
    val Surface = Color(0xFF12151C)
    val SurfaceVariant = Color(0xFF191D26)
    val SurfaceElevated = Color(0xFF1F2430)
    val Border = Color(0xFF282E3D)
    val Primary = Color(0xFF10A37F)       // OpenAI Emerald
    val PrimaryDim = Color(0xFF0D8265)
    val Secondary = Color(0xFF58A6FF)     // Code Blue
    val AccentPurple = Color(0xFFA371F7)
    val TextPrimary = Color(0xFFF0F3F8)
    val TextSecondary = Color(0xFF9BA3B4)
    val TextMuted = Color(0xFF6B7280)
    val DiffAddBg = Color(0x262EA043)
    val DiffAddText = Color(0xFF56D364)
    val DiffDelBg = Color(0x26F85149)
    val DiffDelText = Color(0xFFFF7B72)
    val Warning = Color(0xFFD29922)
    val Error = Color(0xFFF85149)
}

private val CrodexDarkScheme = darkColorScheme(
    primary = CrodexColors.Primary,
    onPrimary = Color.White,
    secondary = CrodexColors.Secondary,
    onSecondary = Color.White,
    tertiary = CrodexColors.AccentPurple,
    background = CrodexColors.Background,
    onBackground = CrodexColors.TextPrimary,
    surface = CrodexColors.Surface,
    onSurface = CrodexColors.TextPrimary,
    surfaceVariant = CrodexColors.SurfaceVariant,
    onSurfaceVariant = CrodexColors.TextSecondary,
    outline = CrodexColors.Border,
    error = CrodexColors.Error,
    onError = Color.White
)

val CrodexTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        color = CrodexColors.TextPrimary
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        color = CrodexColors.TextPrimary
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = CrodexColors.TextPrimary
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = CrodexColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        color = CrodexColors.TextSecondary
    )
)

@Composable
fun CrodexTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CrodexDarkScheme,
        typography = CrodexTypography,
        content = content
    )
}
