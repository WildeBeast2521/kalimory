package io.github.gonbei774.calisthenicsmemory

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.resumeIndex
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.GraphType
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.calculateStatistics
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.prepareGraphData
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.util.ProgramSetPlanner
import io.github.gonbei774.calisthenicsmemory.util.exercisesToResume
import io.github.gonbei774.calisthenicsmemory.util.toProgramRun
import io.github.gonbei774.calisthenicsmemory.viewmodel.TodoMutations
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.DayOfWeek

/** To Do, resume and history faults, each through the call the app makes. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TodoResumeHistoryTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()
    private val dao = database.todoTaskDao()

    @After fun close() = database.close()

    private val pushUp = Exercise(id = 1, name = "Push-up", type = "Dynamic")
    private val dip = Exercise(id = 2, name = "Dip", type = "Dynamic")

    private fun step(exercise: Exercise, order: Int, sets: Int = 2) =
        ProgramExercise(id = order + 1L, programId = 1, exerciseId = exercise.id, sortOrder = order, sets = sets, targetValue = 10)

    private fun set(number: Int, value: Int, warmUp: Boolean = false, occurrence: Long = 1, weightG: Int? = null) = HistorySet(
        HistorySource.V2, null, emptyList(), pushUp.id, AppClock.today().toString(), "07:00", number, value, null, "", null, weightG, null,
        sessionExerciseId = occurrence, workoutSessionId = 1, warmUp = warmUp,
    )

    @Test fun `a warm-up lends the program neither its value nor its load`() {
        val last = listOf(set(1, 3, warmUp = true, weightG = 1_000), set(2, 8, weightG = 9_000))
        val sets = ProgramSetPlanner.plan(listOf(step(pushUp, 0) to pushUp), emptyList(), mapOf(pushUp.id to last))
        assertEquals(listOf(8, null), sets.map { it.previousValue })
        assertEquals(listOf(9_000, null), sets.map { it.weightG })
    }

    @Test fun `an exercise held twice takes each time's own sets`() {
        val last = listOf(set(1, 12), set(2, 11), set(3, 6, occurrence = 2), set(4, 5, occurrence = 2))
        val sets = ProgramSetPlanner.plan(listOf(step(pushUp, 0) to pushUp, step(pushUp, 1) to pushUp), emptyList(), mapOf(pushUp.id to last))
        assertEquals(listOf(12, 11, 6, 5), sets.map { it.previousValue })
    }

    @Test fun `a time that was all warm-up does not take the next time's sets`() {
        val last = listOf(set(1, 3, warmUp = true), set(2, 6, occurrence = 2))
        val sets = ProgramSetPlanner.plan(listOf(step(pushUp, 0, sets = 1) to pushUp, step(pushUp, 1, sets = 1) to pushUp), emptyList(), mapOf(pushUp.id to last))
        assertEquals(listOf(null, 6), sets.map { it.previousValue })
    }

    @Test fun `a paused run resumes after the program was edited`() {
        val saved = ProgramSetPlanner.plan(listOf(step(pushUp, 0) to pushUp, step(dip, 1) to dip), emptyList(), emptyMap())
        val started = listOf(pushUp.id, dip.id)
        // Reordered: each keeps its own.
        val reordered = saved.exercisesToResume(started, listOf(step(dip, 0) to dip, step(pushUp, 1) to pushUp), listOf(pushUp, dip))
        assertEquals(started, reordered?.map { it.second.id })
        assertEquals(started, reordered?.map { it.first.exerciseId })
        // One removed: the saved sets still name both.
        val shorter = saved.exercisesToResume(started, listOf(step(dip, 0) to dip), listOf(pushUp, dip))
        assertEquals(started, shorter?.map { it.second.id })
        // The removed one is saved without a program reference rather than with a false one.
        val run = ProgramExecutionSession(Program(id = 1, name = "P"), shorter!!, saved.toMutableList()).toProgramRun(emptyList(), 5_000)
        assertEquals(listOf(null, 1L), run.exercises.map { it.programExerciseId })
    }

    @Test fun `a count typed into a set not reached is saved`() {
        val sets = mutableListOf(ProgramWorkoutSet(0, 1, null, 10, actualValue = 7, intervalSeconds = 0))
        val run = ProgramExecutionSession(Program(id = 1, name = "P"), listOf(step(pushUp, 0) to pushUp), sets).toProgramRun(emptyList(), 5_000)
        assertEquals(listOf(7), run.exercises.single().sets.map { it.value })
    }

    @Test fun `resuming does not run a skipped set again`() {
        val sets = listOf(
            ProgramWorkoutSet(0, 1, null, 10, isSkipped = true, intervalSeconds = 0),
            ProgramWorkoutSet(0, 2, null, 10, intervalSeconds = 0),
        )
        assertEquals(1, resumeIndex(sets, 0))
    }

    @Test fun `a left-only set counts as the left side`() {
        val oneSided = pushUp.copy(laterality = "Unilateral", distanceTrackingEnabled = true)
        val records = listOf(set(1, 5).copy(leftOnly = true, distanceCm = 30))
        val point = prepareGraphData(oneSided, records, null, GraphType.Max, "reps", DayOfWeek.MONDAY).single()
        assertNull(point.value)
        assertEquals(5f, point.valueLeft!!, 0f)
        assertEquals(30f, point.distanceCm!!, 0f)
        val statistics = calculateStatistics(oneSided, records, null, DayOfWeek.MONDAY)
        assertNull(statistics.max)
        assertEquals(5, statistics.maxLeft)
    }

    @Test fun `the left side's distance is part of the distance line`() {
        val oneSided = pushUp.copy(laterality = "Unilateral", distanceTrackingEnabled = true)
        val records = listOf(set(1, 5).copy(valueLeft = 5, distanceCm = 10, distanceLeftCm = 30))
        assertEquals(20f, prepareGraphData(oneSided, records, null, GraphType.Max, "reps", DayOfWeek.MONDAY).single().distanceCm!!, 0f)
    }

    @Test fun `editing a combined entry leaves its items alone`() = runBlocking {
        val items = listOf(TodoTask.TYPE_EXERCISE to 3L, TodoTask.TYPE_PROGRAM to 2L)
        val id = dao.insertWithItems(TodoTask(type = TodoTask.TYPE_EXERCISE, referenceId = 3, sortOrder = 0), items)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        TodoMutations(database, MutableStateFlow(emptyList()), scope, MutableStateFlow<UiMessage?>(null)).updateTodoTask(id, 7, TodoRepeat("1"))
        scope.coroutineContext.job.children.forEach { it.join() }
        assertEquals(items, dao.getItems(id).map { it.type to it.referenceId })
        assertEquals("1", dao.getAllTasks().first().single().repeatDays)
    }

    @Test fun `a repeating entry made one-time loses its old ticks`() = runBlocking {
        val id = dao.insert(TodoTask(type = TodoTask.TYPE_EXERCISE, referenceId = 1, sortOrder = 0, repeatDays = "1"))
        dao.updateLastCompletedDateById(id, "2026-03-09")
        dao.updateItemDate(dao.getItems(id).single().id, "2026-03-09")
        dao.updateRepeat(id, TodoRepeat())
        assertNull(dao.getAllTasks().first().single().lastCompletedDate)
        assertNull(dao.getItems(id).single().lastCompletedDate)
        // An entry that was already one-time keeps its tick.
        dao.updateItemDate(dao.getItems(id).single().id, "2026-03-09")
        dao.updateRepeat(id, TodoRepeat())
        assertNotNull(dao.getItems(id).single().lastCompletedDate)
    }
}
