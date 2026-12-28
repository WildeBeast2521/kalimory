package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.runtime.getValue
import io.github.gonbei774.calisthenicsmemory.service.WorkoutCommands
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPausedSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStage
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.PrChip
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.formatCountdown
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.stoneKinds
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberCountdownHaptics
import io.github.gonbei774.calisthenicsmemory.workout.restDialProgress
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EffortChoices
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.RestToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.TimerDial
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutHeader
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.setLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.countdownSeconds
import io.github.gonbei774.calisthenicsmemory.ui.components.rememberStepStopwatch
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.ReportWorkoutProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.countdownProgress
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutPhase
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.GetReady
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberPaused
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberRunning

// Stop sheet during the countdown or rest (keep the records and go to confirmation).
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimerAbortSheet(
    soundPlayer: SoundPlayer,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
    onAbort: () -> Unit,
    asOptions: Boolean,
) {
    WorkoutPausedSheet(asOptions = asOptions, onKeepTraining = onDismiss, onSave = onAbort, onDiscard = onDiscard, soundPlayer = soundPlayer)
}

// Start countdown.
@Composable
fun StartIntervalStep(
    session: WorkoutSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    onIntervalComplete: () -> Unit,
    onSkip: () -> Unit
) {
    val cues = rememberCountdownHaptics()
    var isPaused by rememberPaused()
    val totalMillis = session.startInterval * 1_000L

    // Time left comes from the monotonic clock (stops while paused, keeps fractions).
    var lastShown by remember { mutableIntStateOf(session.startInterval) }
    var finished by remember { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = isPaused || isNavigationOpen) { sw ->
        if (finished) return@rememberStepStopwatch
        val shown = countdownSeconds(totalMillis - sw.elapsedMillis)
        if (shown < lastShown) {
            lastShown = shown
            if (shown in 1..3) {
                soundPlayer.playCountdown()
                cues.tick()
                if (isFlashEnabled) {
                    launch { flashController.flashShort() }
                }
            }
        }
        if (shown <= 0) {
            finished = true
            soundPlayer.playStartCue()
            cues.go()
            if (isFlashEnabled) {
                launch { flashController.flashComplete() }
            }
            launch {
                delay(300L)
                onIntervalComplete()
            }
        }
    }
    val remainingMillis = totalMillis - stopwatch.elapsedMillis
    val remainingTime = countdownSeconds(remainingMillis)
    val progress = if (totalMillis > 0) remainingMillis.coerceAtLeast(0).toFloat() / totalMillis else 0f
    val currentSet = session.sets.getOrNull(currentSetIndex)

    val detail = currentSet?.let { setLabel(it.setNumber, session.totalSets, it.side) }.orEmpty()
    ReportWorkoutProgress(currentSetIndex, isPaused || isNavigationOpen) { now ->
        countdownProgress(
            now, session.exercise.name, detail, WorkoutPhase.GET_READY,
            totalMillis - stopwatch.elapsedMillis, isPaused || isNavigationOpen,
            session.sets.count { it.isCompleted || it.isSkipped }, session.sets.size,
        )
    }

    GetReady(
        remainingSeconds = remainingTime,
        progress = progress,
        paused = isPaused || isNavigationOpen,
        onPauseToggle = { isPaused = !isPaused },
        onSkip = onSkip,
    ) {
            WorkoutHeader(
                exerciseName = session.exercise.name,
                stones = stoneKinds(session.sets),
                stonesDescription = pluralStringResource(R.plurals.sets_recorded, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.count { it.isCompleted || it.isSkipped }),
                seed = session.exercise.id,
                note = session.exercise.description,
                setLabel = currentSet?.let { setLabel(it.setNumber, session.totalSets, it.side) }.orEmpty(),
                setNumber = currentSet?.setNumber ?: 1,
                totalSets = session.totalSets,
                accent = WorkoutTone.prepare,
            )
    }
}

@Composable
fun IntervalStep(
    session: WorkoutSession,
    nextSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    onIntervalComplete: () -> Unit,
    onSkip: () -> Unit,
    onUpdateInterval: (Int) -> Unit,
    showEffort: Boolean = false,
    newBest: Pair<Int, Int>? = null,
    onUndo: (() -> Unit)? = null,
) {
    val currentSkip by androidx.compose.runtime.rememberUpdatedState(onSkip)
    // The notification's "Skip rest" button ends this rest like the on-screen Skip.
    androidx.compose.runtime.LaunchedEffect(Unit) { WorkoutCommands.skipRest.collect { currentSkip() } }
    val cues = rememberCountdownHaptics()
    var isRunning by rememberRunning()

    // Time left comes from the monotonic clock; +-10 s adjust extraMillis.
    var extraMillis by remember { mutableLongStateOf(0L) }
    var lastShown by remember { mutableIntStateOf(session.intervalDuration) }
    var finished by remember { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = !isRunning || isNavigationOpen) { sw ->
        if (finished) return@rememberStepStopwatch
        val shown = countdownSeconds(session.intervalDuration * 1_000L + extraMillis - sw.elapsedMillis)
        if (shown < lastShown) {
            lastShown = shown
            if (shown in 1..3) {
                soundPlayer.playCountdown()
                cues.tick()
                if (isFlashEnabled) {
                    launch { flashController.flashShort() }
                }
            }
        }
        // At 0 after -10 while paused, it completes after resume.
        if (shown <= 0 && !sw.isPaused) {
            finished = true
            soundPlayer.playStartCue()
            cues.go()
            if (isFlashEnabled) {
                launch { flashController.flashComplete() }
            }
            launch {
                delay(300L)
                onIntervalComplete()
            }
        }
    }
    val remainingMillis = session.intervalDuration * 1_000L + extraMillis - stopwatch.elapsedMillis
    val remainingTime = countdownSeconds(remainingMillis)
    val progress = restDialProgress(session.intervalDuration * 1_000L, remainingMillis)

    val nextSet = session.sets.getOrNull(nextSetIndex)
    val restDetail = nextSet?.let { setLabel(it.setNumber, session.totalSets, it.side) }.orEmpty()
    ReportWorkoutProgress(nextSetIndex, !isRunning || isNavigationOpen, extraMillis) { now ->
        countdownProgress(
            now, session.exercise.name, restDetail, WorkoutPhase.REST,
            session.intervalDuration * 1_000L + extraMillis - stopwatch.elapsedMillis, !isRunning || isNavigationOpen,
            session.sets.count { it.isCompleted || it.isSkipped }, session.sets.size,
            canSkipRest = true,
        )
    }
    val previousSet = session.sets.getOrNull(nextSetIndex - 1)
    val nextLabel = nextSet?.let {
        val side = when (it.side) {
            "Right" -> stringResource(R.string.side_right)
            "Left" -> stringResource(R.string.side_left)
            else -> null
        }
        if (side != null) stringResource(R.string.next_set_format_with_side, it.setNumber, session.totalSets, side)
        else stringResource(R.string.next_set_format, it.setNumber, session.totalSets)
    }.orEmpty()
    val doneKinds = stoneKinds(session.sets)
    val context = LocalContext.current
    val prefs = remember { WorkoutPreferences(context) }
    val breathing = remember { prefs.isBreathingGuideEnabled() }
    val ready = remainingTime in 1..10

    WorkoutStage(
        context = {
            WorkoutHeader(
                exerciseName = session.exercise.name,
                setLabel = nextLabel,
                setNumber = nextSet?.setNumber ?: session.totalSets,
                totalSets = session.totalSets,
                accent = WorkoutTone.rest,
                stones = doneKinds,
                stonesDescription = pluralStringResource(R.plurals.sets_recorded, doneKinds.size, doneKinds.size),
                seed = session.exercise.id,
            )
        },
        hero = {
            TimerDial(
                progress = progress,
                value = formatCountdown(remainingTime),
                description = pluralStringResource(R.plurals.spoken_seconds, remainingTime, remainingTime),
                accent = WorkoutTone.rest,
                paused = !isRunning || isNavigationOpen,
                onToggle = { isRunning = !isRunning },
                phaseLabel = stringResource(R.string.interval_rest_label),
                targetLabel = stringResource(R.string.workout_of_target, formatCountdown(session.intervalDuration + (extraMillis / 1000).toInt())),
                ready = ready,
                breathing = breathing,
            )
        },
        actions = {
            // The set just done can be rated while resting; a one-sided set after its last
            // side. Optional: the rest runs and ends the same whether or not it is answered.
            val rated = previousSet?.takeIf { it.isCompleted && nextSet?.setNumber != it.setNumber }
            if (showEffort && rated != null) {
                val sides = session.sets.filter { it.setNumber == rated.setNumber }
                var effort by remember(rated) { mutableStateOf(rated.effortLeft) }
                EffortChoices(
                    selected = effort,
                    dynamic = session.exercise.type == "Dynamic",
                    onSelect = { rating -> effort = rating; sides.forEach { it.effortLeft = rating } },
                )
            }
            if (newBest != null) {
                val unit = stringResource(if (session.exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds_short)
                PrChip("${newBest.first} $unit", "${newBest.second} $unit")
            }
            // −15 s and +15 s change only this rest; later rests keep the set duration.
            RestToolbar(
                onMinus = {
                    extraMillis -= minOf(15_000L, remainingMillis.coerceAtLeast(0))
                    lastShown = countdownSeconds(session.intervalDuration * 1_000L + extraMillis - stopwatch.elapsedMillis)
                },
                onPlus = {
                    extraMillis += 15_000L
                    lastShown = countdownSeconds(session.intervalDuration * 1_000L + extraMillis - stopwatch.elapsedMillis)
                },
                onSkip = onSkip,
            )
        },
    )
}

/** Asks before a workout starts that would replace an interrupted one of another program: only one is kept. */
@Composable
internal fun ReplaceInterruptedDialog(onStart: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDeleteDialog(
        title = stringResource(R.string.interrupted_replace_title),
        message = stringResource(R.string.interrupted_replace_message),
        onConfirm = onStart,
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.start_workout),
    )
}
