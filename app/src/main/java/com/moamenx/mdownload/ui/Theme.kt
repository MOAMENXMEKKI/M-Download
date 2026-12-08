package com.moamenx.mdownload.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The whole palette hangs off one accent. Change [Accent] and the app follows.
 * Light is the default theme; the dark palette is kept for a later switch.
 */
val Accent = Color(0xFFFF5C2B)
val AccentSoft = Color(0x1FFF5C2B)

private val Ink = Color(0xFF14161A)
private val Muted = Color(0xFF6C7280)
private val Paper = Color(0xFFF6F5F2)
private val Card = Color(0xFFFFFFFF)
private val CardAlt = Color(0xFFEDEBE5)
private val Line = Color(0xFFE2DFD8)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = CardAlt,
    onSurfaceVariant = Muted,
    outline = Line,
    error = Color(0xFFC0261B)
)

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color(0xFF1A0E09),
    primaryContainer = Color(0x33FF5C2B),
    onPrimaryContainer = Color(0xFFFFE9E2),
    background = Color(0xFF0C0D10),
    onBackground = Color(0xFFF3F2EF),
    surface = Color(0xFF15171C),
    onSurface = Color(0xFFF3F2EF),
    surfaceVariant = Color(0xFF1E2127),
    onSurfaceVariant = Color(0xFF9BA1AB),
    outline = Color(0xFF2A2E36),
    error = Color(0xFFFF6B5E)
)

private val MDownloadTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.4.sp
    )
)

private val MDownloadShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MDownloadTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = MDownloadTypography,
        shapes = MDownloadShapes,
        content = content
    )
}
