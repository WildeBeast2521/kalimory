package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.runtime.Composable
import io.github.gonbei774.calisthenicsmemory.ui.screens.summary.WorkoutSummaryScreen
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

/**
 * Every full screen of the app, drawn on its own with the made-up training history of
 * [MainScreenFixture]. [ScreenCatalogueTest] audits each at 200 % text in several languages, and
 * [ScreenCatalogueCoverageTest] fails when a new `Screen` has no entry here, so a new screen cannot
 * ship without the audits.
 */
internal object ScreenCatalogue {
    val screens: Map<String, @Composable (TrainingViewModel) -> Unit> = linkedMapOf(
        "ToDo" to { ToDoScreen(it, {}, {}, {}, {}, {}) },
        "Create" to { CreateScreen(it, onNavigateBack = {}) },
        "Settings" to { SettingsScreenNew(it, {}, {}, {}, {}, {}, {}) },
        "WeeklyReview" to { io.github.gonbei774.calisthenicsmemory.ui.screens.review.WeeklyReviewScreen(it, {}, {}) },
        "BodyMap" to { io.github.gonbei774.calisthenicsmemory.ui.screens.review.BodyMapScreen(it, {}) },
        "BodyWeight" to { io.github.gonbei774.calisthenicsmemory.ui.screens.view.BodyWeightScreen(it, {}) },
        "RestTimer" to { RestTimerScreen({}) },
        "Record" to { RecordScreen(it, {}, initialExerciseId = 1L) },
        "Workout" to { WorkoutScreen(it, {}, initialExerciseId = 1L) },
        "ProgramList" to { ProgramListScreen(it, {}, {}, {}) },
        "ProgramEdit" to { ProgramEditScreen(it, 1L, {}, {}) },
        "ProgramExecution" to { ProgramExecutionScreen(it, 1L, onNavigateBack = {}, onComplete = {}) },
        "IntervalList" to { IntervalListScreen(it, {}, {}, {}) },
        "IntervalEdit" to { IntervalEditScreen(it, null, {}, {}) },
        "IntervalExecution" to { IntervalExecutionScreen(it, 1L, onNavigateBack = {}, onComplete = {}) },
        "CommunityShareExport" to { CommunityShareExportScreen(it, onNavigateBack = {}) },
        "Backup" to { BackupScreen(it, {}) },
        "CsvDataManagement" to { CsvDataManagementScreen(it, {}) },
        "ShareHub" to { ShareHubScreen(it, {}, {}) },
        "WorkoutSummary" to { WorkoutSummaryScreen(viewModel = it, sessionId = 1L, onDone = {}) },
        "Catalogue" to { io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.CatalogueScreen(it, {}, {}) },
        "Year" to { io.github.gonbei774.calisthenicsmemory.ui.screens.year.YearScreen(it, {}, {}) },
        "ExerciseDetail" to { io.github.gonbei774.calisthenicsmemory.ui.screens.exercise.ExerciseScreen(it, 1L, {}, {}, {}) },
        "CatalogueChain" to { io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.CatalogueChainScreen(it, "push", {}) },
    )

    /** Screens audited elsewhere, with the reason. */
    val auditedElsewhere = mapOf(
        "Home" to "the four tabs: LargeTextTest and the screenshot tests",
        // The licence list library is compiled for Java 21 and cannot load in the JDK 17 unit tests.
        "Licenses" to "the library draws the list; checked on the emulator",
    )
}
