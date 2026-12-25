package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.service.WorkoutCommands
import io.github.gonbei774.calisthenicsmemory.service.WorkoutTimerService
import io.github.gonbei774.calisthenicsmemory.ui.components.countdownSeconds
import io.github.gonbei774.calisthenicsmemory.ui.components.rememberStepStopwatch
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.ReportWorkoutProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.RestToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.TimerDial
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStatus
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.countdownProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberCountdownHaptics
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutPhase
import io.github.gonbei774.calisthenicsmemory.workout.restDialProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhaseEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStage
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.formatClock
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.formatCountdown
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.rememberRunning
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepper
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StepperSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.WorkoutButtonTone
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

/**
 * A rest timer on its own, as the Quick Settings tile opens it: the person's usual rest between
 * sets counting down, with the same beeps, +10 s and Skip as a rest inside a workout. It records
 * nothing; the notification shows it while the app is in the background.
 */
@Composable
fun RestTimerScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { WorkoutPreferences(context) }
    // The length is chosen first: the usual rest is already selected, and one tap starts it.
    var seconds by rememberSaveable { mutableStateOf<Int?>(null) }
    val chosen = seconds
    if (chosen == null) {
        RestDurationChooser(initial = preferences.getSetInterval().coerceIn(5, 600), onClose = onClose, onStart = { seconds = it })
    } else {
        RestTimerRunning(chosen, onClose)
    }
}

@Composable
private fun RestDurationChooser(initial: Int, onClose: () -> Unit, onStart: (Int) -> Unit) {
    var length by rememberSaveable { mutableIntStateOf(initial) }
    val presets = remember { listOf(30, 60, 90, 120, 180) }
    WorkoutPhaseEffect(io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhase.Rest)
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { KalTopBar(title = stringResource(R.string.rest_timer_title), onBack = onClose) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            WorkoutStage(
                context = {},
                hero = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
                        WorkoutStatus(stringResource(R.string.interval_rest_label), WorkoutTone.rest)
                        val labels = presets.map { formatClock(it) }
                        val chosenIndex = presets.indexOf(length)
                        if (isLargeFontScale()) {
                            // At large text five choices do not fit in a row: two rows keep every label whole.
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                KalConnectedChoice(labels.take(3), chosenIndex.takeIf { it in 0..2 } ?: -1, { length = presets[it] })
                                KalConnectedChoice(labels.drop(3), (chosenIndex - 3).takeIf { it >= 0 } ?: -1, { length = presets[it + 3] })
                            }
                        } else {
                            KalConnectedChoice(labels, chosenIndex, { length = presets[it] })
                        }
                        KalStepper(
                            value = length,
                            onValueChange = { length = it },
                            range = 5..600,
                            valueText = formatClock(length),
                            unit = "",
                            decreaseLabel = stringResource(R.string.nav_step_decrement),
                            increaseLabel = stringResource(R.string.nav_step_increment),
                            step = 5,
                            size = StepperSize.Workout,
                            label = stringResource(R.string.rest_timer_title),
                        )
                    }
                },
                actions = {
                    WorkoutPrimaryButton(
                        text = stringResource(R.string.start_workout),
                        onClick = { onStart(length) },
                        tone = WorkoutButtonTone.Rest,
                        icon = AppIcons.Play,
                    )
                },
            )
        }
    }
}

@Composable
private fun RestTimerRunning(plannedSeconds: Int, onClose: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { WorkoutPreferences(context) }
    val soundPlayer = remember { SoundPlayer(context) }
    val flashController = remember { FlashController(context) }
    val isFlashEnabled = remember { preferences.isFlashNotificationEnabled() }
    val cues = rememberCountdownHaptics()
    val scope = rememberCoroutineScope()
    val currentClose by rememberUpdatedState(onClose)

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = preferences.isKeepScreenOnEnabled()
        WorkoutTimerService.startService(context)
        onDispose {
            view.keepScreenOn = false
            flashController.turnOff()
            WorkoutTimerService.stopService(context)
            soundPlayer.release()
        }
    }
    // The notification's "Skip rest" ends this rest like the on-screen Skip.
    LaunchedEffect(Unit) { WorkoutCommands.skipRest.collect { currentClose() } }

    var isRunning by rememberRunning()
    var extraMillis by rememberSaveable { mutableLongStateOf(0L) }
    var lastShown by rememberSaveable { mutableIntStateOf(plannedSeconds) }
    // The stopwatch starts anew when Android recreates the screen, so the rest goes on from the second last shown.
    val startMillis = remember { lastShown * 1_000L - extraMillis }
    var finished by remember { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = !isRunning) { sw ->
        if (finished) return@rememberStepStopwatch
        val shown = countdownSeconds(startMillis + extraMillis - sw.elapsedMillis)
        if (shown < lastShown) {
            lastShown = shown
            if (shown in 1..3) {
                soundPlayer.playCountdown()
                cues.tick()
                if (isFlashEnabled) scope.launch { flashController.flashShort() }
            }
        }
        if (shown <= 0 && !sw.isPaused) {
            finished = true
            soundPlayer.playStartCue()
            cues.go()
            if (isFlashEnabled) scope.launch { flashController.flashComplete() }
            scope.launch {
                delay(300L)
                currentClose()
            }
        }
    }
    val remainingMillis = startMillis + extraMillis - stopwatch.elapsedMillis
    val restLabel = stringResource(R.string.interval_rest_label)
    ReportWorkoutProgress(isRunning, extraMillis) { now ->
        countdownProgress(now, restLabel, "", WorkoutPhase.REST, remainingMillis, !isRunning, 0, 0, canSkipRest = true)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { KalTopBar(title = stringResource(R.string.rest_timer_title), onBack = onClose) },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            val breathing = remember { preferences.isBreathingGuideEnabled() }
            WorkoutStage(
                context = {},
                hero = {
                    val left = countdownSeconds(remainingMillis)
                    TimerDial(
                        progress = restDialProgress(plannedSeconds * 1_000L, remainingMillis),
                        value = formatCountdown(left),
                        description = androidx.compose.ui.res.pluralStringResource(R.plurals.spoken_seconds, left, left),
                        accent = WorkoutTone.rest,
                        paused = !isRunning,
                        onToggle = { isRunning = !isRunning },
                        phaseLabel = restLabel,
                        targetLabel = stringResource(R.string.workout_of_target, formatClock(plannedSeconds + (extraMillis / 1000).toInt())),
                        ready = left in 1..10,
                        breathing = breathing,
                    )
                },
                actions = {
                    RestToolbar(
                        onMinus = {
                            extraMillis -= minOf(15_000L, remainingMillis.coerceAtLeast(0))
                            lastShown = countdownSeconds(startMillis + extraMillis - stopwatch.elapsedMillis)
                        },
                        onPlus = {
                            extraMillis += 15_000L
                            lastShown = countdownSeconds(startMillis + extraMillis - stopwatch.elapsedMillis)
                        },
                        onSkip = onClose,
                    )
                },
            )
        }
    }
}
