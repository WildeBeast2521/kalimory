package io.github.gonbei774.calisthenicsmemory

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.hasClickAction
import android.content.Context
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import java.io.File
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutCheckpointStore
import io.github.gonbei774.calisthenicsmemory.ui.screens.INTERVAL_CHECKPOINT_FILE
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.data.ProgramSessionCheckpointStore
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.data.v2.SetEntryStatus
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSourceType
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PRIMARY_NAVIGATION_BAR_TAG
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import io.github.gonbei774.calisthenicsmemory.ui.screens.SingleSessionCheckpoint
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end workout flows through the real screens (Task 8 acceptance): each run is saved as
 * one v2 session, an interrupted run is offered for resume after the activity is recreated, and
 * an abandoned run saves nothing.
 */
@RunWith(AndroidJUnit4::class)
class UnifiedWorkoutFlowTest {
    // Before the app launches: the welcome guide would otherwise open first.
    @get:Rule(order = 0)
    val welcomeSeen = WelcomeSeenRule()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = AppDatabase.getDatabase(context)
    private val prefs = context.getSharedPreferences("workout_preferences", Context.MODE_PRIVATE)
    private var savedPrefs: Map<String, *> = emptyMap<String, Any>()

    // Synthetic data, unique per run.
    private val exerciseName = "Flow squat ${System.nanoTime()}"
    private var exerciseId = 0L
    private var programId = 0L
    private var intervalProgramId = 0L
    private var sessionsBefore = emptySet<Long>()
    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun text(id: Int) = context.getString(id)

    @Before
    fun seed(): Unit = runBlocking {
        savedPrefs = prefs.all.toMap()
        WorkoutPreferences(context).apply {
            // No countdowns or rests, and sets are finished with the Complete button.
            setStartCountdownEnabled(false)
            // Program mode reads the seconds directly.
            setStartCountdown(0)
            setSetIntervalEnabled(false)
            setAutoMode(false)
        }
        exerciseId = database.exerciseDao().insertExercise(
            Exercise(name = exerciseName, type = "Dynamic", targetSets = 2, targetValue = 3, repDuration = 1, restInterval = 0)
        )
        val programName = "Flow program ${System.nanoTime()}"
        programId = database.programDao().insert(Program(name = programName))
        database.programExerciseDao().insert(
            ProgramExercise(programId = programId, exerciseId = exerciseId, sortOrder = 0, sets = 2, targetValue = 3, intervalSeconds = 0)
        )
        intervalProgramId = database.intervalProgramDao().insert(
            IntervalProgram(name = "Flow interval ${System.nanoTime()}", workSeconds = 2, restSeconds = 1, rounds = 1, roundRestSeconds = 0)
        )
        database.intervalProgramExerciseDao().insert(
            IntervalProgramExercise(programId = intervalProgramId, exerciseId = exerciseId, sortOrder = 0)
        )
        sessionsBefore = database.workoutSessionDao().sessionsNewestFirst().map { it.id }.toSet()
        clearCheckpoints()
    }

    private fun clearCheckpoints() {
        SingleSessionCheckpoint.file(context.filesDir).clear()
        ProgramSessionCheckpointStore(File(context.filesDir, ProgramSessionCheckpointStore.FILE_NAME)).clear()
        WorkoutCheckpointStore(File(context.filesDir, INTERVAL_CHECKPOINT_FILE)).clear()
    }

    @After
    fun cleanUp(): Unit = runBlocking {
        if (::scenario.isInitialized) scenario.close()
        val created = newSessions().map { it.id }
        if (created.isNotEmpty()) database.workoutSessionDao().deleteSessions(created)
        database.programDao().deleteById(programId)
        database.intervalProgramDao().deleteById(intervalProgramId)
        database.todoTaskDao().deleteByReference(TodoTask.TYPE_PROGRAM, programId)
        database.todoTaskDao().deleteByReference(TodoTask.TYPE_INTERVAL, intervalProgramId)
        database.exerciseDao().deleteExerciseAndTodoTasks(database.exerciseDao().getExerciseById(exerciseId)!!)
        clearCheckpoints()
        prefs.edit().clear().apply {
            savedPrefs.forEach { (key, value) ->
                when (value) {
                    is Boolean -> putBoolean(key, value)
                    is Int -> putInt(key, value)
                    is Long -> putLong(key, value)
                    is Float -> putFloat(key, value)
                    is String -> putString(key, value)
                }
            }
        }.commit()
    }

    private suspend fun newSessions(): List<WorkoutSessionEntity> =
        database.workoutSessionDao().sessionsNewestFirst().filter { it.id !in sessionsBefore }

    private fun waitForText(value: String, substring: Boolean = false) = rule.waitUntil(TIMEOUT_MS) {
        rule.onAllNodesWithText(value, substring = substring).fetchSemanticsNodes().isNotEmpty()
    }

    /** Today, loaded; its Start button opens the sheet with the four ways to train (see [clickSheetRow]). */
    private fun launchAndOpenStartSheet() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForText(text(R.string.today_start))
    }

    /**
     * Opens the Start sheet from Today's Start button and taps [label]. A click made while Today is still
     * settling can be lost on a slow machine (the CI emulator), so a sheet that does not open is opened again.
     */
    private fun clickSheetRow(label: String) {
        val row = hasText(label) and hasClickAction()
        fun present() = rule.onAllNodes(row).fetchSemanticsNodes().isNotEmpty()
        repeat(3) {
            if (!present()) // On a short screen the hero's button is under the navigation bar until scrolled into view.
            rule.onAllNodes(hasText(text(R.string.today_start)) and hasClickAction()).onFirst().performScrollTo().performClick()
            try {
                rule.waitUntil(6_000) { present() }
                rule.onNode(row).performClick()
                return
            } catch (_: ComposeTimeoutException) {
                // Try the click again.
            }
        }
        val onScreen = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }
        throw AssertionError("No clickable '$label' after opening the Start sheet. Texts on screen: $onScreen")
    }

    /** Today's Start sheet, then Exercise, then the seeded exercise, then Start. */
    private fun startSingleWorkout() {
        launchAndOpenStartSheet()
        clickSheetRow(text(R.string.exercise))
        waitForText(exerciseName)
        rule.onNodeWithText(exerciseName).performClick()
        // Sets and targets start blank; this fills them from the exercise (2 sets of 3 reps).
        waitForText(text(R.string.workout_more_options))
        rule.onNodeWithText(text(R.string.workout_more_options)).performScrollTo().performClick()
        waitForText(text(R.string.apply_exercise_settings))
        rule.onNodeWithText(text(R.string.apply_exercise_settings)).performScrollTo().performClick()
        rule.onNodeWithText(text(R.string.start_workout)).performClick()
    }

    /** The set's main button reads Done, or Finish on the last set. */
    private fun doneButton() = hasClickAction() and (hasText(text(R.string.summary_done)) or hasText(text(R.string.workout_finish)))

    private fun waitForDone() = rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(doneButton()).fetchSemanticsNodes().isNotEmpty() }

    /** Finishes the set on screen with the Complete button and saves it at its target value. */
    private fun completeSet() {
        waitForDone()
        rule.onNode(doneButton()).performClick()
        // The counter may still be at 0; a set saved without a value counts as not done.
        // Every exercise here targets 3 reps; one semantics step moves one rep.
        repeat(3) { rule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress)).performSemanticsAction(SemanticsActions.SetProgress) { it(3f) } }
        rule.onNodeWithText(text(R.string.workout_save_set)).performClick()
        // The main button ignores a second tap within 600 ms of the last, so a scripted run waits as a person would.
        Thread.sleep(700)
    }

    /** Opens the program or interval screen from its due to-do on Today, as a user would. */
    private fun openFromToday(type: String, referenceId: Long, name: String) = runBlocking {
        database.todoTaskDao().insert(TodoTask(type = type, referenceId = referenceId, sortOrder = 0))
        scenario = ActivityScenario.launch(MainActivity::class.java)
        waitForText(name)
        rule.onNodeWithText(name).performClick()
    }

    private suspend fun programName() = database.programDao().getProgramById(programId)!!.name
    private suspend fun intervalName() = database.intervalProgramDao().getProgramById(intervalProgramId)!!.name

    private fun pressBack() {
        rule.waitForIdle()
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun singleWorkoutIsSavedAsOneSession() = runBlocking {
        startSingleWorkout()
        completeSet()
        completeSet()
        waitForText(text(R.string.record_workout))
        rule.onNodeWithText(text(R.string.record_workout)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val session = newSessions().single()
        assertEquals(WorkoutSourceType.AD_HOC, session.sourceType)
        val sets = database.workoutSessionDao().sessionGraph(session.id)!!.exercises.single().second
        assertEquals(listOf(SetEntryStatus.COMPLETED, SetEntryStatus.COMPLETED), sets.map { it.status })
        assertNull(SingleSessionCheckpoint.file(context.filesDir).load())
        // The summary follows the save, and Done returns to where the workout started.
        waitForText(text(R.string.workout_summary_title))
        rule.onNodeWithText(text(R.string.summary_done)).performClick()
        waitForText(text(PrimaryDestination.TODAY.label))
    }

    @Test
    fun aSkippedSetIsSavedAsSkippedAndTheNextOneStillRuns() = runBlocking {
        startSingleWorkout()
        // Skip is in the workout menu.
        waitForDone()
        rule.onNodeWithContentDescription(text(R.string.workout_options)).performClick()
        waitForText(text(R.string.skip_set_button))
        rule.onNodeWithText(text(R.string.skip_set_button)).performClick()
        // Wait for the second set to be on screen, so the Complete tap cannot land on the set just skipped.
        waitForText("Set 2/2", substring = true)
        completeSet()
        waitForText(text(R.string.record_workout))
        rule.onNodeWithText(text(R.string.record_workout)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val sets = database.workoutSessionDao().sessionGraph(newSessions().single().id)!!.exercises.single().second
        assertEquals(listOf(SetEntryStatus.SKIPPED, SetEntryStatus.COMPLETED), sets.map { it.status })
    }

    @Test
    fun singleWorkoutSurvivesRecreationThroughTheResumeOffer() = runBlocking {
        startSingleWorkout()
        completeSet()
        waitForDone()

        // The activity is recreated mid-workout; the screen state is gone but the checkpoint is not.
        scenario.recreate()
        waitForText(text(R.string.interval_resume_title))
        rule.onNodeWithText(text(R.string.interval_resume_confirm)).performClick()
        completeSet()
        waitForText(text(R.string.record_workout))
        rule.onNodeWithText(text(R.string.record_workout)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val sets = database.workoutSessionDao().sessionGraph(newSessions().single().id)!!.exercises.single().second
        assertEquals(2, sets.count { it.status == SetEntryStatus.COMPLETED })
    }

    @Test
    fun abandonedSingleWorkoutSavesNothing() = runBlocking {
        startSingleWorkout()
        completeSet()
        pressBack()
        // Back asks what to do (the leave sheet); discarding then asks once more.
        waitForText(text(R.string.workout_discard))
        rule.onNodeWithText(text(R.string.workout_discard)).performClick()
        rule.onNode(hasText(text(R.string.workout_discard)) and hasAnyAncestor(isDialog())).performClick()
        // Back on the Train destination, with nothing saved.
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(hasTestTag(PRIMARY_NAVIGATION_BAR_TAG)).fetchSemanticsNodes().isNotEmpty() }

        assertEquals(emptyList<WorkoutSessionEntity>(), newSessions())
        assertNull(SingleSessionCheckpoint.file(context.filesDir).load())
    }

    @Test
    fun programWorkoutIsSavedAsOneSession() = runBlocking {
        openFromToday(TodoTask.TYPE_PROGRAM, programId, programName())
        waitForText(text(R.string.start_workout))
        rule.onNodeWithText(text(R.string.start_workout)).performClick()
        completeSet()
        completeSet()
        waitForText(text(R.string.record_workout))
        rule.onNodeWithText(text(R.string.record_workout)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val session = newSessions().single()
        assertEquals(WorkoutSourceType.PROGRAM_TEMPLATE, session.sourceType)
        assertEquals(programId, session.sourceTemplateId)
        val sets = database.workoutSessionDao().sessionGraph(session.id)!!.exercises.single().second
        assertEquals(listOf(3, 3), sets.map { it.repetitions })
        waitForText(text(R.string.workout_summary_title))
    }

    /** Scrolls the open program's start screen to [target], once both are there. */
    private fun scrollProgramTo(target: SemanticsMatcher) = rule.waitUntil(TIMEOUT_MS) {
        try {
            rule.onNode(hasScrollToNodeAction()).performScrollToNode(target)
            true
        } catch (_: AssertionError) {
            false
        }
    }

    @Test
    fun aProgramRunsTheSuggestedTargetOnceChosenAndResumesWithIt() = runBlocking {
        // The program plans one set of 1; last time was 2, 2 against the exercise's own 2 x 3, so 2 x 3 is suggested.
        val catalogId = Catalogue.chain("leg_raise")!!.steps.first().id
        database.exerciseDao().getExerciseByCatalogId(catalogId)?.let { database.exerciseDao().updateExercise(it.copy(catalogId = null)) }
        database.exerciseDao().updateExercise(database.exerciseDao().getExerciseById(exerciseId)!!.copy(catalogId = catalogId))
        val step = database.programExerciseDao().getExercisesForProgramSync(programId).single()
        database.programExerciseDao().update(step.copy(sets = 1, targetValue = 1))
        val date = AppClock.today().minusDays(3).toString()
        database.trainingRecordDao().insertRecords((1..2).map { TrainingRecord(exerciseId = exerciseId, valueRight = 2, setNumber = it, date = date, time = "08:00") })

        openFromToday(TodoTask.TYPE_PROGRAM, programId, programName())
        val why = hasText(context.getString(R.string.suggestion_why_reach, "3"), substring = true)
        val suggested = hasText(text(R.string.program_use_suggested)) and hasClickAction()
        scrollProgramTo(suggested)
        // Nothing is applied until it is chosen.
        rule.onNode(why).assertDoesNotExist()
        rule.onNode(suggested).performClick()
        scrollProgramTo(why)

        rule.onNodeWithText(text(R.string.start_workout)).performClick()
        completeSet()
        waitForDone()
        scenario.recreate()
        waitForText(text(R.string.interval_resume_title))
        rule.onNodeWithText(text(R.string.interval_resume_confirm)).performClick()
        completeSet()
        waitForText(text(R.string.record_workout))
        rule.onNodeWithText(text(R.string.record_workout)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val sets = database.workoutSessionDao().sessionGraph(newSessions().single().id)!!.exercises.single().second
        assertEquals(listOf<Pair<Int?, Int?>>(3 to 3, 3 to 3), sets.map { it.targetRepetitions to it.repetitions })
        // The program itself is unchanged.
        assertEquals(listOf(1 to 1), database.programExerciseDao().getExercisesForProgramSync(programId).map { it.sets to it.targetValue })
    }

    @Test
    fun theNextStepJustForTodayIsRecordedAsItselfAfterAResume() = runBlocking {
        val exercises = database.exerciseDao()
        val (step, next) = Catalogue.chain("leg_raise")!!.steps
        val heldBefore = listOf(step.id, next.id).mapNotNull { exercises.getExerciseByCatalogId(it) }
        heldBefore.forEach { exercises.updateExercise(it.copy(catalogId = null)) }
        // Its own standard, 2 x 3, was met last time.
        exercises.updateExercise(exercises.getExerciseById(exerciseId)!!.copy(catalogId = step.id))
        val date = AppClock.today().minusDays(3).toString()
        database.trainingRecordDao().insertRecords((1..2).map { TrainingRecord(exerciseId = exerciseId, valueRight = 3, setNumber = it, date = date, time = "08:00") })
        val before = database.programExerciseDao().getExercisesForProgramSync(programId)
        try {
            openFromToday(TodoTask.TYPE_PROGRAM, programId, programName())
            val offer = hasText(text(R.string.progressions_ready)) and hasClickAction()
            scrollProgramTo(offer)
            rule.onNode(offer).performClick()
            waitForText(text(R.string.program_next_step_today))
            rule.onNodeWithText(text(R.string.program_next_step_today)).performScrollTo().performClick()
            rule.waitUntil(TIMEOUT_MS) { rule.onAllNodesWithText(text(R.string.program_next_step_today)).fetchSemanticsNodes().isEmpty() }
            val nextId = exercises.getExerciseByCatalogId(next.id)!!.id

            rule.onNodeWithText(text(R.string.start_workout)).performClick()
            completeSet()
            waitForDone()
            scenario.recreate()
            waitForText(text(R.string.interval_resume_title))
            rule.onNodeWithText(text(R.string.interval_resume_confirm)).performClick()
            completeSet()
            waitForText(text(R.string.record_workout))
            rule.onNodeWithText(text(R.string.record_workout)).performClick()

            rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
            val (recorded, sets) = database.workoutSessionDao().sessionGraph(newSessions().single().id)!!.exercises.single()
            assertEquals(nextId, recorded.exerciseId)
            assertEquals(listOf<Int?>(next.working.value, next.working.value), sets.map { it.targetRepetitions })
            assertEquals(before, database.programExerciseDao().getExercisesForProgramSync(programId))
        } finally {
            exercises.getExerciseByCatalogId(next.id)?.takeIf { added -> heldBefore.none { it.id == added.id } }?.let { exercises.deleteExerciseAndTodoTasks(it) }
            exercises.updateExercise(exercises.getExerciseById(exerciseId)!!.copy(catalogId = null))
            heldBefore.forEach { exercises.updateExercise(it) }
        }
    }

    @Test
    fun programWorkoutSurvivesRecreationThroughTheResumeOffer() = runBlocking {
        openFromToday(TodoTask.TYPE_PROGRAM, programId, programName())
        waitForText(text(R.string.start_workout))
        rule.onNodeWithText(text(R.string.start_workout)).performClick()
        completeSet()
        waitForDone()

        scenario.recreate()
        waitForText(text(R.string.interval_resume_title))
        rule.onNodeWithText(text(R.string.interval_resume_confirm)).performClick()
        completeSet()
        waitForText(text(R.string.record_workout))
        rule.onNodeWithText(text(R.string.record_workout)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val sets = database.workoutSessionDao().sessionGraph(newSessions().single().id)!!.exercises.single().second
        assertEquals(2, sets.count { it.status == SetEntryStatus.COMPLETED })
    }

    @Test
    fun aPausedProgramKeepsTheExerciseItStartedWithAfterAReplacement() = runBlocking {
        val replacementId = database.exerciseDao().insertExercise(Exercise(name = "Replacement ${System.nanoTime()}", type = "Isometric"))
        try {
            openFromToday(TodoTask.TYPE_PROGRAM, programId, programName())
            waitForText(text(R.string.start_workout))
            rule.onNodeWithText(text(R.string.start_workout)).performClick()
            completeSet()
            waitForDone()

            val step = database.programExerciseDao().getExercisesForProgramSync(programId).single()
            database.programExerciseDao().update(step.copy(exerciseId = replacementId, targetValue = 30))
            scenario.recreate()
            waitForText(text(R.string.interval_resume_title))
            rule.onNodeWithText(text(R.string.interval_resume_confirm)).performClick()
            completeSet()
            waitForText(text(R.string.record_workout))
            rule.onNodeWithText(text(R.string.record_workout)).performClick()

            rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
            val (recorded, sets) = database.workoutSessionDao().sessionGraph(newSessions().single().id)!!.exercises.single()
            assertEquals(exerciseId, recorded.exerciseId)
            assertEquals(3, recorded.targetRepetitions)
            assertEquals(listOf(3, 3), sets.map { it.repetitions })
        } finally {
            database.exerciseDao().deleteExerciseAndTodoTasks(database.exerciseDao().getExerciseById(replacementId)!!)
        }
    }

    @Test
    fun pastWorkoutIsRecordedAsEntered() = runBlocking {
        launchAndOpenStartSheet()
        clickSheetRow(text(R.string.home_record))
        waitForText(exerciseName)
        rule.onNodeWithText(exerciseName).performClick()
        typeTwoSetsOfThree()
        rule.onNodeWithText(text(R.string.record_save_workout)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val session = newSessions().single()
        assertEquals(WorkoutSourceType.MANUAL, session.sourceType)
        val sets = database.workoutSessionDao().sessionGraph(session.id)!!.exercises.single().second
        assertEquals(listOf(3, 3), sets.map { it.repetitions })
        assertEquals(listOf(SetEntryStatus.COMPLETED, SetEntryStatus.COMPLETED), sets.map { it.status })
    }

    @Test
    fun pastWorkoutWithSeveralExercisesIsOneSession() = runBlocking {
        launchAndOpenStartSheet()
        clickSheetRow(text(R.string.home_record))
        repeat(2) { round ->
            if (round == 1) {
                rule.onNode(hasScrollAction()).performScrollToNode(hasText(text(R.string.record_add_exercise)))
                press(rule.onNodeWithText(text(R.string.record_add_exercise)))
                waitForText(text(R.string.select_exercise))
            }
            waitForText(exerciseName)
            rule.onNodeWithText(exerciseName).performClick()
            typeTwoSetsOfThree(round)
        }
        rule.onNodeWithText(text(R.string.record_save_workout)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val session = newSessions().single()
        assertEquals(WorkoutSourceType.MANUAL, session.sourceType)
        val exercises = database.workoutSessionDao().sessionGraph(session.id)!!.exercises
        assertEquals(listOf(0, 1), exercises.map { it.first.orderIndex })
        assertEquals(listOf(listOf(3, 3), listOf(3, 3)), exercises.map { (_, sets) -> sets.map { it.repetitions } })
    }

    /** Types 3 into both of the exercise's sets; it plans two, so its entry opens with two. */
    private fun typeTwoSetsOfThree(exerciseIndex: Int = 0) {
        waitForText(text(R.string.record_save_workout))
        val exercise = hasTestTag("record-exercise-$exerciseIndex")
        rule.onNode(hasScrollAction()).performScrollToNode(exercise)
        val fields = rule.onAllNodes(hasSetTextAction() and hasAnyAncestor(exercise))
        // Set the values without opening the IME, which changes the visible LazyColumn fields.
        for (index in 0..1) {
            fields[index].performSemanticsAction(SemanticsActions.SetText) { setText ->
                assertTrue(setText(AnnotatedString("3")))
            }
        }
    }

    /** The button's own action: the keyboard opened by typing may cover where a touch would land. */
    private fun press(button: SemanticsNodeInteraction) = button.performSemanticsAction(SemanticsActions.OnClick)

    @Test
    fun aDiscardedIntervalLeavesNothingToResume(): Unit = runBlocking {
        // Long enough to still be running when it is left.
        database.intervalProgramDao().update(database.intervalProgramDao().getProgramById(intervalProgramId)!!.copy(workSeconds = 60))
        openFromToday(TodoTask.TYPE_INTERVAL, intervalProgramId, intervalName())
        waitForText(text(R.string.start_workout))
        rule.onNodeWithText(text(R.string.start_workout)).performClick()
        val saved = File(context.filesDir, INTERVAL_CHECKPOINT_FILE)
        rule.waitUntil(INTERVAL_TIMEOUT_MS) { saved.exists() }

        pressBack()
        rule.onNodeWithText(text(R.string.workout_discard)).performClick()
        rule.onNode(hasText(text(R.string.workout_discard)) and hasClickAction() and hasAnyAncestor(isDialog())).performClick()

        rule.waitForIdle()
        // Writes are queued on their own thread, so give a late one time to land.
        Thread.sleep(500)
        assertEquals(false, saved.exists())
    }

    @Test
    fun intervalWorkoutIsSavedAsOneSession() = runBlocking {
        openFromToday(TodoTask.TYPE_INTERVAL, intervalProgramId, intervalName())
        waitForText(text(R.string.start_workout))
        rule.onNodeWithText(text(R.string.start_workout)).performClick()
        rule.waitUntil(INTERVAL_TIMEOUT_MS) {
            rule.onAllNodesWithText(text(R.string.interval_save_and_finish)).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithText(text(R.string.interval_save_and_finish)).performClick()

        rule.waitUntil(TIMEOUT_MS) { runBlocking { newSessions().isNotEmpty() } }
        val session = newSessions().single()
        assertEquals(WorkoutSourceType.INTERVAL_TEMPLATE, session.sourceType)
        assertEquals(listOf(2, 1, 1, 0), listOf(session.intervalWorkSeconds, session.intervalRestSeconds, session.intervalRounds, session.intervalRoundRestSeconds))
        val sets = database.workoutSessionDao().sessionGraph(session.id)!!.exercises.single().second
        assertEquals(listOf(SetEntryStatus.COMPLETED), sets.map { it.status })
    }

    private companion object {
        const val TIMEOUT_MS = 15_000L
        const val INTERVAL_TIMEOUT_MS = 60_000L
    }
}
