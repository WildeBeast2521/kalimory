package io.github.gonbei774.calisthenicsmemory.ui.components.program

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The finished-workout list numbers a row by the number it is given: the round, for a superset. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en")
class ProgramResultSetNumberTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `a row shows the number it is given`() {
        val set = ProgramWorkoutSet(exerciseIndex = 0, setNumber = 1, side = null, targetValue = 8, intervalSeconds = 0, roundNumber = 2, totalRounds = 3)
        compose.setContent {
            CalisthenicsMemoryTheme {
                ProgramBilateralSetItem(number = set.roundNumber, set = set, exercise = Exercise(id = 1, name = "Pull-up", type = "Dynamic"))
            }
        }
        compose.onNodeWithText("Set 2").assertExists()
    }
}
