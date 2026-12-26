package io.github.gonbei774.calisthenicsmemory.ui.design.color

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.ContrastLevel

/** How long ago a muscle was trained, today first: glacier, light to deep, apart from the heat of sets. */
val RecencyRamp = listOf(Color(0xFFA9E6FF), Color(0xFF59B7D8), Color(0xFF006781))

/**
 * Colours that Material's 45 roles do not cover: the workout phases, medals, borders and the heat ramp
 * (docs/ux.md). Work is ember and rest is glacier, so the phase can be read across a room;
 * the phase name is always written as well. Contrast is measured; the tests
 * in KalContrastTest hold them to it.
 */
@Immutable
data class KalColors(
    val workSurface: Color, val workContent: Color, val workNumeral: Color, val workTrack: Color,
    val restSurface: Color, val restContent: Color, val restNumeral: Color, val restTrack: Color,
    val medal: Color, val medalContainer: Color, val onMedalContainer: Color,
    /**
     * heat1 to heat5, for data only (docs/ux.md). The first steps are below 3:1 on a surface, so an
     * area drawn with them also has a 1 dp [border]. Zero is `surfaceContainerHigh`, never a step of the ramp.
     */
    val heat: List<Color>,
    /** Every boundary that means something, at 3:1 or more; `outlineVariant` is only for dividers. */
    val border: Color,
    /** The 45 degree lines, 1 dp every 6 dp, of "planned but not done" and "no data". */
    val hatch: Color,
    /** How strongly the ring glows behind a running dial: 0 in Light, soft in Dark, softer on AMOLED (docs/ux.md). */
    val bloomPeakAlpha: Float = 0f,
) {
    /** Set stones; a warm-up stone is only its outline. */
    val stoneFill: Color get() = workNumeral
    val stoneWarmUp: Color get() = border

    companion object {
        private const val HATCH_ALPHA = 0.32f
        private fun hatchOf(scheme: ColorScheme) = scheme.onSurfaceVariant.copy(alpha = HATCH_ALPHA)

        val Light = KalColors(
            workSurface = Color(0xFFFFE9E1), workContent = Color(0xFF211A16), workNumeral = Color(0xFFA63B00), workTrack = Color(0xFFFFBFA8),
            restSurface = Color(0xFFDBF1FD), restContent = Color(0xFF211A16), restNumeral = Color(0xFF006781), restTrack = Color(0xFF99DCF7),
            medal = Color(0xFF9D6E00), medalContainer = Color(0xFFFFDEAB), onMedalContainer = Color(0xFF271900),
            heat = listOf(Color(0xFFFFE2D8), Color(0xFFFFBDA4), Color(0xFFFF834E), Color(0xFFDB5717), Color(0xFFA63B00)),
            border = BrandSchemes.light.outline, hatch = hatchOf(BrandSchemes.light),
        )
        val Dark = KalColors(
            workSurface = Color(0xFF3E1100), workContent = Color(0xFFF4E5DE), workNumeral = Color(0xFFFF8C5C), workTrack = Color(0xFF6C2300),
            restSurface = Color(0xFF00232E), restContent = Color(0xFFF4E5DE), restNumeral = Color(0xFF59B7D8), restTrack = Color(0xFF004153),
            medal = Color(0xFFE19F00), medalContainer = Color(0xFF5F4100), onMedalContainer = Color(0xFFFFDEAB),
            heat = listOf(Color(0xFF7F2B00), Color(0xFFA63B00), Color(0xFFD45211), Color(0xFFFE7030), Color(0xFFFFAD8D)),
            border = BrandSchemes.dark.outline, hatch = hatchOf(BrandSchemes.dark),
            bloomPeakAlpha = 0.32f,
        )

        /** The AMOLED theme keeps the phase colours on near-black surfaces so the change still shows on black. */
        val Amoled = Dark.copy(workSurface = Color(0xFF250700), restSurface = Color(0xFF00131B), bloomPeakAlpha = 0.24f)

        /**
         * The roles for [scheme]: the phase, medal and heat colours keep the brand's hues even with wallpaper
         * colours, the border and hatch follow the scheme, and nothing glows at raised contrast.
         */
        fun from(scheme: ColorScheme, dark: Boolean, trueBlack: Boolean, contrast: ContrastLevel): KalColors {
            val brand = when { !dark -> Light; trueBlack -> Amoled; else -> Dark }
            // At High, Light's numerals go a tone deeper to reach 7:1 on their surfaces.
            val deeper = !dark && contrast == ContrastLevel.High
            return brand.copy(
                workNumeral = if (deeper) Color(0xFF7F2B00) else brand.workNumeral,
                restNumeral = if (deeper) Color(0xFF004D61) else brand.restNumeral,
                border = scheme.outline,
                hatch = hatchOf(scheme),
                bloomPeakAlpha = if (contrast == ContrastLevel.Standard) brand.bloomPeakAlpha else 0f,
            )
        }
    }
}

// Fails on purpose: a screen or test outside KalTheme would otherwise be drawn in the wrong colours unnoticed.
val LocalKalColors = staticCompositionLocalOf<KalColors> { error("KalColors not provided: wrap in KalTheme") }
