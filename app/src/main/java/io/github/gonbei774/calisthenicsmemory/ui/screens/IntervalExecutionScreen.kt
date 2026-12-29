package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutScaffold
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalResumeDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberCountdownHaptics
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.ReportWorkoutProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.countdownProgress
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutPhase
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutProgressBus
import androidx.compose.material3.LoadingIndicator
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.workout.restDialProgress
import androidx.activity.compose.BackHandler
import android.view.WindowManager
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.v2.Laterality
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalRunExercise
import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalRun
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.service.WorkoutTimerService
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.workout.IntervalExerciseSnapshot
import io.github.gonbei774.calisthenicsmemory.workout.IntervalSessionContext
import io.github.gonbei774.calisthenicsmemory.workout.IntervalStepType
import io.github.gonbei774.calisthenicsmemory.workout.RecoveryTiming
import io.github.gonbei774.calisthenicsmemory.workout.Transition
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutCheckpoint
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutCheckpointStore
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutRecovery
import io.github.gonbei774.calisthenicsmemory.workout.currentBootCount
import io.github.gonbei774.calisthenicsmemory.workout.IntervalWorkoutPlan
import io.github.gonbei774.calisthenicsmemory.workout.MonotonicClock
import io.github.gonbei774.calisthenicsmemory.workout.StepKind
import io.github.gonbei774.calisthenicsmemory.workout.StepOutcome
import io.github.gonbei774.calisthenicsmemory.workout.StepTimer
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutEvent
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutReducer
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutState
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutStatus
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import io.github.gonbei774.calisthenicsmemory.data.ProgramSessionCheckpointStore
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.DiscardWorkoutDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalWorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPausedSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutToolbar

/**
 * Exercise info resolved from IntervalProgramExercise + Exercise
 */
internal data class IntervalExerciseInfo(
    val exerciseId: Long,
    val name: String,
    val description: String?
)

/** The result of a workout that ran to its end, or was stopped at the step it is on. */
private fun completePhase(state: WorkoutState, rounds: Int, exerciseCount: Int): IntervalPhase {
    if (state.status == WorkoutStatus.FINISHED) return IntervalPhase.Complete(rounds, exerciseCount, isFullCompletion = true)
    val stoppedAt = IntervalWorkoutPlan.describe(state.currentStep, exerciseCount)
    val (done, inLast) = IntervalWorkoutPlan.normalized(IntervalWorkoutPlan.progressWhenStopped(stoppedAt, exerciseCount), exerciseCount)
    return IntervalPhase.Complete(done, inLast, isFullCompletion = false)
}

/**
 * Execution phase state machine
 */
private sealed class IntervalPhase {
    object Loading : IntervalPhase()

    data class Confirm(
        val program: IntervalProgram,
        val exercises: List<IntervalExerciseInfo>
    ) : IntervalPhase()

    /** Prepare, work, rest, and round rest; the timer itself lives in a [WorkoutState]. */
    object Running : IntervalPhase()

    data class Complete(
        val completedRounds: Int,
        val completedExercisesInLastRound: Int,
        val isFullCompletion: Boolean
    ) : IntervalPhase()
}

internal const val INTERVAL_CHECKPOINT_FILE = "interval-workout-checkpoint.json"

/** Whole seconds shown for [remainingMillis]: 0.1 s left still shows 1. */
private fun displaySeconds(remainingMillis: Long): Int = ((remainingMillis + 999) / 1_000).toInt()

@Composable
fun IntervalExecutionScreen(
    viewModel: TrainingViewModel,
    programId: Long,
    onNavigateBack: () -> Unit,
    onComplete: () -> Unit,
    fromToDo: Boolean = false,
) {
    val cues = rememberCountdownHaptics()
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    // Preferences
    val workoutPrefs = remember { WorkoutPreferences(context) }
    val isKeepScreenOnEnabled = remember { workoutPrefs.isKeepScreenOnEnabled() }
    val isFlashEnabled = remember { workoutPrefs.isFlashNotificationEnabled() }

    // Audio & Flash
    val soundPlayer = remember { SoundPlayer(context) }
    val flashController = remember { FlashController(context) }

    // State
    var phase by remember { mutableStateOf<IntervalPhase>(IntervalPhase.Loading) }
    var program by remember { mutableStateOf<IntervalProgram?>(null) }
    var exercises by remember { mutableStateOf<List<IntervalExerciseInfo>>(emptyList()) }
    // Timer truth: a WorkoutState driven by WorkoutReducer, rendered from the monotonic clock.
    val clock = remember { MonotonicClock.SYSTEM }
    var workout by remember { mutableStateOf<WorkoutState?>(null) }
    var nowMillis by remember { mutableLongStateOf(0L) }
    var observedResultCount by remember { mutableIntStateOf(0) }
    var showExitDialog by remember { mutableStateOf(false) }
    var showLeaveSheet by remember { mutableStateOf(false) }
    // The three dots open the sheet as the options; Back opens it as the question about leaving.
    var sheetFromMenu by remember { mutableStateOf(false) }
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    // Kept with the checkpoint, so a run resumed from Today still completes its entry.
    var completesTodo by rememberSaveable { mutableStateOf(fromToDo) }

    // Checkpoint: survives process death. Writes run in order on one background thread,
    // independent of composition, so a save is never cancelled half-way.
    val checkpointStore = remember { WorkoutCheckpointStore(File(context.filesDir, INTERVAL_CHECKPOINT_FILE)) }
    val checkpointWriter = ProgramSessionCheckpointStore.queue
    var sessionContext by remember { mutableStateOf<IntervalSessionContext?>(null) }
    // The checkpoint and how it will be timed; recovery itself runs when the user taps Resume,
    // so time spent reading the dialog is not added to an estimate.
    var pendingResume by remember { mutableStateOf<Pair<WorkoutCheckpoint, RecoveryTiming>?>(null) }

    // An interrupted workout of another interval program is waiting, and starting this one would replace it.
    var replacesInterrupted by remember { mutableStateOf(false) }
    var askReplace by remember { mutableStateOf<(() -> Unit)?>(null) }
    askReplace?.let { start -> ReplaceInterruptedDialog(onStart = { askReplace = null; replacesInterrupted = false; start() }, onDismiss = { askReplace = null }) }

    fun saveCheckpoint(state: WorkoutState) {
        val interval = sessionContext ?: return
        val checkpoint = WorkoutCheckpoint(
            state = state,
            savedAtMonotonicMillis = clock.nowMillis(),
            savedAtWallMillis = System.currentTimeMillis(),
            bootCount = currentBootCount(context),
            interval = interval,
            fromToDo = completesTodo,
        )
        checkpointWriter.execute {
            try {
                checkpointStore.save(checkpoint)
            } catch (e: java.io.IOException) {
                android.util.Log.e("IntervalCheckpoint", "Could not save the interval checkpoint", e)
            }
        }
    }

    fun clearCheckpoint() {
        checkpointWriter.execute { checkpointStore.clear() }
    }

    // Load program data
    LaunchedEffect(programId) {
        val loadedProgram = viewModel.getIntervalProgramById(programId)
        if (loadedProgram == null) {
            onNavigateBack()
            return@LaunchedEffect
        }
        program = loadedProgram

        val programExercises = viewModel.getIntervalProgramExercisesSync(programId)
        // From the database: right after the app starts, the shared list is still empty.
        val exerciseMap = viewModel.libraryExercises().associateBy { it.id }

        val resolved = programExercises
            .sortedBy { it.sortOrder }
            .mapNotNull { pe ->
                exerciseMap[pe.exerciseId]?.let { ex ->
                    IntervalExerciseInfo(
                        exerciseId = ex.id,
                        name = ex.name,
                        description = ex.description
                    )
                }
            }
        exercises = resolved
        phase = IntervalPhase.Confirm(loadedProgram, resolved)

        // Offer to resume a workout of this program that the system interrupted.
        val saved = withContext(checkpointWriter.asCoroutineDispatcher()) { checkpointStore.load() }
        val checkpoint = (saved as? WorkoutCheckpointStore.LoadResult.Found)?.checkpoint
        val interval = checkpoint?.interval
        if (checkpoint != null && interval != null && interval.programId == programId) {
            val timing = WorkoutRecovery.recover(
                checkpoint, clock.nowMillis(), System.currentTimeMillis(), currentBootCount(context)
            ).timing
            pendingResume = checkpoint to timing
        }
        replacesInterrupted = interval != null && interval.programId != programId && viewModel.getIntervalProgramById(interval.programId) != null
    }

    // Keep screen on
    LaunchedEffect(phase, isKeepScreenOnEnabled) {
        val window = (view.context as? android.app.Activity)?.window
        if (isKeepScreenOnEnabled) {
            if (phase is IntervalPhase.Running) {
                window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Foreground service
    LaunchedEffect(phase) {
        if (phase is IntervalPhase.Running) {
            WorkoutTimerService.startService(context)
        } else {
            WorkoutProgressBus.clear()
            WorkoutTimerService.stopService(context)
        }
    }

    // Cleanup
    DisposableEffect(Unit) {
        onDispose {
            val window = (view.context as? android.app.Activity)?.window
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            soundPlayer.release()
            flashController.turnOff()
            WorkoutProgressBus.clear()
            WorkoutTimerService.stopService(context)
        }
    }

    // Back gesture: show exit dialog during active phases, unsaved dialog on complete
    val isActivePhase = phase is IntervalPhase.Running
    val isCompletePhase = phase is IntervalPhase.Complete
    BackHandler(enabled = isActivePhase || isCompletePhase) {
        if (isCompletePhase) {
            showUnsavedDialog = true
        } else {
            sheetFromMenu = false
            showLeaveSheet = true
        }
    }

    if (showLeaveSheet) {
        WorkoutPausedSheet(
            asOptions = sheetFromMenu,
            onKeepTraining = { showLeaveSheet = false },
            onSave = save@{
                showLeaveSheet = false
                val current = workout ?: return@save
                // Catch up first, so a countdown that already ended counts as done.
                val now = clock.nowMillis()
                val caughtUp = WorkoutReducer.reduce(current, WorkoutEvent.Tick(now)).state
                val ended = WorkoutReducer.reduce(caughtUp, WorkoutEvent.Abandon(now)).state
                workout = ended
                // Kept until the result is saved or thrown away, so neither a failed save nor a closed app loses it.
                saveCheckpoint(ended)
                phase = completePhase(ended, program?.rounds ?: 0, exercises.size)
            },
            onDiscard = {
                showLeaveSheet = false
                showExitDialog = true
            },
            soundPlayer = soundPlayer,
        )
    }

    if (showExitDialog) {
        DiscardWorkoutDialog(
            onDiscard = {
                // End it first: closing the question would otherwise resume the clock and save it again.
                workout = workout?.let { WorkoutReducer.reduce(it, WorkoutEvent.Abandon(clock.nowMillis())).state }
                showExitDialog = false
                clearCheckpoint()
                onNavigateBack()
            },
            onDismiss = { showExitDialog = false },
        )
    }

    // Resume dialog for a workout the system interrupted
    pendingResume?.let { (checkpoint, timing) ->
        val interval = checkpoint.interval ?: return@let
        KalResumeDialog(
            title = stringResource(R.string.interval_resume_title),
            resumeLabel = stringResource(R.string.interval_resume_confirm),
            discardLabel = stringResource(R.string.interval_resume_discard),
            onLeave = onNavigateBack,
            onResume = {
                pendingResume = null
                program = IntervalProgram(
                    id = interval.programId,
                    name = interval.programName,
                    workSeconds = interval.workSeconds,
                    restSeconds = interval.restSeconds,
                    rounds = interval.rounds,
                    roundRestSeconds = interval.roundRestSeconds
                )
                exercises = interval.exercises.map { IntervalExerciseInfo(it.exerciseId, it.name, it.description) }
                sessionContext = interval
                completesTodo = completesTodo || checkpoint.fromToDo
                val now = clock.nowMillis()
                val recovered = WorkoutRecovery.recover(
                    checkpoint, now, System.currentTimeMillis(), currentBootCount(context)
                )
                val resumed = WorkoutReducer.reduce(recovered.state, WorkoutEvent.Tick(now)).state
                workout = resumed
                nowMillis = now
                // Countdowns that ended while the app was gone get no sound now.
                observedResultCount = resumed.results.size
                saveCheckpoint(resumed)
                phase = if (resumed.status == WorkoutStatus.ACTIVE) IntervalPhase.Running
                else completePhase(resumed, interval.rounds, interval.exercises.size)
            },
            onDiscard = {
                pendingResume = null
                clearCheckpoint()
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.interval_resume_message), color = cs.onSurfaceVariant)
                if (timing != RecoveryTiming.EXACT) {
                    Text(stringResource(R.string.interval_resume_approximate), color = cs.onSurfaceVariant)
                }
            }
        }
    }

    // Unsaved record dialog (back gesture on complete screen)
    if (showUnsavedDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.interval_unsaved_title),
            message = stringResource(R.string.interval_unsaved_message),
            onConfirm = {
                showUnsavedDialog = false
                clearCheckpoint()
                onNavigateBack()
            },
            onDismiss = { showUnsavedDialog = false },
            confirmLabel = stringResource(R.string.interval_unsaved_leave),
        )
    }

    // Render ticks: time comes from the clock, so a late or skipped tick adds no drift.
    LaunchedEffect(phase) {
        if (phase !is IntervalPhase.Running) return@LaunchedEffect
        var lastStepIndex = -1
        var lastShownSeconds = -1
        while (true) {
            val now = clock.nowMillis()
            val state = WorkoutReducer.reduce(workout ?: break, WorkoutEvent.Tick(now)).state
            workout = state
            nowMillis = now

            // Cue for countdowns that ended by themselves since the last tick.
            val finished = state.results.drop(observedResultCount).lastOrNull { it.outcome == StepOutcome.COMPLETED }
            observedResultCount = state.results.size
            if (finished != null) {
                val finishedStep = IntervalWorkoutPlan.describe(state.steps[finished.stepIndex], exercises.size)
                if (finishedStep.type == IntervalStepType.WORK) {
                    if (isFlashEnabled) launch { flashController.flashSetComplete() }
                    soundPlayer.playSetComplete()
                } else {
                    soundPlayer.playStartCue()
                    cues.go()
                    if (isFlashEnabled) launch { flashController.flashComplete() }
                }
            }
            if (state.status == WorkoutStatus.FINISHED) {
                saveCheckpoint(state)
                phase = completePhase(state, program?.rounds ?: 0, exercises.size)
                break
            }

            // Beep as the display reaches 3, 2, and 1 within a step.
            val shown = displaySeconds(state.remainingInStep(now) ?: 0)
            if (state.stepIndex == lastStepIndex && shown != lastShownSeconds && shown in 1..3 &&
                state.timer is StepTimer.Running
            ) {
                soundPlayer.playCountdown()
                cues.tick()
                if (isFlashEnabled) launch { flashController.flashShort() }
            }
            lastStepIndex = state.stepIndex
            lastShownSeconds = shown
            delay(100L)
        }
    }

    fun togglePause() {
        val current = workout ?: return
        val now = clock.nowMillis()
        val event = if (current.timer is StepTimer.Paused) WorkoutEvent.Resume(now) else WorkoutEvent.Pause(now)
        val transition = WorkoutReducer.reduce(current, event)
        workout = transition.state
        nowMillis = now
        if (transition is Transition.Accepted) saveCheckpoint(transition.state)
    }

    // As on every other workout screen: paused while a question is open over it, running again after.
    val asking = showLeaveSheet || showExitDialog
    androidx.compose.runtime.DisposableEffect(asking) {
        val pauseForIt = asking && workout?.timer.let { it != null && it !is StepTimer.Paused }
        if (pauseForIt) togglePause()
        onDispose { if (pauseForIt && workout?.timer is StepTimer.Paused) togglePause() }
    }

    fun skipCurrentStep() {
        val current = workout ?: return
        val now = clock.nowMillis()
        val transition = WorkoutReducer.reduce(current, WorkoutEvent.SkipStep(now, current.stepIndex))
        workout = transition.state
        observedResultCount = transition.state.results.size
        nowMillis = now
        if (transition is Transition.Accepted) saveCheckpoint(transition.state)
    }

    // Main content
    when (val currentPhase = phase) {
        is IntervalPhase.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator(color = cs.primary)
            }
        }

        is IntervalPhase.Confirm -> {
            IntervalConfirmContent(
                program = currentPhase.program,
                exercises = currentPhase.exercises,
                onStart = {
                    val start = {
                        val p = currentPhase.program
                        val steps = IntervalWorkoutPlan.build(
                            p.workSeconds, p.restSeconds, p.rounds, p.roundRestSeconds, currentPhase.exercises.size
                        )
                        val now = clock.nowMillis()
                        val started = WorkoutReducer.reduce(WorkoutState(steps), WorkoutEvent.Start(now)).state
                        workout = started
                        nowMillis = now
                        observedResultCount = 0
                        sessionContext = IntervalSessionContext(
                            programId = p.id,
                            programName = p.name,
                            workSeconds = p.workSeconds,
                            restSeconds = p.restSeconds,
                            rounds = p.rounds,
                            roundRestSeconds = p.roundRestSeconds,
                            exercises = currentPhase.exercises.map {
                                IntervalExerciseSnapshot(it.exerciseId, it.name, it.description)
                            },
                            startedAtWallMillis = System.currentTimeMillis()
                        )
                        saveCheckpoint(started)
                        phase = IntervalPhase.Running
                    }
                    if (replacesInterrupted) askReplace = start else start()
                },
                onBack = onNavigateBack
            )
        }

        is IntervalPhase.Running -> {
            val state = workout ?: return
            val step = IntervalWorkoutPlan.describe(state.currentStep, exercises.size)
            val remainingSeconds = displaySeconds(state.remainingInStep(nowMillis) ?: 0)
            val totalSeconds = displaySeconds((state.currentStep.kind as StepKind.Countdown).durationMillis)
            // The dial follows the clock continuously; only the numeral counts whole seconds.
            val dialProgress = restDialProgress((state.currentStep.kind as StepKind.Countdown).durationMillis, state.remainingInStep(nowMillis) ?: 0)
            val isPaused = state.timer is StepTimer.Paused
            val roundLabel = stringResource(R.string.interval_round_format, step.round, program!!.rounds)
            val progressDetail = when (step.type) {
                IntervalStepType.PREPARE -> ""
                IntervalStepType.WORK -> exercises[step.exerciseIndex].name + " · " + roundLabel
                else -> roundLabel
            }
            ReportWorkoutProgress(state.stepIndex, isPaused) { now ->
                countdownProgress(
                    now, program!!.name, progressDetail,
                    when (step.type) {
                        IntervalStepType.PREPARE -> WorkoutPhase.GET_READY
                        IntervalStepType.WORK -> WorkoutPhase.WORK
                        else -> WorkoutPhase.REST
                    },
                    state.remainingInStep(clock.nowMillis()) ?: 0L, isPaused, state.stepIndex, state.steps.size,
                )
            }
            val toolbar: @Composable () -> Unit = {
                WorkoutToolbar(
                    paused = isPaused,
                    onTogglePause = ::togglePause,
                    onMore = { sheetFromMenu = true; showLeaveSheet = true },
                    undo = false,
                )
            }
            androidx.compose.runtime.CompositionLocalProvider(LocalWorkoutToolbar provides toolbar) {
            WorkoutScaffold(program!!.name, onBack = { sheetFromMenu = false; showLeaveSheet = true }) { padding ->
                Box(Modifier.padding(padding)) {
            when (step.type) {
                IntervalStepType.PREPARE -> IntervalPrepareContent(
                    exercises = exercises,
                    remainingSeconds = remainingSeconds,
                    totalSeconds = totalSeconds,
                    dialProgress = dialProgress,
                    isPaused = isPaused,
                    onPauseToggle = ::togglePause,
                    onSkip = ::skipCurrentStep,
                )
                IntervalStepType.WORK -> IntervalTimerContent(
                    program = program!!,
                    exercises = exercises,
                    round = step.round,
                    exerciseIndex = step.exerciseIndex,
                    remainingSeconds = remainingSeconds,
                    totalSeconds = totalSeconds,
                    dialProgress = dialProgress,
                    phaseColor = WorkoutTone.work,
                    phaseLabel = stringResource(R.string.interval_work_label),
                    exerciseName = exercises[step.exerciseIndex].name,
                    nextPreview = null,
                    isPaused = isPaused,
                    onPauseToggle = ::togglePause,
                    onSkip = null
                )
                IntervalStepType.REST -> {
                    val nextExercise = exercises.getOrNull(step.exerciseIndex + 1)
                    IntervalTimerContent(
                        program = program!!,
                        exercises = exercises,
                        round = step.round,
                        exerciseIndex = step.exerciseIndex,
                        remainingSeconds = remainingSeconds,
                        totalSeconds = totalSeconds,
                        dialProgress = dialProgress,
                        phaseColor = WorkoutTone.rest,
                        phaseLabel = stringResource(R.string.interval_rest_label),
                        exerciseName = null,
                        nextPreview = nextExercise?.let {
                            NextPreviewInfo(
                                label = stringResource(R.string.interval_next),
                                exerciseName = it.name,
                                description = it.description
                            )
                        },
                        isPaused = isPaused,
                        onPauseToggle = ::togglePause,
                        onSkip = ::skipCurrentStep
                    )
                }
                IntervalStepType.ROUND_REST -> {
                    val firstExercise = exercises.firstOrNull()
                    IntervalTimerContent(
                        program = program!!,
                        exercises = exercises,
                        round = step.round,
                        exerciseIndex = step.exerciseIndex,
                        remainingSeconds = remainingSeconds,
                        totalSeconds = totalSeconds,
                        dialProgress = dialProgress,
                        phaseColor = WorkoutTone.rest,
                        phaseLabel = stringResource(R.string.interval_round_rest_label),
                        exerciseName = null,
                        nextPreview = firstExercise?.let {
                            NextPreviewInfo(
                                label = stringResource(R.string.interval_next_round),
                                exerciseName = it.name,
                                description = it.description
                            )
                        },
                        roundCompleteMessage = stringResource(R.string.interval_round_complete_format, step.round),
                        isPaused = isPaused,
                        onPauseToggle = ::togglePause,
                        onSkip = ::skipCurrentStep
                    )
                }
            }
                }
            }
    }
        }

        is IntervalPhase.Complete -> {
            IntervalCompleteContent(
                program = program!!,
                exercises = exercises,
                completedRounds = currentPhase.completedRounds,
                completedExercisesInLastRound = currentPhase.completedExercisesInLastRound,
                isFullCompletion = currentPhase.isFullCompletion,
                onSave = save@{ comment ->
                    if (saving) return@save
                    saving = true
                    scope.launch {
                        // The snapshot taken at the start; a resumed workout brings it from its checkpoint.
                        val p = program!!
                        val context = sessionContext ?: IntervalSessionContext(
                            p.id, p.name, p.workSeconds, p.restSeconds, p.rounds, p.roundRestSeconds,
                            exercises.map { IntervalExerciseSnapshot(it.exerciseId, it.name, it.description) }
                        )
                        val library = viewModel.exercises.value.associateBy { it.id }
                        val groups = viewModel.groups.value
                        // The checkpoint goes only once the workout is saved; a failed save keeps this screen open.
                        saving = viewModel.recordIntervalWorkout(
                            IntervalRun(
                                programId = context.programId,
                                programName = context.programName,
                                workSeconds = context.workSeconds,
                                restSeconds = context.restSeconds,
                                rounds = context.rounds,
                                roundRestSeconds = context.roundRestSeconds,
                                exercises = context.exercises.map { snapshot ->
                                    val exercise = library[snapshot.exerciseId]
                                    IntervalRunExercise(
                                        // An exercise deleted since the start keeps only its snapshot.
                                        exerciseId = exercise?.id,
                                        name = snapshot.name,
                                        kind = if (exercise?.type == "Isometric") ExerciseKind.ISOMETRIC else ExerciseKind.DYNAMIC,
                                        laterality = if (exercise?.laterality == "Unilateral") Laterality.UNILATERAL else Laterality.BILATERAL,
                                        groupId = exercise?.group?.let { name -> groups.find { it.name == name }?.id },
                                        groupName = exercise?.group,
                                    )
                                },
                                completedRounds = currentPhase.completedRounds,
                                completedExercisesInLastRound = currentPhase.completedExercisesInLastRound,
                                comment = comment,
                                startedAtWallMillis = context.startedAtWallMillis,
                                savedAtWallMillis = System.currentTimeMillis()
                            ),
                            completeTodo = completesTodo,
                            // Leaves before the summary opens, so the summary goes back to where the workout came from.
                            onSaved = { clearCheckpoint(); onComplete() },
                        ).await()
                    }
                }
            )
        }
    }
}
