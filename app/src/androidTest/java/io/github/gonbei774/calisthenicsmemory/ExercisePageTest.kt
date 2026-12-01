package io.github.gonbei774.calisthenicsmemory

import android.app.Application
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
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
