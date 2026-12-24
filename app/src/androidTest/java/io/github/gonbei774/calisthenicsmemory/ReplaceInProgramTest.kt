package io.github.gonbei774.calisthenicsmemory

import android.app.Application
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.ui.screens.ProgramEditScreen
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Replacing an exercise in the program editor keeps its place in a superset. */
@RunWith(AndroidJUnit4::class)
class ReplaceInProgramTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = AppDatabase.getDatabase(context)

    // Synthetic names, unique per run.
    private val suffix = System.nanoTime()
    private val oldName = "Old step $suffix"
    private val partnerName = "Partner step $suffix"
    private val newName = "New hold $suffix"
    private var exerciseIds = emptyList<Long>()
    private var programId = 0L

    private fun text(id: Int) = context.getString(id)

    @Before
    fun seed(): Unit = runBlocking {
        exerciseIds = listOf(
            Exercise(name = oldName, type = "Dynamic"),
            Exercise(name = partnerName, type = "Dynamic"),
            Exercise(name = newName, type = "Isometric", targetSets = 5, targetValue = 40),
        ).map { database.exerciseDao().insertExercise(it) }
        programId = database.programDao().insert(Program(name = "Replace test $suffix"))
        val loopId = database.programLoopDao().insert(ProgramLoop(programId = programId, sortOrder = 0, rounds = 4, restBetweenRounds = 90))
        exerciseIds.take(2).forEachIndexed { i, id ->
            database.programExerciseDao().insert(
                ProgramExercise(programId = programId, exerciseId = id, sortOrder = i, sets = 1, targetValue = 8, intervalSeconds = 0, loopId = loopId)
            )
        }
    }

    @After
    fun cleanUp(): Unit = runBlocking {
        database.programDao().deleteById(programId)
        exerciseIds.forEach { id -> database.exerciseDao().deleteExerciseAndTodoTasks(database.exerciseDao().getExerciseById(id)!!) }
    }

    private fun waitFor(matcher: SemanticsMatcher) = rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }

    /** Scrolls [list] to [target], once both are there. */
    private fun scrollTo(list: SemanticsMatcher, target: SemanticsMatcher) {
        rule.waitUntil(TIMEOUT_MS) {
            try {
                rule.onNode(list).performScrollToNode(target)
                true
            } catch (_: AssertionError) {
                false
            }
        }
    }

    @Test
    fun theReplacementTakesTheSamePlaceInTheSuperset() {
        val before = runBlocking { database.programExerciseDao().getExercisesForProgramSync(programId) }
        lateinit var viewModel: TrainingViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            viewModel = TrainingViewModel(context.applicationContext as Application)
        }
        var saved = false
        rule.setContent {
            CalisthenicsMemoryTheme { ProgramEditScreen(viewModel, programId, onNavigateBack = {}, onSaved = { saved = true }) }
        }
        val replace = hasText(text(R.string.replace_exercise))
        val oldRow = hasText(oldName) and hasClickAction()
        scrollTo(hasScrollToNodeAction(), oldRow)
        rule.onNode(oldRow).performClick()
        waitFor(replace)
        rule.onNode(replace).performScrollTo().performClick()

        // The picker's own list and button: the editor and the sheet are still there behind it.
        val pickerList = hasScrollToNodeAction() and hasAnySibling(replace)
        val confirm = replace and hasClickAction() and hasAnySibling(hasScrollToNodeAction())
        scrollTo(pickerList, isToggleable() and hasText(partnerName))
        rule.onNode(isToggleable() and hasText(partnerName)).assertIsNotEnabled()
        scrollTo(pickerList, isToggleable() and hasText(newName))
        rule.onNode(isToggleable() and hasText(newName)).performClick()
        rule.onNode(confirm).performClick()
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(confirm).fetchSemanticsNodes().isEmpty() }

        // The sheet's Save, beside its Cancel, then the editor's.
        val save = hasText(text(R.string.save)) and hasClickAction()
        waitFor(hasText(newName))
        rule.onNode(save and hasAnySibling(hasText(text(R.string.cancel)))).performScrollTo().performClick()
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(save).fetchSemanticsNodes().size == 1 }
        scrollTo(hasScrollToNodeAction(), hasText(newName) and hasClickAction())
        rule.onNode(save).performClick()
        rule.waitUntil(TIMEOUT_MS) { saved }

        val after = runBlocking { database.programExerciseDao().getExercisesForProgramSync(programId) }
        // Same row, loop, position, sets and rest; the hold brings its own 40 seconds instead of 8 reps.
        assertEquals(listOf(before[0].copy(exerciseId = exerciseIds[2], targetValue = 40), before[1]), after)
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
    }
}
