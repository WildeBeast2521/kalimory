package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalAlertDialog
import kotlinx.serialization.json.Json
import kotlinx.serialization.Serializable
import io.github.gonbei774.calisthenicsmemory.data.isPlain
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutScaffold
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalEmptyState
import io.github.gonbei774.calisthenicsmemory.data.takeBack
import io.github.gonbei774.calisthenicsmemory.data.skipBetween
import io.github.gonbei774.calisthenicsmemory.data.resumeIndex
import io.github.gonbei774.calisthenicsmemory.data.lastSavedIndex
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.delay
import io.github.gonbei774.calisthenicsmemory.workout.MonotonicClock
import io.github.gonbei774.calisthenicsmemory.data.shouldEndLoopAt
import io.github.gonbei774.calisthenicsmemory.data.canSkipAtLoopCutoff
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoopLimit
import io.github.gonbei774.calisthenicsmemory.data.endLoop
import io.github.gonbei774.calisthenicsmemory.ui.design.haptics.HapticCue
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberBuzzer
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalResumeDialog
import io.github.gonbei774.calisthenicsmemory.util.exercisesToResume
import io.github.gonbei774.calisthenicsmemory.util.fitsPlan
import io.github.gonbei774.calisthenicsmemory.util.previousFor
import io.github.gonbei774.calisthenicsmemory.util.withNextStep
import io.github.gonbei774.calisthenicsmemory.util.withSetCount

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberSetDoneHaptic
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalStoneFlight
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutProgressBus
import androidx.compose.material3.LoadingIndicator
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.withSideChange
import io.github.gonbei774.calisthenicsmemory.data.raiseLaterTargets
import io.github.gonbei774.calisthenicsmemory.data.skipExercise
import io.github.gonbei774.calisthenicsmemory.data.nextPendingIndex
import io.github.gonbei774.calisthenicsmemory.data.markSkipped
import io.github.gonbei774.calisthenicsmemory.data.AfterSet
import io.github.gonbei774.calisthenicsmemory.data.afterSet
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionStep
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.SavedWorkoutState
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestions
import io.github.gonbei774.calisthenicsmemory.data.v2.leftAssistanceG
import io.github.gonbei774.calisthenicsmemory.data.v2.leftDistanceCm
import io.github.gonbei774.calisthenicsmemory.data.v2.leftWeightG
import io.github.gonbei774.calisthenicsmemory.service.WorkoutTimerService
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramConfirmStep
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepDynamicAuto
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepDynamicManual
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepDynamicSimple
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepIsometricAuto
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepIsometricManual
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramIntervalStep
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramNavigationSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramResultStep
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramStartIntervalStep
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.ProgramSetPlanner
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.util.buildChallengeValueSets
import io.github.gonbei774.calisthenicsmemory.util.buildProgramValueSets
import io.github.gonbei774.calisthenicsmemory.util.buildSuggestedValueSets
import io.github.gonbei774.calisthenicsmemory.util.saveProgramResults
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.ProgramSessionCheckpoint
import io.github.gonbei774.calisthenicsmemory.data.ProgramSessionCheckpointStore
import java.io.File
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.DiscardWorkoutDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalEffortAsked
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalPauseHost
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalWorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPausedSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutToolbar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramExecutionScreen(
    viewModel: TrainingViewModel,
    programId: Long,
    resumeSavedState: Boolean = false,
    onNavigateBack: () -> Unit,
    onComplete: (save: Deferred<Boolean>) -> Unit,
    fromToDo: Boolean = false,
) {
    val context = LocalContext.current
    val exercises by viewModel.exercises.collectAsState()
    val scope = rememberCoroutineScope()

    var program by remember { mutableStateOf<Program?>(null) }
    var programExercises by remember { mutableStateOf<List<ProgramExercise>>(emptyList()) }
    var programLoops by remember { mutableStateOf<List<ProgramLoop>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(programId) {
        val loaded = viewModel.getProgramById(programId)
        val loadedExercises = viewModel.getProgramExercisesSync(programId)
        val loadedLoops = viewModel.getProgramLoopsSync(programId)
        // Set together: the session below is built once, and must not be built without its loops.
        program = loaded
        programExercises = loadedExercises
        programLoops = loadedLoops
        isLoading = false
    }

    val loopClock = MonotonicClock.SYSTEM
    var loopLimits by remember(programId) { mutableStateOf(emptyMap<Long, ProgramLoopLimit>()) }
    var session by remember { mutableStateOf<ProgramExecutionSession?>(null) }
    val history by viewModel.history.collectAsState()
    var saving by remember { mutableStateOf(false) }
    var newBest by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var currentStep by remember { mutableStateOf<ProgramExecutionStep?>(null) }
    // The start screen is on Previous: a set added back runs last time's values, not a copy of the one above.
    var runsPrevious by remember { mutableStateOf(false) }

    // Declared first because a LaunchedEffect uses them.
    val workoutPreferences = remember { WorkoutPreferences(context) }

    // Automatic checkpoint for resuming after the process dies; kept apart from Save & Exit.
    // Written in order on one background thread that leaving the screen does not cancel.
    val checkpointStore = remember {
        ProgramSessionCheckpointStore(File(context.filesDir, ProgramSessionCheckpointStore.FILE_NAME))
    }
    val checkpointWriter = ProgramSessionCheckpointStore.queue
    val checkpointClosed = remember { java.util.concurrent.atomic.AtomicBoolean(false) }
    var pendingResume by remember { mutableStateOf<ProgramSessionCheckpoint?>(null) }

    // Kept with the checkpoint and the saved run, so resuming from Today still completes the entry.
    var completesTodo by rememberSaveable { mutableStateOf(fromToDo) }

    // The start screen's edits, so a recreation (text size, language) does not reset them.
    var confirmDraft by rememberSaveable { mutableStateOf<String?>(null) }

    // Last time's sets per exercise, kept so a set added again can show them.
    val previousRecordsMap = remember { mutableMapOf<Long, List<HistorySet>>() }

    fun clearCheckpoint(close: Boolean = true) {
        if (close && !checkpointClosed.compareAndSet(false, true)) return
        checkpointWriter.execute { checkpointStore.clear() }
    }

    // An interrupted workout of another program is waiting, and starting this one would replace it.
    var replacesInterrupted by remember { mutableStateOf(false) }
    var askReplace by remember { mutableStateOf<(() -> Unit)?>(null) }
    askReplace?.let { start ->
        ReplaceInterruptedDialog(
            onStart = { askReplace = null; replacesInterrupted = false; start() },
            // Resuming a saved workout has no screen to go back to yet: leave, with both workouts kept.
            onDismiss = { askReplace = null; if (session == null) onNavigateBack() },
        )
    }

    // Goes on with a saved workout at the first set from [index] still to do, or at the review when none is left.
    fun resumeStep(session: ProgramExecutionSession, index: Int): ProgramExecutionStep {
        val open = resumeIndex(session.sets, index) ?: return ProgramExecutionStep.Result(session)
        return if (workoutPreferences.effectiveStartCountdown() > 0) ProgramExecutionStep.StartInterval(session, open) else ProgramExecutionStep.Executing(session, open)
    }

    LaunchedEffect(program, programExercises, programLoops, exercises) {
        val prog = program ?: return@LaunchedEffect
        if (programExercises.isEmpty() || exercises.isEmpty()) return@LaunchedEffect
        if (session != null) return@LaunchedEffect

        val exercisePairs = programExercises.mapNotNull { pe ->
            val exercise = exercises.find { it.id == pe.exerciseId }
            if (exercise != null) pe to exercise else null
        }

        if (exercisePairs.isEmpty()) return@LaunchedEffect

        // Previous values, always read for display.
        exercisePairs.forEach { (_, exercise) ->
            previousRecordsMap[exercise.id] = viewModel.getLatestSession(exercise.id)
        }

        val allSets = ProgramSetPlanner.plan(exercisePairs, programLoops, previousRecordsMap).toMutableList()

        // Read before the session is set: new data restarts this effect, which stops once there is a session.
        val interrupted = checkpointStore.loadOrdered()
        val interruptedKept = interrupted != null && viewModel.getProgramById(interrupted.programId) != null

        val savedState = SavedWorkoutState(context)
        if (resumeSavedState && savedState.getSavedProgramId() == programId) {
            val savedSets = savedState.getSets()
            val savedComment = savedState.getComment()
            val savedSetIndex = savedState.getCurrentSetIndex()

            // An empty set list has no index to resume at (coerceIn(0, -1) would throw).
            val savedExercises = savedSets?.takeIf { savedState.getExerciseIds() != null || it.fitsPlan(allSets) }
                ?.exercisesToResume(savedState.getExerciseIds(), exercisePairs, exercises)
            if (savedSets != null && savedExercises != null) {
                val newSession = ProgramExecutionSession(
                    program = prog,
                    exercises = savedExercises,
                    sets = savedSets.toMutableList(),
                    comment = savedComment,
                    loops = programLoops,
                    startedAtWallMillis = savedState.getStartedAt()
                )
                val resume = {
                    session = newSession
                    loopLimits = savedState.getLoopLimits()
                    completesTodo = completesTodo || savedState.getFromToDo()
                    savedState.clear()
                    // Resume at the saved set (when there is a start countdown).
                    currentStep = resumeStep(newSession, savedSetIndex)
                }
                if (interruptedKept) askReplace = resume else resume()
                return@LaunchedEffect
            }
        }

        val newSession = ProgramExecutionSession(
            program = prog,
            exercises = exercisePairs,
            sets = allSets,
            // Starts empty: the session already records which program it came from, and an
            // automatic note with the program name read as the user's own comment.
            comment = "",
            loops = programLoops
        )
        val draft = confirmDraft?.let { runCatching { Json.decodeFromString<ConfirmDraft>(it) }.getOrNull() }
        val draftExercises = draft?.takeIf { it.sets.fitsPlan(allSets) }?.let { it.sets.exercisesToResume(it.exerciseIds, exercisePairs, exercises) }
        val shown = if (draft == null || draftExercises == null) newSession else {
            loopLimits = draft.loopLimits
            runsPrevious = draft.runsPrevious
            newSession.copy(exercises = draftExercises, sets = draft.sets.toMutableList())
        }
        session = shown
        currentStep = ProgramExecutionStep.Confirm(shown)

        // Offer to resume an interrupted run of the same program and set layout.
        val resumable = interrupted != null && interrupted.programId == programId &&
            (interrupted.exerciseIds != null || interrupted.sets.fitsPlan(allSets)) &&
            interrupted.sets.exercisesToResume(interrupted.exerciseIds, exercisePairs, exercises) != null
        if (resumable) pendingResume = interrupted
        // One that cannot be offered is kept too, so starting over it asks first.
        replacesInterrupted = interruptedKept && !resumable
    }

    LaunchedEffect(currentStep, loopLimits, runsPrevious) {
        val step = currentStep ?: return@LaunchedEffect
        confirmDraft = (step as? ProgramExecutionStep.Confirm)?.session?.let {
            Json.encodeToString(ConfirmDraft(it.exercises.map { pair -> pair.second.id }, it.sets, loopLimits, runsPrevious))
        }
    }

    fun pausedLoopLimits(): Map<Long, ProgramLoopLimit> {
        val now = loopClock.nowMillis()
        return loopLimits.mapValues { (_, limit) -> limit.pause(now) }
    }

    // Checkpoint on every step after the start (the result screen keeps the unrecorded sets).
    LaunchedEffect(currentStep, loopLimits) {
        val step = currentStep
        val (stepSession, index, atResult) = when (step) {
            is ProgramExecutionStep.StartInterval -> Triple(step.session, step.currentSetIndex, false)
            is ProgramExecutionStep.Executing -> Triple(step.session, step.currentSetIndex, false)
            is ProgramExecutionStep.Interval -> Triple(step.session, step.currentSetIndex + 1, false)
            is ProgramExecutionStep.Result -> Triple(step.session, 0, true)
            else -> return@LaunchedEffect
        }
        if (stepSession.startedAtWallMillis == null && !atResult) {
            stepSession.startedAtWallMillis = System.currentTimeMillis()
        }
        while (!checkpointClosed.get()) {
            val checkpoint = ProgramSessionCheckpoint(
                programId = programId,
                currentSetIndex = index.coerceIn(0, (stepSession.sets.size - 1).coerceAtLeast(0)),
                atResult = atResult,
                // copy() snapshots the mutable set fields as they are now
                sets = stepSession.sets.map { it.copy() },
                comment = stepSession.comment,
                savedAtWallMillis = System.currentTimeMillis(),
                startedAtWallMillis = stepSession.startedAtWallMillis,
                exerciseIds = stepSession.exercises.map { it.second.id },
                loopLimits = pausedLoopLimits(),
                fromToDo = completesTodo,
            )
            checkpointWriter.execute {
                try {
                    if (!checkpointClosed.get()) checkpointStore.save(checkpoint)
                } catch (e: java.io.IOException) {
                    android.util.Log.e("ProgramCheckpoint", "Could not save the program checkpoint", e)
                }
            }
            val activeLimit = loopLimits.values.firstOrNull { it.startedAtMillis != null }
            if (atResult || activeLimit == null || activeLimit.timeLeft(loopClock.nowMillis()) == 0L) break
            delay(1_000L)
        }
    }

    val soundPlayer = remember { SoundPlayer(context) }
    val flashController = remember { FlashController(context) }
    val isFlashEnabled = remember { workoutPreferences.isFlashNotificationEnabled() }
    val tapToStart = remember { workoutPreferences.isTapToStartEnabled() }
    val isEffortRatingEnabled = remember { workoutPreferences.isEffortRatingEnabled() }
    val isKeepScreenOnEnabled = remember { workoutPreferences.isKeepScreenOnEnabled() }

    // Sound settings (changeable on the confirm step).
    var isAutoMode by remember { mutableStateOf(workoutPreferences.isAutoMode()) }
    var startCountdownSeconds by remember { mutableIntStateOf(workoutPreferences.effectiveStartCountdown()) }
    var isDynamicCountSoundEnabled by remember { mutableStateOf(workoutPreferences.isDynamicCountSoundEnabled()) }
    var isIsometricIntervalSoundEnabled by remember { mutableStateOf(workoutPreferences.isIsometricIntervalSoundEnabled()) }
    var isometricIntervalSeconds by remember { mutableIntStateOf(workoutPreferences.getIsometricIntervalSeconds()) }

    LaunchedEffect(currentStep) {
        when (currentStep) {
            is ProgramExecutionStep.StartInterval,
            is ProgramExecutionStep.Executing,
            is ProgramExecutionStep.Interval -> WorkoutTimerService.startService(context)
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
                is ProgramExecutionStep.StartInterval,
                is ProgramExecutionStep.Executing,
                is ProgramExecutionStep.Interval -> {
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
        }
    }

    var showExitConfirmDialog by remember { mutableStateOf(false) }

    var showSaveOverwriteDialog by remember { mutableStateOf(false) }
    var pendingSaveSession by remember { mutableStateOf<ProgramExecutionSession?>(null) }
    var pendingSaveSetIndex by remember { mutableIntStateOf(0) }

    var showNavigationSheet by remember { mutableStateOf(false) }
    // Restart and skip for the running set (docs/ux.md).
    var showOptionsSheet by remember { mutableStateOf(false) }
    // Back during a set or rest asks what to do (docs/ux.md).
    var showLeaveSheet by remember { mutableStateOf(false) }
    // True when the three dots opened the sheet during a countdown or rest.
    var leaveAsOptions by remember { mutableStateOf(false) }

    // Key that resets the component on redo when there is no start countdown.
    var retryKey by remember { mutableIntStateOf(0) }

    // Redo mode: afterwards, jump to the next unfinished set.
    var isRedoMode by remember { mutableStateOf(false) }
    // The later targets each saved set raised, by its index, as they were: Undo puts them back.
    // shortcut: gone after the process dies, so a workout resumed then keeps the raised targets.
    val raisedTargets = remember { mutableMapOf<Int, Map<Int, Int>>() }
    val pauseHost = LocalPauseHost.current
    fun workoutNavigationOpen(): Boolean =
        showNavigationSheet || showOptionsSheet || showExitConfirmDialog || showLeaveSheet || showSaveOverwriteDialog

    fun isLoopPaused(): Boolean = pauseHost?.active?.value == true || workoutNavigationOpen()
    val loopPaused = isLoopPaused()

    fun moveAfter(session: ProgramExecutionSession, after: AfterSet) {
        isRedoMode = after.redoMode
        currentStep = when (after.kind) {
            AfterSet.Kind.REST -> ProgramExecutionStep.Interval(session, after.index)
            AfterSet.Kind.COUNTDOWN -> ProgramExecutionStep.StartInterval(session, after.index)
            AfterSet.Kind.RUN -> ProgramExecutionStep.Executing(session, after.index)
            AfterSet.Kind.RESULT -> ProgramExecutionStep.Result(session)
        }
    }

    // Moves to whatever afterSet() decided: a rest, the start countdown, the next set or the result.
    fun follow(session: ProgramExecutionSession, next: AfterSet) {
        val index = when (val step = currentStep) {
            is ProgramExecutionStep.Executing -> step.currentSetIndex
            is ProgramExecutionStep.Interval -> step.currentSetIndex
            else -> null
        }
        val finished = index?.let { session.sets.getOrNull(it) }
        val loopId = finished?.loopId
        val after = if (index != null && loopId != null &&
            loopLimits[loopId]?.timeLeft(loopClock.nowMillis()) == 0L &&
            session.sets.shouldEndLoopAt(index, loopId)
        ) {
            session.sets.endLoop(loopId, startCountdownSeconds)
        } else {
            next
        }
        moveAfter(session, after)
    }

    val activeStep = currentStep
    val activeIndex = when (activeStep) {
        is ProgramExecutionStep.Executing -> activeStep.currentSetIndex
        is ProgramExecutionStep.Interval -> activeStep.currentSetIndex
        is ProgramExecutionStep.StartInterval -> activeStep.currentSetIndex
        else -> null
    }
    val runningSession = when (activeStep) {
        is ProgramExecutionStep.Executing -> activeStep.session
        is ProgramExecutionStep.Interval -> activeStep.session
        is ProgramExecutionStep.StartInterval -> activeStep.session
        else -> null
    }
    val activeLoop = activeIndex?.let { runningSession?.sets?.getOrNull(it)?.loopId }
    val activeLimit = loopLimits[activeLoop]
    fun skipExpiredUpcoming(session: ProgramExecutionSession, index: Int): Boolean {
        val set = session.sets[index]
        val loopId = set.loopId ?: return false
        if (isRedoMode || isLoopPaused() ||
            loopLimits[loopId]?.timeLeft(loopClock.nowMillis()) != 0L ||
            !session.sets.canSkipAtLoopCutoff(index)
        ) return false
        moveAfter(session, session.sets.endLoop(loopId, startCountdownSeconds))
        return true
    }

    var expiredLoop by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(activeLoop, activeLimit, activeStep, loopPaused) {
        val now = loopClock.nowMillis()
        loopLimits.entries.firstOrNull { (id, limit) -> id != activeLoop && limit.startedAtMillis != null }
            ?.let { (id, limit) -> loopLimits = loopLimits + (id to limit.pause(now)) }
        val loopId = activeLoop ?: return@LaunchedEffect
        val limit = activeLimit ?: return@LaunchedEffect
        if (loopPaused) {
            if (limit.startedAtMillis != null) loopLimits = loopLimits + (loopId to limit.pause(now))
            return@LaunchedEffect
        }
        if (activeStep is ProgramExecutionStep.Interval &&
            !activeStep.session.sets.shouldEndLoopAt(activeStep.currentSetIndex, loopId)
        ) {
            if (limit.startedAtMillis != null) loopLimits = loopLimits + (loopId to limit.pause(now))
            return@LaunchedEffect
        }
        if (limit.startedAtMillis == null && limit.remainingMillis > 0) {
            if (limit.remainingMillis < limit.minutes * 60_000L ||
                activeStep is ProgramExecutionStep.Executing
            ) {
                loopLimits = loopLimits + (loopId to limit.start(now))
            }
            return@LaunchedEffect
        }

        delay(limit.timeLeft(now))
        if (currentStep != activeStep || isLoopPaused()) return@LaunchedEffect
        if (expiredLoop != loopId) soundPlayer.playSetComplete()
        expiredLoop = loopId
        if (activeStep is ProgramExecutionStep.StartInterval &&
            runningSession != null && activeIndex != null && skipExpiredUpcoming(runningSession, activeIndex)
        ) return@LaunchedEffect
        if (activeStep is ProgramExecutionStep.Interval &&
            activeStep.session.sets.shouldEndLoopAt(activeStep.currentSetIndex, loopId)
        ) {
            val sets = activeStep.session.sets
            follow(activeStep.session, afterSet(sets, activeStep.currentSetIndex, isRedoMode, startCountdownSeconds, restDone = true))
        }
    }

    BackHandler {
        when (currentStep) {
            // Nothing has started yet; with no step (e.g. a program without exercises) there is nothing to confirm.
            null, is ProgramExecutionStep.Confirm -> onNavigateBack()
            is ProgramExecutionStep.StartInterval,
            is ProgramExecutionStep.Executing,
            is ProgramExecutionStep.Interval -> { leaveAsOptions = false; showLeaveSheet = true }
            else -> {
                // Running and finished screens ask before leaving.
                showExitConfirmDialog = true
            }
        }
    }

    pendingResume?.let { checkpoint ->
        KalResumeDialog(
            title = stringResource(R.string.interval_resume_title),
            resumeLabel = stringResource(R.string.interval_resume_confirm),
            discardLabel = stringResource(R.string.interval_resume_discard),
            onLeave = onNavigateBack,
            onResume = {
                pendingResume = null
                val base = session ?: return@KalResumeDialog
                val resumed = base.copy(
                    exercises = checkpoint.sets.exercisesToResume(checkpoint.exerciseIds, base.exercises, exercises) ?: return@KalResumeDialog,
                    sets = checkpoint.sets.toMutableList(),
                    comment = checkpoint.comment,
                    startedAtWallMillis = checkpoint.startedAtWallMillis
                )
                session = resumed
                loopLimits = checkpoint.loopLimits
                completesTodo = completesTodo || checkpoint.fromToDo
                currentStep = if (checkpoint.atResult) ProgramExecutionStep.Result(resumed) else resumeStep(resumed, checkpoint.currentSetIndex)
            },
            onDiscard = {
                pendingResume = null
                clearCheckpoint(close = false)
            },
        ) {
            Text(stringResource(R.string.program_resume_message))
        }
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

    if (showSaveOverwriteDialog) {
        KalAlertDialog(
            onDismissRequest = { showSaveOverwriteDialog = false },
            title = { Text(stringResource(R.string.nav_save_overwrite_title)) },
            text = { Text(stringResource(R.string.nav_save_overwrite_message)) },
            confirmButton = {
                KalButton(stringResource(R.string.nav_save_and_exit), {
                        showSaveOverwriteDialog = false
                        pendingSaveSession?.let { saveSession ->
                            val savedState = SavedWorkoutState(context)
                            savedState.save(
                                programId = programId,
                                currentSetIndex = pendingSaveSetIndex,
                                sets = saveSession.sets.toList(),
                                comment = saveSession.comment,
                                startedAtWallMillis = saveSession.startedAtWallMillis,
                                exerciseIds = saveSession.exercises.map { it.second.id },
                                loopLimits = pausedLoopLimits(),
                                fromToDo = completesTodo,
                            )
                        }
                        pendingSaveSession = null
                        clearCheckpoint()
                        onNavigateBack()
                    })
            },
            dismissButton = {
                KalOutlinedButton(stringResource(R.string.cancel), {
                    showSaveOverwriteDialog = false
                    pendingSaveSession = null
                })
            }
        )
    }

    val showNavigationButton = when (currentStep) {
        is ProgramExecutionStep.StartInterval,
        is ProgramExecutionStep.Executing,
        is ProgramExecutionStep.Interval,
        is ProgramExecutionStep.Result -> true
        else -> false
    }

    // The last saved set can be taken back from the bar.
    val undoSession = (currentStep as? ProgramExecutionStep.Executing)?.session ?: (currentStep as? ProgramExecutionStep.Interval)?.session
    val undoIndex = undoSession?.sets?.let { lastSavedIndex(it) } ?: -1
    val undoLast: (() -> Unit)? = if (undoSession != null && undoIndex >= 0) {
        {
            undoSession.sets.takeBack(undoIndex, raisedTargets.remove(undoIndex).orEmpty())
            newBest = null
            pauseHost?.startPausedKey = undoIndex
            currentStep = ProgramExecutionStep.Executing(undoSession, undoIndex)
        }
    } else null
    val toolbar: (@Composable () -> Unit)? =
        if (showNavigationButton && currentStep !is ProgramExecutionStep.Result) {
            {
                WorkoutToolbar(
                    paused = pauseHost?.active?.value == true,
                    canPause = pauseHost?.active != null,
                    onTogglePause = { pauseHost?.active?.let { it.value = !it.value } },
                    onMore = {
                        if (currentStep is ProgramExecutionStep.Executing) {
                            showOptionsSheet = true
                        } else {
                            leaveAsOptions = true
                            showLeaveSheet = true
                        }
                    },
                    onUndo = undoLast?.let { undo -> { undo() } },
                    onOverview = { showNavigationSheet = true },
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
        title = program?.name ?: stringResource(R.string.program_list_title),
        running = toolbar != null,
        notice = stringResource(R.string.program_loop_time_up)
            .takeIf { activeLoop != null && activeLoop == expiredLoop && activeStep is ProgramExecutionStep.Executing },
        onBack = {
                    when (currentStep) {
                        is ProgramExecutionStep.Confirm -> onNavigateBack()
                        is ProgramExecutionStep.StartInterval,
                        is ProgramExecutionStep.Executing,
                        is ProgramExecutionStep.Interval -> { leaveAsOptions = false; showLeaveSheet = true }
                        else -> showExitConfirmDialog = true
                    }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (!isLoading && programExercises.isEmpty()) {
                // Its exercises were deleted from the library.
                KalEmptyState(
                    title = stringResource(R.string.program_no_exercises),
                    body = stringResource(R.string.program_exercises_required),
                    actionLabel = stringResource(R.string.back),
                    onAction = onNavigateBack,
                )
            } else if (isLoading || currentStep == null) {
                LoadingIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                when (val step = currentStep) {
                    is ProgramExecutionStep.Confirm -> {
                        val showSuggestions by viewModel.showSuggestions.collectAsState()
                        val unfollowed by viewModel.unfollowedChains.collectAsState()
                        val ownedEquipment by viewModel.ownedEquipment.collectAsState()
                        val planned = step.session.exercises
                        // History starts empty while it loads: a trained exercise must not read as a first session.
                        val historyLoaded = history.isNotEmpty() || previousRecordsMap.values.all { it.isEmpty() }
                        val suggestions = remember(planned, exercises, history, unfollowed, ownedEquipment, showSuggestions) {
                            if (showSuggestions && historyLoaded) {
                                Suggestions.forProgram(planned.map { it.second }, exercises, history, unfollowed, ownedEquipment)
                            } else {
                                emptyMap()
                            }
                        }
                        // Judged against the program as opened, so an exercise it holds twice can move on in each place.
                        val nextSteps = remember(planned, exercises, history, unfollowed, ownedEquipment, showSuggestions) {
                            if (showSuggestions) {
                                Suggestions.nextSteps(planned.map { it.second }, programExercises.map { it.exerciseId }.toSet(), exercises, history, unfollowed, ownedEquipment)
                            } else {
                                emptyMap()
                            }
                        }
                        ProgramConfirmStep(
                            loopLimitMinutes = loopLimits.mapValues { it.value.minutes },
                            onLoopLimitChange = { loopId, minutes ->
                                loopLimits = if (minutes == null) loopLimits - loopId
                                else loopLimits + (loopId to ProgramLoopLimit(minutes))
                            },
                            session = step.session,
                            nextSteps = nextSteps,
                            onTakeNextStep = { exerciseIndex, next, text, inProgram, onDone ->
                                scope.launch {
                                    val place = planned[exerciseIndex].first.id
                                    val exercise = viewModel.takeNextStep(next.step, text, next.target.value, place.takeIf { inProgram })
                                    if (exercise != null) {
                                        val last = viewModel.getLatestSession(exercise.id)
                                        previousRecordsMap[exercise.id] = last
                                        // The start screen as it is by now, unless it was left meanwhile.
                                        (currentStep as? ProgramExecutionStep.Confirm)?.let {
                                            currentStep = ProgramExecutionStep.Confirm(it.session.withNextStep(exerciseIndex, exercise, next.target.value, last))
                                        }
                                    }
                                    onDone()
                                }
                            },
                            suggestions = suggestions,
                            onUseAllSuggestedValues = {
                                runsPrevious = false
                                val newSets = buildSuggestedValueSets(planned, step.session.sets, suggestions.mapValues { it.value.target }, previousRecordsMap)
                                currentStep = ProgramExecutionStep.Confirm(step.session.copy(sets = newSets))
                            },
                            onUpdateTargetValue = { setIndex, newValue ->
                                if (setIndex !in step.session.sets.indices) return@ProgramConfirmStep
                                val target = step.session.sets[setIndex]
                                // Apply to every row with the same exerciseIndex and setNumber (both sides, all rounds).
                                val newSets = step.session.sets.toMutableList()
                                newSets.forEachIndexed { i, s ->
                                    if (s.exerciseIndex == target.exerciseIndex && s.setNumber == target.setNumber) {
                                        newSets[i] = s.copy(targetValue = newValue)
                                    }
                                }
                                currentStep = ProgramExecutionStep.Confirm(step.session.copy(sets = newSets))
                            },
                            onUpdateInterval = { exerciseIndex, newInterval ->
                                // Rest for every set of this exercise.
                                val sets = step.session.sets
                                sets.forEachIndexed { index, set ->
                                    if (set.exerciseIndex == exerciseIndex) {
                                        sets[index] = set.copy(intervalSeconds = newInterval)
                                    }
                                }
                                // A new session object triggers recomposition.
                                currentStep = ProgramExecutionStep.Confirm(step.session.copy())
                            },
                            onUpdateSetWeightG = { setIndex, newValue ->
                                if (setIndex !in step.session.sets.indices) return@ProgramConfirmStep
                                val target = step.session.sets[setIndex]
                                // The Confirm screen shows round 1 only, so an edit goes to that side in every round; a Right
                                // edit also moves the Left side while it still equalled the old Right value.
                                val newSets = step.session.sets.withSideChange(target, { it.weightG }, { x, v -> x.copy(weightG = v) }, newValue).toMutableList()
                                currentStep = ProgramExecutionStep.Confirm(step.session.copy(sets = newSets))
                            },
                            onUpdateSetDistanceCm = { setIndex, newValue ->
                                if (setIndex !in step.session.sets.indices) return@ProgramConfirmStep
                                val target = step.session.sets[setIndex]
                                val newSets = step.session.sets.withSideChange(target, { it.distanceCm }, { x, v -> x.copy(distanceCm = v) }, newValue).toMutableList()
                                currentStep = ProgramExecutionStep.Confirm(step.session.copy(sets = newSets))
                            },
                            onUpdateSetAssistanceG = { setIndex, newValue ->
                                if (setIndex !in step.session.sets.indices) return@ProgramConfirmStep
                                val target = step.session.sets[setIndex]
                                val newSets = step.session.sets.withSideChange(target, { it.assistanceG }, { x, v -> x.copy(assistanceG = v) }, newValue).toMutableList()
                                currentStep = ProgramExecutionStep.Confirm(step.session.copy(sets = newSets))
                            },
                            onUpdateSetCount = { exerciseIndex, newSetCount ->
                                // Changing the set count rebuilds the set list.
                                val (pe, exercise) = step.session.exercises[exerciseIndex]
                                val newSets = step.session.sets.withSetCount(
                                    exerciseIndex, newSetCount, pe, exercise.laterality == "Unilateral",
                                    previousRecordsMap[exercise.id].orEmpty().previousFor(step.session.exercises, exerciseIndex), fromLast = runsPrevious,
                                )
                                    ?: return@ProgramConfirmStep
                                val newSession = step.session.copy(sets = newSets.toMutableList())
                                currentStep = ProgramExecutionStep.Confirm(newSession)
                            },
                            onUseAllProgramValues = {
                                runsPrevious = false
                                // Rebuild the sets with the program's set counts and targets.
                                val newSets = buildProgramValueSets(step.session.exercises, step.session.sets)
                                val newSession = step.session.copy(sets = newSets)
                                currentStep = ProgramExecutionStep.Confirm(newSession)
                            },
                            onUseAllChallengeValues = {
                                runsPrevious = false
                                // Rebuild with the exercise's set counts, targets and rest, else the program's.
                                val newSets = buildChallengeValueSets(step.session.exercises, step.session.sets)
                                val newSession = step.session.copy(sets = newSets)
                                currentStep = ProgramExecutionStep.Confirm(newSession)
                            },
                            onUseAllPreviousRecordValues = { onApplied ->
                                runsPrevious = true
                                // Rebuild from the previous record (async).
                                scope.launch {
                                    val originalSets = step.session.sets
                                    val newSets = mutableListOf<ProgramWorkoutSet>()
                                    // Blocks of (exercise, round) in the order done, so loop rounds stay first.
                                    val blockOrder = originalSets.map { it.exerciseIndex to it.roundNumber }.distinct()
                                    // Read each exercise's previous record once; it can appear in several rounds.
                                    val latestByIndex = mutableMapOf<Int, List<HistorySet>>()
                                    blockOrder.forEach { (index, round) ->
                                        val (pe, exercise) = step.session.exercises[index]
                                        val exerciseSets = originalSets.filter { it.exerciseIndex == index }
                                        val firstSet = exerciseSets.firstOrNull()
                                        val loopId = firstSet?.loopId
                                        val totalRounds = firstSet?.totalRounds ?: 1

                                        val latestRecords = latestByIndex.getOrPut(index) {
                                            viewModel.getLatestSession(exercise.id).previousFor(step.session.exercises, index)
                                        }

                                        val existingRoundSets = exerciseSets.filter { it.roundNumber == round }
                                        val loopRestAfter = existingRoundSets.lastOrNull()?.loopRestAfterSeconds ?: 0

                                            // Inside a loop, do not use the record's set count: a record holds every round's sets
                                            // flattened, so using it as the count
                                            // would multiply by the number of rounds (GitHub issue 18).
                                            if (latestRecords.isNotEmpty() && loopId == null) {
                                                latestRecords.forEachIndexed { recordIdx, record ->
                                                    val isLastSetOfRound = recordIdx == latestRecords.size - 1
                                                    if (exercise.laterality == "Unilateral") {
                                                        val valueRight = record.valueRight
                                                        val valueLeft = record.valueLeft ?: record.valueRight
                                                        newSets.add(ProgramWorkoutSet(
                                                            exerciseIndex = index,
                                                            setNumber = record.setNumber,
                                                            side = "Right",
                                                            targetValue = valueRight,
                                                            intervalSeconds = pe.intervalSeconds,
                                                            previousValue = valueRight,
                                                            loopId = loopId,
                                                            roundNumber = round,
                                                            totalRounds = totalRounds,
                                                            loopRestAfterSeconds = 0,  // Left follows Right.
                                                            weightG = record.weightG,
                                                            distanceCm = record.distanceCm,
                                                            assistanceG = record.assistanceG,
                                                            previousWeightG = record.weightG,
                                                            previousDistanceCm = record.distanceCm,
                                                            previousAssistanceG = record.assistanceG
                                                        ))
                                                        newSets.add(ProgramWorkoutSet(
                                                            exerciseIndex = index,
                                                            setNumber = record.setNumber,
                                                            side = "Left",
                                                            targetValue = valueLeft,
                                                            intervalSeconds = pe.intervalSeconds,
                                                            previousValue = valueLeft,
                                                            loopId = loopId,
                                                            roundNumber = round,
                                                            totalRounds = totalRounds,
                                                            loopRestAfterSeconds = if (isLastSetOfRound) loopRestAfter else 0,
                                                            weightG = record.leftWeightG,
                                                            distanceCm = record.leftDistanceCm,
                                                            assistanceG = record.leftAssistanceG,
                                                            previousWeightG = record.leftWeightG,
                                                            previousDistanceCm = record.leftDistanceCm,
                                                            previousAssistanceG = record.leftAssistanceG
                                                        ))
                                                    } else {
                                                        newSets.add(ProgramWorkoutSet(
                                                            exerciseIndex = index,
                                                            setNumber = record.setNumber,
                                                            side = null,
                                                            targetValue = record.valueRight,
                                                            intervalSeconds = pe.intervalSeconds,
                                                            previousValue = record.valueRight,
                                                            loopId = loopId,
                                                            roundNumber = round,
                                                            totalRounds = totalRounds,
                                                            loopRestAfterSeconds = if (isLastSetOfRound) loopRestAfter else 0,
                                                            weightG = record.weightG,
                                                            distanceCm = record.distanceCm,
                                                            assistanceG = record.assistanceG,
                                                            previousWeightG = record.weightG,
                                                            previousDistanceCm = record.distanceCm,
                                                            previousAssistanceG = record.assistanceG
                                                        ))
                                                    }
                                                }
                                            } else {
                                                // With no record, and inside loops, use the program's set count.
                                                // Loop exercises take only the values from the record. Every round gets the same previous value
                                                // (last time's round 1), so the confirm screen (which shows round 1) matches the run.
                                                for (setNum in 1..pe.sets) {
                                                    val isLastSetOfRound = setNum == pe.sets
                                                    val record = latestRecords.find { it.setNumber == setNum }
                                                    if (exercise.laterality == "Unilateral") {
                                                        val priorRight = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == "Right" && it.roundNumber == round }
                                                        val priorLeft = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == "Left" && it.roundNumber == round }
                                                        val priorTracking = priorRight ?: priorLeft
                                                        val priorLeftTracking = priorLeft ?: priorRight
                                                        val prevRight = record?.valueRight
                                                        val prevLeft = record?.let { it.valueLeft ?: it.valueRight }
                                                        newSets.add(ProgramWorkoutSet(
                                                            exerciseIndex = index,
                                                            setNumber = setNum,
                                                            side = "Right",
                                                            targetValue = prevRight ?: pe.targetValue,
                                                            intervalSeconds = pe.intervalSeconds,
                                                            previousValue = prevRight ?: priorRight?.previousValue,
                                                            loopId = loopId,
                                                            roundNumber = round,
                                                            totalRounds = totalRounds,
                                                            loopRestAfterSeconds = 0,  // Left follows Right.
                                                            weightG = if (record != null) record.weightG else priorTracking?.weightG,
                                                            distanceCm = if (record != null) record.distanceCm else priorTracking?.distanceCm,
                                                            assistanceG = if (record != null) record.assistanceG else priorTracking?.assistanceG,
                                                            previousWeightG = if (record != null) record.weightG else priorTracking?.previousWeightG,
                                                            previousDistanceCm = if (record != null) record.distanceCm else priorTracking?.previousDistanceCm,
                                                            previousAssistanceG = if (record != null) record.assistanceG else priorTracking?.previousAssistanceG
                                                        ))
                                                        newSets.add(ProgramWorkoutSet(
                                                            exerciseIndex = index,
                                                            setNumber = setNum,
                                                            side = "Left",
                                                            targetValue = prevLeft ?: pe.targetValue,
                                                            intervalSeconds = pe.intervalSeconds,
                                                            previousValue = prevLeft ?: priorLeft?.previousValue,
                                                            loopId = loopId,
                                                            roundNumber = round,
                                                            totalRounds = totalRounds,
                                                            loopRestAfterSeconds = if (isLastSetOfRound) loopRestAfter else 0,
                                                            weightG = if (record != null) record.leftWeightG else priorLeftTracking?.weightG,
                                                            distanceCm = if (record != null) record.leftDistanceCm else priorLeftTracking?.distanceCm,
                                                            assistanceG = if (record != null) record.leftAssistanceG else priorLeftTracking?.assistanceG,
                                                            previousWeightG = if (record != null) record.leftWeightG else priorLeftTracking?.previousWeightG,
                                                            previousDistanceCm = if (record != null) record.leftDistanceCm else priorLeftTracking?.previousDistanceCm,
                                                            previousAssistanceG = if (record != null) record.leftAssistanceG else priorLeftTracking?.previousAssistanceG
                                                        ))
                                                    } else {
                                                        val priorSet = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == null && it.roundNumber == round }
                                                        newSets.add(ProgramWorkoutSet(
                                                            exerciseIndex = index,
                                                            setNumber = setNum,
                                                            side = null,
                                                            targetValue = record?.valueRight ?: pe.targetValue,
                                                            intervalSeconds = pe.intervalSeconds,
                                                            previousValue = record?.valueRight ?: priorSet?.previousValue,
                                                            loopId = loopId,
                                                            roundNumber = round,
                                                            totalRounds = totalRounds,
                                                            loopRestAfterSeconds = if (isLastSetOfRound) loopRestAfter else 0,
                                                            weightG = if (record != null) record.weightG else priorSet?.weightG,
                                                            distanceCm = if (record != null) record.distanceCm else priorSet?.distanceCm,
                                                            assistanceG = if (record != null) record.assistanceG else priorSet?.assistanceG,
                                                            previousWeightG = if (record != null) record.weightG else priorSet?.previousWeightG,
                                                            previousDistanceCm = if (record != null) record.distanceCm else priorSet?.previousDistanceCm,
                                                            previousAssistanceG = if (record != null) record.assistanceG else priorSet?.previousAssistanceG
                                                        ))
                                                    }
                                                }
                                            }
                                        }
                                    val newSession = step.session.copy(sets = newSets.toMutableList())
                                    currentStep = ProgramExecutionStep.Confirm(newSession)
                                    onApplied()
                                }
                            },
                            // Sound settings.
                            isAutoMode = isAutoMode,
                            startCountdownSeconds = startCountdownSeconds,
                            isDynamicCountSoundEnabled = isDynamicCountSoundEnabled,
                            isIsometricIntervalSoundEnabled = isIsometricIntervalSoundEnabled,
                            isometricIntervalSeconds = isometricIntervalSeconds,
                            onAutoModeChange = { value ->
                                isAutoMode = value
                                workoutPreferences.setAutoMode(value)
                            },
                            onStartCountdownChange = { value ->
                                startCountdownSeconds = value
                                workoutPreferences.setStartCountdown(value)
                            },
                            onDynamicCountSoundChange = { value ->
                                isDynamicCountSoundEnabled = value
                                workoutPreferences.setDynamicCountSoundEnabled(value)
                            },
                            onIsometricIntervalSoundChange = { value ->
                                isIsometricIntervalSoundEnabled = value
                                workoutPreferences.setIsometricIntervalSoundEnabled(value)
                            },
                            onIsometricIntervalSecondsChange = { value ->
                                isometricIntervalSeconds = value
                                workoutPreferences.setIsometricIntervalSeconds(value)
                            },
                            onStart = {
                                val start = {
                                    // Only with a start countdown above 0.
                                    currentStep = if (startCountdownSeconds > 0) ProgramExecutionStep.StartInterval(step.session, 0) else ProgramExecutionStep.Executing(step.session, 0)
                                }
                                if (replacesInterrupted) askReplace = start else start()
                            }
                        )
                    }

                    is ProgramExecutionStep.StartInterval -> {
                        ProgramStartIntervalStep(
                            session = step.session,
                            currentSetIndex = step.currentSetIndex,
                            startCountdownSeconds = startCountdownSeconds,
                            soundPlayer = soundPlayer,
                            flashController = flashController,
                            isFlashEnabled = isFlashEnabled,
                            isNavigationOpen = workoutNavigationOpen(),
                            onComplete = {
                                if (!skipExpiredUpcoming(step.session, step.currentSetIndex)) {
                                    currentStep = ProgramExecutionStep.Executing(step.session, step.currentSetIndex)
                                }
                            },
                            onSkip = {
                                if (!skipExpiredUpcoming(step.session, step.currentSetIndex)) {
                                    currentStep = ProgramExecutionStep.Executing(step.session, step.currentSetIndex)
                                }
                            }
                        )
                    }

                    is ProgramExecutionStep.Executing -> {
                        val currentSet = step.session.sets[step.currentSetIndex]
                        val (_, currentExercise) = step.session.exercises[currentSet.exerciseIndex]

                        // Redo: back to the start countdown, or reset in place.
                        // Every timer mode ends a set the same way: record it, then follow afterSet().
                        val setDoneHaptic = rememberSetDoneHaptic()
                        val flight = LocalStoneFlight.current
                        val buzzer = rememberBuzzer()
                        val completeSet: (Int) -> Unit = { actualValue ->
                            val sets = step.session.sets
                            val done = sets[step.currentSetIndex]
                            fun ProgramWorkoutSet.plain() = !isWarmUp && isPlain
                            val here = sets.filterIndexed { i, o -> i != step.currentSetIndex && step.session.exercises[o.exerciseIndex].second.id == currentExercise.id && o.isCompleted && o.plain() }.map { it.actualValue }
                            val beaten = if (done.plain()) beatenBest(history, currentExercise.id, here, actualValue) else null
                            newBest = beaten?.let { actualValue to it }
                            if (beaten != null) buzzer.play(HapticCue.PersonalBest) else setDoneHaptic()
                            flight?.launch(flight.source, personalBest = beaten != null)
                            sets[step.currentSetIndex] = sets[step.currentSetIndex].copy(
                                actualValue = actualValue,
                                isCompleted = true,
                                isPersonalBest = beaten != null,
                                // A set reached again after a jump may have been skipped: now it is done.
                                isSkipped = false,
                                completedAtWallMillis = System.currentTimeMillis()
                            )
                            raisedTargets[step.currentSetIndex] = sets.raiseLaterTargets(step.currentSetIndex)
                            follow(step.session, afterSet(sets, step.currentSetIndex, isRedoMode, startCountdownSeconds))
                        }

                        // Skipping records no value, no vibration and no rest of its own; see afterSet().
                        val skipSet: () -> Unit = {
                            val sets = step.session.sets
                            sets.markSkipped(step.currentSetIndex)
                            follow(step.session, afterSet(sets, step.currentSetIndex, isRedoMode, startCountdownSeconds))
                        }
                        val skipWholeExercise: () -> Unit = {
                            val sets = step.session.sets
                            val last = skipExercise(sets, step.currentSetIndex)
                            follow(step.session, afterSet(sets, last, isRedoMode, startCountdownSeconds))
                        }

                        val handleRetry: () -> Unit = {
                            if (startCountdownSeconds > 0) {
                                currentStep = ProgramExecutionStep.StartInterval(step.session, step.currentSetIndex)
                            } else {
                                retryKey++
                            }
                        }

                        if (showOptionsSheet) {
                            WorkoutPausedSheet(
                                asOptions = true,
                                onKeepTraining = { showOptionsSheet = false },
                                onRestartSet = { showOptionsSheet = false; handleRetry() },
                                onSkipSet = { showOptionsSheet = false; skipSet() },
                                onSkipExercise = { showOptionsSheet = false; skipWholeExercise() },
                                onSave = { showOptionsSheet = false; currentStep = ProgramExecutionStep.Result(step.session) },
                                onDiscard = { showOptionsSheet = false; showExitConfirmDialog = true },
                                soundPlayer = soundPlayer,
                            )
                        }

                        // key() recreates the component when retryKey changes.
                        key(step.currentSetIndex, retryKey) {
                            // A set with no target has nothing to count down to, so it runs as a manual set.
                            if (isAutoMode && step.session.sets[step.currentSetIndex].targetValue > 0) {
                                if (currentExercise.type == "Isometric") {
                                    ProgramExecutingStepIsometricAuto(
                                        session = step.session,
                                        currentSetIndex = step.currentSetIndex,
                                        soundPlayer = soundPlayer,
                                        flashController = flashController,
                                        isFlashEnabled = isFlashEnabled,
                                        isIntervalSoundEnabled = isIsometricIntervalSoundEnabled,
                                        intervalSeconds = isometricIntervalSeconds,
                                        isNavigationOpen = workoutNavigationOpen(),
                                        tapToStart = tapToStart,
                                        onSetComplete = completeSet,
                                        onAbort = {
                                            currentStep = ProgramExecutionStep.Result(step.session)
                                        },
                                        onRetry = handleRetry,
                                        onSkipSet = skipSet,
                                        onSkipExercise = skipWholeExercise,
                                        onOpenNavigation = { showNavigationSheet = true }
                                    )
                                } else if (!isDynamicCountSoundEnabled) {
                                ProgramExecutingStepDynamicSimple(
                                    soundPlayer = soundPlayer,
                                    session = step.session,
                                    currentSetIndex = step.currentSetIndex,
                                    onSetComplete = completeSet,
                                    onAbort = {
                                        currentStep = ProgramExecutionStep.Result(step.session)
                                    },
                                    onRetry = handleRetry,
                                    onSkipSet = skipSet,
                                    onSkipExercise = skipWholeExercise,
                                    onOpenNavigation = { showNavigationSheet = true }
                                )
                            } else {
                                ProgramExecutingStepDynamicAuto(
                                    session = step.session,
                                    currentSetIndex = step.currentSetIndex,
                                    soundPlayer = soundPlayer,
                                    flashController = flashController,
                                    isFlashEnabled = isFlashEnabled,
                                    isCountSoundEnabled = isDynamicCountSoundEnabled,
                                    isNavigationOpen = workoutNavigationOpen(),
                                    onSetComplete = completeSet,
                                    onAbort = {
                                        currentStep = ProgramExecutionStep.Result(step.session)
                                    },
                                    onRetry = handleRetry,
                                    onSkipSet = skipSet,
                                    onSkipExercise = skipWholeExercise,
                                    onOpenNavigation = { showNavigationSheet = true }
                                )
                            }
                            } else {
                                if (currentExercise.type == "Isometric") {
                                    ProgramExecutingStepIsometricManual(
                                        session = step.session,
                                        currentSetIndex = step.currentSetIndex,
                                        soundPlayer = soundPlayer,
                                        flashController = flashController,
                                        isFlashEnabled = isFlashEnabled,
                                        isIntervalSoundEnabled = isIsometricIntervalSoundEnabled,
                                        intervalSeconds = isometricIntervalSeconds,
                                        isNavigationOpen = workoutNavigationOpen(),
                                        tapToStart = tapToStart,
                                        onSetComplete = completeSet,
                                        onAbort = {
                                            currentStep = ProgramExecutionStep.Result(step.session)
                                        },
                                        onRetry = handleRetry,
                                        onSkipSet = skipSet,
                                        onSkipExercise = skipWholeExercise,
                                        onOpenNavigation = { showNavigationSheet = true }
                                    )
                                } else if (!isDynamicCountSoundEnabled) {
                                    ProgramExecutingStepDynamicSimple(
                                        soundPlayer = soundPlayer,
                                        session = step.session,
                                        currentSetIndex = step.currentSetIndex,
                                        onSetComplete = completeSet,
                                        onAbort = {
                                            currentStep = ProgramExecutionStep.Result(step.session)
                                        },
                                        onRetry = handleRetry,
                                        onSkipSet = skipSet,
                                        onSkipExercise = skipWholeExercise,
                                        onOpenNavigation = { showNavigationSheet = true }
                                    )
                                } else {
                                    ProgramExecutingStepDynamicManual(
                                        session = step.session,
                                        currentSetIndex = step.currentSetIndex,
                                        soundPlayer = soundPlayer,
                                        flashController = flashController,
                                        isFlashEnabled = isFlashEnabled,
                                        isCountSoundEnabled = isDynamicCountSoundEnabled,
                                        isNavigationOpen = workoutNavigationOpen(),
                                        onSetComplete = completeSet,
                                        onAbort = {
                                            currentStep = ProgramExecutionStep.Result(step.session)
                                        },
                                        onRetry = handleRetry,
                                        onSkipSet = skipSet,
                                        onSkipExercise = skipWholeExercise,
                                        onOpenNavigation = { showNavigationSheet = true }
                                    )
                                }
                            }
                        }
                    }

                    is ProgramExecutionStep.Interval -> {
                        ProgramIntervalStep(
                            session = step.session,
                            currentSetIndex = step.currentSetIndex,
                            showEffort = isEffortRatingEnabled,
                            newBest = newBest,
                            soundPlayer = soundPlayer,
                            flashController = flashController,
                            isFlashEnabled = isFlashEnabled,
                            isNavigationOpen = workoutNavigationOpen(),
                            nextSetIndexOverride = nextPendingIndex(step.session.sets, step.currentSetIndex),
                            // Skipping a rest is the rest ending: no countdown between sets.
                            onComplete = {
                                follow(step.session, afterSet(step.session.sets, step.currentSetIndex, isRedoMode, startCountdownSeconds, restDone = true))
                            },
                            onSkip = {
                                follow(step.session, afterSet(step.session.sets, step.currentSetIndex, isRedoMode, startCountdownSeconds, restDone = true))
                            }
                        )
                    }

                    is ProgramExecutionStep.Result -> {
                        ProgramResultStep(
                            session = step.session,
                            onSave = {
                                if (!saving) {
                                    saving = true
                                    // The checkpoint goes only once the workout is saved; a failed save keeps the review open.
                                    val save = saveProgramResults(viewModel, step.session, completesTodo, onSaved = { clearCheckpoint() })
                                    scope.launch { saving = save.await() }
                                    onComplete(save)
                                }
                            }
                        )
                    }

                    null -> {}
                }
            }
        }
    }
    }

    if (showLeaveSheet) {
        val leaving = currentStep
        val leaveSession = when (leaving) {
            is ProgramExecutionStep.Executing -> leaving.session
            is ProgramExecutionStep.Interval -> leaving.session
            is ProgramExecutionStep.StartInterval -> leaving.session
            else -> null
        }
        WorkoutPausedSheet(
            asOptions = leaveAsOptions,
            onKeepTraining = { showLeaveSheet = false },
            onSave = {
                showLeaveSheet = false
                if (leaveSession != null) currentStep = ProgramExecutionStep.Result(leaveSession)
            },
            onDiscard = {
                showLeaveSheet = false
                showExitConfirmDialog = true
            },
            soundPlayer = soundPlayer,
        )
    }

    val step = currentStep
    val navSession = when (step) {
        is ProgramExecutionStep.Executing -> step.session
        is ProgramExecutionStep.Interval -> step.session
        is ProgramExecutionStep.StartInterval -> step.session
        is ProgramExecutionStep.Result -> step.session
        else -> null
    }
    val baseNavSetIndex = when (step) {
        is ProgramExecutionStep.Executing -> step.currentSetIndex
        is ProgramExecutionStep.Interval -> step.currentSetIndex + 1
        is ProgramExecutionStep.StartInterval -> step.currentSetIndex
        is ProgramExecutionStep.Result -> -1  // The result screen has no current set.
        else -> 0
    }
    // Skip sets already ticked or skipped in the overview when showing the current one.
    val navCurrentSetIndex = if (baseNavSetIndex < 0 || navSession == null) {
        -1
    } else {
        var i = baseNavSetIndex.coerceIn(0, navSession.sets.size - 1)
        while (i < navSession.sets.size && (navSession.sets[i].isCompleted || navSession.sets[i].isSkipped)) {
            i++
        }
        if (i >= navSession.sets.size) -1 else i
    }
    val isFromResult = step is ProgramExecutionStep.Result
    if (showNavigationSheet && navSession != null) {
        ProgramNavigationSheet(
            session = navSession,
            currentSetIndex = if (navCurrentSetIndex >= 0) navCurrentSetIndex.coerceIn(0, navSession.sets.size - 1) else -1,
            isFromResult = isFromResult,
            onDismiss = {
                // If the current set was ticked in the overview, move to the next unfinished one.
                val sets = navSession.sets
                val stepIndex = when (val s = currentStep) {
                    is ProgramExecutionStep.Executing -> s.currentSetIndex
                    is ProgramExecutionStep.StartInterval -> s.currentSetIndex
                    else -> -1
                }
                if (stepIndex in sets.indices && (sets[stepIndex].isCompleted || sets[stepIndex].isSkipped)) {
                    var nextIncomplete = stepIndex + 1
                    while (nextIncomplete < sets.size && (sets[nextIncomplete].isCompleted || sets[nextIncomplete].isSkipped)) {
                        nextIncomplete++
                    }
                    currentStep = if (nextIncomplete < sets.size) {
                        if (startCountdownSeconds > 0) {
                            ProgramExecutionStep.StartInterval(navSession, nextIncomplete)
                        } else {
                            ProgramExecutionStep.Executing(navSession, nextIncomplete)
                        }
                    } else {
                        ProgramExecutionStep.Result(navSession)
                    }
                }
                showNavigationSheet = false
            },
            onJumpToSet = { targetIndex ->
                // Jump also goes past finished sets.
                isRedoMode = true
                // Mark the sets jumped over as skipped (not from the result screen).
                if (!isFromResult) {
                    navSession.sets.skipBetween(navCurrentSetIndex, targetIndex)
                }
                if (startCountdownSeconds > 0) {
                    currentStep = ProgramExecutionStep.StartInterval(navSession, targetIndex)
                } else {
                    currentStep = ProgramExecutionStep.Executing(navSession, targetIndex)
                }
                showNavigationSheet = false
            },
            onRedoSet = { targetIndex ->
                // Turn on Redo mode.
                isRedoMode = true
                // Reset the set.
                navSession.sets[targetIndex] = navSession.sets[targetIndex].copy(
                    isCompleted = false,
                    isSkipped = false,
                    actualValue = 0
                )
                // One-sided exercises: reset the pair too.
                val targetSet = navSession.sets[targetIndex]
                if (targetSet.side != null) {
                    val pairIndex = if (targetSet.side == "Right") targetIndex + 1 else targetIndex - 1
                    if (pairIndex in navSession.sets.indices) {
                        val pairSet = navSession.sets[pairIndex]
                        if (pairSet.exerciseIndex == targetSet.exerciseIndex && pairSet.setNumber == targetSet.setNumber && pairSet.side != null && pairSet.side != targetSet.side) {
                            navSession.sets[pairIndex] = pairSet.copy(
                                isCompleted = false,
                                isSkipped = false,
                                actualValue = 0
                            )
                        }
                    }
                }
                if (startCountdownSeconds > 0) {
                    currentStep = ProgramExecutionStep.StartInterval(navSession, targetIndex)
                } else {
                    currentStep = ProgramExecutionStep.Executing(navSession, targetIndex)
                }
                showNavigationSheet = false
            },
            onUpdateTargetValue = { setIndex, newValue ->
                if (setIndex in navSession.sets.indices) {
                    val newSets = navSession.sets.toMutableList()
                    newSets[setIndex] = newSets[setIndex].copy(targetValue = newValue)
                    val newSession = navSession.copy(sets = newSets)
                    currentStep = when (val s = currentStep) {
                        is ProgramExecutionStep.Confirm -> s.copy(session = newSession)
                        is ProgramExecutionStep.StartInterval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Executing -> s.copy(session = newSession)
                        is ProgramExecutionStep.Interval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Result -> s.copy(session = newSession)
                        null -> null
                    }
                }
            },
            onUpdateActualValue = { setIndex, newValue ->
                if (setIndex in navSession.sets.indices) {
                    val newSets = navSession.sets.toMutableList()
                    newSets[setIndex] = newSets[setIndex].copy(actualValue = newValue)
                    val newSession = navSession.copy(sets = newSets)
                    currentStep = when (val s = currentStep) {
                        is ProgramExecutionStep.Confirm -> s.copy(session = newSession)
                        is ProgramExecutionStep.StartInterval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Executing -> s.copy(session = newSession)
                        is ProgramExecutionStep.Interval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Result -> s.copy(session = newSession)
                        null -> null
                    }
                }
            },
            onUpdateSetWeightG = { setIndex, newValue ->
                if (setIndex in navSession.sets.indices) {
                    val target = navSession.sets[setIndex]
                    val newSets = navSession.sets.toMutableList()
                    // Applies to the set and its R/L pair only, not to other rounds.
                    newSets[setIndex] = target.copy(weightG = newValue)
                    if (target.side != null) {
                        val pairIndex = if (target.side == "Right") setIndex + 1 else setIndex - 1
                        if (pairIndex in newSets.indices) {
                            val pair = newSets[pairIndex]
                            if (pair.exerciseIndex == target.exerciseIndex
                                && pair.setNumber == target.setNumber
                                && pair.roundNumber == target.roundNumber
                                && pair.side != null && pair.side != target.side
                                // The left follows the right only while they were equal.
                                && target.side == "Right" && pair.weightG == target.weightG) {
                                newSets[pairIndex] = pair.copy(weightG = newValue)
                            }
                        }
                    }
                    val newSession = navSession.copy(sets = newSets)
                    currentStep = when (val s = currentStep) {
                        is ProgramExecutionStep.Confirm -> s.copy(session = newSession)
                        is ProgramExecutionStep.StartInterval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Executing -> s.copy(session = newSession)
                        is ProgramExecutionStep.Interval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Result -> s.copy(session = newSession)
                        null -> null
                    }
                }
            },
            onUpdateSetDistanceCm = { setIndex, newValue ->
                if (setIndex in navSession.sets.indices) {
                    val target = navSession.sets[setIndex]
                    val newSets = navSession.sets.toMutableList()
                    newSets[setIndex] = target.copy(distanceCm = newValue)
                    if (target.side != null) {
                        val pairIndex = if (target.side == "Right") setIndex + 1 else setIndex - 1
                        if (pairIndex in newSets.indices) {
                            val pair = newSets[pairIndex]
                            if (pair.exerciseIndex == target.exerciseIndex
                                && pair.setNumber == target.setNumber
                                && pair.roundNumber == target.roundNumber
                                && pair.side != null && pair.side != target.side
                                // The left follows the right only while they were equal.
                                && target.side == "Right" && pair.distanceCm == target.distanceCm) {
                                newSets[pairIndex] = pair.copy(distanceCm = newValue)
                            }
                        }
                    }
                    val newSession = navSession.copy(sets = newSets)
                    currentStep = when (val s = currentStep) {
                        is ProgramExecutionStep.Confirm -> s.copy(session = newSession)
                        is ProgramExecutionStep.StartInterval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Executing -> s.copy(session = newSession)
                        is ProgramExecutionStep.Interval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Result -> s.copy(session = newSession)
                        null -> null
                    }
                }
            },
            onUpdateSetAssistanceG = { setIndex, newValue ->
                if (setIndex in navSession.sets.indices) {
                    val target = navSession.sets[setIndex]
                    val newSets = navSession.sets.toMutableList()
                    newSets[setIndex] = target.copy(assistanceG = newValue)
                    if (target.side != null) {
                        val pairIndex = if (target.side == "Right") setIndex + 1 else setIndex - 1
                        if (pairIndex in newSets.indices) {
                            val pair = newSets[pairIndex]
                            if (pair.exerciseIndex == target.exerciseIndex
                                && pair.setNumber == target.setNumber
                                && pair.roundNumber == target.roundNumber
                                && pair.side != null && pair.side != target.side
                                // The left follows the right only while they were equal.
                                && target.side == "Right" && pair.assistanceG == target.assistanceG) {
                                newSets[pairIndex] = pair.copy(assistanceG = newValue)
                            }
                        }
                    }
                    val newSession = navSession.copy(sets = newSets)
                    currentStep = when (val s = currentStep) {
                        is ProgramExecutionStep.Confirm -> s.copy(session = newSession)
                        is ProgramExecutionStep.StartInterval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Executing -> s.copy(session = newSession)
                        is ProgramExecutionStep.Interval -> s.copy(session = newSession)
                        is ProgramExecutionStep.Result -> s.copy(session = newSession)
                        null -> null
                    }
                }
            },
            onToggleComplete = { setIndex ->
                if (setIndex in navSession.sets.indices) {
                    val target = navSession.sets[setIndex]
                    val newSets = navSession.sets.toMutableList()
                    if (target.isCompleted) {
                        // Unticking goes back to PENDING.
                        newSets[setIndex] = target.copy(
                            isCompleted = false,
                            isSkipped = false,
                            actualValue = 0
                        )
                        if (target.side != null) {
                            val pairIndex = if (target.side == "Right") setIndex + 1 else setIndex - 1
                            if (pairIndex in newSets.indices) {
                                val pairSet = newSets[pairIndex]
                                if (pairSet.exerciseIndex == target.exerciseIndex
                                    && pairSet.setNumber == target.setNumber
                                    && pairSet.side != null && pairSet.side != target.side) {
                                    newSets[pairIndex] = pairSet.copy(
                                        isCompleted = false,
                                        isSkipped = false,
                                        actualValue = 0
                                    )
                                }
                            }
                        }
                        val newSession = navSession.copy(sets = newSets)
                        currentStep = when (val s = currentStep) {
                            is ProgramExecutionStep.Confirm -> s.copy(session = newSession)
                            is ProgramExecutionStep.StartInterval -> s.copy(session = newSession)
                            is ProgramExecutionStep.Executing -> s.copy(session = newSession)
                            is ProgramExecutionStep.Interval -> s.copy(session = newSession)
                            is ProgramExecutionStep.Result -> s.copy(session = newSession)
                            null -> null
                        }
                    } else {
                        // Ticking goes to COMPLETED.
                        newSets[setIndex] = target.copy(
                            isCompleted = true,
                            isSkipped = false,
                            actualValue = target.targetValue
                        )
                        if (target.side != null) {
                            val pairIndex = if (target.side == "Right") setIndex + 1 else setIndex - 1
                            if (pairIndex in newSets.indices) {
                                val pairSet = newSets[pairIndex]
                                if (pairSet.exerciseIndex == target.exerciseIndex
                                    && pairSet.setNumber == target.setNumber
                                    && pairSet.side != null && pairSet.side != target.side
                                    && !pairSet.isCompleted) {
                                    newSets[pairIndex] = pairSet.copy(
                                        isCompleted = true,
                                        isSkipped = false,
                                        actualValue = pairSet.targetValue
                                    )
                                }
                            }
                        }
                        val newSession = navSession.copy(sets = newSets)
                        // Redo mode, so sets ticked in the overview are passed over in the normal course.
                        isRedoMode = true
                        // Ticking only rewrites the session; the screen changes on close (onDismiss).
                        currentStep = when (val s = currentStep) {
                            is ProgramExecutionStep.Confirm -> s.copy(session = newSession)
                            is ProgramExecutionStep.StartInterval -> s.copy(session = newSession)
                            is ProgramExecutionStep.Executing -> s.copy(session = newSession)
                            is ProgramExecutionStep.Interval -> s.copy(session = newSession)
                            is ProgramExecutionStep.Result -> s.copy(session = newSession)
                            null -> null
                        }
                    }
                }
            },
            onFinish = {
                // To the result screen (only completed sets are saved).
                isRedoMode = false
                showNavigationSheet = false
                currentStep = ProgramExecutionStep.Result(navSession)
            },
            onSaveAndExit = {
                // Save the state and go home.
                val savedState = SavedWorkoutState(context)
                val currentIndex = when (val s = currentStep) {
                    is ProgramExecutionStep.StartInterval -> s.currentSetIndex
                    is ProgramExecutionStep.Executing -> s.currentSetIndex
                    is ProgramExecutionStep.Interval -> s.currentSetIndex
                    else -> 0
                }

                if (savedState.hasSavedState()) {
                    pendingSaveSession = navSession
                    pendingSaveSetIndex = currentIndex
                    showNavigationSheet = false
                    showSaveOverwriteDialog = true
                } else {
                    savedState.save(
                        programId = programId,
                        currentSetIndex = currentIndex,
                        sets = navSession.sets.toList(),
                        comment = navSession.comment,
                        startedAtWallMillis = navSession.startedAtWallMillis,
                        exerciseIds = navSession.exercises.map { it.second.id },
                        loopLimits = pausedLoopLimits(),
                        fromToDo = completesTodo,
                    )
                    showNavigationSheet = false
                    clearCheckpoint()
                    onNavigateBack()
                }
            },
            onDiscard = {
                // Show the confirmation (reusing the existing dialog).
                showNavigationSheet = false
                showExitConfirmDialog = true
            }
        )
    }
}
@Serializable
private data class ConfirmDraft(
    val exerciseIds: List<Long>,
    val sets: List<ProgramWorkoutSet>,
    val loopLimits: Map<Long, ProgramLoopLimit>,
    val runsPrevious: Boolean,
)
