package io.github.gonbei774.calisthenicsmemory.ui.components.program

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The save panel shows what was counted, zero included, never the target in its place. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ValueEntryPrefillTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun doneWithoutCountingOffersZero() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val session = ProgramExecutionSession(
            program = Program(id = 1, name = "Upper body"),
            exercises = listOf(ProgramExercise(id = 1, programId = 1, exerciseId = 1, sortOrder = 0, targetValue = 12) to Exercise(id = 1, name = "Squat", type = "Dynamic")),
            sets = mutableListOf(ProgramWorkoutSet(exerciseIndex = 0, setNumber = 1, side = null, targetValue = 12, intervalSeconds = 60)),
        )
        var saved: Int? = null
        compose.setContent {
            CalisthenicsMemoryTheme {
                ProgramExecutingStepDynamicManual(session, 0, SoundPlayer(context), FlashController(context), false, false,
                    onSetComplete = { saved = it }, onAbort = {}, onRetry = {}, onSkipSet = {}, onSkipExercise = {})
            }
        }
        compose.onNodeWithText(context.getString(R.string.workout_finish)).performClick()
        compose.onNodeWithText(context.getString(R.string.workout_save_set)).performClick()
        compose.runOnIdle { assertEquals(0, saved) }
    }
}
