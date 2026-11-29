package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The meanings of colour in training: rest readable everywhere and distinct from done and now, a muscle ramp that rises. */
class TrainingColorsTest {
    private val themes = mapOf(
        "Light" to CalmPalette.light,
        "Dark" to CalmPalette.dark,
        "AMOLED" to CalmPalette.dark.trueBlack(),
    )

    private fun ColorScheme.surfaces() = listOf(
        background, surfaceContainerLowest, surfaceContainerLow, surfaceContainer, surfaceContainerHigh, surfaceContainerHighest,
    )

    @Test fun `rest reaches 4·5 to 1 on every surface`() {
        val low = themes.flatMap { (theme, scheme) ->
            scheme.surfaces().mapNotNull { back ->
                val ratio = contrastRatio(scheme.restTone(), back)
                if (ratio < MIN_TEXT_CONTRAST) "$theme: rest on $back is %.2f:1".format(ratio) else null
            }
        }
        assertTrue(low.joinToString("\n"), low.isEmpty())
    }

    @Test fun `rest is not the secondary stone, nor spruce, nor brass`() {
        for ((theme, scheme) in themes) {
            assertNotEquals("$theme rest = secondary", scheme.secondary, scheme.restTone())
            assertTrue("$theme rest too close to done", distance(scheme.restTone(), scheme.primary) > 0.12f)
            assertTrue("$theme rest too close to now", distance(scheme.restTone(), scheme.tertiary) > 0.12f)
        }
    }

    @Test fun `the muscle ramp rises from the body colour to spruce`() {
        for ((theme, scheme) in themes) {
            val shades = (0..3).map { scheme.muscleShade(it) }
            assertTrue("$theme shades are not distinct", shades.toSet().size == 4)
            val contrasts = shades.map { contrastRatio(it, scheme.background) }
            assertTrue("$theme ramp does not rise: $contrasts", contrasts.zipWithNext().all { (a, b) -> b >= a - 0.05 })
            assertTrue("$theme top shade is spruce", shades[3] == scheme.primary)
        }
    }

    private fun distance(a: Color, b: Color) = kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) + kotlin.math.abs(a.blue - b.blue)
}
