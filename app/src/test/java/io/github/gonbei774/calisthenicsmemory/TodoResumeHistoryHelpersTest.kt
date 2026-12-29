package io.github.gonbei774.calisthenicsmemory

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.ProgramSessionCheckpoint
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalRun
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalRunExercise
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalWorkoutWriter
import io.github.gonbei774.calisthenicsmemory.data.v2.Laterality
import io.github.gonbei774.calisthenicsmemory.ui.screens.WorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.screens.leftLoad
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.Shadows.shadowOf
import android.os.Looper
import java.time.Clock
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneOffset

/** To Do, resume and history fixes that add something to call. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TodoResumeHistoryHelpersTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()

    @After fun reset() {
        AppClock.fixed = null
    }

    private fun interval(rounds: Int) = IntervalRun(
        programId = 4, programName = "Tabata", workSeconds = 20, restSeconds = 10, rounds = 3, roundRestSeconds = 60,
        exercises = listOf(IntervalRunExercise(null, "Squat", ExerciseKind.DYNAMIC, Laterality.BILATERAL, null, null)),
        completedRounds = rounds, completedExercisesInLastRound = 0, comment = "",
        startedAtWallMillis = 1_000, savedAtWallMillis = 2_000,
    )

    @Test fun `an interval with nothing done saves nothing and completes no to-do`() {
        val database = AppDatabase.getDatabase(application)
        val viewModel = TrainingViewModel(application)
        val id = runBlocking { database.todoTaskDao().insert(TodoTask(type = TodoTask.TYPE_INTERVAL, referenceId = 4, sortOrder = 0)) }
        val save = viewModel.recordIntervalWorkout(interval(0), completeTodo = true, onSaved = {})
        val until = System.currentTimeMillis() + 5_000
        while (!save.isCompleted && System.currentTimeMillis() < until) shadowOf(Looper.getMainLooper()).idle()
        runBlocking {
            assertTrue(save.await())
            assertNull(IntervalWorkoutWriter.write(database, interval(0)))
            assertNull(database.todoTaskDao().getAllTasks().first().single { it.id == id }.lastCompletedDate)
        }
    }

    @Test fun `a checkpoint written before the to-do flag still reads`() {
        val old = """{"programId":1,"currentSetIndex":0,"atResult":false,"sets":[],"comment":"","savedAtWallMillis":1}"""
        assertFalse(Json.decodeFromString<ProgramSessionCheckpoint>(old).fromToDo)
    }

    @Test fun `an added set keeps the left side's own load unless it was changed`() {
        val left = WorkoutSet(setNumber = 1, side = "Left", targetValue = 5, weightG = 8_000)
        assertEquals(8_000, leftLoad(10_000, 10_000, left) { it.weightG })
        assertEquals(12_000, leftLoad(12_000, 10_000, left) { it.weightG })
    }

    @Test fun `today's time is capped at now`() {
        AppClock.fixed = Clock.fixed(Instant.parse("2026-03-10T08:30:45Z"), ZoneOffset.UTC)
        val today = AppClock.today()
        assertEquals(LocalTime.of(8, 30), AppClock.notInFuture(today, LocalTime.of(23, 0)))
        assertEquals(LocalTime.of(23, 0), AppClock.notInFuture(today.minusDays(1), LocalTime.of(23, 0)))
    }
}
