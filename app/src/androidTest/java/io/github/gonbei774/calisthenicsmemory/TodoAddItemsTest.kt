package io.github.gonbei774.calisthenicsmemory

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import java.time.LocalDate
import io.github.gonbei774.calisthenicsmemory.ui.screens.ToDoScreen
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Add items offers every kind, an item can be listed again, and a To Do that repeats can be deleted from its menu, and Undo restores it. */
@RunWith(AndroidJUnit4::class)
class TodoAddItemsTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = AppDatabase.getDatabase(context)
    private val suffix = System.nanoTime().toString()
    private val programName = "Add test program $suffix"
    private val intervalName = "Add test interval $suffix"
    private var exerciseId = 0L
    private var programId = 0L
    private var intervalId = 0L

    @After
    fun cleanUp(): Unit = runBlocking {
        database.exerciseDao().getExerciseById(exerciseId)?.let { database.exerciseDao().deleteExerciseAndTodoTasks(it) }
        database.programDao().deleteById(programId)
        database.intervalProgramDao().deleteById(intervalId)
    }

    @Test
    fun aRepeatingToDoNotDueTodayCanBeDeletedFromItsMenu() {
        val name = "Add test squat $suffix"
        runBlocking {
            exerciseId = database.exerciseDao().insertExercise(Exercise(name = name, type = "Dynamic"))
            // Every day but today, so the To Do sits with the ones that are not due.
            val days = (1..7).filter { it != LocalDate.now().dayOfWeek.value }.joinToString(",")
            database.todoTaskDao().insert(TodoTask(type = TodoTask.TYPE_EXERCISE, referenceId = exerciseId, sortOrder = 0, repeatDays = days))
        }
        lateinit var viewModel: TrainingViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync { viewModel = TrainingViewModel(context.applicationContext as Application) }
        rule.setContent { CalisthenicsMemoryTheme { ToDoScreen(viewModel, {}, {}, {}, {}, {}) } }
        rule.waitUntil(10_000) { rule.onAllNodesWithTextCount(name) > 0 }
        rule.onNodeWithContentDescription(context.getString(R.string.menu)).performClick()
        rule.onNodeWithText(context.getString(R.string.delete)).performClick()
        rule.onAllNodesWithText(name).assertCountEquals(0)
        // Gone from the database at once, not after the Undo snackbar: leaving the screen meanwhile used to keep it.
        rule.waitUntil(10_000) { runBlocking { database.todoTaskDao().getAllTasks().first().none { it.referenceId == exerciseId } } }
        rule.onNodeWithText(context.getString(R.string.undo)).performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithTextCount(name) > 0 }
    }

    @Test
    fun programsAndIntervalsCanBeAdded() {
        runBlocking {
            exerciseId = database.exerciseDao().insertExercise(Exercise(name = "Add test squat $suffix", type = "Dynamic"))
            programId = database.programDao().insert(Program(name = programName))
            intervalId = database.intervalProgramDao().insert(IntervalProgram(name = intervalName, workSeconds = 20, restSeconds = 10, rounds = 4, roundRestSeconds = 0))
            // Already on the list: still offered, so it can be listed again.
            database.todoTaskDao().insert(TodoTask(type = TodoTask.TYPE_PROGRAM, referenceId = programId, sortOrder = 0))
        }
        lateinit var viewModel: TrainingViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync { viewModel = TrainingViewModel(context.applicationContext as Application) }
        rule.setContent {
            CalisthenicsMemoryTheme { ToDoScreen(viewModel, {}, {}, {}, {}, {}) }
        }
        rule.onNodeWithContentDescription(context.getString(R.string.add)).performClick()
        rule.onNode(hasText(context.getString(R.string.todo_tab_programs)) and (isToggleable() or isSelectable())).performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithTextCount(programName) > 0 }
        rule.onNode(hasText(context.getString(R.string.todo_tab_intervals)) and (isToggleable() or isSelectable())).performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithTextCount(intervalName) > 0 }
    }
}

private fun ComposeContentTestRule.onAllNodesWithTextCount(text: String) =
    onAllNodes(hasText(text)).fetchSemanticsNodes().size
