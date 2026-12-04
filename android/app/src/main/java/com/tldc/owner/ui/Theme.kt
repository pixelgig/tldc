package com.tldc.owner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Brand {
    val Ocean = Color(0xFF123B58)
    val OceanDeep = Color(0xFF0B2A3E)
    val Persimmon = Color(0xFFC34227)
    val PersimmonSoft = Color(0xFFF7E3DC)
    val Canvas = Color(0xFFF8F6F1)
    val Linen = Color(0xFFF1ECE2)
    val Mist = Color(0xFFEAF4F7)
    val Ink = Color(0xFF152833)
    val Muted = Color(0xFF50616C)
    val Line = Color(0xFFE0DCD2)
    val Success = Color(0xFF2E6B4F)
    val SuccessSoft = Color(0xFFE2F0E7)
    val Amber = Color(0xFF8A5A12)
    val AmberSoft = Color(0xFFF7ECD5)
    val Danger = Color(0xFFA33224)
}

private val Colors = lightColorScheme(
    primary = Brand.Ocean,
    onPrimary = Color.White,
    primaryContainer = Brand.Mist,
    onPrimaryContainer = Brand.OceanDeep,
    secondary = Brand.Persimmon,
    onSecondary = Color.White,
    secondaryContainer = Brand.PersimmonSoft,
    onSecondaryContainer = Brand.Persimmon,
    tertiary = Brand.Success,
    onTertiary = Color.White,
    background = Brand.Canvas,
    onBackground = Brand.Ink,
    surface = Color.White,
    onSurface = Brand.Ink,
    surfaceVariant = Brand.Linen,
    onSurfaceVariant = Brand.Muted,
    outline = Brand.Line,
    outlineVariant = Brand.Line,
    error = Brand.Danger,
    onError = Color.White
)

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 23.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun TldcTheme(content: @Composable () -> Unit) {
    // The register is intentionally a single warm-paper light theme.
    MaterialTheme(colorScheme = Colors, typography = AppTypography, content = content)
}
