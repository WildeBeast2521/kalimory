package io.github.gonbei774.calisthenicsmemory.ui.components

import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsOff
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetMarks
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
import org.robolectric.annotation.GraphicsMode

/** The shared warm-up control: never preset, toggles, reads as on, full target. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class SetMarksTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `the warm-up button toggles and reads as on`() {
        val changes = mutableListOf<Boolean>()
        compose.setContent {
            CalisthenicsMemoryTheme {
                var warmUp by remember { mutableStateOf(false) }
                SetMarks(warmUp, onWarmUp = { warmUp = it; changes += it })
            }
        }
        compose.onNodeWithText("Warm-up").assertIsOff().performClick()
        compose.onNodeWithText("Warm-up").assertIsOn().performClick()
        assertEquals(listOf(true, false), changes)
    }

    @Test fun `at 200 percent font the button is a full target and its label fits`() {
        RuntimeEnvironment.setFontScale(2f)
        try {
            compose.setContent { CalisthenicsMemoryTheme { SetMarks(true, onWarmUp = {}) } }
            compose.waitForIdle()
            val problems = tapTargetProblems(compose, compose.density) + textFitProblems(compose)
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    @Test fun `an effort choice is picked, read in words, and cleared by tapping it again`() {
        val ratings = mutableListOf<Int?>()
        compose.setContent {
            CalisthenicsMemoryTheme {
                var effort by remember { mutableStateOf<Int?>(null) }
                SetMarks(false, onWarmUp = {}, showWarmUp = false, effortLeft = effort, onEffort = { effort = it; ratings += it })
            }
        }
        compose.onNodeWithText("How many more reps could you have done?").assertExists()
        compose.onNodeWithContentDescription("2 reps left").assertIsNotSelected().performClick()
        compose.onNodeWithContentDescription("2 reps left").assertIsSelected().performClick()
        compose.onNodeWithContentDescription("No reps left").performClick()
        assertEquals(listOf(2, null, 0), ratings)
        compose.onNodeWithText("Warm-up").assertDoesNotExist()
    }

    @Test fun `a hold is rated on the owner's five words`() {
        compose.setContent { CalisthenicsMemoryTheme { SetMarks(false, onWarmUp = {}, showWarmUp = false, dynamic = false, onEffort = {}) } }
        compose.onNodeWithText("How much longer could you have kept going?").assertExists()
        listOf("Limit reached", "Little", "Some", "Fair", "Plenty").forEach { compose.onNodeWithText(it).assertExists() }
    }

    @Test fun `with both parts at 200 percent font every chip is a full target and nothing is cut off`() {
        RuntimeEnvironment.setFontScale(2f)
        try {
            compose.setContent { CalisthenicsMemoryTheme { SetMarks(true, onWarmUp = {}, effortLeft = 4, dynamic = false, onEffort = {}) } }
            compose.waitForIdle()
            val problems = tapTargetProblems(compose, compose.density) + textFitProblems(compose)
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }
}
