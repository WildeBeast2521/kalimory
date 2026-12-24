package io.github.gonbei774.calisthenicsmemory.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalContextRoom
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutHeader
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** An exercise's note shows under the set label of every set, and a blank one leaves no gap. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h840dp-xhdpi")
class WorkoutHeaderNoteTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(note: String?) = compose.setContent {
        CalisthenicsMemoryTheme { WorkoutHeader("Pull-up", "Set 1/3", 1, 3, WorkoutTone.work, note = note) }
    }

    @Test fun `the note is shown`() {
        show("Slower negatives")
        compose.onNodeWithText("Slower negatives").assertExists()
    }

    // As on a short stage, where the header has room for one line of cue.
    private fun showOnShortStage(note: String) = compose.setContent {
        CalisthenicsMemoryTheme {
            CompositionLocalProvider(LocalContextRoom provides KalSpace.workoutShortContextHeight) {
                WorkoutHeader("Pull-up", "Set 1/3", 1, 3, WorkoutTone.work, note = note)
            }
        }
    }

    @Test fun `a one-line cue is written out where the stage keeps room`() {
        showOnShortStage("Slower negatives")
        compose.onNodeWithText("Slower negatives").assertExists()
    }

    @Test fun `a longer cue folds into its chip`() {
        val note = "Lower for a slow count of five, pause at the bottom, then pull until the chin clears the bar."
        showOnShortStage(note)
        compose.onNodeWithText(note).assertDoesNotExist()
        compose.onNodeWithText("Cue").assertExists()
    }

    @Test fun `a blank note shows nothing`() {
        show("   ")
        compose.onNodeWithText("Pull-up").assertExists()
        compose.onNodeWithText("   ").assertDoesNotExist()
    }
}
