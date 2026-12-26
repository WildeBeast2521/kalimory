package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutScaffold
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import androidx.compose.runtime.getValue
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPausedSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberSetDoneHaptic
import io.github.gonbei774.calisthenicsmemory.data.AfterSet
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.view.WindowManager
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.service.WorkoutTimerService
import io.github.gonbei774.calisthenicsmemory.ui.components.single.*
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutProgressBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.DiscardWorkoutDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalEffortAsked
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalPauseHost
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalStoneFlight
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalWorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberBuzzer
import io.github.gonbei774.calisthenicsmemory.ui.design.haptics.HapticCue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    initialExerciseId: Long? = null,
    fromToDo: Boolean = false,
    suggestedTarget: Standard? = null
) {
    val exercises by viewModel.exercises.collectAsState()
    val groups by viewModel.groups.collectAsState()
    val context = LocalContext.current

    // Find initial exercise if provided
    val initialExercise = remember(initialExerciseId, exercises) {
        if (initialExerciseId != null) {
            exercises.find { it.id == initialExerciseId }
        } else {
            null
        }
    }

    // First step: Settings for a given exercise, otherwise choosing one. Programs and
    // intervals start from Train, so there is no separate mode choice here.
    var currentStep by remember(initialExercise, fromToDo) {
        mutableStateOf<WorkoutStep>(
            when {
                initialExercise != null -> WorkoutStep.Settings
                else -> WorkoutStep.ExerciseSelection
            }
        )
    }
    var selectedExercise by remember(initialExercise) { mutableStateOf<Exercise?>(initialExercise) }

    val soundPlayer = remember { SoundPlayer(context) }

    val flashController = remember { FlashController(context) }
    val workoutPreferences = remember { WorkoutPreferences(context) }
    val isFlashEnabled = remember { workoutPreferences.isFlashNotificationEnabled() }
    val isEffortRatingEnabled = remember { workoutPreferences.isEffortRatingEnabled() }
    val isKeepScreenOnEnabled = remember { workoutPreferences.isKeepScreenOnEnabled() }

    // The comment text in workout mode.

    var showExitConfirmDialog by remember { mutableStateOf(false) }

    // Redo key: bumping it resets the running step.
    var retryKey by remember { mutableIntStateOf(0) }

    var showNavigationSheet by remember { mutableStateOf(false) }
    var sheetFromMenu by remember { mutableStateOf(false) }
    val history by viewModel.history.collectAsState()
    // The set just saved beat the best so far: (new, old), shown on the rest screen until the next set.
    val saveScope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    // The later targets each saved set raised, by its index, as they were: Undo puts them back.
    // shortcut: gone after the process dies, so a workout resumed then keeps the raised targets.
    val raisedTargets = remember { mutableMapOf<Int, Map<Int, Int>>() }
    // Settings opened from the list go back to it; opened for one exercise, they go back to where that was.
    var pickedFromList by remember { mutableStateOf(false) }
    fun leaveSetup() {
        if (pickedFromList && currentStep is WorkoutStep.Settings) currentStep = WorkoutStep.ExerciseSelection else onNavigateBack()
    }

    // Automatic checkpoint for resuming after the process dies, written in order on one background thread.
    val checkpointFile = remember { SingleSessionCheckpoint.file(context.filesDir) }
    val checkpointWriter = remember { Executors.newSingleThreadExecutor() }
    var pendingResume by remember { mutableStateOf<Pair<SingleSessionCheckpoint, Exercise>?>(null) }
    var resumeChecked by remember { mutableStateOf(false) }
    // A resumed workout started from a To Do completes it when saved.
    var resumedFromToDo by remember { mutableStateOf(false) }

    fun clearCheckpoint() {
        // A save can finish after the screen has closed.
        if (checkpointWriter.isShutdown) checkpointFile.clear() else checkpointWriter.execute { checkpointFile.clear() }
    }

    // Offer to resume an interrupted workout once, when the setup screen opens.
    // detekt's analysis reads load() as Nothing? and calls the rest unreachable; the compiler does not.
    @Suppress("UnreachableCode")
    LaunchedEffect(exercises) {
        if (resumeChecked || exercises.isEmpty()) return@LaunchedEffect
        val saved = withContext(Dispatchers.IO) { checkpointFile.load() }
        // Marked after the read: a change to the exercises restarts this effect and must not skip the offer.
        resumeChecked = true
        val notStarted = currentStep is WorkoutStep.ExerciseSelection || currentStep is WorkoutStep.Settings
        if (!notStarted) return@LaunchedEffect
        val checkpoint = saved ?: return@LaunchedEffect
        val exercise = exercises.find { it.id == checkpoint.exerciseId } ?: return@LaunchedEffect
        pendingResume = checkpoint to exercise
    }

    // Checkpoint on every step after the start (the confirm screen keeps the unsaved sets).
    LaunchedEffect(currentStep) {
        val step = currentStep
        val (stepSession, index, atConfirmation) = when (step) {
            is WorkoutStep.StartInterval -> Triple(step.session, step.currentSetIndex, false)
            is WorkoutStep.Executing -> Triple(step.session, step.currentSetIndex, false)
            is WorkoutStep.Interval -> Triple(step.session, step.currentSetIndex, false)
            is WorkoutStep.Confirmation -> Triple(step.session, 0, true)
            else -> return@LaunchedEffect
        }
        if (stepSession.startedAtWallMillis == null && !atConfirmation) {
            stepSession.startedAtWallMillis = System.currentTimeMillis()
        }
        val checkpoint = SingleSessionCheckpoint.of(
            stepSession, index, atConfirmation, fromToDo || resumedFromToDo, System.currentTimeMillis()
        )
        checkpointWriter.execute {
            try {
                checkpointFile.save(checkpoint)
            } catch (e: java.io.IOException) {
                android.util.Log.e("SingleCheckpoint", "Could not save the workout checkpoint", e)
            }
        }
    }

    BackHandler {
        when (currentStep) {
            is WorkoutStep.ExerciseSelection,
            is WorkoutStep.Settings -> leaveSetup()
            // During a set, the countdown or a rest, Back asks what to do with the workout (docs/ux.md).
            is WorkoutStep.StartInterval,
            is WorkoutStep.Executing,
            is WorkoutStep.Interval -> { sheetFromMenu = false; showNavigationSheet = true }
            else -> showExitConfirmDialog = true
        }
    }

    // Run the foreground service only while a workout's timers run.
    LaunchedEffect(currentStep) {
        when (currentStep) {
            is WorkoutStep.StartInterval,
            is WorkoutStep.Executing,
            is WorkoutStep.Interval -> WorkoutTimerService.startService(context)
            else -> {
                WorkoutProgressBus.clear()
                WorkoutTimerService.stopService(context)
            }
        }
    }

    val view = LocalView.current
    LaunchedEffect(isKeepScreenOnEnabled, currentStep) {
        val window = (view.context as? android.app.Activity)?.window

        if (isKeepScreenOnEnabled) {
            when (currentStep) {
                is WorkoutStep.StartInterval,
                is WorkoutStep.Executing,
                is WorkoutStep.Interval -> {
                    window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                else -> {
                    window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val window = (view.context as? android.app.Activity)?.window
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            soundPlayer.release()
            flashController.turnOff()
            WorkoutProgressBus.clear()
            WorkoutTimerService.stopService(context)
            // Let pending writes finish.
            checkpointWriter.shutdown()
        }
    }

    val pauseHost = LocalPauseHost.current
    // The last saved set can be taken back, from the toolbar or the chip after saving.
    val undoSession = (currentStep as? WorkoutStep.Executing)?.session ?: (currentStep as? WorkoutStep.Interval)?.session
    val undoIndex = undoSession?.sets?.indexOfLast { it.isCompleted } ?: -1
    val undoLast: (() -> Unit)? = if (undoSession != null && undoIndex >= 0) {
        {
            val reached = undoSession.sets[undoIndex].actualValue
            raisedTargets.remove(undoIndex)?.forEach { (i, target) ->
                val later = undoSession.sets[i]
                if (later.targetValue == reached) undoSession.sets[i] = later.copy(targetValue = target)
            }
            undoSession.sets[undoIndex].apply {
                isCompleted = false
                actualValue = 0
                completedAtWallMillis = null
                isPersonalBest = false
            }
            newBest = null
            pauseHost?.startPausedKey = undoIndex
            currentStep = WorkoutStep.Executing(undoSession, undoIndex)
        }
    } else null
    // Pause, undo and more sit in the toolbar above the workout's main button.
    val toolbar: (@Composable () -> Unit)? =
        if (currentStep is WorkoutStep.Executing || currentStep is WorkoutStep.StartInterval || currentStep is WorkoutStep.Interval) {
            {
                WorkoutToolbar(
                    paused = pauseHost?.active?.value == true,
                    canPause = pauseHost?.active != null,
                    onTogglePause = { pauseHost?.active?.let { it.value = !it.value } },
                    onMore = { sheetFromMenu = true; showNavigationSheet = true },
                    onUndo = undoLast?.let { undo -> { undo() } },
                )
            }
        } else {
            null
        }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalWorkoutToolbar provides toolbar,
        LocalEffortAsked provides isEffortRatingEnabled,
    ) {
    WorkoutScaffold(
        title = selectedExercise?.name?.takeIf { currentStep is WorkoutStep.Settings } ?: stringResource(R.string.workout_title),
        // The toolbar shows exactly while a set, its countdown or a rest is on.
        running = toolbar != null,
        onBack = {
                    when (currentStep) {
                        is WorkoutStep.ExerciseSelection,
                        is WorkoutStep.Settings -> leaveSetup()
                        is WorkoutStep.StartInterval,
                        is WorkoutStep.Executing,
                        is WorkoutStep.Interval -> { sheetFromMenu = false; showNavigationSheet = true }
                        else -> showExitConfirmDialog = true
                    }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val step = currentStep) {
                is WorkoutStep.ExerciseSelection -> {
                    ExerciseSelectionStep(
                        viewModel = viewModel,
                        onExerciseSelected = { exercise ->
                            selectedExercise = exercise
                            pickedFromList = true
                            currentStep = WorkoutStep.Settings
                        }
                    )
                }
                is WorkoutStep.Settings -> {
                    selectedExercise?.let { exercise ->
                        // Its kept values belong to this exercise only.
                        key(exercise.id) {
                        SettingsStep(
                            exercise = exercise,
                            viewModel = viewModel,
                            // Only for the suggested exercise, not one picked after going back.
                            suggestedTarget = suggestedTarget.takeIf { exercise.id == initialExerciseId },
                            onStartWorkout = { session ->
                                currentStep = if (session.startInterval > 0) {
                                    WorkoutStep.StartInterval(session, 0)
                                } else {
                                    WorkoutStep.Executing(session, 0)
                                }
                            }
                        )
                        }
                    }
                }
                is WorkoutStep.StartInterval -> {
                    StartIntervalStep(
                        session = step.session,
                        currentSetIndex = step.currentSetIndex,
                        soundPlayer = soundPlayer,
                        flashController = flashController,
                        isFlashEnabled = isFlashEnabled,
                        isNavigationOpen = showNavigationSheet || showExitConfirmDialog,
                        onIntervalComplete = {
                            currentStep = WorkoutStep.Executing(step.session, step.currentSetIndex)
                        },
                        onSkip = {
                            currentStep = WorkoutStep.Executing(step.session, step.currentSetIndex)
                        }
                    )

                    // The stop sheet (keeping the records).
                    if (showNavigationSheet) {
                        TimerAbortSheet(
                            asOptions = sheetFromMenu,
                            soundPlayer = soundPlayer,
                            onDiscard = {
                                showNavigationSheet = false
                                showExitConfirmDialog = true
                            },
                            onDismiss = { showNavigationSheet = false },
                            onAbort = {
                                showNavigationSheet = false
                                // The set about to start was never reached, nor were the ones after it.
                                dropUnreached(step.session, step.currentSetIndex)
                                currentStep = WorkoutStep.Confirmation(step.session)
                            }
                        )
                    }
                }
                is WorkoutStep.Executing -> {
                    // Pick the running component by the settings.
                    val exercise = step.session.exercise
                    // Moves to whatever singleAfterSet() decided; a rest is shown before the next set.
                    val followSet: (WorkoutSession, AfterSet) -> WorkoutStep = { session, after ->
                        when (after.kind) {
                            AfterSet.Kind.REST -> WorkoutStep.Interval(session, after.index + 1)
                            AfterSet.Kind.COUNTDOWN -> WorkoutStep.StartInterval(session, after.index)
                            AfterSet.Kind.RUN -> WorkoutStep.Executing(session, after.index)
                            AfterSet.Kind.RESULT -> WorkoutStep.Confirmation(session)
                        }
                    }
                    val setDoneHaptic = rememberSetDoneHaptic()
                    val flight = LocalStoneFlight.current
                    val buzzer = rememberBuzzer()
                    val onSetComplete: (WorkoutSession) -> Unit = { updatedSession ->
                        val doneSet = updatedSession.sets.getOrNull(step.currentSetIndex)
                        // Beating the best of earlier plain sets, in history and in this workout, earns the medal.
                        val beaten = doneSet?.let { d ->
                            val plain = !d.isWarmUp && d.weightG == null && d.distanceCm == null && d.assistanceG == null
                            val here = updatedSession.sets.filterIndexed { i, o -> i != step.currentSetIndex && o.isCompleted && !o.isWarmUp && o.weightG == null && o.distanceCm == null && o.assistanceG == null }.map { it.actualValue }
                            if (plain) beatenBest(history, updatedSession.exercise.id, here, d.actualValue) else null
                        }
                        doneSet?.isPersonalBest = beaten != null
                        newBest = if (beaten != null && doneSet != null) doneSet.actualValue to beaten else null
                        if (beaten != null) buzzer.play(HapticCue.PersonalBest) else setDoneHaptic()
                        flight?.launch(flight.source, personalBest = beaten != null)
                        updatedSession.sets.getOrNull(step.currentSetIndex)?.completedAtWallMillis = System.currentTimeMillis()
                        if (step.currentSetIndex in updatedSession.sets.indices) raisedTargets[step.currentSetIndex] = raiseLaterTargets(updatedSession.sets, step.currentSetIndex)
                        currentStep = followSet(updatedSession, singleAfterSet(updatedSession.sets, step.currentSetIndex, updatedSession.intervalDuration, updatedSession.startInterval))
                    }
                    // Skipping records no value, no vibration and no rest; the next set gets the countdown.
                    val onSkip: (WorkoutSession) -> Unit = { updatedSession ->
                        updatedSession.sets.getOrNull(step.currentSetIndex)?.let {
                            it.isSkipped = true
                            it.isCompleted = false
                            it.actualValue = 0
                            it.completedAtWallMillis = null
                        }
                        currentStep = followSet(updatedSession, singleAfterSet(updatedSession.sets, step.currentSetIndex, updatedSession.intervalDuration, updatedSession.startInterval))
                    }
                    val onAbort: (WorkoutSession) -> Unit = { updatedSession ->
                        // The set in progress ends now; it counts only if it has a value.
                        updatedSession.sets.getOrNull(step.currentSetIndex)
                            ?.takeIf { it.actualValue > 0 && it.completedAtWallMillis == null }
                            ?.completedAtWallMillis = System.currentTimeMillis()
                        // The set in progress stays (saved as skipped without a value); the ones after it were never reached.
                        dropUnreached(updatedSession, step.currentSetIndex + 1)
                        currentStep = WorkoutStep.Confirmation(updatedSession)
                    }
                    val onRetry: () -> Unit = {
                        if (step.session.startInterval > 0) {
                            currentStep = WorkoutStep.StartInterval(step.session, step.currentSetIndex)
                        } else {
                            retryKey++
                        }
                    }

                    // key() so a retryKey change resets it.
                    key(step.currentSetIndex, retryKey) {
                        when {
                            // Isometric + AutoMode
                            exercise.type == "Isometric" && step.session.isAutoMode -> {
                                SingleExecutingStepIsometricAuto(
                                    session = step.session,
                                    currentSetIndex = step.currentSetIndex,
                                    soundPlayer = soundPlayer,
                                    flashController = flashController,
                                    isFlashEnabled = isFlashEnabled,
                                    isIntervalSoundEnabled = workoutPreferences.isIsometricIntervalSoundEnabled(),
                                    intervalSeconds = workoutPreferences.getIsometricIntervalSeconds(),
                                    isNavigationOpen = showNavigationSheet || showExitConfirmDialog,
                                    tapToStart = workoutPreferences.isTapToStartEnabled(),
                                    onSetComplete = onSetComplete,
                                    onSkip = onSkip,
                                    onAbort = onAbort,
                                    onRetry = onRetry
                                )
                            }
                            // Isometric + ManualMode
                            exercise.type == "Isometric" && !step.session.isAutoMode -> {
                                SingleExecutingStepIsometricManual(
                                    session = step.session,
                                    currentSetIndex = step.currentSetIndex,
                                    soundPlayer = soundPlayer,
                                    flashController = flashController,
                                    isFlashEnabled = isFlashEnabled,
                                    isIntervalSoundEnabled = workoutPreferences.isIsometricIntervalSoundEnabled(),
                                    intervalSeconds = workoutPreferences.getIsometricIntervalSeconds(),
                                    isNavigationOpen = showNavigationSheet || showExitConfirmDialog,
                                    tapToStart = workoutPreferences.isTapToStartEnabled(),
                                    onSetComplete = onSetComplete,
                                    onSkip = onSkip,
                                    onAbort = onAbort,
                                    onRetry = onRetry
                                )
                            }
                            // Dynamic + CountSound OFF → Simple
                            exercise.type == "Dynamic" && !step.session.isDynamicCountSoundEnabled -> {
                                SingleExecutingStepDynamicSimple(
                                    session = step.session,
                                    currentSetIndex = step.currentSetIndex,
                                    soundPlayer = soundPlayer,
                                    flashController = flashController,
                                    isFlashEnabled = isFlashEnabled,
                                    isNavigationOpen = showNavigationSheet || showExitConfirmDialog,
                                    onSetComplete = onSetComplete,
                                    onSkip = onSkip,
                                    onAbort = onAbort,
                                    onRetry = onRetry
                                )
                            }
                            // Dynamic + AutoMode
                            exercise.type == "Dynamic" && step.session.isAutoMode -> {
                                SingleExecutingStepDynamicAuto(
                                    session = step.session,
                                    currentSetIndex = step.currentSetIndex,
                                    soundPlayer = soundPlayer,
                                    flashController = flashController,
                                    isFlashEnabled = isFlashEnabled,
                                    isCountSoundEnabled = step.session.isDynamicCountSoundEnabled,
                                    isNavigationOpen = showNavigationSheet || showExitConfirmDialog,
                                    onSetComplete = onSetComplete,
                                    onSkip = onSkip,
                                    onAbort = onAbort,
                                    onRetry = onRetry
                                )
                            }
                            // Dynamic + ManualMode (default)
                            else -> {
                                SingleExecutingStepDynamicManual(
                                    session = step.session,
                                    currentSetIndex = step.currentSetIndex,
                                    soundPlayer = soundPlayer,
                                    flashController = flashController,
                                    isFlashEnabled = isFlashEnabled,
                                    isCountSoundEnabled = step.session.isDynamicCountSoundEnabled,
                                    isNavigationOpen = showNavigationSheet || showExitConfirmDialog,
                                    onSetComplete = onSetComplete,
                                    onSkip = onSkip,
                                    onAbort = onAbort,
                                    onRetry = onRetry
                                )
                            }
                        }
                    }

                    // The paused-workout sheet: keep training, restart the set, or save and exit.
                    if (showNavigationSheet) {
                        WorkoutPausedSheet(
                            asOptions = sheetFromMenu,
                            onKeepTraining = { showNavigationSheet = false },
                            onRestartSet = {
                                showNavigationSheet = false
                                onRetry()
                            },
                            onSkipSet = {
                                showNavigationSheet = false
                                onSkip(step.session)
                            },
                            onDiscard = {
                                showNavigationSheet = false
                                showExitConfirmDialog = true
                            },
                            soundPlayer = soundPlayer,
                            onSave = {
                                showNavigationSheet = false
                                val currentSet = step.session.sets.getOrNull(step.currentSetIndex)
                                if (currentSet != null) {
                                    currentSet.isSkipped = true
                                }
                                onAbort(step.session)
                            },
                        )
                    }
                }
                is WorkoutStep.Interval -> {
                    IntervalStep(
                        session = step.session,
                        nextSetIndex = step.currentSetIndex,
                        showEffort = isEffortRatingEnabled,
                        soundPlayer = soundPlayer,
                        flashController = flashController,
                        isFlashEnabled = isFlashEnabled,
                        isNavigationOpen = showNavigationSheet || showExitConfirmDialog,
                        newBest = newBest,
                        onUndo = undoLast,
                        // The rest already ended with its own cue, so the next set starts at once.
                        onIntervalComplete = {
                            currentStep = WorkoutStep.Executing(step.session, step.currentSetIndex)
                        },
                        onSkip = {
                            currentStep = WorkoutStep.Executing(step.session, step.currentSetIndex)
                        },
                        onUpdateInterval = { newInterval ->
                            step.session.intervalDuration = newInterval
                        }
                    )

                    // The stop sheet (keeping the records).
                    if (showNavigationSheet) {
                        TimerAbortSheet(
                            asOptions = sheetFromMenu,
                            soundPlayer = soundPlayer,
                            onDiscard = {
                                showNavigationSheet = false
                                showExitConfirmDialog = true
                            },
                            onDismiss = { showNavigationSheet = false },
                            onAbort = {
                                showNavigationSheet = false
                                // The next set was never reached, nor were the ones after it.
                                dropUnreached(step.session, step.currentSetIndex)
                                currentStep = WorkoutStep.Confirmation(step.session)
                            }
                        )
                    }
                }
                is WorkoutStep.Confirmation -> {
                    ConfirmationStep(
                        session = step.session,
                        onConfirm = { finalSession ->
                            // Saved as one v2 session; a to-do it came from is completed after the save.
                            if (saving) return@ConfirmationStep
                            saving = true
                            val save = viewModel.recordSingleWorkout(
                                finalSession.toSingleWorkout(groups, System.currentTimeMillis()),
                                completeTodo = fromToDo || resumedFromToDo,
                                // The checkpoint goes only once the workout is saved; a failed save keeps the review open.
                                onSaved = ::clearCheckpoint,
                            )
                            // A saved workout opens its summary from here; only without one does the screen go back.
                            saveScope.launch {
                                saving = save.await()
                                if (saving && viewModel.finishedWorkout.value == null) onNavigateBack()
                            }
                        },
                        onAddSet = { updatedSession, nextIndex ->
                            currentStep = when {
                                updatedSession.intervalDuration > 0 ->
                                    WorkoutStep.Interval(updatedSession, nextIndex)
                                else ->
                                    WorkoutStep.Executing(updatedSession, nextIndex)
                            }
                        }
                    )
                }
            }
        }
    }
    }

    pendingResume?.let { (checkpoint, exercise) ->
        AlertDialog(
            // Back leaves with the workout kept; a tap beside the dialog does nothing.
            onDismissRequest = onNavigateBack,
            properties = DialogProperties(dismissOnClickOutside = false),
            title = { Text(stringResource(R.string.interval_resume_title)) },
            text = { Text(exercise.name + "\n\n" + stringResource(R.string.program_resume_message)) },
            confirmButton = {
                KalButton(stringResource(R.string.interval_resume_confirm), {
                    pendingResume = null
                    val session = checkpoint.toSession(exercise)
                    selectedExercise = exercise
                    resumedFromToDo = checkpoint.fromToDo
                    val index = checkpoint.currentSetIndex.coerceIn(0, session.sets.size - 1)
                    currentStep = when {
                        checkpoint.atConfirmation -> WorkoutStep.Confirmation(session)
                        session.startInterval > 0 -> WorkoutStep.StartInterval(session, index)
                        else -> WorkoutStep.Executing(session, index)
                    }
                })
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.interval_resume_discard), {
                    pendingResume = null
                    clearCheckpoint()
                })
            }
        )
    }

    if (showExitConfirmDialog) {
        DiscardWorkoutDialog(
            onDiscard = {
                showExitConfirmDialog = false
                clearCheckpoint()
                onNavigateBack()
            },
            onDismiss = { showExitConfirmDialog = false },
        )
    }
}
