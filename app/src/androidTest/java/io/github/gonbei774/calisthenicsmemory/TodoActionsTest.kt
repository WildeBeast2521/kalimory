package io.github.gonbei774.calisthenicsmemory

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import io.github.gonbei774.calisthenicsmemory.viewmodel.TodoActions
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

/** The To Do list adds at its end and completes entries, and their group, as the day's training shows. */
@RunWith(AndroidJUnit4::class)
class TodoActionsTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
    private val todos = database.todoTaskDao()
    private val actions = TodoActions(database)

    // Thursday, 8 October 2026 (day 4).
    private val today = LocalDate.of(2026, 10, 8)
    private val zone = ZoneOffset.UTC

    @After
    fun close() = database.close()

    private suspend fun exercise(name: String, group: String? = null) =
        database.exerciseDao().insertExercise(Exercise(name = name, type = "Dynamic", group = group))

    private suspend fun trainedToday(exerciseId: Long) {
        database.trainingRecordDao().insertRecord(
            TrainingRecord(exerciseId = exerciseId, valueRight = 10, setNumber = 1, date = today.toString(), time = "07:30")
        )
    }

    @Test
    fun pointingATodoAtAnotherItemKeepsItsPlaceAndStartsFresh() = runBlocking {
        val id = todos.insert(TodoTask(type = TodoTask.TYPE_EXERCISE, referenceId = 1, sortOrder = 4, repeatDays = "1", lastCompletedDate = "2026-10-08"))
        todos.updateTarget(id, 2, TodoRepeat("2,3"))
        val edited = todos.getAllTasks().first().single()
        assertEquals(2L, edited.referenceId)
        assertEquals("2,3", edited.repeatDays)
        assertEquals(4, edited.sortOrder)
        assertNull(edited.lastCompletedDate)
    }

    @Test
    fun anItemListedTwiceIsCompletedOneEntryAtATime() = runBlocking {
        val once = todos.insert(TodoTask(type = TodoTask.TYPE_PROGRAM, referenceId = 7, sortOrder = 0))
        val daily = todos.insert(TodoTask(type = TodoTask.TYPE_PROGRAM, referenceId = 7, sortOrder = 1, repeatDays = "1,2,3,4,5,6,7"))
        actions.complete(TodoTask.TYPE_PROGRAM, 7, today, zone)
        val left = todos.getAllTasks().first()
        assertEquals(listOf(daily), left.map { it.id })
        assertEquals(today.toString(), left.single().lastCompletedDate)
        assertNull(todos.getAllTasks().first().firstOrNull { it.id == once })
    }

    @Test
    fun newEntriesGoAtTheEndInOrder() = runBlocking {
        actions.add(TodoTask.TYPE_PROGRAM, listOf(9))
        actions.add(TodoTask.TYPE_EXERCISE, listOf(3, 1, 2))

        assertEquals(listOf(9L, 3L, 1L, 2L), todos.getAllTasks().first().map { it.referenceId })
    }

    @Test
    fun aOneOffEntryIsRemovedAndARepeatingOneMarkedForToday() = runBlocking {
        val once = exercise("Squat")
        val daily = exercise("Plank")
        actions.add(TodoTask.TYPE_EXERCISE, listOf(once, daily))
        val repeating = todos.getTaskByReference(TodoTask.TYPE_EXERCISE, daily)!!
        todos.updateRepeat(repeating.id, TodoRepeat("1,2,3,4,5,6,7"))

        actions.complete(TodoTask.TYPE_EXERCISE, once, today, zone)
        actions.complete(TodoTask.TYPE_EXERCISE, daily, today, zone)

        assertNull(todos.getTaskByReference(TodoTask.TYPE_EXERCISE, once))
        assertEquals(today.toString(), todos.getTaskByReference(TodoTask.TYPE_EXERCISE, daily)!!.lastCompletedDate)
    }

    @Test
    fun aGroupIsCompletedOnlyOnceEveryExerciseInItWasTrainedToday() = runBlocking {
        database.exerciseGroupDao().insertGroup(ExerciseGroup(name = "Push"))
        val groupId = database.exerciseGroupDao().getGroupByName("Push")!!.id
        val pushUp = exercise("Push-up", "Push")
        val dip = exercise("Dip", "Push")
        actions.add(TodoTask.TYPE_GROUP, listOf(groupId))

        trainedToday(pushUp)
        actions.complete(TodoTask.TYPE_EXERCISE, pushUp, today, zone)
        assertEquals(groupId, todos.getTaskByReference(TodoTask.TYPE_GROUP, groupId)?.referenceId)

        trainedToday(dip)
        actions.complete(TodoTask.TYPE_EXERCISE, dip, today, zone)
        assertNull(todos.getTaskByReference(TodoTask.TYPE_GROUP, groupId))
    }

    @Test
    fun aRepeatingGroupWaitsForOneOfItsDays() = runBlocking {
        database.exerciseGroupDao().insertGroup(ExerciseGroup(name = "Legs"))
        val groupId = database.exerciseGroupDao().getGroupByName("Legs")!!.id
        val squat = exercise("Squat", "Legs")
        actions.add(TodoTask.TYPE_GROUP, listOf(groupId))
        val task = todos.getTaskByReference(TodoTask.TYPE_GROUP, groupId)!!
        todos.updateRepeat(task.id, TodoRepeat("1,3")) // Monday and Wednesday, not Thursday.

        trainedToday(squat)
        actions.complete(TodoTask.TYPE_EXERCISE, squat, today, zone)

        assertNull(todos.getTaskByReference(TodoTask.TYPE_GROUP, groupId)!!.lastCompletedDate)
    }

    @Test
    fun planningDaysAddsAnEntryOrUpdatesTheExistingOne() = runBlocking {
        actions.planDays(TodoTask.TYPE_PROGRAM, 5, TodoRepeat("1,3,5"))
        assertEquals(listOf("1,3,5"), todos.getAllTasks().first().map { it.repeatDays })

        actions.planDays(TodoTask.TYPE_PROGRAM, 5, TodoRepeat("2"))
        val tasks = todos.getAllTasks().first()
        assertEquals(1, tasks.size)
        assertEquals("2", tasks.single().repeatDays)
    }

    @Test
    fun anEntryWithSeveralItemsIsDoneOnlyWhenEveryItemIs() = runBlocking {
        val a = exercise("A"); val b = exercise("B")
        actions.addTogether(listOf(TodoTask.TYPE_EXERCISE to a, TodoTask.TYPE_EXERCISE to b), "Warm-up")
        val entry = todos.getAllTasks().first().single()
        assertEquals("Warm-up", entry.name)
        assertEquals(a, entry.referenceId)

        actions.complete(TodoTask.TYPE_EXERCISE, a, today, zone)
        assertEquals(1, todos.getAllTasks().first().size)
        assertEquals(listOf(true, false), todos.getItems(entry.id).map { it.lastCompletedDate != null })

        actions.complete(TodoTask.TYPE_EXERCISE, b, today, zone)
        assertEquals(0, todos.getAllTasks().first().size)
        assertEquals(0, todos.getAllItems().first().size)
    }

    @Test
    fun deletingOneItemsTargetKeepsTheEntryAndDeletingTheLastRemovesIt() = runBlocking {
        val a = exercise("A"); val b = exercise("B")
        actions.addTogether(listOf(TodoTask.TYPE_EXERCISE to a, TodoTask.TYPE_EXERCISE to b))
        database.exerciseDao().deleteExerciseTodoTasks(a)
        val entry = todos.getAllTasks().first().single()
        assertEquals(b, entry.referenceId)
        database.exerciseDao().deleteExerciseTodoTasks(b)
        assertEquals(0, todos.getAllTasks().first().size)
    }

    @Test
    fun planningDaysLeavesAnEntryWithSeveralItemsAlone() = runBlocking {
        val a = exercise("A"); val b = exercise("B")
        actions.addTogether(listOf(TodoTask.TYPE_EXERCISE to a, TodoTask.TYPE_EXERCISE to b))
        actions.planDays(TodoTask.TYPE_EXERCISE, a, TodoRepeat("2"))
        val entries = todos.getAllTasks().first()
        assertEquals(listOf("", "2"), entries.map { it.repeatDays })
    }

    @Test
    fun anEntryWithSeveralItemsSurvivesASnapshotRestore() = runBlocking {
        val a = exercise("A"); val b = exercise("B")
        actions.addTogether(listOf(TodoTask.TYPE_EXERCISE to a, TodoTask.TYPE_EXERCISE to b), "Warm-up")
        val snapshot = database.backupDao().snapshot()
        database.backupDao().replaceAll(snapshot)
        assertEquals(snapshot, database.backupDao().snapshot())
        assertEquals(2, snapshot.todoItems.size)
    }
}
