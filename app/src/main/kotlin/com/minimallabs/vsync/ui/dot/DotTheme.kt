package com.minimallabs.vsync.ui.dot

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.minimallabs.vsync.R
import com.minimallabs.vsync.ui.StatusColors

/**
 * The "Dot" interface style: monochrome, true black, one rare red, dot-matrix display type.
 * Inspired by dot-matrix and instrument-panel design; it uses no one else's fonts or marks.
 * Fonts: Doto, Geist and Geist Mono (SIL Open Font License; see assets/licenses).
 */

// ------------------------------------------------------------------ fonts

/** Round-dot display face. Static instances (variable fonts need API 26; minSdk is 24). */
val DotoBlack = FontFamily(Font(R.font.doto_black, FontWeight.W900))
val DotoBold = FontFamily(Font(R.font.doto_bold, FontWeight.W700))
val Geist = FontFamily(
    Font(R.font.geist_regular, FontWeight.W400),
    Font(R.font.geist_medium, FontWeight.W500),
)
val GeistMono = FontFamily(
    Font(R.font.geist_mono_regular, FontWeight.W400),
    Font(R.font.geist_mono_medium, FontWeight.W500),
)
val RobotoMono = FontFamily(
    Font(R.font.roboto_mono_regular, FontWeight.W400),
    Font(R.font.roboto_mono_medium, FontWeight.W500),
)
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.W400),
    Font(R.font.jetbrains_mono_medium, FontWeight.W500),
)

/**
 * The text face of the Dot style. "geist" keeps a proportional body with mono labels; the others set
 * everything that is not a dot-face numeral in one monospaced face.
 */
object DotFont {
    var choice by mutableStateOf("geist")
    val mono get() = choice != "geist"
    val body: FontFamily get() = when (choice) {
        "roboto" -> RobotoMono; "jetbrains" -> JetBrainsMono; else -> Geist
    }
    val label: FontFamily get() = when (choice) {
        "roboto" -> RobotoMono; "jetbrains" -> JetBrainsMono; else -> GeistMono
    }
}

// ------------------------------------------------------------------ colour

/** Red is the single accent. Use it for "needs attention" and nothing else. */
val DotRed = Color(0xFFD71921)

data class DotColors(
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val outline: Color,
    val outlineStrong: Color,
    val text: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val dark: Boolean,
) {
    /** The strongest fill: white on black, black on white. Used for the selected state and the hero card. */
    val invert: Color get() = text
    val onInvert: Color get() = bg
}

val DotDark = DotColors(
    bg = Color(0xFF000000), surface = Color(0xFF0F0F10), surfaceHigh = Color(0xFF1A1A1C),
    outline = Color(0xFF2C2C2E), outlineStrong = Color(0xFF48484A),
    text = Color(0xFFFFFFFF), textSecondary = Color(0xFF9A9AA0), textTertiary = Color(0xFF6A6A70),
    accent = DotRed, dark = true,
)

val DotLight = DotColors(
    bg = Color(0xFFF2F2F2), surface = Color(0xFFFFFFFF), surfaceHigh = Color(0xFFE8E8E8),
    outline = Color(0xFFE0E1E4), outlineStrong = Color(0xFFC4C6CA),
    text = Color(0xFF000000), textSecondary = Color(0xFF585A5A), textTertiary = Color(0xFF8A8C8C),
    accent = DotRed, dark = false,
)

val LocalDot = staticCompositionLocalOf { DotDark }

/**
 * The attendance signal colours. Dot is monochrome everywhere else, so these are the only extra hues and are
 * used only for the safe / edge / below-75 standing: green is safe, amber is on the edge, red ([DotRed]) is below.
 */
val DotColors.safe: Color get() = if (dark) Color(0xFF3DDC84) else Color(0xFF0E9F55)
val DotColors.edge: Color get() = if (dark) Color(0xFFFF8A1F) else Color(0xFFD9620A)
val DotColors.below: Color get() = accent

/**
 * The "lit" state (selected tab, primary button, the card that is live). A big white fill on black glares, so in
 * dark mode it is a raised graphite surface with a bright hairline and white ink; light mode keeps black with white ink.
 * Small accents (a dot, the calendar's today ring) may still use [DotColors.invert].
 */
val DotColors.lit: Color get() = if (dark) Color(0xFF242427) else text
val DotColors.onLit: Color get() = if (dark) text else bg
val DotColors.litEdge: Color get() = if (dark) text.copy(alpha = 0.78f) else text

fun dotColors(dark: Boolean) = if (dark) DotDark else DotLight

/** Material scheme for the pages not redesigned yet: they pick up the monochrome look automatically. */
fun dotColorScheme(dark: Boolean): ColorScheme {
    val c = dotColors(dark)
    return if (dark) darkColorScheme(
        primary = c.text, onPrimary = c.bg,
        primaryContainer = c.surfaceHigh, onPrimaryContainer = c.text,
        secondary = Color(0xFFD0D0D4), onSecondary = c.bg,
        secondaryContainer = c.surfaceHigh, onSecondaryContainer = c.text,
        tertiary = Color(0xFFB4B4B9), onTertiary = c.bg,
        tertiaryContainer = Color(0xFF232325), onTertiaryContainer = c.text,
        error = DotRed, onError = Color.White,
        errorContainer = Color(0xFF2A0C0E), onErrorContainer = Color(0xFFFFB3B5),
        background = c.bg, onBackground = c.text,
        surface = c.bg, onSurface = c.text,
        surfaceVariant = c.surfaceHigh, onSurfaceVariant = c.textSecondary,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF0A0A0B),
        surfaceContainer = c.surface, surfaceContainerHigh = c.surfaceHigh, surfaceContainerHighest = Color(0xFF232325),
        outline = c.outlineStrong, outlineVariant = c.outline,
        inverseSurface = c.text, inverseOnSurface = c.bg, inversePrimary = c.bg,
    ) else lightColorScheme(
        primary = c.text, onPrimary = Color.White,
        primaryContainer = c.surfaceHigh, onPrimaryContainer = c.text,
        secondary = Color(0xFF3A3C3C), onSecondary = Color.White,
        secondaryContainer = c.surfaceHigh, onSecondaryContainer = c.text,
        tertiary = Color(0xFF585A5A), onTertiary = Color.White,
        tertiaryContainer = Color(0xFFDCDDDF), onTertiaryContainer = c.text,
        error = DotRed, onError = Color.White,
        errorContainer = Color(0xFFFFE2E3), onErrorContainer = Color(0xFF5A0B0F),
        background = c.bg, onBackground = c.text,
        surface = c.bg, onSurface = c.text,
        surfaceVariant = c.surfaceHigh, onSurfaceVariant = c.textSecondary,
        surfaceTint = Color.Transparent,
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFAFAFA),
        surfaceContainer = c.surface, surfaceContainerHigh = c.surfaceHigh, surfaceContainerHighest = Color(0xFFDEDEDF),
        outline = c.outlineStrong, outlineVariant = c.outline,
        inverseSurface = c.text, inverseOnSurface = c.bg, inversePrimary = c.bg,
    )
}

/** Status colours without the traffic light: white is fine, grey is the edge, red needs attention. */
fun dotStatus(dark: Boolean): StatusColors {
    val c = dotColors(dark)
    return StatusColors(
        success = c.text, successContainer = c.surfaceHigh,
        warning = c.textSecondary, warningContainer = c.surfaceHigh,
        danger = DotRed, dangerContainer = if (dark) Color(0xFF2A0C0E) else Color(0xFFFFE2E3),
        neutral = c.textSecondary, neutralContainer = c.surfaceHigh,
    )
}

// ------------------------------------------------------------------ type

private fun t(family: FontFamily, size: Int, line: Int, weight: Int = 400, track: Double = 0.0) = TextStyle(
    fontFamily = family, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp, letterSpacing = track.sp,
    fontSynthesis = FontSynthesis.None,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/**
 * The roles of the Dot style. The dot face is only for big numerals and screen titles (28 sp and up);
 * labels are mono, always upper case (call `.uppercase()` on the text); everything readable is Geist.
 */
object DotType {
    val hero = t(DotoBlack, 96, 96, 900)
    val statLarge = t(DotoBlack, 64, 68, 900)
    val stat = t(DotoBlack, 44, 48, 900)
    /** Clear numerals for values that must be read exactly (CGPA, credits, marks, fees, attendance): the body face, not the dot face. */
    val figure get() = t(DotFont.body, 44, 48, 500, -1.0)
    val figureLarge get() = t(DotFont.body, 64, 68, 500, -2.0)
    val title = t(DotoBold, 32, 36, 700)
    val cardTitle get() = if (DotFont.mono) t(DotFont.body, 18, 24, 500) else t(DotFont.body, 20, 26, 500)
    val body get() = if (DotFont.mono) t(DotFont.body, 15, 22, 400) else t(DotFont.body, 16, 22, 400)
    val bodySmall get() = if (DotFont.mono) t(DotFont.body, 12, 18, 400) else t(DotFont.body, 14, 20, 400, 0.1)
    val label get() = t(DotFont.label, 12, 16, 500, 1.2)
    val labelSmall get() = t(DotFont.label, 11, 14, 400, 1.0)
    val data get() = t(DotFont.label, 14, 20, 400)
}

/** Material slots for the pages not redesigned yet: Geist everywhere, no dot face (it would overflow there). */
fun dotTypography() = Typography(
    displayLarge = t(DotFont.body, 57, 64, 500, -0.6),
    displayMedium = t(DotFont.body, 45, 52, 500, -0.5),
    displaySmall = t(DotFont.body, 36, 42, 500, -0.4),
    headlineLarge = t(DotFont.body, 28, 34, 500, -0.3),
    headlineMedium = t(DotFont.body, 24, 30, 500, -0.2),
    headlineSmall = t(DotFont.body, 21, 27, 500, -0.1),
    titleLarge = t(DotFont.body, 21, 27, 500),
    titleMedium = t(DotFont.body, 16, 22, 500, 0.1),
    titleSmall = t(DotFont.body, 14, 20, 500, 0.1),
    bodyLarge = t(DotFont.body, 16, 23, 400, 0.1),
    bodyMedium = t(DotFont.body, 13, 18, 400, 0.15),
    bodySmall = t(DotFont.body, 11, 15, 400, 0.2),
    labelLarge = t(DotFont.body, if (DotFont.mono) 12 else 14, 20, 500, 0.1),
    labelMedium = t(DotFont.body, 12, 16, 500, 0.3),
    labelSmall = t(DotFont.body, 11, 16, 500, 0.4),
)
