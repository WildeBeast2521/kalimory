package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.components.holdRingProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.setDetail
import io.github.gonbei774.calisthenicsmemory.data.isSupersetSet
import io.github.gonbei774.calisthenicsmemory.data.setPosition
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.ReportWorkoutProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.holdProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.repsProgress
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.TimerDial
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutHeader
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.setLabel
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.holdDialValue
import io.github.gonbei774.calisthenicsmemory.data.reached
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RecordAdjustPanel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RepPaceRing
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.ui.components.rememberStepStopwatch
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.CountButtons
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.CountNumber
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.SetEntryEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.SimpleSetHero
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStage
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.doneLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberBuzzer
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberCounter
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberPaused
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec
import io.github.gonbei774.calisthenicsmemory.ui.design.component.stoneFill
import io.github.gonbei774.calisthenicsmemory.ui.design.haptics.HapticCue

// Manual rep sets: the same UI as auto, without moving on by itself.
@Composable
internal fun ProgramExecutingStepDynamicManual(
    session: ProgramExecutionSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isCountSoundEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    onSetComplete: (Int) -> Unit,
    onAbort: () -> Unit,
    onRetry: () -> Unit,
    onSkipSet: () -> Unit,
    onSkipExercise: () -> Unit,
    onOpenNavigation: () -> Unit = {}
) {
    val currentSet = session.sets[currentSetIndex]
    val (_, exercise) = session.exercises[currentSet.exerciseIndex]

    var isPaused by rememberPaused(currentSetIndex)

    // Pause while the overview is open.
    val effectivelyPaused = isPaused || isNavigationOpen

    // Seconds per rep: the exercise's own, else 5.
    val repDuration = (exercise.repDuration ?: 5).coerceAtLeast(1)

    // Elapsed time comes from the monotonic clock (stops while paused, keeps fractions).
    var announcedCount by remember(currentSetIndex) { mutableIntStateOf(0) }
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused) { sw ->
        val count = sw.elapsedSeconds / repDuration
        if (count > announcedCount) {
            val reachedTarget = announcedCount < currentSet.targetValue && reached(count, currentSet.targetValue)
            announcedCount = count
            if (reachedTarget) {
                // Target reached sound, once.
                if (isFlashEnabled) {
                    launch { flashController.flashSetComplete() }
                }
                soundPlayer.playSetComplete()
            } else if (isCountSoundEnabled) {
                // Short beep on the other reps, when enabled.
                soundPlayer.playRep()
                if (isFlashEnabled) {
                    launch { flashController.flashShort() }
                }
            }
        }
    }
    val elapsedTime = stopwatch.elapsedSeconds
    val currentCount = elapsedTime / repDuration

    // Reps to record (auto count).
    val recordValue = currentCount

    // Time within the rep, counting up.
    val repTimeElapsed = elapsedTime % repDuration

    val isTimerComplete = reached(currentCount, currentSet.targetValue)


    val notificationDetail = programSetDetail(session, currentSetIndex)
    val notificationSet = programSpokenSet(session, currentSetIndex)
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused, recordValue) { _ ->
        repsProgress(exercise.name, notificationDetail, recordValue, currentSet.targetValue, effectivelyPaused, session.setsDone(), session.sets.size, set = notificationSet)
    }

    WorkoutStage(
        context = {
            ProgramSetHeader(session, exercise.name, currentSetIndex, exercise.description)
        },
        hero = {
            RepPaceRing(repDuration, repTimeElapsed, effectivelyPaused, recordValue, isTimerComplete) { isPaused = !isPaused }
        },
        actions = {
            // Done: pause and confirm the value (manual and auto alike).
            ProgramCompleteSetButton(
                soundPlayer = soundPlayer,
                text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                recordValue = recordValue,
                unit = stringResource(R.string.unit_reps),
                currentSet = currentSet,
                exercise = exercise,
                currentSetIndex = currentSetIndex,
                onPausedChange = { isPaused = it },
                onSetComplete = onSetComplete,
            )

        },
    )
}

// Manual hold: a countdown, finished by hand.
@Composable
internal fun ProgramExecutingStepIsometricManual(
    session: ProgramExecutionSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isIntervalSoundEnabled: Boolean,
    intervalSeconds: Int,
    isNavigationOpen: Boolean = false,
    // Wait for a tap before the clock starts (Settings › Workouts).
    tapToStart: Boolean = false,
    onSetComplete: (Int) -> Unit,
    onAbort: () -> Unit,
    onRetry: () -> Unit,
    onSkipSet: () -> Unit,
    onSkipExercise: () -> Unit,
    onOpenNavigation: () -> Unit = {}
) {
    val currentSet = session.sets[currentSetIndex]
    val (_, exercise) = session.exercises[currentSet.exerciseIndex]

    var isPaused by rememberPaused(currentSetIndex)

    // Pause while the overview is open.
    var started by remember(currentSetIndex) { mutableStateOf(!tapToStart) }
    // Until the tap the clock is held, so the dial, the notification and the sounds all wait.
    val effectivelyPaused = isPaused || isNavigationOpen || !started

    // Elapsed time comes from the monotonic clock (stops while paused, keeps fractions).
    var announcedSecond by remember(currentSetIndex) { mutableIntStateOf(0) }
    // Beep only once at the target.
    var hasPlayedCompletionBeep by remember(currentSetIndex) { mutableStateOf(false) }
    val holdBuzzer = rememberBuzzer()
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused) { sw ->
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
        // End alarm at the target, once.
        if (reached(second, currentSet.targetValue) && !hasPlayedCompletionBeep) {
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

    // The value to record (elapsed time).
    val recordValue = elapsedTime

    // Progress, 0 to 1.
    // Past the target the ring stays full and turns to the done colour while the dial counts the extra time.
    val overtime = currentSet.targetValue > 0 && elapsedTime > currentSet.targetValue
    val progress = if (overtime) {
        1f
    } else holdRingProgress(currentSet.targetValue, stopwatch.elapsedMillis)


    // Colour: grey paused, green done, orange running.
    val activeColor = if (overtime) WorkoutTone.done else WorkoutTone.work



    val notificationDetail = programSetDetail(session, currentSetIndex)
    val notificationSet = programSpokenSet(session, currentSetIndex)
    val holdReached = currentSet.targetValue > 0 && stopwatch.elapsedMillis >= currentSet.targetValue * 1_000L
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused, holdReached) { now ->
        holdProgress(now, exercise.name, notificationDetail, currentSet.targetValue, stopwatch.elapsedMillis, effectivelyPaused, session.setsDone(), session.sets.size, set = notificationSet, started = started)
    }

    WorkoutStage(
        context = {
            ProgramSetHeader(session, exercise.name, currentSetIndex, exercise.description)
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
                ProgramCompleteSetButton(
                    soundPlayer = soundPlayer,
                    text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                    recordValue = recordValue,
                    unit = stringResource(R.string.unit_seconds_short),
                    currentSet = currentSet,
                    exercise = exercise,
                    currentSetIndex = currentSetIndex,
                    onPausedChange = { isPaused = it },
                    onSetComplete = onSetComplete,
                )
            }

        },
    )
}

// Auto hold: a countdown that moves on by itself.
@Composable
internal fun ProgramExecutingStepIsometricAuto(
    session: ProgramExecutionSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isIntervalSoundEnabled: Boolean,
    intervalSeconds: Int,
    isNavigationOpen: Boolean = false,
    // Wait for a tap before the clock starts (Settings › Workouts).
    tapToStart: Boolean = false,
    onSetComplete: (Int) -> Unit,
    onAbort: () -> Unit,
    onRetry: () -> Unit,
    onSkipSet: () -> Unit,
    onSkipExercise: () -> Unit,
    onOpenNavigation: () -> Unit = {}
) {
    val currentSet = session.sets[currentSetIndex]
    val (_, exercise) = session.exercises[currentSet.exerciseIndex]

    var isPaused by rememberPaused(currentSetIndex)

    // Pause while the overview is open.
    var started by remember(currentSetIndex) { mutableStateOf(!tapToStart) }
    // Until the tap the clock is held, so the dial, the notification and the sounds all wait.
    val effectivelyPaused = isPaused || isNavigationOpen || !started

    // Elapsed time comes from the monotonic clock (stops while paused, keeps fractions).
    var announcedSecond by remember(currentSetIndex) { mutableIntStateOf(0) }
    var finished by remember(currentSetIndex) { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused) { sw ->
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
        // End alarm and move on at the target.
        if (second >= currentSet.targetValue) {
            finished = true
            if (isFlashEnabled) {
                launch { flashController.flashSetComplete() }
            }
            soundPlayer.playSetComplete()
            onSetComplete(currentSet.targetValue)
        }
    }
    // Stop at the target; never count past it.
    val elapsedTime = stopwatch.elapsedSeconds.coerceAtMost(currentSet.targetValue)

    // The value to record (elapsed time).
    val recordValue = elapsedTime

    // Time left, for the countdown.
    val remainingTime = (currentSet.targetValue - elapsedTime).coerceAtLeast(0)

    // Progress, 0 to 1.
    val progress = holdRingProgress(currentSet.targetValue, stopwatch.elapsedMillis)

    // Colour: grey paused, orange running.
    val activeColor = WorkoutTone.work


    val notificationDetail = programSetDetail(session, currentSetIndex)
    val notificationSet = programSpokenSet(session, currentSetIndex)
    val holdReached = stopwatch.elapsedMillis >= currentSet.targetValue * 1_000L
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused, holdReached) { now ->
        holdProgress(now, exercise.name, notificationDetail, currentSet.targetValue, stopwatch.elapsedMillis, effectivelyPaused, session.setsDone(), session.sets.size, set = notificationSet, started = started)
    }

    WorkoutStage(
        context = {
            ProgramSetHeader(session, exercise.name, currentSetIndex, exercise.description)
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
                ProgramCompleteSetButton(
                    soundPlayer = soundPlayer,
                    text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                    recordValue = recordValue,
                    unit = stringResource(R.string.unit_seconds_short),
                    currentSet = currentSet,
                    exercise = exercise,
                    currentSetIndex = currentSetIndex,
                    onPausedChange = { isPaused = it },
                    onSetComplete = onSetComplete,
                )
            }

        },
    )
}

// Auto rep sets: counted by the timer, same UI.
@Composable
internal fun ProgramExecutingStepDynamicAuto(
    session: ProgramExecutionSession,
    currentSetIndex: Int,
    soundPlayer: SoundPlayer,
    flashController: FlashController,
    isFlashEnabled: Boolean,
    isCountSoundEnabled: Boolean,
    isNavigationOpen: Boolean = false,
    onSetComplete: (Int) -> Unit,
    onAbort: () -> Unit,
    onRetry: () -> Unit,
    onSkipSet: () -> Unit,
    onSkipExercise: () -> Unit,
    onOpenNavigation: () -> Unit = {}
) {
    val currentSet = session.sets[currentSetIndex]
    val (_, exercise) = session.exercises[currentSet.exerciseIndex]

    var isPaused by rememberPaused(currentSetIndex)

    // Pause while the overview is open.
    val effectivelyPaused = isPaused || isNavigationOpen

    // Seconds per rep: the exercise's own, else 5.
    val repDuration = (exercise.repDuration ?: 5).coerceAtLeast(1)

    // Elapsed time comes from the monotonic clock (stops while paused, keeps fractions).
    var announcedCount by remember(currentSetIndex) { mutableIntStateOf(0) }
    var finished by remember(currentSetIndex) { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = effectivelyPaused) { sw ->
        if (finished) return@rememberStepStopwatch
        val count = sw.elapsedSeconds / repDuration
        if (count > announcedCount) {
            announcedCount = count
            // Move on at the target.
            if (count >= currentSet.targetValue) {
                finished = true
                if (isFlashEnabled) {
                    launch { flashController.flashSetComplete() }
                }
                soundPlayer.playSetComplete()
                onSetComplete(maxOf(currentSet.targetValue, 1))
            } else if (isCountSoundEnabled) {
                // Short beep on the other reps, when enabled.
                soundPlayer.playRep()
                if (isFlashEnabled) {
                    launch { flashController.flashShort() }
                }
            }
        }
    }
    val elapsedTime = stopwatch.elapsedSeconds
    val currentCount = elapsedTime / repDuration

    // Reps to record (auto count).
    val recordValue = currentCount

    // Time within the rep, counting up.
    val repTimeElapsed = elapsedTime % repDuration

    val isTimerComplete = currentCount >= currentSet.targetValue


    val notificationDetail = programSetDetail(session, currentSetIndex)
    val notificationSet = programSpokenSet(session, currentSetIndex)
    ReportWorkoutProgress(currentSetIndex, effectivelyPaused, recordValue) { _ ->
        repsProgress(exercise.name, notificationDetail, recordValue, currentSet.targetValue, effectivelyPaused, session.setsDone(), session.sets.size, set = notificationSet)
    }

    WorkoutStage(
        context = {
            ProgramSetHeader(session, exercise.name, currentSetIndex, exercise.description)
        },
        hero = {
            RepPaceRing(repDuration, repTimeElapsed, effectivelyPaused, recordValue, isTimerComplete) { isPaused = !isPaused }
        },
        actions = {
            // Done: pause and confirm the value (manual and auto alike).
            ProgramCompleteSetButton(
                soundPlayer = soundPlayer,
                text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                recordValue = recordValue,
                unit = stringResource(R.string.unit_reps),
                currentSet = currentSet,
                exercise = exercise,
                currentSetIndex = currentSetIndex,
                onPausedChange = { isPaused = it },
                onSetComplete = onSetComplete,
            )

        },
    )
}

// Rep sets without counting: a plain counter, no timer.
@Composable
internal fun ProgramExecutingStepDynamicSimple(
    session: ProgramExecutionSession,
    currentSetIndex: Int,
    // Plays the finish cue on Complete: no timer announces a counted set. Null in previews and tests.
    soundPlayer: SoundPlayer? = null,
    onSetComplete: (Int) -> Unit,
    onAbort: () -> Unit,
    onRetry: () -> Unit,
    onSkipSet: () -> Unit,
    onSkipExercise: () -> Unit,
    onOpenNavigation: () -> Unit = {}
) {
    val currentSet = session.sets[currentSetIndex]
    val (_, exercise) = session.exercises[currentSet.exerciseIndex]

    val context = androidx.compose.ui.platform.LocalContext.current
    // Tap counting starts at 0. "Simple" counts nothing and offers the target when the set is saved.
    val counted = remember { WorkoutPreferences(context).isRepCountEnabled() }
    var repsCount by remember(currentSetIndex) { mutableIntStateOf(if (counted) 0 else currentSet.targetValue) }

    val notificationDetail = programSetDetail(session, currentSetIndex)
    val notificationSet = programSpokenSet(session, currentSetIndex)
    ReportWorkoutProgress(currentSetIndex, repsCount) { _ ->
        repsProgress(exercise.name, notificationDetail, if (counted) repsCount else 0, currentSet.targetValue, false, session.setsDone(), session.sets.size, set = notificationSet)
    }

    val counter = rememberCounter(repsCount, currentSet.targetValue, currentSetIndex) { repsCount = it }
    WorkoutStage(
        context = {
            ProgramSetHeader(session, exercise.name, currentSetIndex, exercise.description, showTarget = counted, showSet = counted)
        },
        hero = {
            if (counted) CountNumber(counter)
            else {
                val (setNumber, totalSets) = session.sets.setPosition(currentSet)
                SimpleSetHero(setNumber, totalSets, currentSet.side, currentSet.targetValue, currentSet.previousValue)
            }
        },
        actions = {
            if (counted) CountButtons(counter)
            WorkoutPrimaryButton(
                text = doneLabel(session.sets.drop(currentSetIndex + 1).none { !it.isCompleted && !it.isSkipped }),
                onClick = {
                    soundPlayer?.playSetComplete()
                    onSetComplete(repsCount)
                },
            )

        },
    )
}

/** The stones of a program's sets, for the header's cairn and the review's. */
internal fun programStones(sets: List<ProgramWorkoutSet>): List<StoneSpec> = sets.map {
    val kind = when {
        it.isSkipped && !it.isCompleted -> StoneKind.Skipped
        it.isWarmUp -> StoneKind.WarmUp
        it.isPersonalBest -> StoneKind.PersonalBest
        else -> StoneKind.Work
    }
    StoneSpec(0, kind, stoneFill(it.actualValue, it.targetValue))
}

/**
 * The shared workout header for a program set: the exercise, "Set 2/6" within that exercise
 * (and round, for loops), with one segment per set of the exercise.
 */
@Composable
internal fun ProgramSetHeader(session: ProgramExecutionSession, exerciseName: String, currentSetIndex: Int, note: String? = null, showTarget: Boolean = true, label: String? = null, showSet: Boolean = true) {
    val currentSet = session.sets[currentSetIndex]
    val (setNumber, totalSets) = session.sets.setPosition(currentSet)
    val done = session.sets.filter { it.exerciseIndex == currentSet.exerciseIndex && (it.isCompleted || it.isSkipped) }
    WorkoutHeader(
        stones = programStones(done),
        stonesDescription = androidx.compose.ui.res.pluralStringResource(R.plurals.sets_recorded, done.size, done.size),
        seed = session.exercises[currentSet.exerciseIndex].second.id,
        exerciseName = exerciseName,
        setLabel = if (showSet) label ?: setLabel(setNumber, totalSets, currentSet.side) else null,
        detail = if (!showTarget) null else setDetail(currentSet.targetValue, currentSet.previousValue, stringResource(if (session.exercises[currentSet.exerciseIndex].second.type == "Isometric") R.string.unit_seconds_short else R.string.unit_reps)),
        setNumber = setNumber,
        totalSets = totalSets,
        accent = WorkoutTone.work,
        note = note,
        caption = if (currentSet.loopId != null && currentSet.totalRounds > 1 && !session.sets.isSupersetSet(currentSet)) {
            stringResource(R.string.loop_round_current, currentSet.roundNumber, currentSet.totalRounds)
        } else null,
    )
}

/**
 * The complete button of a program set. It pauses the set and asks for the value to save, in manual
 * and auto mode alike; auto mode also completes the set by itself when the target is reached.
 * Dismissing the dialog resumes the set.
 */
@Composable
private fun ProgramCompleteSetButton(
    soundPlayer: SoundPlayer,
    text: String,
    recordValue: Int,
    unit: String,
    currentSet: ProgramWorkoutSet,
    exercise: Exercise,
    currentSetIndex: Int,
    onPausedChange: (Boolean) -> Unit,
    onSetComplete: (Int) -> Unit,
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
    RecordAdjustPanel(
        initialValue = recordValue,
        unit = unit,
        targetValue = currentSet.targetValue,
        weightTrackingEnabled = exercise.weightTrackingEnabled,
        distanceTrackingEnabled = exercise.distanceTrackingEnabled,
        assistanceTrackingEnabled = exercise.assistanceTrackingEnabled,
        initialWeightG = currentSet.weightG,
        initialDistanceCm = currentSet.distanceCm,
        initialAssistanceG = currentSet.assistanceG,
        previousWeightG = currentSet.previousWeightG,
        previousDistanceCm = currentSet.previousDistanceCm,
        previousAssistanceG = currentSet.previousAssistanceG,
        allowWarmUp = false,
        onConfirm = { adjusted, weightG, distanceCm, assistanceG, _ ->
            // Reaching the target already played the finish sound; ending below it is heard here.
            if (!reached(recordValue, currentSet.targetValue)) soundPlayer.playSetComplete()
            currentSet.weightG = weightG
            currentSet.distanceCm = distanceCm
            currentSet.assistanceG = assistanceG
            showConfirm = false
            onSetComplete(adjusted)
        },
        onCancel = {
            showConfirm = false
            onPausedChange(false)
        },
    )
}
