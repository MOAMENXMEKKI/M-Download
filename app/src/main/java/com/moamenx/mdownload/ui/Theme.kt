package com.moamenx.mdownload.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Soft depth palette. Light is the default; the dark set is kept for a later switch.
 * The accent lives in [AccentStart] and [AccentEnd] so a colour change is two lines.
 */
val AccentStart = Color(0xFF7B5CFF)
val AccentEnd = Color(0xFF4E8CFF)
val Accent = AccentStart
val Success = Color(0xFF2FC17B)

private val Ink = Color(0xFF15151F)
private val InkSoft = Color(0xFF8A8C9B)
private val Base = Color(0xFFF5F6FB)
private val CardWhite = Color(0xFFFFFFFF)
private val FieldGrey = Color(0xFFF1F2F8)
private val Hairline = Color(0xFFE7E8F0)

private val LightColors = lightColorScheme(
    primary = AccentStart,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FF),
    onPrimaryContainer = Ink,
    secondary = AccentEnd,
    background = Base,
    onBackground = Ink,
    surface = CardWhite,
    onSurface = Ink,
    surfaceVariant = FieldGrey,
    onSurfaceVariant = InkSoft,
    outline = Hairline,
    error = Color(0xFFE2483D)
)

private val DarkColors = darkColorScheme(
    primary = AccentStart,
    onPrimary = Color.White,
    primaryContainer = Color(0x337B5CFF),
    onPrimaryContainer = Color(0xFFEDEAFF),
    background = Color(0xFF0D0E13),
    onBackground = Color(0xFFF2F2F6),
    surface = Color(0xFF171922),
    onSurface = Color(0xFFF2F2F6),
    surfaceVariant = Color(0xFF20232E),
    onSurfaceVariant = Color(0xFF9CA0AF),
    outline = Color(0xFF2A2E3A),
    error = Color(0xFFFF6B60)
)

/** The soft aurora wash behind the home screen. */
fun auroraBrush(): Brush = Brush.linearGradient(
    colors = listOf(
        Color(0x66C9BDFF),
        Color(0x4DBFD9FF),
        Color(0x33FFD7E8)
    )
)

val AccentBrush: Brush
    get() = Brush.linearGradient(colors = listOf(AccentStart, AccentEnd))

private val MDownloadTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp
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
        fontSize = 12.5.sp,
        lineHeight = 17.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.2.sp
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
