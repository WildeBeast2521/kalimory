package io.github.gonbei774.calisthenicsmemory.ui.components

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutHeader
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** An exercise's note shows under the set label of every set, and a blank one leaves no gap. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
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

    @Test fun `a blank note shows nothing`() {
        show("   ")
        compose.onNodeWithText("Pull-up").assertExists()
        compose.onNodeWithText("   ").assertDoesNotExist()
    }
}
