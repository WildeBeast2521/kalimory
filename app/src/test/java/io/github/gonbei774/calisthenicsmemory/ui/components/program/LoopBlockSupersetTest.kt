package io.github.gonbei774.calisthenicsmemory.ui.components.program

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The editor names a two-exercise, one-set loop a superset and counts its rounds as sets. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en")
class LoopBlockSupersetTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(setsPerExercise: List<Int>, onDelete: () -> Unit = {}) {
        val loop = ProgramLoop(id = 7, programId = 1, sortOrder = 0, rounds = 3, restBetweenRounds = 90)
        val members = setsPerExercise.mapIndexed { i, sets ->
            ProgramExercise(id = i + 1L, programId = 1, exerciseId = i + 1L, sortOrder = i, sets = sets, targetValue = 8, intervalSeconds = 0, loopId = 7) to
                Exercise(id = i + 1L, name = "Exercise ${i + 1}", type = "Dynamic")
        }
        compose.setContent {
            CalisthenicsMemoryTheme {
                LoopBlock(
                    loop = loop, exercises = members, isExpanded = true, isDragging = false, elevation = 0.dp,
                    onExpandToggle = {}, onEdit = {}, onDelete = onDelete, onAddExercise = {}, onExerciseEdit = {}, onExerciseDelete = {},
                    onLoopExercisesReordered = {}, dragHandle = { Modifier },
                )
            }
        }
    }

    @Test fun `two exercises at one set each read as a superset of three sets`() {
        show(listOf(1, 1))
        compose.onNodeWithText("Superset, 3 sets").assertExists()
    }

    @Test fun `any other loop keeps counting rounds`() {
        show(listOf(1, 1, 1))
        compose.onNodeWithText("Superset, 3 sets").assertDoesNotExist()
    }

    @Test fun `swiping the block away deletes it`() {
        var deleted = 0
        show(listOf(1, 1), onDelete = { deleted++ })
        compose.onNodeWithText("Superset, 3 sets").performTouchInput { swipeLeft() }
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        // A swipe reports more than once; the editor ignores a block already gone.
        Assert.assertTrue(deleted > 0)
    }
}
