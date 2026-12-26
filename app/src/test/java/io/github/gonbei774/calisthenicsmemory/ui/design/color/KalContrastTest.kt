package io.github.gonbei774.calisthenicsmemory.ui.design.color

import androidx.compose.ui.graphics.Color
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.ContrastLevel
import io.github.gonbei774.calisthenicsmemory.ui.theme.contrastRatio
import io.github.gonbei774.calisthenicsmemory.ui.theme.trueBlack
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The phase, medal, border and heat colours Material's roles do not cover (docs/ux.md). */
class KalContrastTest {
    @Test fun `text and numerals are readable on their surfaces`() {
        for ((name, c) in listOf("light" to KalColors.Light, "dark" to KalColors.Dark, "amoled" to KalColors.Amoled)) {
            val pairs = mapOf(
                "workContent" to (c.workContent to c.workSurface), "workNumeral" to (c.workNumeral to c.workSurface),
                "restContent" to (c.restContent to c.restSurface), "restNumeral" to (c.restNumeral to c.restSurface),
                "onMedalContainer" to (c.onMedalContainer to c.medalContainer),
            )
            for ((pair, colors) in pairs) check(name, pair, colors, 4.5)
            // The medal itself is a shape, not text.
            check(name, "medal", c.medal to c.workSurface, 3.0)
        }
    }

    @Test fun `at High the numerals reach 7 to 1`() {
        for ((name, s) in mapOf("lightHigh" to BrandSchemes.lightHigh, "darkHigh" to BrandSchemes.darkHigh)) {
            val c = KalColors.from(s, dark = name == "darkHigh", trueBlack = false, ContrastLevel.High)
            check(name, "workNumeral", c.workNumeral to c.workSurface, 7.0)
            check(name, "restNumeral", c.restNumeral to c.restSurface, 7.0)
        }
    }

    @Test fun `borders show on every surface, at every contrast level`() {
        val schemes = mapOf(
            "light" to BrandSchemes.light, "lightMedium" to BrandSchemes.lightMedium, "lightHigh" to BrandSchemes.lightHigh,
            "dark" to BrandSchemes.dark, "darkMedium" to BrandSchemes.darkMedium, "darkHigh" to BrandSchemes.darkHigh,
            "amoled" to BrandSchemes.dark.trueBlack(),
        )
        for ((name, s) in schemes) {
            val border = KalColors.from(s, dark = !name.startsWith("light"), trueBlack = name == "amoled", ContrastLevel.Standard).border
            val surfaces = listOf(s.background, s.surfaceContainerLowest, s.surfaceContainerLow, s.surfaceContainer, s.surfaceContainerHigh, s.surfaceContainerHighest)
            for (surface in surfaces) check(name, "border", border to surface, 3.0)
        }
        for (c in listOf(KalColors.Light, KalColors.Dark, KalColors.Amoled)) {
            check("workout", "border on work", c.border to c.workSurface, 3.0)
            check("workout", "border on rest", c.border to c.restSurface, 3.0)
        }
    }

    @Test fun `the recency steps can be told apart without colour`() {
        RecencyRamp.zipWithNext().forEach { (a, b) -> Assert.assertTrue(contrastRatio(a, b) >= 1.3) }
    }

    @Test fun `the heat steps can be told apart without colour`() {
        for ((name, c) in listOf("light" to KalColors.Light, "dark" to KalColors.Dark)) {
            assertEquals(5, c.heat.size)
            c.heat.zipWithNext().forEachIndexed { i, step -> check(name, "heat${i + 1} to heat${i + 2}", step, 1.3) }
        }
    }

    @Test fun `wallpaper colours gain contrast at Medium and High`() {
        // The brand's standard schemes stand in for a wallpaper's: the same roles at the same tones.
        for ((name, wallpaper) in listOf("light" to BrandSchemes.light, "dark" to BrandSchemes.dark)) {
            assertEquals(wallpaper, wallpaper.withContrast(ContrastLevel.Standard))
            for ((level, ratio) in listOf(ContrastLevel.Medium to 7.0, ContrastLevel.High to 11.0)) {
                val s = wallpaper.withContrast(level)
                val at = "$name $level"
                check(at, "primary", s.primary to s.surfaceContainerHighest, ratio)
                check(at, "onPrimaryContainer", s.onPrimaryContainer to s.primaryContainer, ratio)
                check(at, "onSurfaceVariant", s.onSurfaceVariant to s.surface, ratio)
                check(at, "outline", s.outline to s.surface, 4.5)
                assertTrue("$at is not legible", s.isLegible())
            }
        }
    }

    @Test fun `nothing glows at raised contrast`() {
        fun bloom(level: ContrastLevel) = KalColors.from(BrandSchemes.dark, dark = true, trueBlack = false, level).bloomPeakAlpha
        assertTrue(bloom(ContrastLevel.Standard) > 0f)
        assertEquals(0f, bloom(ContrastLevel.Medium), 0f)
        assertEquals(0f, bloom(ContrastLevel.High), 0f)
    }

    private fun check(theme: String, pair: String, colors: Pair<Color, Color>, atLeast: Double) {
        val ratio = contrastRatio(colors.first, colors.second)
        assertTrue("$theme $pair is $ratio", ratio >= atLeast)
    }
}
