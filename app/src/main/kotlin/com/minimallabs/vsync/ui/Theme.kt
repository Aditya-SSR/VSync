package com.minimallabs.vsync.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.minimallabs.vsync.R
import com.minimallabs.vsync.data.Prefs
import com.minimallabs.vsync.ui.dot.LocalDot
import com.minimallabs.vsync.ui.dot.dotColorScheme
import com.minimallabs.vsync.ui.dot.dotColors
import com.minimallabs.vsync.ui.dot.dotStatus
import com.minimallabs.vsync.ui.dot.dotTypography

// ------------------------------------------------------------------ type

/** Google Sans Flex, the Pixel typeface (OFL). One static file per weight. */
val GoogleSans = FontFamily(
    Font(R.font.google_sans_flex_regular, FontWeight.W400),
    Font(R.font.google_sans_flex_medium, FontWeight.W500),
    Font(R.font.google_sans_flex_semibold, FontWeight.W600),
    Font(R.font.google_sans_flex_bold, FontWeight.W700),
)

/** Older names for the same family (small details used a second face before). */
val Instrument: FontFamily = GoogleSans
val Inter: FontFamily = GoogleSans

private fun s(size: Int, line: Int, weight: Int, track: Double = 0.0) = TextStyle(
    fontFamily = GoogleSans, fontWeight = FontWeight(weight), fontSize = size.sp, lineHeight = line.sp, letterSpacing = track.sp,
)

/**
 * Pixel scale. Sizes match the old scale (the saved text size multiplies them), with heavier
 * display numerals and tighter titles, as on Pixel's own apps.
 */
private fun typography() = Typography(
    displayLarge = s(57, 64, 500, -0.6),
    displayMedium = s(45, 52, 500, -0.5),
    displaySmall = s(36, 42, 500, -0.4),
    headlineLarge = s(28, 34, 500, -0.3),   // page titles
    headlineMedium = s(24, 30, 500, -0.2),
    headlineSmall = s(21, 27, 500, -0.1),   // section headings
    titleLarge = s(21, 27, 500),
    titleMedium = s(16, 22, 500, 0.1),
    titleSmall = s(14, 20, 500, 0.1),
    bodyLarge = s(16, 23, 400, 0.1),
    bodyMedium = s(13, 18, 400, 0.15),
    bodySmall = s(11, 15, 400, 0.2),
    labelLarge = s(14, 20, 500, 0.1),
    labelMedium = s(12, 16, 500, 0.3),
    labelSmall = s(11, 16, 500, 0.4),
)

// ------------------------------------------------------------------ shape

/** Pixel's big soft corners. */
val CardRadius = 28.dp
val InnerRadius = 6.dp
val CardShape = RoundedCornerShape(CardRadius)
val GroupShape = RoundedCornerShape(CardRadius)
val TileShape = RoundedCornerShape(22.dp)

private val PixelShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

// ------------------------------------------------------------------ colour

data class StatusColors(
    val success: Color, val successContainer: Color,
    val warning: Color, val warningContainer: Color,
    val danger: Color, val dangerContainer: Color,
    val neutral: Color, val neutralContainer: Color,
)

// Tonal status colours: readable as text, with matching soft containers.
private val LightStatus = StatusColors(
    Color(0xFF1B6C3A), Color(0xFFBDF2CB), Color(0xFF8A5100), Color(0xFFFFDDB3),
    Color(0xFFBA1A1A), Color(0xFFFFDAD6), Color(0xFF5B5F66), Color(0xFFE2E4EA),
)
private val DarkStatus = StatusColors(
    Color(0xFF7CDB97), Color(0xFF0F3A21), Color(0xFFFFB95F), Color(0xFF4A2C00),
    Color(0xFFFFB4AB), Color(0xFF5E1511), Color(0xFFC4C7CE), Color(0xFF33363C),
)

val LocalStatus = staticCompositionLocalOf { DarkStatus }

/** Tones the Material scheme has no slot for. */
data class Tones(
    val separator: Color,
    val fill: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val heading: Color,
    val glassTint: Color,
    val glassStrongTint: Color,
    val dark: Boolean,
)

val LocalTones = staticCompositionLocalOf {
    Tones(Color.Gray, Color.Gray, Color.Gray, Color.Gray, Color.White, Color.White, Color.White, true)
}

/**
 * Theme choices; the key is the saved `appTheme` value. Mono is listed first. "pixel" (shown as Auto) follows the
 * phone's light/dark setting: Rose in light mode, Cobalt in dark mode.
 */
val AccentThemes: List<Pair<String, String>> = listOf(
    "mono" to "Mono",
    "pixel" to "Auto",
    "cobalt" to "Cobalt",
    "mint" to "Mint",
    "sage" to "Sage",
    "sand" to "Sand",
    "coral" to "Coral",
    "rose" to "Rose",
    "lilac" to "Lilac",
)

/** Seed colour behind each non-wallpaper theme. */
fun seedFor(name: String): Color = when (name) {
    "cobalt" -> Color(0xFF2F6BFF)
    "mint" -> Color(0xFF1FA58A)
    "sage" -> Color(0xFF4F7F5F)
    "sand" -> Color(0xFFB08A3E)
    "coral" -> Color(0xFFE0674F)
    "rose" -> Color(0xFFD6457A)
    "lilac" -> Color(0xFF7B6CD9)
    "mono" -> Color(0xFF5B5F66)
    else -> Color(0xFF3F6FDB) // Pixel blue (the wallpaper fallback)
}

/** How bold the palette is: Vibrant and Expressive for the playful ones, Tonal spot for the calm. */
private fun styleFor(name: String): PaletteStyle = when (name) {
    "cobalt", "mint" -> PaletteStyle.Vibrant
    "coral", "rose", "lilac" -> PaletteStyle.Expressive
    else -> PaletteStyle.TonalSpot
}

/**
 * Cobalt's generated secondary/tertiary drift to violet. Keep the whole palette in the blue family:
 * steel-blue neutrals and a sky-blue accent, so chips, tiles and cards never turn purple.
 */
private fun cobalt(base: ColorScheme, dark: Boolean): ColorScheme = if (dark) base.copy(
    secondary = Color(0xFFB4C6F0), onSecondary = Color(0xFF1B2B4D),
    secondaryContainer = Color(0xFF2B3C63), onSecondaryContainer = Color(0xFFD9E3FF),
    tertiary = Color(0xFF86D0F4), onTertiary = Color(0xFF00344A),
    tertiaryContainer = Color(0xFF0F4A66), onTertiaryContainer = Color(0xFFC6E9FF),
) else base.copy(
    secondary = Color(0xFF4A5C85), onSecondary = Color.White,
    secondaryContainer = Color(0xFFDAE4FB), onSecondaryContainer = Color(0xFF0F1B33),
    tertiary = Color(0xFF2A6C8C), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCBE9FB), onTertiaryContainer = Color(0xFF001E2E),
)

private fun seeded(name: String, dark: Boolean): ColorScheme =
    dynamicColorScheme(seedFor(name), dark, false, style = styleFor(name)).let { if (name == "cobalt") cobalt(it, dark) else it }

/** The three colours a swatch shows for palette [name]: primary, secondary container, tertiary. */
@Composable
fun previewScheme(name: String): ColorScheme {
    val dark = LocalTones.current.dark
    val context = LocalContext.current
    return remember(name, dark) {
        val s = when {
            name == "mono" -> monoScheme(dark)
            name == "pixel" -> seeded(if (dark) "cobalt" else "rose", dark)
            else -> seeded(name, dark)
        }
        s
    }
}

@Composable
fun swatchColors(name: String): Triple<Color, Color, Color> {
    val s = previewScheme(name)
    return Triple(s.primary, s.secondaryContainer, s.tertiary)
}

/** Old saved values ("blue", "sky"...) map to the new default. */
fun normalizeTheme(name: String): String = if (AccentThemes.any { it.first == name }) name else "pixel"

private fun monoScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return if (dark) base.copy(
        primary = Color(0xFFE6E6EA), onPrimary = Color(0xFF111113),
        primaryContainer = Color(0xFF2A2A2F), onPrimaryContainer = Color(0xFFF0F0F3),
        secondary = Color(0xFFC4C4CA), onSecondary = Color(0xFF111113),
        secondaryContainer = Color(0xFF26262B), onSecondaryContainer = Color(0xFFE6E6EA),
        tertiary = Color(0xFFD0D0D6), tertiaryContainer = Color(0xFF303036), onTertiaryContainer = Color(0xFFEAEAEE),
        background = Color(0xFF0E0E10), onBackground = Color(0xFFF2F2F4),
        surface = Color(0xFF0E0E10), onSurface = Color(0xFFF2F2F4),
        surfaceVariant = Color(0xFF232327), onSurfaceVariant = Color(0xFFB8B8BF),
        surfaceContainerLowest = Color(0xFF09090A), surfaceContainerLow = Color(0xFF151518),
        surfaceContainer = Color(0xFF1A1A1E), surfaceContainerHigh = Color(0xFF212126), surfaceContainerHighest = Color(0xFF2A2A2F),
        outline = Color(0xFF76767E), outlineVariant = Color(0xFF34343A),
        surfaceTint = Color.Transparent,
    ) else base.copy(
        primary = Color(0xFF1B1B1F), onPrimary = Color.White,
        primaryContainer = Color(0xFFE4E4E9), onPrimaryContainer = Color(0xFF1B1B1F),
        secondary = Color(0xFF55555C), onSecondary = Color.White,
        secondaryContainer = Color(0xFFE9E9EE), onSecondaryContainer = Color(0xFF1B1B1F),
        tertiary = Color(0xFF45454B), tertiaryContainer = Color(0xFFDEDEE4), onTertiaryContainer = Color(0xFF1B1B1F),
        background = Color(0xFFF6F6F8), onBackground = Color(0xFF1B1B1F),
        surface = Color(0xFFF6F6F8), onSurface = Color(0xFF1B1B1F),
        surfaceVariant = Color(0xFFE6E6EB), onSurfaceVariant = Color(0xFF5B5B63),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainer = Color(0xFFF0F0F3), surfaceContainerHigh = Color(0xFFEAEAEE), surfaceContainerHighest = Color(0xFFE2E2E7),
        outline = Color(0xFF777780), outlineVariant = Color(0xFFDADADF),
        surfaceTint = Color.Transparent,
    )
}

private fun pureBlack(s: ColorScheme) = s.copy(
    background = Color.Black, surface = Color.Black, surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF111113), surfaceContainer = Color(0xFF18181B),
    surfaceContainerHigh = Color(0xFF202024), surfaceContainerHighest = Color(0xFF2A2A2F),
)

@Composable
private fun schemeFor(name: String, dark: Boolean, black: Boolean): ColorScheme {
    val context = LocalContext.current
    return remember(name, dark, black) {
        val base = when {
            name == "mono" -> monoScheme(dark)
            name == "pixel" -> seeded(if (dark) "cobalt" else "rose", dark)
            else -> seeded(name, dark)
        }
        if (dark && black) pureBlack(base) else base
    }
}

private fun tones(s: ColorScheme, dark: Boolean) = Tones(
    separator = s.outlineVariant,
    fill = s.surfaceContainerHigh,
    secondaryLabel = s.onSurfaceVariant,
    tertiaryLabel = s.outline,
    heading = s.onSurface,
    glassTint = s.surfaceContainerHigh,
    glassStrongTint = s.surfaceContainerHigh,
    dark = dark,
)

/** Dark until the student picks Light or Dark. There is no follow-the-system mode. */
@Suppress("UNUSED_PARAMETER")
fun isDark(prefs: Prefs, systemDark: Boolean): Boolean = when {
    prefs.hasUserChosenTheme -> prefs.isDarkModeEnabled
    else -> true
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun VSyncTheme(prefs: Prefs, content: @Composable () -> Unit) {
    val dark = isDark(prefs, isSystemInDarkTheme())
    val density = LocalDensity.current
    val dot = prefs.uiStyle == "dot"
    androidx.compose.runtime.SideEffect { if (com.minimallabs.vsync.ui.dot.DotFont.choice != prefs.dotFont) com.minimallabs.vsync.ui.dot.DotFont.choice = prefs.dotFont }
    val scheme = if (dot) remember(dark) { dotColorScheme(dark) } else schemeFor(normalizeTheme(prefs.appTheme), dark, prefs.pureBlack)
    val t = remember(scheme, dark) { tones(scheme, dark) }
    CompositionLocalProvider(
        LocalStatus provides if (dot) dotStatus(dark) else if (dark) DarkStatus else LightStatus,
        LocalDot provides dotColors(dark),
        LocalTones provides t,
        // The saved text size (default 1.2, as in the Flutter app) replaces the system text scale.
        LocalDensity provides Density(density.density, prefs.fontScale.toFloat()),
    ) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = PixelShapes,
            typography = remember(dot, com.minimallabs.vsync.ui.dot.DotFont.choice) { if (dot) dotTypography() else typography() },
        ) {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = content)
        }
    }
}
