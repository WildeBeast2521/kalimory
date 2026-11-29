package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gonbei774.calisthenicsmemory.ui.screens.tapTargetProblems
import io.github.gonbei774.calisthenicsmemory.ui.screens.textFitProblems
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The shared "nothing here yet" message and its optional next step. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class EmptyStateTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `it shows the message and a button that acts`() {
        var taps = 0
        compose.setContent {
            CalisthenicsMemoryTheme {
                EmptyState(text = "No programs yet", actionLabel = "New program", onAction = { taps++ })
            }
        }
        compose.onNodeWithText("No programs yet").assertExists()
        compose.onNodeWithText("New program").performClick()
        assertEquals(1, taps)
    }

    private fun silentGhost(ghost: EmptyGhost) {
        compose.setContent { CalisthenicsMemoryTheme { EmptyState("No programs yet", "New program", onAction = {}, ghost = ghost) } }
        // Only the button is tappable and only the message and button are read: the ghost is decoration.
        assertEquals(1, compose.onAllNodes(androidx.compose.ui.test.hasClickAction()).fetchSemanticsNodes().size)
    }

    @Test fun `the rows ghost is silent for TalkBack`() = silentGhost(EmptyGhost.Rows)
    @Test fun `the rungs ghost is silent for TalkBack`() = silentGhost(EmptyGhost.Rungs)
    @Test fun `the chart ghost is silent for TalkBack`() = silentGhost(EmptyGhost.Chart)

    private fun fitsAtLargeText(ghost: EmptyGhost) {
        RuntimeEnvironment.setFontScale(2f)
        try {
            compose.setContent {
                CalisthenicsMemoryTheme {
                    EmptyState("No exercises yet and a longer sentence that has to wrap", "Add your first exercise", onAction = {}, ghost = ghost)
                }
            }
            val problems = textFitProblems(compose) + tapTargetProblems(compose, androidx.compose.ui.unit.Density(2f))
            assertTrue("$ghost: " + problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    @Test fun `the rows ghost fits at 200 percent text`() = fitsAtLargeText(EmptyGhost.Rows)
    @Test fun `the rungs ghost fits at 200 percent text`() = fitsAtLargeText(EmptyGhost.Rungs)
    @Test fun `the chart ghost fits at 200 percent text`() = fitsAtLargeText(EmptyGhost.Chart)

    @Test fun `a long action label wraps inside its button`() {
        RuntimeEnvironment.setFontScale(2f)
        compose.setContent {
            CalisthenicsMemoryTheme { EmptyState("No body weight yet", "[Åðð ɓöðý ŵéîĝĥţ one two three]", onAction = {}) }
        }
        try {
            val problems = textFitProblems(compose)
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }
}
