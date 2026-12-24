package io.github.gonbei774.calisthenicsmemory

import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A choice made in Settings shows on the screen that made it, not only after leaving and coming back. */
@RunWith(AndroidJUnit4::class)
class SettingsUpdatesTest {
    @get:Rule(order = 0)
    val welcomeSeen = WelcomeSeenRule()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun text(id: Int, vararg args: Any) = context.getString(id, *args)

    @After
    fun cleanUp() {
        if (!::scenario.isInitialized) return
        // Leave the theme as it was found. "System" also names a contrast choice, further down.
        rule.onAllNodesWithText(text(R.string.theme_system_short))[0].performScrollTo().performClick()
        scenario.close()
    }

    @Test
    fun theChosenThemeIsNamedAtOnce() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitUntil(10_000L) { rule.onAllNodesWithText(text(R.string.nav_climb)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(hasContentDescription(text(R.string.settings))).performClick()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(text(R.string.theme_setting)))
        rule.onNodeWithText(text(R.string.theme_dark)).performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.current_theme, text(R.string.theme_dark))).assertExists()
    }
}
