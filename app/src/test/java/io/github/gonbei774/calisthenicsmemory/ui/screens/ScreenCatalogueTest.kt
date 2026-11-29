package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.MainActivity
import io.github.gonbei774.calisthenicsmemory.Screen
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Each screen of [ScreenCatalogue] at 200 % text on a 360 dp phone, in English, German (long words),
 * Russian (long words, Cyrillic) and Arabic (right to left): no text is cut off, shortened or split.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ScreenCatalogueTest(private val name: String, private val locale: String) {
    private val compose = createComposeRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(MainScreenFixture.state(AppTheme.LIGHT)).around(compose)

    @Test fun `no text is cut off at 200 percent`() {
        RuntimeEnvironment.setQualifiers("$locale-w360dp-h740dp-xhdpi")
        RuntimeEnvironment.setFontScale(2f)
        try {
            val vm = TrainingViewModel(ApplicationProvider.getApplicationContext<Application>())
            val content = ScreenCatalogue.screens.getValue(name)
            compose.setContent { CalisthenicsMemoryTheme { content(vm) } }
            repeat(3) { compose.waitForIdle(); Thread.sleep(300) }
            val found = textFitProblems(compose) + layoutProblems(compose, RuntimeEnvironment.getApplication().resources.displayMetrics.widthPixels) + fabClearanceProblems(compose)
            val known = ScreenCatalogueKnown.matching(name, locale)
            val problems = found.filterNot { problem -> known.any { problem.startsWith(it.start) } }
            assertTrue("$name ($locale):\n" + problems.joinToString("\n"), problems.isEmpty())
            val stale = known.filterNot { entry -> found.any { it.startsWith(entry.start) } }
            assertTrue("$name ($locale) no longer has: ${stale.map { it.start }}. Delete the entry from ScreenCatalogueKnown.", stale.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun cases() = ScreenCatalogue.screens.keys.flatMap { screen -> listOf("en", "de", "ru", "ar", "en-rXA", "ar-rXB").map { arrayOf<Any>(screen, it) } }
    }
}

/** A new screen must be added to [ScreenCatalogue] (or named in its exceptions, with a reason). */
class ScreenCatalogueCoverageTest {
    @Test fun `every screen has a catalogue entry`() {
        val screens = Screen::class.sealedSubclasses.mapNotNull { it.simpleName }.toSet()
        val listed = ScreenCatalogue.screens.keys + ScreenCatalogue.auditedElsewhere.keys
        assertEquals("Screens without a catalogue entry: ${screens - listed}", emptySet<String>(), screens - listed)
        assertEquals("Catalogue entries that are not screens: ${listed - screens}", emptySet<String>(), listed - screens)
    }
}
