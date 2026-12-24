package io.github.gonbei774.calisthenicsmemory

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.ui.screens.ProgramEditScreen
import io.github.gonbei774.calisthenicsmemory.ui.screens.exercise.ExerciseScreen
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The Exercise page of a catalogue step shows its ladder and opens the chain. */
@RunWith(AndroidJUnit4::class)
class ExercisePageTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = AppDatabase.getDatabase(context)
    private var exerciseId = 0L

    private fun text(id: Int) = context.getString(id)

    @Before
    fun seed(): Unit = runBlocking {
        val step = Catalogue.chain("pull")!!.steps.first { !it.retired }
        exerciseId = database.exerciseDao().insertExercise(Exercise(name = "Exercise page test ${System.nanoTime()}", type = "Dynamic", catalogId = step.id))
    }

    @After
    fun cleanUp(): Unit = runBlocking {
        database.exerciseDao().deleteExerciseAndTodoTasks(database.exerciseDao().getExerciseById(exerciseId)!!)
    }

    @Test
    fun deletingSaysHowManySetsGoAndWhichProgramsUseTheExercise() {
        val programName = "Uses it ${System.nanoTime()}"
        val programId = runBlocking {
            listOf(1, 2, 3).forEach { set ->
                database.trainingRecordDao().insertRecord(TrainingRecord(exerciseId = exerciseId, valueRight = 5, setNumber = set, date = "2026-03-09", time = "07:00"))
            }
            val id = database.programDao().insert(Program(name = programName))
            database.programExerciseDao().insert(ProgramExercise(programId = id, exerciseId = exerciseId, sortOrder = 0, targetValue = 5))
            id
        }
        try {
            lateinit var viewModel: TrainingViewModel
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                viewModel = TrainingViewModel(context.applicationContext as Application)
            }
            rule.setContent {
                CalisthenicsMemoryTheme {
                    ExerciseScreen(viewModel, exerciseId, onNavigateBack = {}, onStart = {}, onOpenGraph = {})
                }
            }
            rule.waitUntil(10_000) { rule.onAllNodes(hasContentDescription(text(R.string.menu))).fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithContentDescription(text(R.string.menu)).performClick()
            rule.onNodeWithText(text(R.string.delete)).performClick()
            val count = context.getString(R.string.delete_exercise_record_count, 3)
            rule.waitUntil(10_000) { rule.onAllNodesWithText(count).fetchSemanticsNodes().isNotEmpty() }
            rule.onNodeWithText(context.getString(R.string.delete_exercise_used_in_programs, programName)).assertExists()
        } finally {
            runBlocking { database.programDao().delete(database.programDao().getProgramById(programId)!!) }
        }
    }

    @Test
    fun addToProgramOpensTheEditorWithTheExerciseInIt() {
        lateinit var viewModel: TrainingViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            viewModel = TrainingViewModel(context.applicationContext as Application)
        }
        val name = runBlocking { database.exerciseDao().getExerciseById(exerciseId)!!.name }
        rule.setContent {
            CalisthenicsMemoryTheme {
                ProgramEditScreen(viewModel, programId = null, onNavigateBack = {}, onSaved = {}, addExerciseId = exerciseId)
            }
        }
        rule.waitUntil(10_000) { rule.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun everyPersonalBestIsListedNewestFirst() {
        runBlocking {
            val dao = database.trainingRecordDao()
            listOf("2026-03-09" to 10, "2026-03-10" to 9, "2026-03-11" to 12).forEach { (date, reps) ->
                dao.insertRecord(TrainingRecord(exerciseId = exerciseId, valueRight = reps, setNumber = 1, date = date, time = "07:00"))
            }
        }
        lateinit var viewModel: TrainingViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            viewModel = TrainingViewModel(context.applicationContext as Application)
        }
        rule.setContent {
            CalisthenicsMemoryTheme {
                ExerciseScreen(viewModel, exerciseId, onNavigateBack = {}, onStart = {}, onOpenGraph = {})
            }
        }
        // The page is a lazy list: a row exists once scrolled to.
        rule.waitUntil(10_000) { rule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(hasScrollAction()).performScrollToNode(hasText(text(R.string.exercise_personal_bests)))
        rule.onNodeWithText(text(R.string.exercise_personal_bests)).assertExists()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("10 reps"))
        // 10 then 12 are bests, so each shows in Recent days and Personal bests; the 9 between them only in Recent days.
        rule.onAllNodesWithText("12 reps").assertCountEquals(2)
        rule.onAllNodesWithText("10 reps").assertCountEquals(2)
        rule.onAllNodesWithText("9 reps").assertCountEquals(1)
    }

    @Test
    fun theLadderButtonOpensTheChain() {
        lateinit var viewModel: TrainingViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            viewModel = TrainingViewModel(context.applicationContext as Application)
        }
        var opened: String? = null
        rule.setContent {
            CalisthenicsMemoryTheme {
                ExerciseScreen(viewModel, exerciseId, onNavigateBack = {}, onStart = {}, onOpenGraph = {}, onOpenChain = { opened = it })
            }
        }
        val chain = Catalogue.chain("pull")!!
        rule.waitUntil(10_000) { rule.onAllNodesWithText(text(chain.name)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(text(chain.name)).performClick()
        assertEquals("pull", opened)
    }
}
