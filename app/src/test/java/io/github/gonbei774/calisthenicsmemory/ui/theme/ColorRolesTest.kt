package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Every role of the app's palettes is set on purpose. A role left unset falls back to Material's
 * baseline (purple), which leaks into Expressive components. Beanbook found the same and added a
 * test; this one reads every role through reflection so a role added by a Material update is covered.
 */
class ColorRolesTest {
    private fun roles(scheme: ColorScheme): Map<String, Long> =
        ColorScheme::class.java.declaredMethods
            .filter { it.name.startsWith("get") && it.parameterCount == 0 && it.returnType == java.lang.Long.TYPE }
            .associate { it.name.removePrefix("get").substringBefore('-') to (it.invoke(scheme) as Long) }

    /** Roles where our colour is legitimately the baseline's (white on-colours, black scrim). */
    private val sameAsBaseline = setOf("OnPrimary", "OnSecondary", "OnTertiary", "OnError", "Scrim", "SurfaceContainerLowest")

    private fun leaks(ours: ColorScheme, baseline: ColorScheme): List<String> {
        val base = roles(baseline)
        return roles(ours).filter { (name, value) -> base[name] == value && name !in sameAsBaseline }.keys.toList()
    }

    @Test fun `the reflection sees the colour roles`() {
        assertTrue("Found ${roles(CalmPalette.light).size} roles", roles(CalmPalette.light).size >= 45)
    }

    @Test fun `no light role is Material's baseline`() = assertEquals(emptyList<String>(), leaks(CalmPalette.light, lightColorScheme()))

    @Test fun `no dark role is Material's baseline`() = assertEquals(emptyList<String>(), leaks(CalmPalette.dark, darkColorScheme()))

    @Test fun `AMOLED hairlines reach 3 to 1 on black`() {
        val amoled = CalmPalette.dark.trueBlack()
        assertTrue(contrastRatio(amoled.outlineVariant, Color.Black) >= 3.0)
    }
}
