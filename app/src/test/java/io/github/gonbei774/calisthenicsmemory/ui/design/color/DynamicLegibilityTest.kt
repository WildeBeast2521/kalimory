package io.github.gonbei774.calisthenicsmemory.ui.design.color

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.ContrastLevel
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.KalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Wallpaper colours are always readable, and never change what work and rest look like (docs/ux.md). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DynamicLegibilityTest {
    @get:Rule val compose = createComposeRule()

    @Test fun `every ordinary scheme is legible`() {
        val schemes = listOf(
            BrandSchemes.light, BrandSchemes.lightMedium, BrandSchemes.lightHigh,
            BrandSchemes.dark, BrandSchemes.darkMedium, BrandSchemes.darkHigh,
            // Material's own, which the bad palettes below are made from.
            lightColorScheme(), darkColorScheme(),
        )
        assertEquals(emptyList<Int>(), schemes.indices.filterNot { schemes[it].isLegible() })
    }

    @Test fun `known bad palettes are put right`() {
        val bad = mapOf(
            "white text on a white accent" to darkColorScheme(primary = Color.White, onPrimary = Color(0xFFF5F5F5)),
            "dark text on a dark container" to lightColorScheme(primaryContainer = Color(0xFF111111), onPrimaryContainer = Color(0xFF222222)),
            "page text lost on the page" to darkColorScheme(surface = Color(0xFF101010), onSurface = Color(0xFF202020)),
            "supporting text lost on a card" to lightColorScheme(surfaceContainerHighest = Color(0xFF777777)),
            "an accent as pale as the page" to lightColorScheme(primary = Color(0xFFF2F2F2), onPrimary = Color.Black),
        )
        for ((name, scheme) in bad) {
            assertFalse(name, scheme.isLegible())
            assertTrue(name, scheme.withReadableColors().isLegible())
        }
    }

    @Test fun `one weak pair does not cost the wallpaper its colours`() {
        val wallpaper = lightColorScheme(primary = Color(0xFF00600F), onTertiary = Color(0xFF888888), tertiary = Color(0xFF999999))
        val shown = wallpaper.withReadableColors()
        assertEquals(wallpaper.primary, shown.primary)
        assertEquals(wallpaper.surface, shown.surface)
        assertNotEquals(wallpaper.onTertiary, shown.onTertiary)
    }

    @Test fun `the theme draws with a legible scheme when wallpaper colours are on`() {
        val shown = mutableListOf<ColorScheme>()
        compose.setContent {
            KalTheme(darkTheme = false, dynamicColor = true) { shown += MaterialTheme.colorScheme }
            KalTheme(darkTheme = true, dynamicColor = true) { shown += MaterialTheme.colorScheme }
        }
        compose.runOnIdle {
            assertTrue(shown.size >= 2)
            assertTrue(shown.all { it.isLegible() })
        }
    }

    @Test fun `wallpaper colours move the border but not the phases, medals or heat`() {
        val green = lightColorScheme(primary = Color(0xFF00600F), outline = Color(0xFF5A7A5A))
        val colors = KalColors.from(green, dark = false, trueBlack = false, ContrastLevel.Standard)
        assertEquals(green.outline, colors.border)
        assertEquals(KalColors.Light, colors.copy(border = KalColors.Light.border, hatch = KalColors.Light.hatch))
    }

    @Test fun `a theme change blends every role`() {
        val roles = ColorScheme::class.java.methods.filter {
            it.name.startsWith("get") && it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType
        }
        assertEquals(48, roles.size)
        val half = BrandSchemes.light.fadeTo(BrandSchemes.dark, 0.5f)
        for (role in roles) {
            val light = role.invoke(BrandSchemes.light)
            if (light != role.invoke(BrandSchemes.dark)) assertNotEquals(role.name, light, role.invoke(half))
        }
    }
}
