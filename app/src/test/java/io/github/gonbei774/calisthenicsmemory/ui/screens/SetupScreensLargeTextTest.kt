package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EmptyCounts
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LiveSetRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetFields
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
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

/**
 * The workout and program setup screens, Settings and the Programs and To Do lists at 200 % text on a 360 dp phone: no text cut off. These rows used
 * fixed widths and heights that only fit at 100 %, so switches left the card, buttons lost their text and
 * numbers were clipped. (Switch names and touch targets are checked in SwitchRowTest.)
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class SetupScreensLargeTextTest {
    private val compose = createComposeRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(MainScreenFixture.state(AppTheme.LIGHT)).around(compose)

    private fun inspect(ignore: String? = null, scale: Float = 2f, content: @Composable (TrainingViewModel) -> Unit) {
        RuntimeEnvironment.setFontScale(scale)
        try {
            val vm = TrainingViewModel(ApplicationProvider.getApplicationContext<Application>())
            compose.setContent { CalisthenicsMemoryTheme { content(vm) } }
            repeat(4) { compose.waitForIdle(); Thread.sleep(300) }
            val problems = textFitProblems(compose).filterNot { ignore != null && it.startsWith(ignore) }
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    @Test fun `workout setup for a rep exercise`() = inspect { WorkoutScreen(it, {}, initialExerciseId = 1L) }

    @Test fun `workout setup for a hold`() = inspect { WorkoutScreen(it, {}, initialExerciseId = 4L) }

    @Test fun `program setup`() = inspect { ProgramExecutionScreen(it, 1L, onNavigateBack = {}, onComplete = {}) }

    // The list rows: a full-size Start button used to leave the name a few letters wide.
    @Test fun `programs list`() = inspect { ProgramListScreen(it, {}, {}, {}) }

    @Test fun `to do list`() = inspect { ToDoScreen(it, {}, {}, {}, {}, {}) }

    // The top bar's collapsed title ("New interval") is shortened beside the Save button at this size: that
    // is the top bar's own problem (one shared bar, with room for two lines, is planned), not the rows.
    @Test fun `new interval`() = inspect { IntervalEditScreen(it, null, {}, {}) }

    @Test fun `log a past workout entry`() = inspect { RecordScreen(it, {}, initialExerciseId = 1L) }

    @Test fun `settings`() = inspect { SettingsScreenNew(it, {}, {}, {}, {}, {}, {}) }

    // Same top-bar limit as above: the collapsed title is shortened beside the back button at this size.
    @Test fun `backup`() = inspect { BackupScreen(it, {}) }

    @Test fun `csv files`() = inspect { CsvDataManagementScreen(it, {}) }

    @Test fun `share`() = inspect { ShareHubScreen(it, {}, {}) }

    // Text did not fit here at normal size either, once the step buttons grew to a 48 dp touch target.
    @Test fun `log a past workout entry at normal size`() = inspect(scale = 1f) { RecordScreen(it, {}, initialExerciseId = 1L) }

    @Test fun `program setup at normal size`() = inspect(scale = 1f) { ProgramExecutionScreen(it, 1L, onNavigateBack = {}, onComplete = {}) }

    @Test fun `new interval at normal size`() = inspect(scale = 1f) { IntervalEditScreen(it, null, {}, {}) }

    // A one-sided set's result row: the side names must not be split inside a word, at either size.
    private val oneSidedFields = SetFields(
        dynamic = true, unilateral = true, weight = true, assistance = true,
    )
    private val rightSet = WorkoutSet(setNumber = 1, side = "Right", targetValue = 4, actualValue = 4, isCompleted = true, weightG = 2_500, assistanceG = 3_500)
    private val leftSet = rightSet.copy(side = "Left", weightG = 5_000, assistanceG = 8_500)

    @Test fun `one-sided set row`() = inspect {
        // It sits in the confirmation's scrolling list, so what is below the fold is reachable.
        Column(Modifier.verticalScroll(rememberScrollState())) {
            LiveSetRow(1, rightSet, leftSet, oneSidedFields, EmptyCounts())
        }
    }

    @Test fun `one-sided set row at normal size`() = inspect(scale = 1f) {
        // It sits in the confirmation's scrolling list, so what is below the fold is reachable.
        Column(Modifier.verticalScroll(rememberScrollState())) {
            LiveSetRow(1, rightSet, leftSet, oneSidedFields, EmptyCounts())
        }
    }

    // The exercise form with its muscle chips: 34 chips wrap rather than cut text off.
    @Test fun `new exercise form with the muscle chips`() = inspect { UnifiedAddDialog(exercise = null, viewModel = it, onDismiss = {}) }

    @Test fun `new exercise form with the muscle chips at normal size`() = inspect(scale = 1f) { UnifiedAddDialog(exercise = null, viewModel = it, onDismiss = {}) }
}
