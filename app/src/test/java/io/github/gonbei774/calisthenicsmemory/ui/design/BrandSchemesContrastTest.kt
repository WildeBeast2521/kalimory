package io.github.gonbei774.calisthenicsmemory.ui.design

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import io.github.gonbei774.calisthenicsmemory.ui.design.color.BrandSchemes
import io.github.gonbei774.calisthenicsmemory.ui.design.component.progressTrack
import io.github.gonbei774.calisthenicsmemory.ui.theme.contrastRatio
import org.junit.Assert.assertTrue
import org.junit.Test

/** Text on its role colour is at least 4.5:1 in every scheme, at the standard, medium and high contrast levels. */
class BrandSchemesContrastTest {
    private val schemes = mapOf(
        "light" to BrandSchemes.light, "lightMedium" to BrandSchemes.lightMedium, "lightHigh" to BrandSchemes.lightHigh,
        "dark" to BrandSchemes.dark, "darkMedium" to BrandSchemes.darkMedium, "darkHigh" to BrandSchemes.darkHigh,
    )

    private fun pairs(s: ColorScheme): List<Triple<String, Color, Color>> = listOf(
        Triple("onPrimary", s.onPrimary, s.primary),
        Triple("onPrimaryContainer", s.onPrimaryContainer, s.primaryContainer),
        Triple("onSecondaryContainer", s.onSecondaryContainer, s.secondaryContainer),
        Triple("onTertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer),
        Triple("onError", s.onError, s.error),
        Triple("onSurface", s.onSurface, s.surface),
        Triple("onSurfaceVariant", s.onSurfaceVariant, s.surface),
        Triple("onBackground", s.onBackground, s.background),
    )

    @Test fun theProgressFillStandsOutFromItsTrack() {
        val failing = schemes.filterValues { contrastRatio(it.primary, it.progressTrack()) < 3 }.keys
        assertTrue("Below 3:1: $failing", failing.isEmpty())
    }

    @Test fun everyTextPairIsReadable() {
        val failing = schemes.flatMap { (name, scheme) ->
            pairs(scheme).filter { (_, fg, bg) -> contrastRatio(fg, bg) < 4.5 }.map { "$name ${it.first}" }
        }
        assertTrue("Below 4.5:1: $failing", failing.isEmpty())
    }
}
