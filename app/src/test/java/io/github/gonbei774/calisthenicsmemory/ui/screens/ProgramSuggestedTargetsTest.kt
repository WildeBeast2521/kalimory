package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.ProgressionPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.runBlocking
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

/** A program's start screen offers suggested targets with their reason, and applies them only when chosen. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w320dp-h640dp-xhdpi")
class ProgramSuggestedTargetsTest {
    private val compose = createComposeRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(MainScreenFixture.state(AppTheme.LIGHT)).around(compose)

    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private val why = hasText("Your last two sessions were short of", substring = true)
    private val suggested = hasText("Suggested") and hasClickAction()

    /** The fixture's program: its plank (2 × 45 s, last held 37 and 36 s) is a catalogue step, its other exercises are not. */
    private fun open() {
        runBlocking {
            val exercises = AppDatabase.getDatabase(context).exerciseDao()
            exercises.updateExercise(exercises.getExerciseById(4L)!!.copy(catalogId = "core.plank"))
        }
        val vm = TrainingViewModel(context)
        compose.setContent { CalisthenicsMemoryTheme { ProgramExecutionScreen(vm, 1L, onNavigateBack = {}, onComplete = {}) } }
        repeat(4) { compose.waitForIdle(); Thread.sleep(300) }
    }

    private fun scrollTo(text: String) = compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true))

    private fun choose(label: String) {
        scrollTo("Auto-fill target values")
        compose.onNode(hasText(label) and hasClickAction()).performClick()
        compose.waitForIdle()
    }

    @Test fun `the suggested target and its reason come with the choice and go with another`() {
        open()
        scrollTo("Plank")
        compose.onNode(hasText("2 sets\u00a0×\u00a045", substring = true)).assertExists()
        compose.onNode(why).assertDoesNotExist()

        choose("Suggested")
        compose.onNode(suggested).assertIsSelected()
        // An exercise from outside the catalogue keeps the program's target.
        scrollTo("Push-up")
        compose.onNode(hasText("3 sets\u00a0×\u00a012", substring = true)).assertExists()
        scrollTo("Plank")
        compose.onNode(hasText("2 sets\u00a0×\u00a041", substring = true)).assertExists()
        compose.onNode(why).assertExists()

        // A target of the user's own is not the suggested one, so the reason goes.
        compose.onNode(why).performClick()
        compose.waitForIdle()
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasSetTextAction() and hasText("41"))
        compose.onAllNodes(hasSetTextAction() and hasText("41")).onFirst().performTextReplacement("50")
        scrollTo("Plank")
        compose.onNode(why).assertDoesNotExist()

        choose("Program")
        scrollTo("Plank")
        compose.onNode(hasText("2 sets\u00a0×\u00a045", substring = true)).assertExists()
        compose.onNode(why).assertDoesNotExist()
    }

    @Test fun `with suggestions turned off there is no such choice`() {
        ProgressionPreferences(context).setShowSuggestions(false)
        try {
            open()
            scrollTo("Auto-fill target values")
            compose.onNode(suggested).assertDoesNotExist()
        } finally {
            ProgressionPreferences(context).setShowSuggestions(true)
        }
    }

    @Test fun `the choice and the reason fit at 200 percent text`() {
        RuntimeEnvironment.setFontScale(2f)
        try {
            open()
            choose("Suggested")
            fun check() = textFitProblems(compose).let { assertTrue(it.joinToString("\n"), it.isEmpty()) }
            check()
            scrollTo("Plank")
            check()
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }
}
