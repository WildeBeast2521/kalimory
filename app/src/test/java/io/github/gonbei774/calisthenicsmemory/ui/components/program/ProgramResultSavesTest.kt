package io.github.gonbei774.calisthenicsmemory.ui.components.program

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTextReplacement
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What a program's results write into its sets for what is typed; the look may change, this may not. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h2000dp-xhdpi")
class ProgramResultSavesTest {
    @get:Rule
    val compose = createComposeRule()

    private fun set(side: String?, value: Int, weightG: Int? = null) = ProgramWorkoutSet(
        exerciseIndex = 0, setNumber = 1, side = side, targetValue = 8, actualValue = value, intervalSeconds = 0, weightG = weightG,
    )

    // The comment comes first, then the fields of each set in the order shown.
    private fun type(field: Int, text: String) {
        compose.onAllNodes(hasSetTextAction())[field].performTextReplacement(text)
        compose.waitForIdle()
    }

    @Test
    fun `counts, loads and marks of a one-sided set`() {
        val right = set("Right", 5, weightG = 10_000).apply { isWarmUp = true }
        val left = set("Left", 4, weightG = 10_000).apply { effortLeft = 1 }
        val session = ProgramExecutionSession(
            program = Program(id = 1, name = "P"),
            exercises = listOf(ProgramExercise(programId = 1, exerciseId = 1, sortOrder = 0, sets = 1, targetValue = 8, intervalSeconds = 0) to
                Exercise(id = 1, name = "Row", type = "Dynamic", laterality = "Unilateral", weightTrackingEnabled = true)),
            sets = mutableListOf(right, left),
        )
        compose.setContent { CalisthenicsMemoryTheme { ProgramResultStep(session, onSave = {}) } }
        type(1, "6")
        type(1, "")
        type(3, "12.5")
        compose.runOnIdle { assertEquals(12_500, left.weightG) }
        type(4, "8")
        type(3, "15")
        compose.runOnIdle {
            assertEquals(6, right.actualValue)
            assertEquals(4, left.actualValue)
            assertEquals(15_000, right.weightG)
            assertEquals(8_000, left.weightG)
            assertEquals(true, right.isWarmUp)
            assertEquals(1, left.effortLeft)
        }
    }
}
