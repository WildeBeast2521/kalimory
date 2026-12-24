package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.app.Application
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgressionPreferences
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A program's start screen offers the next step of an exercise whose standard is met, and changes nothing until it is chosen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xhdpi")
class ProgramNextStepTest {
    private val compose = createComposeRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(MainScreenFixture.state(AppTheme.LIGHT)).around(compose)

    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private val db get() = AppDatabase.getDatabase(context)
    private val next = Catalogue.step("core.hollow_tuck")!!
    private val nextName get() = context.getString(next.name)
    private val ready = hasText("Ready for the next step") and hasClickAction()

    private fun program(): List<ProgramExercise> = runBlocking { db.programExerciseDao().getExercisesForProgramSync(1L) }
    private fun added() = runBlocking { db.exerciseDao().getExerciseByCatalogId(next.id) }

    /** The fixture's program, whose plank (last held 37 and 36 s) meets a standard of 2 × 30 s. */
    private fun open() {
        runBlocking {
            db.exerciseDao().updateExercise(db.exerciseDao().getExerciseById(4L)!!.copy(catalogId = "core.plank", targetSets = 2, targetValue = 30))
        }
        val vm = TrainingViewModel(context)
        compose.setContent { CalisthenicsMemoryTheme { ProgramExecutionScreen(vm, 1L, onNavigateBack = {}, onComplete = {}) } }
        settle()
    }

    private fun settle() = repeat(4) { compose.waitForIdle(); Thread.sleep(300) }

    private fun openOffer() {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(ready)
        compose.onNode(ready).performClick()
        settle()
    }

    private fun choose(label: String) {
        compose.onNode(hasText(label) and hasClickAction()).performScrollTo().performClick()
        settle()
    }

    /** The start screen now plans the next step, in the plank's two sets. */
    private fun assertPlanned() {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(nextName))
        compose.onNode(hasText(nextName) and hasText("2 sets\u00a0×\u00a0${next.working.value}", substring = true)).assertExists()
        compose.onNode(ready).assertDoesNotExist()
    }

    @Test fun `closing the offer changes nothing`() {
        open()
        val before = program()
        openOffer()
        choose("Cancel")
        assertEquals(before, program())
        assertNull(added())
        compose.onNode(hasText("Plank") and hasClickAction()).assertExists()
        compose.onNode(ready).assertExists()
    }

    @Test fun `just for today changes this run and leaves the program`() {
        open()
        val before = program()
        openOffer()
        choose("Just for today")
        assertPlanned()
        assertNotNull(added())
        assertEquals(before, program())
    }

    @Test fun `from now on changes the program in that place too`() {
        open()
        val before = program()
        openOffer()
        choose("In the program from now on")
        assertPlanned()
        assertEquals(before.dropLast(1) + before.last().copy(exerciseId = added()!!.id, targetValue = next.working.value), program())
    }

    @Test fun `with suggestions turned off nothing is offered`() {
        ProgressionPreferences(context).setShowSuggestions(false)
        try {
            open()
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Plank"))
            compose.onNode(ready).assertDoesNotExist()
        } finally {
            ProgressionPreferences(context).setShowSuggestions(true)
        }
    }

    @Test fun `the offer fits at 200 percent text`() {
        RuntimeEnvironment.setFontScale(2f)
        try {
            open()
            fun check() = textFitProblems(compose).let { assertTrue(it.joinToString("\n"), it.isEmpty()) }
            compose.onNode(hasScrollToNodeAction()).performScrollToNode(ready)
            check()
            openOffer()
            check()
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }
}
