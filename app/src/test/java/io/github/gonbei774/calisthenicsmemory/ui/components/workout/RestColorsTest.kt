package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.gonbei774.calisthenicsmemory.ui.design.color.BrandSchemes
import io.github.gonbei774.calisthenicsmemory.ui.design.color.KalColors
import org.junit.Assert.assertTrue
import org.junit.Test

/** The controls of the rest screen keep their text readable in every theme. */
class RestColorsTest {
    private fun ratio(a: Color, b: Color) = (maxOf(a.luminance(), b.luminance()) + 0.05f) / (minOf(a.luminance(), b.luminance()) + 0.05f)

    @Test fun textOnRestControlsIsReadable() {
        for ((scheme, kal) in listOf(BrandSchemes.light to KalColors.Light, BrandSchemes.dark to KalColors.Dark, BrandSchemes.dark to KalColors.Amoled)) {
            val rest = scheme.forRest(kal)
            val pairs = listOf(
                rest.onPrimary to rest.primary,
                rest.onSecondaryContainer to rest.secondaryContainer,
                rest.onSurface to rest.surfaceContainerHighest,
                rest.onSurfaceVariant to rest.surfaceContainer,
                rest.primary to kal.restSurface,
            )
            for ((text, ground) in pairs) assertTrue("$text on $ground is ${ratio(text, ground)}", ratio(text, ground) >= 4.5f)
        }
    }
}
