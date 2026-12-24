package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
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

    @Test fun `it shows the title, the sentence and one button that acts`() {
        var taps = 0
        compose.setContent {
            CalisthenicsMemoryTheme { KalEmptyState("No programs yet", "A program strings exercises.", "New program", { taps++ }) }
        }
        compose.onNodeWithText("No programs yet").assertExists()
        compose.onNodeWithText("A program strings exercises.").assertExists()
        // The stone is decoration: only the button can be tapped.
        assertEquals(1, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().size)
        compose.onNodeWithText("New program").performClick()
        assertEquals(1, taps)
    }

    @Test fun `it fits at 200 percent text`() {
        RuntimeEnvironment.setFontScale(2f)
        try {
            compose.setContent {
                CalisthenicsMemoryTheme {
                    KalEmptyState("No exercises yet", "A longer sentence that has to wrap onto more lines.", "[Åðð ɓöðý ŵéîĝĥţ one two three]", {})
                }
            }
            val problems = textFitProblems(compose) + tapTargetProblems(compose, Density(2f))
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }
}
