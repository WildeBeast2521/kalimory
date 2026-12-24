package io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.Density
import io.github.gonbei774.calisthenicsmemory.data.ReleaseTour
import io.github.gonbei774.calisthenicsmemory.ui.screens.tapTargetProblems
import io.github.gonbei774.calisthenicsmemory.ui.screens.textFitProblems
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every tour page at 200 % text on a 360 dp phone: no text cut off or shortened, and every control a full touch target. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ReleaseTourLargeTextTest(private val id: String) {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the page fits at 200 percent text`() {
        val entry = ReleaseTour.entries.single { it.id == id }
        RuntimeEnvironment.setFontScale(2f)
        try {
            var density: Density? = null
            compose.setContent {
                CalisthenicsMemoryTheme { density = LocalDensity.current; ReleaseTourScreen(listOf(entry), {}, {}, animate = false) }
            }
            compose.waitForIdle()
            val problems = textFitProblems(compose) + tapTargetProblems(compose, density!!)
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun pages() = ReleaseTour.entries.map { arrayOf<Any>(it.id) }
    }
}
