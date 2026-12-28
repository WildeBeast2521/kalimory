package io.github.gonbei774.calisthenicsmemory.ui.components.single

import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.components.holdRingProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.CountButtons
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.CountNumber
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.SetEntryEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.SimpleSetHero
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStage
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.doneLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberBuzzer
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberCounter
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberPaused
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.stoneKinds
import io.github.gonbei774.calisthenicsmemory.ui.design.haptics.HapticCue
import io.github.gonbei774.calisthenicsmemory.workout.SpokenSet
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.ReportWorkoutProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.holdProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.repsProgress
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.holdDialValue
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RecordAdjustPanel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RepPaceRing
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.TimerDial
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutHeader
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.setLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.setDetail
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.WorkoutSession
import io.github.gonbei774.calisthenicsmemory.ui.screens.WorkoutSet
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.ui.components.rememberStepStopwatch
import kotlinx.coroutines.launch

/**
 * Reps, manual, counting on: moves on by the Done button.
 */
@Composable
fun SingleExecutingStepDynamicManual(
    session: WorkoutSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isCountSoundEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    onSetComplete: (WorkoutSession) -> Unit,
    onSkip: (WorkoutSession) -> Unit,
    onAbort: (WorkoutSession) -> Unit,
    onRetry: () -> Unit
) {
    val currentSet = session.sets.getOrNull(currentSetIndex) ?: return
    val repDuration = (session.repDuration ?: 5).coerceAtLeast(1)

    var isPaused by rememberPaused(currentSetIndex)

    // Pause while the overview is open.
    val effectivelyPaused = isPaused || isNavigationOpen

    // Elapsed time comes from the monotonic clock (stops while paused, keeps fractions).
    var announcedCount by remember(currentSetIndex) { mutableIntStateOf(0) }
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused, key = currentSetIndex) { sw ->
        val count = sw.elapsedSeconds / repDuration
        if (count > announcedCount) {
            val reachedTarget = announcedCount < currentSet.targetValue && count >= currentSet.targetValue
            announcedCount = count
            if (reachedTarget) {
                if (isFlashEnabled) {
                    launch { flashController.flashSetComplete() }
                }
                soundPlayer.playSetComplete()
            } else if (isCountSoundEnabled) {
                soundPlayer.playRep()
                if (isFlashEnabled) {
                    launch { flashController.flashShort() }
                }
            }
        }
    }
    val elapsedTime = stopwatch.elapsedSeconds
    val currentCount = elapsedTime / repDuration

    val recordValue = currentCount
    val repTimeElapsed = elapsedTime % repDuration
    val isTimerComplete = currentCount >= currentSet.targetValue


    val notificationDetail = setLabel(currentSet.setNumber, session.totalSets, currentSet.side)
    val notificationSet = SpokenSet(currentSet.setNumber, session.totalSets, currentSet.side)
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused, recordValue) { _ ->
        repsProgress(session.exercise.name, notificationDetail, recordValue, currentSet.targetValue, effectivelyPaused, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.size, set = notificationSet)
    }

    WorkoutStage(
        context = {
            WorkoutHeader(
                exerciseName = session.exercise.name,
                stones = stoneKinds(session.sets),
                stonesDescription = pluralStringResource(R.plurals.sets_recorded, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.count { it.isCompleted || it.isSkipped }),
                seed = session.exercise.id,
                note = session.exercise.description,
                setLabel = setLabel(currentSet.setNumber, session.totalSets, currentSet.side),
                detail = setDetail(currentSet.targetValue, currentSet.previousValue, stringResource(R.string.unit_reps)),
                setNumber = currentSet.setNumber,
                totalSets = session.totalSets,
                accent = WorkoutTone.work,
            )
        },
        hero = {
            RepPaceRing(repDuration, repTimeElapsed, effectivelyPaused, recordValue, isTimerComplete) { isPaused = !isPaused }
        },
        actions = {
            // Done: pause and confirm the value (manual and auto alike).
            CompleteSetButton(
                soundPlayer = soundPlayer,
                text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                recordValue = recordValue,
                unit = stringResource(R.string.unit_reps),
                session = session,
                currentSet = currentSet,
                currentSetIndex = currentSetIndex,
                onPausedChange = { isPaused = it },
                onSetComplete = onSetComplete,
            )
        },
    )
}

/**
 * Reps, auto: moves on at the target (with an early Done).
 */
@Composable
fun SingleExecutingStepDynamicAuto(
    session: WorkoutSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isCountSoundEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    onSetComplete: (WorkoutSession) -> Unit,
    onSkip: (WorkoutSession) -> Unit,
    onAbort: (WorkoutSession) -> Unit,
    onRetry: () -> Unit
) {
    val currentSet = session.sets.getOrNull(currentSetIndex) ?: return
    val repDuration = (session.repDuration ?: 5).coerceAtLeast(1)

    var isPaused by rememberPaused(currentSetIndex)

    // Pause while the overview is open.
    val effectivelyPaused = isPaused || isNavigationOpen

    // Elapsed time comes from the monotonic clock (stops while paused, keeps fractions).
    var announcedCount by remember(currentSetIndex) { mutableIntStateOf(0) }
    var finished by remember(currentSetIndex) { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused, key = currentSetIndex) { sw ->
        if (finished) return@rememberStepStopwatch
        val count = sw.elapsedSeconds / repDuration
        if (count > announcedCount) {
            announcedCount = count
            if (count >= currentSet.targetValue) {
                finished = true
                if (isFlashEnabled) {
                    launch { flashController.flashSetComplete() }
                }
                soundPlayer.playSetComplete()
                currentSet.actualValue = maxOf(currentSet.targetValue, 1)
                currentSet.isCompleted = true
                onSetComplete(session)
            } else if (isCountSoundEnabled) {
                soundPlayer.playRep()
                if (isFlashEnabled) {
                    launch { flashController.flashShort() }
                }
            }
        }
    }
    val elapsedTime = stopwatch.elapsedSeconds
    val currentCount = elapsedTime / repDuration

    val recordValue = currentCount
    val repTimeElapsed = elapsedTime % repDuration
    val isTimerComplete = currentCount >= currentSet.targetValue


    val notificationDetail = setLabel(currentSet.setNumber, session.totalSets, currentSet.side)
    val notificationSet = SpokenSet(currentSet.setNumber, session.totalSets, currentSet.side)
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused, recordValue) { _ ->
        repsProgress(session.exercise.name, notificationDetail, recordValue, currentSet.targetValue, effectivelyPaused, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.size, set = notificationSet)
    }

    WorkoutStage(
        context = {
            WorkoutHeader(
                exerciseName = session.exercise.name,
                stones = stoneKinds(session.sets),
                stonesDescription = pluralStringResource(R.plurals.sets_recorded, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.count { it.isCompleted || it.isSkipped }),
                seed = session.exercise.id,
                note = session.exercise.description,
                setLabel = setLabel(currentSet.setNumber, session.totalSets, currentSet.side),
                detail = setDetail(currentSet.targetValue, currentSet.previousValue, stringResource(R.string.unit_reps)),
                setNumber = currentSet.setNumber,
                totalSets = session.totalSets,
                accent = WorkoutTone.work,
            )
        },
        hero = {
            RepPaceRing(repDuration, repTimeElapsed, effectivelyPaused, recordValue, isTimerComplete) { isPaused = !isPaused }
        },
        actions = {
            // Done: pause and confirm the value (manual and auto alike).
            CompleteSetButton(
                soundPlayer = soundPlayer,
                text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                recordValue = recordValue,
                unit = stringResource(R.string.unit_reps),
                session = session,
                currentSet = currentSet,
                currentSetIndex = currentSetIndex,
                onPausedChange = { isPaused = it },
                onSetComplete = onSetComplete,
            )
        },
    )
}

/**
 * Reps, counting off: a plain counter.
 */
@Composable
fun SingleExecutingStepDynamicSimple(
    session: WorkoutSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    onSetComplete: (WorkoutSession) -> Unit,
    onSkip: (WorkoutSession) -> Unit,
    onAbort: (WorkoutSession) -> Unit,
    onRetry: () -> Unit
) {
    val currentSet = session.sets.getOrNull(currentSetIndex) ?: return

    val context = LocalContext.current
    // Tap counting starts at 0. "Simple" counts nothing and offers the target when the set is saved.
    val counted = remember { WorkoutPreferences(context).isRepCountEnabled() }
    var reps by remember(currentSetIndex) { mutableIntStateOf(if (counted) 0 else currentSet.targetValue) }

    val scope = rememberCoroutineScope()

    val notificationDetail = setLabel(currentSet.setNumber, session.totalSets, currentSet.side)
    val notificationSet = SpokenSet(currentSet.setNumber, session.totalSets, currentSet.side)
    ReportWorkoutProgress(currentSetIndex, reps) { _ ->
        repsProgress(session.exercise.name, notificationDetail, if (counted) reps else 0, currentSet.targetValue, false, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.size, set = notificationSet)
    }

    val counter = rememberCounter(reps, currentSet.targetValue, currentSetIndex) { reps = it }
    WorkoutStage(
        context = {
            WorkoutHeader(
                exerciseName = session.exercise.name,
                stones = stoneKinds(session.sets),
                stonesDescription = pluralStringResource(R.plurals.sets_recorded, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.count { it.isCompleted || it.isSkipped }),
                seed = session.exercise.id,
                note = session.exercise.description,
                setLabel = if (counted) setLabel(currentSet.setNumber, session.totalSets, currentSet.side) else null,
                detail = if (counted) setDetail(currentSet.targetValue, currentSet.previousValue, stringResource(R.string.unit_reps)) else null,
                setNumber = currentSet.setNumber,
                totalSets = session.totalSets,
                accent = WorkoutTone.work,
            )
        },
        hero = {
            if (counted) CountNumber(counter)
            else SimpleSetHero(currentSet.setNumber, session.totalSets, currentSet.side, currentSet.targetValue, currentSet.previousValue)
        },
        actions = {
            if (counted) CountButtons(counter)
            CompleteSetButton(
                soundPlayer = soundPlayer,
                text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                recordValue = reps,
                unit = stringResource(R.string.unit_reps),
                session = session,
                currentSet = currentSet,
                currentSetIndex = currentSetIndex,
                onPausedChange = {},
                onSetComplete = { done ->
                    // No timer announces this set, so saving it is where the finish is heard (below target, the button already did).
                    if (reps >= currentSet.targetValue) soundPlayer.playSetComplete()
                    if (isFlashEnabled) scope.launch { flashController.flashSetComplete() }
                    onSetComplete(done)
                },
            )
        },
    )
}

/**
 * Hold, manual: countdown and Done.
 */
@Composable
fun SingleExecutingStepIsometricManual(
    session: WorkoutSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isIntervalSoundEnabled: Boolean,
    intervalSeconds: Int,
    isNavigationOpen: Boolean = false,
    // Wait for a tap before the clock starts (Settings › Workouts).
    tapToStart: Boolean = false,
    onSetComplete: (WorkoutSession) -> Unit,
    onSkip: (WorkoutSession) -> Unit,
    onAbort: (WorkoutSession) -> Unit,
    onRetry: () -> Unit
) {
    val currentSet = session.sets.getOrNull(currentSetIndex) ?: return

    var isPaused by rememberPaused(currentSetIndex)

    // Pause while the overview is open.
    var started by remember(currentSetIndex) { mutableStateOf(!tapToStart) }
    // Until the tap the clock is held, so the dial, the notification and the sounds all wait.
    val effectivelyPaused = isPaused || isNavigationOpen || !started

    // Elapsed time comes from the monotonic clock (stops while paused, keeps fractions).
    var announcedSecond by remember(currentSetIndex) { mutableIntStateOf(0) }
    var hasPlayedCompletionBeep by remember(currentSetIndex) { mutableStateOf(false) }
    val holdBuzzer = rememberBuzzer()
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused, key = currentSetIndex) { sw ->
        val second = sw.elapsedSeconds
        if (second <= announcedSecond) return@rememberStepStopwatch
        // Beep at intervals before the target, when enabled.
        if (isIntervalSoundEnabled && intervalSeconds > 0) {
            val lastMultiple = second / intervalSeconds * intervalSeconds
            if (lastMultiple > announcedSecond && lastMultiple < currentSet.targetValue) {
                soundPlayer.playHoldTick()
                if (isFlashEnabled) {
                    launch { flashController.flashShort() }
                }
            }
        }
        announcedSecond = second
        if (second >= currentSet.targetValue && !hasPlayedCompletionBeep) {
            hasPlayedCompletionBeep = true
            // Two clicks, 80 ms apart: the hold has reached its target.
            holdBuzzer.play(HapticCue.HoldTarget)
            if (isFlashEnabled) {
                launch { flashController.flashSetComplete() }
            }
            soundPlayer.playSetComplete()
        }
    }
    val elapsedTime = stopwatch.elapsedSeconds

    val recordValue = elapsedTime
    // Past the target the ring stays full and turns to the done colour while the dial counts the extra time.
    val overtime = currentSet.targetValue > 0 && elapsedTime > currentSet.targetValue
    val progress = if (overtime) 1f else holdRingProgress(currentSet.targetValue, stopwatch.elapsedMillis)

    val activeColor = if (overtime) WorkoutTone.done else WorkoutTone.work


    val notificationDetail = setLabel(currentSet.setNumber, session.totalSets, currentSet.side)
    val notificationSet = SpokenSet(currentSet.setNumber, session.totalSets, currentSet.side)
    val holdReached = stopwatch.elapsedMillis >= currentSet.targetValue * 1_000L
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused, holdReached) { now ->
        holdProgress(now, session.exercise.name, notificationDetail, currentSet.targetValue, stopwatch.elapsedMillis, effectivelyPaused, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.size, set = notificationSet, started = started)
    }

    WorkoutStage(
        context = {
            WorkoutHeader(
                exerciseName = session.exercise.name,
                stones = stoneKinds(session.sets),
                stonesDescription = pluralStringResource(R.plurals.sets_recorded, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.count { it.isCompleted || it.isSkipped }),
                seed = session.exercise.id,
                note = session.exercise.description,
                setLabel = setLabel(currentSet.setNumber, session.totalSets, currentSet.side),
                detail = setDetail(currentSet.targetValue, currentSet.previousValue, stringResource(R.string.unit_seconds_short)),
                setNumber = currentSet.setNumber,
                totalSets = session.totalSets,
                accent = WorkoutTone.work,
            )
        },
        hero = {
            TimerDial(
                progress = progress,
                holdSeconds = currentSet.targetValue,
                value = holdDialValue(currentSet.targetValue, elapsedTime),
                accent = activeColor,
                paused = effectivelyPaused,
                onToggle = { if (started) isPaused = !isPaused else started = true },
                notStarted = !started,
                description = if (overtime) pluralStringResource(R.plurals.timer_dial_past_target, elapsedTime - currentSet.targetValue, elapsedTime - currentSet.targetValue) else holdDialValue(currentSet.targetValue, elapsedTime),
            )
        },
        actions = {
            // Done: pause and confirm the value (manual and auto alike).
            if (!started) {
                WorkoutPrimaryButton(text = stringResource(R.string.start_workout), icon = AppIcons.Play, onClick = { started = true; isPaused = false })
            } else {
                CompleteSetButton(
                    soundPlayer = soundPlayer,
                    text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                    recordValue = recordValue,
                    unit = stringResource(R.string.unit_seconds_short),
                    session = session,
                    currentSet = currentSet,
                    currentSetIndex = currentSetIndex,
                    onPausedChange = { isPaused = it },
                    onSetComplete = onSetComplete,
                )
            }
        },
    )
}

/**
 * Hold, auto: moves on at the target (with an early Done).
 */
@Composable
fun SingleExecutingStepIsometricAuto(
    session: WorkoutSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isIntervalSoundEnabled: Boolean,
    intervalSeconds: Int,
    isNavigationOpen: Boolean = false,
    // Wait for a tap before the clock starts (Settings › Workouts).
    tapToStart: Boolean = false,
    onSetComplete: (WorkoutSession) -> Unit,
    onSkip: (WorkoutSession) -> Unit,
    onAbort: (WorkoutSession) -> Unit,
    onRetry: () -> Unit
) {
    val currentSet = session.sets.getOrNull(currentSetIndex) ?: return

    var isPaused by rememberPaused(currentSetIndex)

    // Pause while the overview is open.
    var started by remember(currentSetIndex) { mutableStateOf(!tapToStart) }
    // Until the tap the clock is held, so the dial, the notification and the sounds all wait.
    val effectivelyPaused = isPaused || isNavigationOpen || !started

    // Elapsed time comes from the monotonic clock (stops while paused, keeps fractions).
    var announcedSecond by remember(currentSetIndex) { mutableIntStateOf(0) }
    var finished by remember(currentSetIndex) { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused, key = currentSetIndex) { sw ->
        if (finished) return@rememberStepStopwatch
        val second = sw.elapsedSeconds
        if (second <= announcedSecond) return@rememberStepStopwatch
        // Beep at intervals before the target, when enabled.
        if (isIntervalSoundEnabled && intervalSeconds > 0) {
            val lastMultiple = second / intervalSeconds * intervalSeconds
            if (lastMultiple > announcedSecond && lastMultiple < currentSet.targetValue) {
                soundPlayer.playHoldTick()
                if (isFlashEnabled) {
                    launch { flashController.flashShort() }
                }
            }
        }
        announcedSecond = second
        if (second >= currentSet.targetValue) {
            finished = true
            if (isFlashEnabled) {
                launch { flashController.flashSetComplete() }
            }
            soundPlayer.playSetComplete()
            currentSet.actualValue = currentSet.targetValue
            currentSet.isCompleted = true
            onSetComplete(session)
        }
    }
    val elapsedTime = stopwatch.elapsedSeconds.coerceAtMost(currentSet.targetValue)

    val recordValue = elapsedTime
    val remainingTime = (currentSet.targetValue - elapsedTime).coerceAtLeast(0)
    val progress = holdRingProgress(currentSet.targetValue, stopwatch.elapsedMillis)

    val activeColor = WorkoutTone.work


    val notificationDetail = setLabel(currentSet.setNumber, session.totalSets, currentSet.side)
    val notificationSet = SpokenSet(currentSet.setNumber, session.totalSets, currentSet.side)
    val holdReached = stopwatch.elapsedMillis >= currentSet.targetValue * 1_000L
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused, holdReached) { now ->
        holdProgress(now, session.exercise.name, notificationDetail, currentSet.targetValue, stopwatch.elapsedMillis, effectivelyPaused, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.size, set = notificationSet, started = started)
    }

    WorkoutStage(
        context = {
            WorkoutHeader(
                exerciseName = session.exercise.name,
                stones = stoneKinds(session.sets),
                stonesDescription = pluralStringResource(R.plurals.sets_recorded, session.sets.count { it.isCompleted || it.isSkipped }, session.sets.count { it.isCompleted || it.isSkipped }),
                seed = session.exercise.id,
                note = session.exercise.description,
                setLabel = setLabel(currentSet.setNumber, session.totalSets, currentSet.side),
                detail = setDetail(currentSet.targetValue, currentSet.previousValue, stringResource(R.string.unit_seconds_short)),
                setNumber = currentSet.setNumber,
                totalSets = session.totalSets,
                accent = WorkoutTone.work,
            )
        },
        hero = {
            TimerDial(
                progress = progress,
                holdSeconds = currentSet.targetValue,
                value = "$remainingTime",
                accent = activeColor,
                paused = effectivelyPaused,
                onToggle = { if (started) isPaused = !isPaused else started = true },
                notStarted = !started,
            )
        },
        actions = {
            // Done: pause and confirm the value (manual and auto alike).
            if (!started) {
                WorkoutPrimaryButton(text = stringResource(R.string.start_workout), icon = AppIcons.Play, onClick = { started = true; isPaused = false })
            } else {
                CompleteSetButton(
                    soundPlayer = soundPlayer,
                    text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                    recordValue = recordValue,
                    unit = stringResource(R.string.unit_seconds_short),
                    session = session,
                    currentSet = currentSet,
                    currentSetIndex = currentSetIndex,
                    onPausedChange = { isPaused = it },
                    onSetComplete = onSetComplete,
                )
            }
        },
    )
}

/**
 * The complete button of a set. It pauses the set and asks for the value to save, in manual and auto
 * mode alike; auto mode also completes the set by itself when the target is reached. Dismissing the
 * dialog resumes the set.
 */
@Composable
private fun CompleteSetButton(
    soundPlayer: SoundPlayer,
    text: String,
    recordValue: Int,
    unit: String,
    session: WorkoutSession,
    currentSet: WorkoutSet,
    currentSetIndex: Int,
    onPausedChange: (Boolean) -> Unit,
    onSetComplete: (WorkoutSession) -> Unit,
) {
    var showConfirm by remember(currentSetIndex) { mutableStateOf(false) }
    SetEntryEffect(showConfirm)
    if (!showConfirm) {
        WorkoutPrimaryButton(
            text = text,
            onClick = {
                onPausedChange(true)
                showConfirm = true
            },
        )
        return
    }
    // The value is entered in place, where the buttons were (docs/ux.md); the rest of the screen stays.
    RecordAdjustPanel(
        initialValue = recordValue,
        unit = unit,
        targetValue = currentSet.targetValue,
        weightTrackingEnabled = session.exercise.weightTrackingEnabled,
        distanceTrackingEnabled = session.exercise.distanceTrackingEnabled,
        assistanceTrackingEnabled = session.exercise.assistanceTrackingEnabled,
        initialWeightG = currentSet.weightG,
        initialDistanceCm = currentSet.distanceCm,
        initialAssistanceG = currentSet.assistanceG,
        initialWarmUp = currentSet.isWarmUp,
        onConfirm = { adjusted, weightG, distanceCm, assistanceG, warmUp ->
            currentSet.actualValue = adjusted
            currentSet.weightG = weightG
            currentSet.distanceCm = distanceCm
            currentSet.assistanceG = assistanceG
            currentSet.isWarmUp = warmUp
            currentSet.isCompleted = true
            // Reaching the target already played the finish sound; ending below it is heard here.
            if (recordValue < currentSet.targetValue) soundPlayer.playSetComplete()
            showConfirm = false
            onSetComplete(session)
        },
        onCancel = {
            showConfirm = false
            onPausedChange(false)
        },
    )
}
