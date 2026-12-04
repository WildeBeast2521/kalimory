package io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.gonbei774.calisthenicsmemory.data.ReleaseTour
import io.github.gonbei774.calisthenicsmemory.ui.components.SharedComponentScreenshotTest.ScreenshotTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Golden images of every release tour page, still (the pictures at their last frame), in each app
 * theme. After a deliberate change, `./gradlew recordRoborazziDebug` updates them; look at each one.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ReleaseTourScreenshotTest(private val theme: ScreenshotTheme, private val id: String) {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun page() {
        val entry = ReleaseTour.entries.single { it.id == id }
        compose.setContent {
            CalisthenicsMemoryTheme(darkTheme = theme.dark, dynamicColor = false, trueBlack = theme.trueBlack) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    ReleaseTourScreen(listOf(entry), {}, {}, animate = false)
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("src/test/screenshots/ReleaseTour_${id}_${theme.label}.png")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun pages() = ScreenshotTheme.entries.flatMap { theme -> ReleaseTour.entries.map { arrayOf<Any>(theme, it.id) } }
    }
}
