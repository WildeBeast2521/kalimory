package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.gonbei774.calisthenicsmemory.MainActivity
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PRIMARY_NAVIGATION_BAR_TAG
import io.github.gonbei774.calisthenicsmemory.ui.screens.MainScreenFixture.STARTUP_TIMEOUT_MS
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What TalkBack and touch need on the four main screens and Settings: every element that can be
 * tapped says what it is (a text, a description or a state) and is at least 48 × 48 dp, and titles
 * and sections are headings TalkBack can jump between, from the real app with the screenshot tests'
 * made-up history.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class MainScreenAccessibilityTest {
    private val compose = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(MainScreenFixture.state(AppTheme.LIGHT)).around(compose)

    @Test fun today() {
        inspect("Today", waitFor = MainScreenFixture.PROGRAM)
        assertHeadings("Today", "Done today")
    }

    @Test fun climb() {
        open("Climb")
        inspect("Climb", waitFor = "Your progressions")
        assertHeadings("Climb")
    }

    @Test fun progress() {
        open("Progress")
        // A day with its set count: only there once history has loaded.
        compose.waitUntil(STARTUP_TIMEOUT_MS) { compose.onAllNodes(hasText("2") and hasText("10")).fetchSemanticsNodes().isNotEmpty() }
        inspect("Progress", waitFor = "Calendar")
        assertHeadings("Progress")
    }

    @Test fun library() {
        open("Library")
        inspect("Library", waitFor = "4")
        assertHeadings("Library")
    }

    @Test fun settings() {
        // Opened from Today's top bar.
        compose.waitUntil(STARTUP_TIMEOUT_MS) { compose.onAllNodes(hasContentDescription("Settings")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasContentDescription("Settings")).performClick()
        inspect("Settings", waitFor = "Settings")
    }

    @Test fun bodyMap() {
        // Opened from the icon in Progress's title row.
        open("Progress")
        compose.waitUntil(STARTUP_TIMEOUT_MS) { compose.onAllNodes(hasContentDescription("Body map")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasContentDescription("Body map")).performClick()
        inspect("Body map", waitFor = "Not on the map")
        assertHeadings("Body map")
    }

    @Test fun weeklyReview() {
        // Opened from the line under Today's week.
        val button = hasText("Weekly review") and hasClickAction()
        compose.waitUntil(STARTUP_TIMEOUT_MS) { compose.onAllNodes(button).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(button).performScrollTo().performClick()
        inspect("Weekly review", waitFor = "This week")
        assertHeadings("Weekly review", "This week", "Sets by movement")
    }

    /** TalkBack users move between headings: the screen's title and each section are marked as one. */
    private fun assertHeadings(vararg titles: String) {
        val missing = titles.filter { compose.onAllNodes(hasText(it) and isHeading()).fetchSemanticsNodes().isEmpty() }
        assertTrue("Not marked as headings: $missing", missing.isEmpty())
    }

    private fun open(tab: String) {
        val item = hasText(tab) and hasAnyAncestor(hasTestTag(PRIMARY_NAVIGATION_BAR_TAG))
        compose.waitUntil(STARTUP_TIMEOUT_MS) { compose.onAllNodes(item).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(item).performClick()
    }

    private fun inspect(screen: String, waitFor: String) {
        compose.waitUntil(STARTUP_TIMEOUT_MS) { compose.onAllNodes(hasText(waitFor)).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
        val problems = tapTargetProblems(compose, compose.density).map { "$screen: $it" }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
