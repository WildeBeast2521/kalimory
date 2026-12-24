package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PRIMARY_NAVIGATION_BAR_TAG
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryRail
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryShell
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The four destinations show on every width: as a bar on phones and as a rail with the Start button on wider windows (docs/ux.md). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PrimaryShellTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show() = compose.setContent {
        CalisthenicsMemoryTheme { PrimaryShell(PrimaryDestination.TODAY, {}, showNavigation = true, startActions = emptyList()) { Text("content") } }
    }

    @Test @Config(sdk = [35], qualifiers = "w360dp-h640dp-xhdpi")
    fun `a phone gets the bar`() {
        show()
        compose.onNodeWithTag(PRIMARY_NAVIGATION_BAR_TAG).assertIsDisplayed()
        compose.onNodeWithText("content").assertIsDisplayed()
    }

    @Test @Config(sdk = [35], qualifiers = "w900dp-h600dp-xhdpi")
    fun `a tablet gets the rail with the four destinations and Start`() {
        show()
        compose.onNodeWithTag(PRIMARY_NAVIGATION_BAR_TAG).assertIsDisplayed()
        PrimaryDestination.entries.forEach { d ->
            compose.onNodeWithText(compose.activity.getString(d.label)).assertIsDisplayed()
        }
        compose.onNodeWithText("content").assertIsDisplayed()
    }

    @Test @Config(sdk = [35], qualifiers = "w1280dp-h800dp-xhdpi")
    fun `a large tablet keeps the four destinations in the expanded rail`() {
        show()
        PrimaryDestination.entries.forEach { d ->
            compose.onNodeWithText(compose.activity.getString(d.label)).assertIsDisplayed()
        }
        compose.onNodeWithText("content").assertIsDisplayed()
    }

    @Test @Config(sdk = [35], qualifiers = "w900dp-h600dp-xhdpi")
    fun `what the content remembers survives the rail leaving and coming back`() {
        var show by mutableStateOf(true)
        var compositions = 0
        compose.setContent {
            CalisthenicsMemoryTheme {
                PrimaryRail(show, PrimaryDestination.TODAY, {}, emptyList()) { Text("run " + remember { ++compositions }) }
            }
        }
        compose.onNodeWithTag(PRIMARY_NAVIGATION_BAR_TAG).assertIsDisplayed()
        show = false
        compose.onNodeWithTag(PRIMARY_NAVIGATION_BAR_TAG).assertDoesNotExist()
        show = true
        compose.onNodeWithText("run 1").assertIsDisplayed()
    }
}
