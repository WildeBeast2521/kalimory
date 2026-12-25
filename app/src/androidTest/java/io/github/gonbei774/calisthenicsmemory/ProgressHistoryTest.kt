package io.github.gonbei774.calisthenicsmemory

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import io.github.gonbei774.calisthenicsmemory.data.v2.BodySide
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.Laterality
import io.github.gonbei774.calisthenicsmemory.data.v2.SessionExerciseEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.SetEntryEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.SetEntryStatus
import io.github.gonbei774.calisthenicsmemory.data.v2.TimePrecision
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionStatus
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSourceType
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PRIMARY_NAVIGATION_BAR_TAG
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatStoredDate
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatStoredTime
import java.time.LocalDate
import java.time.ZoneId

/** Progress shows legacy and v2-only workouts together, and offers edit actions only for legacy ones. */
@RunWith(AndroidJUnit4::class)
class ProgressHistoryTest {
    // Before the app launches: the welcome guide would otherwise open first.
    @get:Rule(order = 0)
    val welcomeSeen = WelcomeSeenRule()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = AppDatabase.getDatabase(context)

    // Synthetic data, unique per run.
    private val exerciseName = "Progress test row ${System.nanoTime()}"
    private var exerciseId = 0L
    private var sessionId = 0L
    private lateinit var scenario: ActivityScenario<MainActivity>

    @Before
    fun seed(): Unit = runBlocking {
        exerciseId = database.exerciseDao().insertExercise(Exercise(name = exerciseName, type = "Dynamic"))
        val today = AppClock.today()
        database.trainingRecordDao().insertRecord(
            TrainingRecord(exerciseId = exerciseId, valueRight = 41, setNumber = 1, date = today.toString(), time = "06:00")
        )
        // A v2-only workout later the same day.
        val startedAt = today.atTime(20, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val dao = database.workoutSessionDao()
        sessionId = dao.insertSession(
            WorkoutSessionEntity(
                status = WorkoutSessionStatus.COMPLETED, sourceType = WorkoutSourceType.AD_HOC,
                startedAtEpochMillis = startedAt, updatedAtEpochMillis = startedAt, timePrecision = TimePrecision.EXACT,
            )
        )
        val sessionExerciseId = dao.insertSessionExercise(
            SessionExerciseEntity(
                workoutSessionId = sessionId, orderIndex = 0, exerciseId = exerciseId, exerciseNameSnapshot = exerciseName,
                exerciseKindSnapshot = ExerciseKind.DYNAMIC, lateralitySnapshot = Laterality.BILATERAL,
            )
        )
        dao.insertSetEntries(
            listOf(
                SetEntryEntity(
                    sessionExerciseId = sessionExerciseId, orderIndex = 0, setNumber = 1, status = SetEntryStatus.COMPLETED,
                    side = BodySide.BILATERAL, repetitions = 37, completedAtEpochMillis = startedAt,
                    timePrecision = TimePrecision.EXACT,
                )
            )
        )
    }

    @After
    fun cleanUp(): Unit = runBlocking {
        if (::scenario.isInitialized) scenario.close()
        // Session exercises and set entries cascade from the session; records cascade from the exercise.
        database.openHelper.writableDatabase.execSQL("DELETE FROM workout_sessions WHERE id = ?", arrayOf<Any>(sessionId))
        database.exerciseDao().deleteExerciseById(exerciseId)
    }

    @Test
    fun listShowsLegacyAndV2WorkoutsButOnlyLegacyIsEditable() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        val progress = context.getString(PrimaryDestination.PROGRESS.label)
        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(progress).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasText(progress) and hasAnyAncestor(hasTestTag(PRIMARY_NAVIGATION_BAR_TAG))).performClick()
        rule.onNodeWithText(context.getString(R.string.tab_list)).performClick()
        collapseTitle()
        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(exerciseName).fetchSemanticsNodes().size == 2
        }

        // Dates are shown in the device's locale, followed by the stored minute.
        val today = formatStoredDate(AppClock.today().toString(), context.resources.configuration.locales[0])
        rule.onNodeWithText("$today ${formatStoredTime(context, "06:00")}", substring = true).assertExists()
        rule.onNodeWithText("$today ${formatStoredTime(context, "20:00")}", substring = true).assertExists()
        // Both sessions can be edited and deleted.
        rule.onAllNodesWithContentDescription(context.getString(R.string.menu)).assertCountEquals(2)
    }

    @Test
    fun tappingASetOpensItsWorkoutInTheEditor() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        val progress = context.getString(PrimaryDestination.PROGRESS.label)
        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(progress).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasText(progress) and hasAnyAncestor(hasTestTag(PRIMARY_NAVIGATION_BAR_TAG))).performClick()
        rule.onNodeWithText(context.getString(R.string.tab_list)).performClick()
        collapseTitle()
        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(exerciseName).fetchSemanticsNodes().size == 2
        }

        // The newest workout's row (the v2 one) opens the whole workout in the editor; back returns to the list.
        // The legacy workout's editor is covered by WorkoutEditorTest.
        rule.onAllNodesWithText(exerciseName)[0].performClick()
        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(context.getString(R.string.workout_edit_title)).fetchSemanticsNodes().isNotEmpty()
        }
        pressBack()
        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(context.getString(R.string.workout_edit_title)).fetchSemanticsNodes().isEmpty()
        }
    }

    // The large title takes room the list needs on a short screen; scrolling collapses it.
    private fun collapseTitle() {
        rule.waitUntil(STARTUP_TIMEOUT_MS) { rule.onAllNodesWithText(exerciseName).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange) and hasAnyDescendant(hasText(exerciseName))).performTouchInput { swipeUp(startY = height * 0.8f, endY = height * 0.3f) }
        rule.waitForIdle()
    }

    private fun pressBack() {
        rule.waitForIdle()
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun deletingAV2WorkoutRemovesOnlyIt() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        val progress = context.getString(PrimaryDestination.PROGRESS.label)
        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(progress).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNode(hasText(progress) and hasAnyAncestor(hasTestTag(PRIMARY_NAVIGATION_BAR_TAG))).performClick()
        rule.onNodeWithText(context.getString(R.string.tab_list)).performClick()
        collapseTitle()
        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(exerciseName).fetchSemanticsNodes().size == 2
        }

        // Newest first: the v2 workout at 20:00 is the first session card.
        rule.onAllNodesWithContentDescription(context.getString(R.string.menu))[0].performClick()
        rule.onNodeWithText(context.getString(R.string.delete)).performClick()
        rule.onNode(hasText(context.getString(R.string.delete)) and hasAnyAncestor(isDialog())).performClick()

        rule.waitUntil(STARTUP_TIMEOUT_MS) {
            rule.onAllNodesWithText(exerciseName).fetchSemanticsNodes().size == 1
        }
        rule.onNodeWithText("${formatStoredDate(AppClock.today().toString(), context.resources.configuration.locales[0])} ${formatStoredTime(context, "06:00")}", substring = true).assertExists()
        runBlocking { assertNull(database.workoutSessionDao().session(sessionId)) }
    }

    private companion object {
        const val STARTUP_TIMEOUT_MS = 10_000L
    }
}
