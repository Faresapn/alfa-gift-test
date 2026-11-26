package com.andro.androiddeveloperatalfagift.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.andro.androiddeveloperatalfagift.R

/*
 * Direction and reasons live in DESIGN.md at the repo root.
 * Dark warm ground so poster art carries the colour; one tungsten accent.
 */
object Palette {
    val Ink = Color(0xFF0E0D0B)
    val InkRaised = Color(0xFF181613)
    val InkHigh = Color(0xFF24211C)
    val Hairline = Color(0xFF35312A)
    val Paper = Color(0xFFEFE7D8)
    val PaperMuted = Color(0xFFA59C8C)

    /** Faintest text colour; 5.4:1 on Ink, 5.0:1 on InkRaised (WCAG AA). */
    val PaperFaint = Color(0xFF8E8678)
    val Tungsten = Color(0xFFE9A23B)
    val Signal = Color(0xFFE2614E)
}

/*
 * Literata: Google's reading typeface for Play Books, variable with an optical-size axis,
 * so large titles get the display cut and small card titles get the text cut.
 */
@OptIn(ExperimentalTextApi::class)
private fun literata(weight: Int, opticalSize: Float, italic: Boolean = false) = Font(
    resId = if (italic) R.font.literata_italic else R.font.literata,
    weight = FontWeight(weight),
    style = if (italic) FontStyle.Italic else FontStyle.Normal,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.Setting("opsz", opticalSize),
    ),
)

val SerifDisplay = FontFamily(literata(500, 60f), literata(400, 60f, italic = true))
val SerifText = FontFamily(literata(500, 16f))

/* Plus Jakarta Sans: by Tokotype, an Indonesian foundry, drawn for Jakarta's city identity. */
@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    resId = R.font.jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Sans = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700))

/** Tabular figures so years, ratings and runtimes line up. Replaces a monospace face. */
private const val Figures = "tnum"

private val ProgrammeTypography = Typography(
    displayLarge = TextStyle(fontFamily = SerifDisplay, fontWeight = FontWeight(500), fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = (-0.02).em),
    displaySmall = TextStyle(fontFamily = SerifDisplay, fontWeight = FontWeight(500), fontSize = 30.sp, lineHeight = 36.sp, letterSpacing = (-0.01).em),
    headlineLarge = TextStyle(fontFamily = SerifDisplay, fontWeight = FontWeight(500), fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.01).em),
    headlineMedium = TextStyle(fontFamily = SerifDisplay, fontWeight = FontWeight(500), fontSize = 24.sp, lineHeight = 30.sp, fontFeatureSettings = Figures),
    headlineSmall = TextStyle(fontFamily = SerifDisplay, fontWeight = FontWeight(500), fontSize = 21.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = SerifText, fontWeight = FontWeight(500), fontSize = 16.sp, lineHeight = 21.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp, lineHeight = 26.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontSize = 13.sp, lineHeight = 19.sp),
    // Buttons and controls.
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    // Figures: year, runtime, rating, dates.
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp, fontFeatureSettings = Figures),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = Figures),
)

private val ProgrammeColors = darkColorScheme(
    primary = Palette.Tungsten,
    onPrimary = Palette.Ink,
    secondary = Palette.Paper,
    onSecondary = Palette.Ink,
    background = Palette.Ink,
    onBackground = Palette.Paper,
    surface = Palette.Ink,
    onSurface = Palette.Paper,
    surfaceVariant = Palette.InkRaised,
    onSurfaceVariant = Palette.PaperMuted,
    surfaceContainer = Palette.InkRaised,
    surfaceContainerHigh = Palette.InkHigh,
    outline = Palette.Hairline,
    outlineVariant = Palette.Hairline,
    error = Palette.Signal,
    onError = Palette.Ink,
)

@Composable
fun ProgrammeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ProgrammeColors, typography = ProgrammeTypography, content = content)
}
