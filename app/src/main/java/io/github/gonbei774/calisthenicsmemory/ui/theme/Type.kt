package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R

private fun onest(weight: Int) = Font(
    R.font.onest_variable,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/**
 * Onest (SIL Open Font License), bundled. It covers Latin and Cyrillic; Arabic, Japanese and
 * Chinese text falls back to the system font.
 */
val Onest = FontFamily(onest(400), onest(500), onest(600), onest(700), onest(800))

private fun style(size: Int, line: Int, weight: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = Onest,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.em,
    // A long word (German, Russian) that cannot fit a narrow column at a large font breaks at a
    // syllable with a hyphen, not mid-word without one.
    hyphens = Hyphens.Auto,
)

/** The Material type scale, set in Onest with calm weights: bold only where it leads. */
val Typography = Typography(
    displayLarge = style(56, 64, 700, -0.02),
    displayMedium = style(44, 52, 700, -0.02),
    displaySmall = style(36, 44, 700, -0.01),
    headlineLarge = style(32, 40, 650, -0.01),
    headlineMedium = style(28, 36, 650),
    headlineSmall = style(24, 32, 600),
    titleLarge = style(22, 28, 600),
    titleMedium = style(16, 24, 600, 0.005),
    titleSmall = style(14, 20, 600, 0.005),
    bodyLarge = style(16, 24, 400),
    bodyMedium = style(14, 20, 400),
    bodySmall = style(12, 16, 400, 0.01),
    labelLarge = style(14, 20, 500, 0.01),
    labelMedium = style(12, 16, 500, 0.02),
    labelSmall = style(11, 16, 500, 0.02),
)

/**
 * The one bold element (ADR 0004, decision 5): workout counts and times, heavy and with
 * tabular figures so the digits do not shift as they change.
 */
val WorkoutNumerals = TextStyle(
    fontFamily = Onest,
    fontWeight = FontWeight(800),
    fontSize = 96.sp,
    lineHeight = 104.sp,
    letterSpacing = (-0.03).em,
    fontFeatureSettings = "tnum",
)

/**
 * The number voices (one numeral style per job, one loud number per screen). Weight and tracking
 * come from here, never from a screen. The unit beside a numeral is always titleMedium in
 * onSurfaceVariant, set on the numeral's baseline.
 */
object Numerals {
    /** The workout clock and rep counter: heavy, with tabular digits so they do not shift as they change. */
    val timer = WorkoutNumerals

    /** The one big number of a screen at rest ("18 sets this week"). Proportional: it does not tick. */
    val hero = TextStyle(
        fontFamily = Onest,
        fontWeight = FontWeight(800),
        fontSize = 64.sp,
        lineHeight = 68.sp,
        letterSpacing = (-0.03).em,
    )

    /** A statistic in a tile. */
    val stat = TextStyle(
        fontFamily = Onest,
        fontWeight = FontWeight(700),
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.01).em,
    )

    /** The value between a stepper's buttons; tabular so it does not jump as it changes. */
    val stepper = TextStyle(
        fontFamily = Onest,
        fontWeight = FontWeight(700),
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontFeatureSettings = "tnum",
    )

    /** A number inside a line of text or a row. */
    val inline = TextStyle(
        fontFamily = Onest,
        fontWeight = FontWeight(600),
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )
}
