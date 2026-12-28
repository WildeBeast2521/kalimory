package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.app.Application
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.WorkoutEditorScreen
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutRef
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What is typed about a past workout stays until it is saved: through a failed save and through a recreation. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class RecordScreenDraftTest {
    private val compose = createComposeRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(MainScreenFixture.state(AppTheme.LIGHT)).around(compose)

    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private val comment = hasSetTextAction() and hasText("Comment", substring = true)
    private fun waitFor(text: String) = compose.waitUntil(5_000) { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    /** The save runs off the main thread and comes back to it. */
    private fun settle() = repeat(5) { compose.waitForIdle(); Thread.sleep(300) }

    @Test fun `the past-workout form keeps its draft, and closes only once the workout is saved`() {
        val vm = TrainingViewModel(context)
        var closed = 0
        val restoration = StateRestorationTester(compose)
        restoration.setContent { CalisthenicsMemoryTheme { RecordScreen(vm, onNavigateBack = { closed++ }, initialExerciseId = 1L) } }
        waitFor("Push-up")
        compose.onNode(comment).performTextInput("felt good")
        restoration.emulateSavedInstanceStateRestore()
        waitFor("felt good")
        waitFor("Push-up")

        // A write that fails: the form stays.
        val db = AppDatabase.getDatabase(context).openHelper.writableDatabase
        db.execSQL("CREATE TRIGGER refuse BEFORE INSERT ON workout_sessions BEGIN SELECT RAISE(ABORT, 'full'); END")
        compose.onNodeWithText("Save workout").performClick()
        settle()
        assertEquals(UiMessage.ErrorOccurred, vm.snackbarMessage.value)
        assertEquals(0, closed)
        waitFor("felt good")

        db.execSQL("DROP TRIGGER refuse")
        compose.onNodeWithText("Save workout").performClick()
        settle()
        assertEquals(1, closed)
    }

    @Test fun `the workout editor keeps its draft`() {
        val vm = TrainingViewModel(context)
        val restoration = StateRestorationTester(compose)
        restoration.setContent { CalisthenicsMemoryTheme { WorkoutEditorScreen(WorkoutRef.Legacy("2026-03-12", "07:00", ""), vm, onClose = {}) } }
        waitFor("Push-up")
        compose.onNode(comment).performTextInput("felt good")
        restoration.emulateSavedInstanceStateRestore()
        waitFor("felt good")
        waitFor("Push-up")
    }
}
