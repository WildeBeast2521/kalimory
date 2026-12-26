package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.PrChip
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.formatCountdown
import io.github.gonbei774.calisthenicsmemory.data.isSupersetSet
import io.github.gonbei774.calisthenicsmemory.data.setPosition
import androidx.compose.runtime.getValue
import io.github.gonbei774.calisthenicsmemory.service.WorkoutCommands
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberCountdownHaptics
import io.github.gonbei774.calisthenicsmemory.workout.restDialProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.RestToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.TimerDial
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EffortChoices
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.ui.components.countdownSeconds
import io.github.gonbei774.calisthenicsmemory.ui.components.rememberStepStopwatch
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.ReportWorkoutProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.countdownProgress
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutPhase
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.GetReady
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStage
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.formatClock
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberPaused
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberRunning

@Composable
internal fun ProgramStartIntervalStep(
    session: ProgramExecutionSession,
    currentSetIndex: Int,
    startCountdownSeconds: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    nextSetIndexOverride: Int? = null,  // Used when the next set is not simply the following one, as in Redo.
    onComplete: () -> Unit,
    onSkip: () -> Unit
) {
    val cues = rememberCountdownHaptics()
    val currentSet = session.sets[currentSetIndex]
    val (_, exercise) = session.exercises[currentSet.exerciseIndex]

    var isPaused by rememberPaused()
    val effectivelyPaused = isPaused || isNavigationOpen
    val totalMillis = startCountdownSeconds * 1_000L

    // Time left comes from the monotonic clock (stops while paused, keeps fractions).
    var lastShown by remember { mutableIntStateOf(startCountdownSeconds) }
    var finished by remember { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused) { sw ->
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
        }
    }
    val complete by rememberUpdatedState(onComplete)
    val navigationOpen by rememberUpdatedState(isNavigationOpen)
    LaunchedEffect(finished, effectivelyPaused) {
        if (finished && !effectivelyPaused) {
            delay(300L)
            if (!isPaused && !navigationOpen) complete()
        }
    }
    val remainingMillis = totalMillis - stopwatch.elapsedMillis
    val remainingTime = countdownSeconds(remainingMillis)
    val progress = if (totalMillis > 0) remainingMillis.coerceAtLeast(0).toFloat() / totalMillis else 0f

    val detail = programSetDetail(session, currentSetIndex)
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused) { now ->
        countdownProgress(
            now, exercise.name, detail, WorkoutPhase.GET_READY,
            totalMillis - stopwatch.elapsedMillis, effectivelyPaused, session.setsDone(), session.sets.size,
        )
    }

    GetReady(
        remainingSeconds = remainingTime,
        progress = progress,
        paused = effectivelyPaused,
        onPauseToggle = { isPaused = !isPaused },
        onSkip = onSkip,
    ) { ProgramSetHeader(session, exercise.name, currentSetIndex, exercise.description) }
}

@Composable
internal fun ProgramIntervalStep(
    session: ProgramExecutionSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    nextSetIndexOverride: Int? = null,  // Used when the next set is not simply the following one, as in Redo.
    onComplete: () -> Unit,
    onSkip: () -> Unit,
    showEffort: Boolean = false,
    newBest: Pair<Int, Int>? = null,
) {
    val currentSkip by androidx.compose.runtime.rememberUpdatedState(onSkip)
    // The notification's "Skip rest" button ends this rest like the on-screen Skip.
    androidx.compose.runtime.LaunchedEffect(Unit) { WorkoutCommands.skipRest.collect { currentSkip() } }
    val cues = rememberCountdownHaptics()
    val currentSet = session.sets[currentSetIndex]
    // Next set: the override if there is one, else the following one.
    val nextSetIndex = nextSetIndexOverride ?: (currentSetIndex + 1)
    val nextSet = session.sets.getOrNull(nextSetIndex)

    // Add the rest between loop rounds, if any.
    // A skipped set has no rest of its own; the rest between rounds stays (see afterSet).
    val ownInterval = if (currentSet.isSkipped && !currentSet.isCompleted) 0 else currentSet.intervalSeconds
    val totalInterval = ownInterval + currentSet.loopRestAfterSeconds
    val hasLoopRest = currentSet.loopRestAfterSeconds > 0

    var isRunning by rememberRunning()

    // Pause while the overview is open.
    val effectivelyRunning = isRunning && !isNavigationOpen

    // Time left comes from the monotonic clock; +-10 s adjust extraMillis.
    var extraMillis by remember { mutableLongStateOf(0L) }
    var lastShown by remember { mutableIntStateOf(totalInterval) }
    var finished by remember { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = !effectivelyRunning) { sw ->
        if (finished) return@rememberStepStopwatch
        val shown = countdownSeconds(totalInterval * 1_000L + extraMillis - sw.elapsedMillis)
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
        }
    }
    val complete by rememberUpdatedState(onComplete)
    val navigationOpen by rememberUpdatedState(isNavigationOpen)
    LaunchedEffect(finished, effectivelyRunning) {
        if (finished && effectivelyRunning) {
            delay(300L)
            if (isRunning && !navigationOpen) complete()
        }
    }
    val remainingMillis = totalInterval * 1_000L + extraMillis - stopwatch.elapsedMillis
    val remainingTime = countdownSeconds(remainingMillis)
    val progress = restDialProgress(totalInterval * 1_000L, remainingMillis)

    // Resting before the next set: the notification names what comes next.
    val restTitle = session.exerciseNameOf(if (nextSet != null) nextSetIndex else currentSetIndex)
    val restDetail = programSetDetail(session, if (nextSet != null) nextSetIndex else currentSetIndex)
    ReportWorkoutProgress(currentSetIndex, nextSetIndex, effectivelyRunning, extraMillis) { now ->
        countdownProgress(
            now, restTitle, restDetail, WorkoutPhase.REST,
            totalInterval * 1_000L + extraMillis - stopwatch.elapsedMillis, !effectivelyRunning,
            session.setsDone(), session.sets.size,
            canSkipRest = true,
        )
    }

    // The set just done can be rated while resting; a one-sided set after its last
    // side. Optional: the rest runs and ends the same whether or not it is answered.
    fun sameSet(other: ProgramWorkoutSet?) = other != null && other.exerciseIndex == currentSet.exerciseIndex &&
        other.roundNumber == currentSet.roundNumber && other.setNumber == currentSet.setNumber
    val rating = showEffort && currentSet.isCompleted && !sameSet(nextSet)
    val inSuperset = session.sets.isSupersetSet(currentSet)

    val context = LocalContext.current
    val breathing = remember { WorkoutPreferences(context).isBreathingGuideEnabled() }
    WorkoutStage(
        context = {
            // What comes next, and what of it is done.
            val shown = if (nextSet != null) nextSetIndex else currentSetIndex
            val label = nextSet?.let { next ->
                val (number, total) = session.sets.setPosition(next)
                // The same words as a single exercise's rest.
                when (next.side) {
                    null -> stringResource(R.string.next_set_format, number, total)
                    else -> stringResource(
                        R.string.next_set_format_with_side, number, total,
                        stringResource(if (next.side == "Right") R.string.side_right else R.string.side_left),
                    )
                }
            }
            ProgramSetHeader(session, session.exerciseNameOf(shown), shown, null, showTarget = false, label = label)
        },
        // The rest is the same screen as every other rest: the dial in the middle, nothing that scrolls.
        hero = {
            TimerDial(
                progress = progress,
                value = formatCountdown(remainingTime),
                description = pluralStringResource(R.plurals.spoken_seconds, remainingTime, remainingTime),
                accent = WorkoutTone.rest,
                paused = !effectivelyRunning,
                onToggle = { isRunning = !isRunning },
                phaseLabel = stringResource(if (hasLoopRest && !inSuperset) R.string.loop_round_rest else R.string.interval_rest_label),
                targetLabel = stringResource(R.string.workout_of_target, formatClock(totalInterval + (extraMillis / 1_000L).toInt())),
                ready = remainingTime in 1..10,
                breathing = breathing,
            )
        },
        actions = {
        if (rating) {
            val sides = session.sets.filter { sameSet(it) }
            var effort by remember(currentSet) { mutableStateOf(currentSet.effortLeft) }
            EffortChoices(
                selected = effort,
                dynamic = session.exercises[currentSet.exerciseIndex].second.type == "Dynamic",
                onSelect = { value -> effort = value; sides.forEach { it.effortLeft = value } },
            )
        }
        // The record the last set beat, until the next one.
        newBest?.let { (value, before) ->
            val unit = stringResource(if (session.exercises[currentSet.exerciseIndex].second.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds_short)
            PrChip("$value $unit", "$before $unit")
        }
        RestToolbar(
            onMinus = {
                extraMillis -= minOf(15_000L, remainingMillis.coerceAtLeast(0))
                lastShown = countdownSeconds(totalInterval * 1_000L + extraMillis - stopwatch.elapsedMillis)
            },
            onPlus = {
                extraMillis += 15_000L
                lastShown = countdownSeconds(totalInterval * 1_000L + extraMillis - stopwatch.elapsedMillis)
            },
            onSkip = onSkip,
        )
        },
    )
}
