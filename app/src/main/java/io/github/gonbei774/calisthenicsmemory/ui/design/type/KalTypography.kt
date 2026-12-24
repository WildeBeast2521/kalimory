package io.github.gonbei774.calisthenicsmemory.ui.design.type

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R

/**
 * One Roboto Flex instance. Every distinct setting is a separate platform typeface, so the set is
 * fixed here and no axis is ever animated (docs/ux.md).
 */
internal fun flex(weight: Int, width: Float, opsz: Float, grade: Int = 0) = Font(
    R.font.roboto_flex,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.width(width),
        FontVariation.Setting("opsz", opsz),
        FontVariation.grade(grade),
    ),
)

private class Spec(val size: Int, val line: Int, val weight: Int, val width: Float, val tracking: Double, val emphasized: Int)

/** [textGrade] thins styles up to titleLarge; the larger ones stay as drawn. */
private fun Spec.style(emphasizedWeight: Boolean, textGrade: Int): TextStyle {
    val w = if (emphasizedWeight) emphasized else weight
    return TextStyle(
        fontFamily = FontFamily(flex(w, width, size.toFloat(), if (size <= TITLE_LARGE_SP) textGrade else 0)),
        fontWeight = FontWeight(w),
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = tracking.em,
        // Centre the line so Arabic and CJK fallback glyphs are not clipped; hyphenate long words (German, Russian).
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        hyphens = Hyphens.Auto,
        lineBreak = LineBreak.Paragraph,
        // User text such as an exercise name lays out by its own script, not the app's.
        textDirection = TextDirection.Content,
    )
}

private const val TITLE_LARGE_SP = 22

/** Light text on dark looks heavier, so Dark and AMOLED draw it a little thinner at the same width. */
private const val DARK_GRADE = -25

/** The Material 3 scale in Roboto Flex: sizes are Material's, personality comes from weight, width and tracking. */
val KalTypography: Typography = typography(textGrade = 0)
val KalTypographyDark: Typography = typography(DARK_GRADE)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun typography(textGrade: Int): Typography {
    val displayLarge = Spec(57, 64, 720, 88f, -0.020, 860)
    val displayMedium = Spec(45, 52, 720, 88f, -0.015, 860)
    val displaySmall = Spec(36, 44, 700, 90f, -0.010, 840)
    val headlineLarge = Spec(32, 40, 680, 92f, -0.010, 820)
    val headlineMedium = Spec(28, 36, 660, 94f, -0.005, 800)
    val headlineSmall = Spec(24, 32, 640, 96f, 0.0, 780)
    val titleLarge = Spec(TITLE_LARGE_SP, 28, 600, 100f, 0.0, 740)
    val titleMedium = Spec(16, 24, 600, 100f, 0.006, 720)
    val titleSmall = Spec(14, 20, 600, 100f, 0.006, 720)
    val bodyLarge = Spec(16, 24, 400, 100f, 0.010, 520)
    val bodyMedium = Spec(14, 20, 400, 100f, 0.012, 520)
    val bodySmall = Spec(12, 16, 420, 100f, 0.020, 540)
    val labelLarge = Spec(14, 20, 560, 100f, 0.006, 700)
    val labelMedium = Spec(12, 16, 560, 100f, 0.030, 700)
    val labelSmall = Spec(11, 16, 560, 100f, 0.035, 700)
    return Typography(
        displayLarge = displayLarge.style(false, textGrade), displayMedium = displayMedium.style(false, textGrade), displaySmall = displaySmall.style(false, textGrade),
        headlineLarge = headlineLarge.style(false, textGrade), headlineMedium = headlineMedium.style(false, textGrade), headlineSmall = headlineSmall.style(false, textGrade),
        titleLarge = titleLarge.style(false, textGrade), titleMedium = titleMedium.style(false, textGrade), titleSmall = titleSmall.style(false, textGrade),
        bodyLarge = bodyLarge.style(false, textGrade), bodyMedium = bodyMedium.style(false, textGrade), bodySmall = bodySmall.style(false, textGrade),
        labelLarge = labelLarge.style(false, textGrade), labelMedium = labelMedium.style(false, textGrade), labelSmall = labelSmall.style(false, textGrade),
        displayLargeEmphasized = displayLarge.style(true, textGrade), displayMediumEmphasized = displayMedium.style(true, textGrade), displaySmallEmphasized = displaySmall.style(true, textGrade),
        headlineLargeEmphasized = headlineLarge.style(true, textGrade), headlineMediumEmphasized = headlineMedium.style(true, textGrade), headlineSmallEmphasized = headlineSmall.style(true, textGrade),
        titleLargeEmphasized = titleLarge.style(true, textGrade), titleMediumEmphasized = titleMedium.style(true, textGrade), titleSmallEmphasized = titleSmall.style(true, textGrade),
        bodyLargeEmphasized = bodyLarge.style(true, textGrade), bodyMediumEmphasized = bodyMedium.style(true, textGrade), bodySmallEmphasized = bodySmall.style(true, textGrade),
        labelLargeEmphasized = labelLarge.style(true, textGrade), labelMediumEmphasized = labelMedium.style(true, textGrade), labelSmallEmphasized = labelSmall.style(true, textGrade),
    )
}

/**
 * Workout numerals: a role family apart from the Material styles, because these must not
 * reflow with the user's font size. Sizes are fixed in sp here on purpose; hero and large numerals
 * ignore the font scale and are fitted with autoSize, the smaller ones are capped at 1.5x.
 */
object KalType {
    private fun numeral(size: TextUnit, weight: Int, width: Float, opsz: Float, tracking: Double) = TextStyle(
        fontFamily = FontFamily(flex(weight, width, opsz)),
        fontWeight = FontWeight(weight),
        fontSize = size,
        letterSpacing = tracking.em,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
    )

    val numeralHero = numeral(160.sp, 760, 44f, 144f, 0.02)
    /** The 860 instance a counted rep flashes to; a discrete instance, never a per-frame axis animation. */
    val numeralHeroPunch = numeral(160.sp, 860, 44f, 144f, 0.02)
    val numeralLarge = numeral(96.sp, 760, 56f, 96f, 0.01)
    val numeralMedium = numeral(57.sp, 720, 70f, 57f, 0.0)
    val numeralStepper = numeral(32.sp, 680, 80f, 32f, 0.0)
}
