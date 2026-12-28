package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.app.Application
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import org.junit.Assert.assertEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.performTextReplacement
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.viewmodel.CsvTransfer
import io.github.gonbei774.calisthenicsmemory.viewmodel.RECORDS_CSV_HEADER
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** An exercise with no target and no history starts with no invented numbers: Start says what is missing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class WorkoutSetupDefaultsTest {
    private val compose = createComposeRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(MainScreenFixture.state(AppTheme.LIGHT)).around(compose)

    private var started = 0

    @Test fun `Start with no reps asks for a number and starts nothing`() {
        val vm = TrainingViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent {
            CalisthenicsMemoryTheme {
                SettingsStep(exercise = Exercise(id = 99, name = "Hollow hold", type = "Dynamic"), viewModel = vm, onStartWorkout = { started++ })
            }
        }
        compose.onNodeWithText("Start").performClick()
        compose.onNodeWithText("Enter a number").assertExists()
        assertEquals(0, started)
    }

    @Test fun `a hold follows the Auto mode setting`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        WorkoutPreferences(context).setAutoMode(true)
        val vm = TrainingViewModel(context)
        compose.setContent {
            CalisthenicsMemoryTheme {
                SettingsStep(exercise = Exercise(id = 98, name = "Plank", type = "Isometric"), viewModel = vm, onStartWorkout = {})
            }
        }
        compose.onNodeWithText("More options").performScrollTo().performClick()
        compose.onNode(hasText("Finish sets automatically") and isToggleable()).assertIsOn()
    }

    @Test fun `Simple counting turns the rep timer and the counting off`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val vm = TrainingViewModel(context)
        compose.setContent {
            CalisthenicsMemoryTheme {
                SettingsStep(exercise = Exercise(id = 97, name = "Squat", type = "Dynamic"), viewModel = vm, onStartWorkout = {})
            }
        }
        compose.onNodeWithText("Simple").performScrollTo().performClick()
        val prefs = WorkoutPreferences(context)
        assertEquals(false, prefs.isDynamicCountSoundEnabled())
        assertEquals(false, prefs.isRepCountEnabled())
    }

    @Test fun `last time's warm-up decides neither the reps nor the weight, and typed values survive a recreation`() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(context)
        val dip = runBlocking {
            db.exerciseDao().insertExercise(Exercise(name = "Dip", type = "Dynamic", weightTrackingEnabled = true)).let { db.exerciseDao().getExerciseById(it)!! }
        }
        runBlocking {
            CsvTransfer(db) {}.importRecordsFromCsv(
                RECORDS_CSV_HEADER + "\nDip,Dynamic,2026-03-01,10:00,1,15,,,,10000,,true,,,,\nDip,Dynamic,2026-03-01,10:00,2,8,,,,20000,,false,,,,",
            )
        }
        val vm = TrainingViewModel(context)
        val restoration = StateRestorationTester(compose)
        restoration.setContent { CalisthenicsMemoryTheme { SettingsStep(exercise = dip, viewModel = vm, onStartWorkout = {}) } }
        compose.waitUntil(5_000) { compose.onAllNodes(hasText("20", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasSetTextAction() and hasText("8")).assertExists()
        compose.onNode(hasSetTextAction() and hasText("15")).assertDoesNotExist()

        compose.onNode(hasSetTextAction() and hasText("8")).performTextReplacement("11")
        restoration.emulateSavedInstanceStateRestore()
        repeat(4) { compose.waitForIdle(); Thread.sleep(200) }
        compose.onNode(hasSetTextAction() and hasText("11")).assertExists()
    }
}
