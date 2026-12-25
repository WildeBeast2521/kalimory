package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What "Check your sets" writes into the workout for what is typed; the look may change, this may not. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h2000dp-xhdpi")
class ConfirmationSavesTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(session: WorkoutSession) = compose.setContent {
        CalisthenicsMemoryTheme { ConfirmationStep(session, onConfirm = {}, onAddSet = { _, _ -> }) }
    }

    private fun session(exercise: Exercise, vararg sets: WorkoutSet) = WorkoutSession(
        exercise = exercise, totalSets = 1, targetValue = 8, repDuration = null, startInterval = 0, intervalDuration = 0,
        sets = sets.toMutableList(),
    )

    // The comment comes first, then the fields of each set in the order shown.
    private fun type(field: Int, text: String) {
        compose.onAllNodes(hasSetTextAction())[field].performTextReplacement(text)
        compose.waitForIdle()
    }

    @Test
    fun `a cleared count keeps the last number, zero is kept, and a mark is not touched`() {
        val set = WorkoutSet(setNumber = 1, side = null, targetValue = 8, actualValue = 12, isWarmUp = true, effortLeft = 2)
        val other = WorkoutSet(setNumber = 2, side = null, targetValue = 8, actualValue = 9)
        show(session(Exercise(name = "Dip", type = "Dynamic"), set, other))
        type(1, "1")
        type(1, "")
        type(2, "0")
        compose.runOnIdle {
            assertEquals(1, set.actualValue)
            assertEquals(0, other.actualValue)
            assertEquals(true, set.isWarmUp)
            assertEquals(2, set.effortLeft)
        }
    }

    @Test
    fun `the left load follows the right until it differs, and its own value survives`() {
        val right = WorkoutSet(setNumber = 1, side = "Right", targetValue = 8, actualValue = 5, weightG = 10_000)
        val left = WorkoutSet(setNumber = 1, side = "Left", targetValue = 8, actualValue = 4, weightG = 10_000, effortLeft = 1)
        show(session(Exercise(name = "Row", type = "Dynamic", laterality = "Unilateral", weightTrackingEnabled = true), right, left))
        type(3, "12.5")
        compose.runOnIdle {
            assertEquals(12_500, right.weightG)
            assertEquals(12_500, left.weightG)
        }
        type(4, "8")
        type(3, "15")
        type(2, "6")
        compose.runOnIdle {
            assertEquals(15_000, right.weightG)
            assertEquals(8_000, left.weightG)
            assertEquals(5, right.actualValue)
            assertEquals(6, left.actualValue)
            assertEquals(1, left.effortLeft)
        }
    }

    @Test
    fun `full-width digits are read, and a cleared load is no load`() {
        val set = WorkoutSet(setNumber = 1, side = null, targetValue = 8, actualValue = 5, weightG = 10_000, distanceCm = 30)
        show(session(Exercise(name = "Carry", type = "Dynamic", weightTrackingEnabled = true, distanceTrackingEnabled = true), set))
        type(2, "４５")
        type(3, "")
        compose.runOnIdle {
            assertEquals(45, set.distanceCm)
            assertEquals(null, set.weightG)
        }
    }

    @Test
    fun `the note about sets at 0 follows what is typed`() {
        show(session(Exercise(name = "Dip", type = "Dynamic"), WorkoutSet(setNumber = 1, side = null, targetValue = 8, actualValue = 12)))
        val note = "Sets at 0 are saved as skipped and do not show in your history."
        compose.onNodeWithText(note).assertDoesNotExist()
        type(1, "0")
        compose.onNodeWithText(note).assertExists()
        type(1, "7")
        compose.onNodeWithText(note).assertDoesNotExist()
    }
}
