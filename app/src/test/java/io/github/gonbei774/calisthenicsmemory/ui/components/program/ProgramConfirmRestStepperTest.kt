package io.github.gonbei774.calisthenicsmemory.ui.components.program

import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Before a program starts, an exercise's rest is a stepper under its sets, not a loose text box. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ProgramConfirmRestStepperTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(rest: Int, onInterval: (Int) -> Unit) {
        val sets = listOf(ProgramWorkoutSet(exerciseIndex = 0, setNumber = 1, side = null, targetValue = 10, intervalSeconds = rest))
        compose.setContent {
            CalisthenicsMemoryTheme {
                ProgramConfirmExerciseCard(
                    exerciseIndex = 0,
                    exercise = Exercise(id = 1, name = "Push-up", type = "Dynamic"),
                    programExercise = ProgramExercise(id = 1, programId = 1, exerciseId = 1, sortOrder = 0, sets = 1, targetValue = 10, intervalSeconds = rest),
                    sets = sets, allSets = sets, isExpanded = true,
                    onToggleExpanded = {}, onUpdateValue = { _, value -> targets.add(value) }, onUpdateInterval = onInterval, onUpdateSetCount = {},
                    onUpdateWeightG = { _, _ -> }, onUpdateDistanceCm = { _, _ -> }, onUpdateAssistanceG = { _, _ -> },
                )
            }
        }
    }

    private val targets = mutableListOf<Int>()

    @Test fun `a target of zero is neither shown nor taken`() {
        show(30) {}
        compose.onNode(hasSetTextAction() and hasText("10")).performTextReplacement("0")
        compose.onNode(hasSetTextAction() and hasText("10")).assertExists()
        assertEquals(emptyList<Int>(), targets)
    }

    // The stepper is one adjustable node for TalkBack: its two steps are custom actions.
    private fun step(rest: String, label: String) {
        val node = compose.onNode(hasContentDescription("Rest between sets") and hasStateDescription("$rest ")).fetchSemanticsNode()
        compose.runOnUiThread { node.config[SemanticsActions.CustomActions].first { it.label == label }.action() }
        compose.waitForIdle()
    }

    @Test fun `rest reads as minutes and seconds and steps by 5 seconds`() {
        var rest = 30
        show(rest) { rest = it }
        compose.onNodeWithText("Rest between sets").assertExists()
        step("0:30", "Increase")
        assertEquals(35, rest)
        // The number on screen changes at the tap, although the card is given the same sets again.
        step("0:35", "Decrease")
        assertEquals(30, rest)
    }

    @Test fun `rest cannot go below zero`() {
        var rest = 3
        show(rest) { rest = it }
        step("0:03", "Decrease")
        assertEquals(0, rest)
    }
}
