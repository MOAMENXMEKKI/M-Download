package com.moamenx.mdownload.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The palettes the app can wear. Every screen reads these tokens, never a fixed colour. */
enum class ThemeChoice(val id: String, val label: String, val blurb: String) {
    SOFT("soft", "Soft depth", "Aurora wash, frosted cards, gradient accent"),
    PAPER("paper", "Paper", "Warm paper, ink text, hairline rules, amber accent"),
    INK("ink", "Ink", "Deep charcoal, high contrast, mint accent"),
    VIOLET("violet", "Violet", "Indigo and purple, bright and playful");

    companion object {
        fun from(value: String?): ThemeChoice = entries.firstOrNull { it.id == value } ?: SOFT
    }
}

/** How a card is drawn in the current theme. */
data class CardStyle(val elevation: Dp, val hairline: Boolean)

/** The four gradient tiles used for task thumbnails and the resolve hero. */
data class KindPalette(val video: Brush, val audio: Brush, val image: Brush, val file: Brush)

val LocalAccentBrush = staticCompositionLocalOf<Brush> {
    Brush.linearGradient(listOf(Color(0xFF7B5CFF), Color(0xFF4E8CFF)))
}
val LocalCardStyle = staticCompositionLocalOf { CardStyle(18.dp, false) }
val LocalAurora = staticCompositionLocalOf<Brush?> { null }
val LocalKindPalette = staticCompositionLocalOf {
    KindPalette(
        video = Brush.linearGradient(listOf(Color(0xFF7B5CFF), Color(0xFF4E8CFF))),
        audio = Brush.linearGradient(listOf(Color(0xFFFF8A6B), Color(0xFFFF5C8A))),
        image = Brush.linearGradient(listOf(Color(0xFF3FD0C9), Color(0xFF4E8CFF))),
        file = Brush.linearGradient(listOf(Color(0xFFB9BECF), Color(0xFF8A8C9B)))
    )
}

// Kept for the parts of the UI that are the same in every theme.
val AccentStart = Color(0xFF7B5CFF)
val AccentEnd = Color(0xFF4E8CFF)
val Accent = AccentStart
val Success = Color(0xFF2FC17B)

private val SoftColors = lightColorScheme(
    primary = AccentStart,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FF),
    onPrimaryContainer = Color(0xFF15151F),
    secondary = AccentEnd,
    background = Color(0xFFF5F6FB),
    onBackground = Color(0xFF15151F),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF15151F),
    surfaceVariant = Color(0xFFF1F2F8),
    onSurfaceVariant = Color(0xFF8A8C9B),
    outline = Color(0xFFE7E8F0),
    error = Color(0xFFE2483D)
)

private val PaperColors = lightColorScheme(
    primary = Color(0xFFB45309),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6E7D2),
    onPrimaryContainer = Color(0xFF2A2118),
    secondary = Color(0xFF8A6A3F),
    background = Color(0xFFFAF7F1),
    onBackground = Color(0xFF1B1A17),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF1B1A17),
    surfaceVariant = Color(0xFFF1EBE0),
    onSurfaceVariant = Color(0xFF7C7466),
    outline = Color(0xFFE2D9C9),
    error = Color(0xFFB3261E)
)

private val InkColors = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF06251A),
    primaryContainer = Color(0xFF123A2C),
    onPrimaryContainer = Color(0xFFE7FFF5),
    secondary = Color(0xFF22D3EE),
    background = Color(0xFF0E1013),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF181B20),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF232830),
    onSurfaceVariant = Color(0xFF9AA2AE),
    outline = Color(0xFF2C333D),
    error = Color(0xFFFF6B60)
)

private val VioletColors = lightColorScheme(
    primary = Color(0xFF5B4BFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E2FF),
    onPrimaryContainer = Color(0xFF15142B),
    secondary = Color(0xFF8B5CF6),
    background = Color(0xFFF4F2FE),
    onBackground = Color(0xFF15142B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF15142B),
    surfaceVariant = Color(0xFFEDEAFF),
    onSurfaceVariant = Color(0xFF7A7793),
    outline = Color(0xFFE3DFFA),
    error = Color(0xFFE2483D)
)

private val VioletAurora = Brush.linearGradient(
    colors = listOf(Color(0x66B7A6FF), Color(0x4DC9BDFF), Color(0x33FFD7E8))
)

private val VioletKind = KindPalette(
    video = Brush.linearGradient(listOf(Color(0xFF5B4BFF), Color(0xFF8B5CF6))),
    audio = Brush.linearGradient(listOf(Color(0xFFFF8A6B), Color(0xFFFF5C8A))),
    image = Brush.linearGradient(listOf(Color(0xFF3FD0C9), Color(0xFF4E8CFF))),
    file = Brush.linearGradient(listOf(Color(0xFFB9BECF), Color(0xFF8A8C9B)))
)

private val SoftAurora = Brush.linearGradient(
    colors = listOf(Color(0x66C9BDFF), Color(0x4DBFD9FF), Color(0x33FFD7E8))
)

private val SoftKind = KindPalette(
    video = Brush.linearGradient(listOf(Color(0xFF7B5CFF), Color(0xFF4E8CFF))),
    audio = Brush.linearGradient(listOf(Color(0xFFFF8A6B), Color(0xFFFF5C8A))),
    image = Brush.linearGradient(listOf(Color(0xFF3FD0C9), Color(0xFF4E8CFF))),
    file = Brush.linearGradient(listOf(Color(0xFFB9BECF), Color(0xFF8A8C9B)))
)

private val PaperKind = KindPalette(
    video = Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFD97706))),
    audio = Brush.linearGradient(listOf(Color(0xFFB03A2E), Color(0xFFD9633F))),
    image = Brush.linearGradient(listOf(Color(0xFF2F6F62), Color(0xFF4F9E86))),
    file = Brush.linearGradient(listOf(Color(0xFF9A9284), Color(0xFF6F685C)))
)

private val InkKind = KindPalette(
    video = Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF22D3EE))),
    audio = Brush.linearGradient(listOf(Color(0xFFFB7185), Color(0xFFF59E0B))),
    image = Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFF818CF8))),
    file = Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF475569)))
)

private val SoftTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = (-0.3).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 1.2.sp)
)

private val PaperTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 14.sp, letterSpacing = 1.6.sp)
)

private val InkTypography = Typography(
    displaySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.8).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = (-0.4).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 17.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 1.2.sp)
)

private val SoftShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val PaperShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

private val InkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MDownloadTheme(choice: ThemeChoice = ThemeChoice.SOFT, content: @Composable () -> Unit) {
    val colors = when (choice) {
        ThemeChoice.SOFT -> SoftColors
        ThemeChoice.PAPER -> PaperColors
        ThemeChoice.INK -> InkColors
        ThemeChoice.VIOLET -> VioletColors
    }
    val accent = when (choice) {
        ThemeChoice.SOFT -> Brush.linearGradient(listOf(AccentStart, AccentEnd))
        ThemeChoice.PAPER -> Brush.linearGradient(listOf(Color(0xFFB45309), Color(0xFFD97706)))
        ThemeChoice.INK -> Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF22D3EE)))
        ThemeChoice.VIOLET -> Brush.linearGradient(listOf(Color(0xFF5B4BFF), Color(0xFF8B5CF6)))
    }
    val card = when (choice) {
        ThemeChoice.SOFT -> CardStyle(18.dp, false)
        ThemeChoice.PAPER -> CardStyle(0.dp, true)
        ThemeChoice.INK -> CardStyle(10.dp, false)
        ThemeChoice.VIOLET -> CardStyle(18.dp, false)
    }
    val aurora = when (choice) {
        ThemeChoice.SOFT -> SoftAurora
        ThemeChoice.VIOLET -> VioletAurora
        else -> null
    }
    val kind = when (choice) {
        ThemeChoice.SOFT -> SoftKind
        ThemeChoice.PAPER -> PaperKind
        ThemeChoice.INK -> InkKind
        ThemeChoice.VIOLET -> VioletKind
    }
    val typography = when (choice) {
        ThemeChoice.SOFT -> SoftTypography
        ThemeChoice.PAPER -> PaperTypography
        ThemeChoice.INK -> InkTypography
        ThemeChoice.VIOLET -> SoftTypography
    }
    val shapes = when (choice) {
        ThemeChoice.SOFT -> SoftShapes
        ThemeChoice.PAPER -> PaperShapes
        ThemeChoice.INK -> InkShapes
        ThemeChoice.VIOLET -> SoftShapes
    }

    CompositionLocalProvider(
        LocalAccentBrush provides accent,
        LocalCardStyle provides card,
        LocalAurora provides aurora,
        LocalKindPalette provides kind
    ) {
        MaterialTheme(
            colorScheme = colors,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
