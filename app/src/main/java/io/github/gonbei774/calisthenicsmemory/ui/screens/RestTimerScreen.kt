package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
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

/**
 * A rest timer on its own, as the Quick Settings tile opens it: the person's usual rest between
 * sets counting down, with the same beeps, +10 s and Skip as a rest inside a workout. It records
 * nothing; the notification shows it while the app is in the background.
 */
@Composable
fun RestTimerScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { WorkoutPreferences(context) }
    val plannedSeconds = remember { preferences.getSetInterval() }
    val soundPlayer = remember { SoundPlayer(context) }
    val flashController = remember { FlashController(context) }
    val isFlashEnabled = remember { preferences.isFlashNotificationEnabled() }
    val cues = rememberCountdownHaptics()
    val scope = rememberCoroutineScope()
    val currentClose by rememberUpdatedState(onClose)

    DisposableEffect(Unit) {
        WorkoutTimerService.startService(context)
        onDispose {
            WorkoutTimerService.stopService(context)
            soundPlayer.release()
        }
    }
    // The notification's "Skip rest" ends this rest like the on-screen Skip.
    LaunchedEffect(Unit) { WorkoutCommands.skipRest.collect { currentClose() } }

    var isRunning by remember { mutableStateOf(true) }
    var extraMillis by remember { mutableLongStateOf(0L) }
    var lastShown by remember { mutableIntStateOf(plannedSeconds) }
    var finished by remember { mutableStateOf(false) }
    val stopwatch = rememberStepStopwatch(paused = !isRunning) { sw ->
        if (finished) return@rememberStepStopwatch
        val shown = countdownSeconds(plannedSeconds * 1_000L + extraMillis - sw.elapsedMillis)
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
    val remainingMillis = plannedSeconds * 1_000L + extraMillis - stopwatch.elapsedMillis
    val restLabel = stringResource(R.string.interval_rest_label)
    ReportWorkoutProgress(isRunning, extraMillis) { now ->
        countdownProgress(now, restLabel, "", WorkoutPhase.REST, remainingMillis, !isRunning, 0, 0, canSkipRest = true)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { CalmTopBar(title = stringResource(R.string.rest_timer_title), onBack = onClose, scrollBehavior = null) },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = Spacing.l, vertical = Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(Modifier.height(Spacing.s))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WorkoutStatus(restLabel, WorkoutTone.rest)
                Spacer(Modifier.height(Spacing.l))
                TimerDial(
                    progress = restDialProgress(plannedSeconds * 1_000L, remainingMillis),
                    value = "${countdownSeconds(remainingMillis)}",
                    accent = WorkoutTone.rest,
                    paused = !isRunning,
                    onToggle = { isRunning = !isRunning },
                )
            }
            RestToolbar(
                onMinus = {
                    extraMillis -= minOf(10_000L, remainingMillis.coerceAtLeast(0))
                    lastShown = countdownSeconds(plannedSeconds * 1_000L + extraMillis - stopwatch.elapsedMillis)
                },
                onPlus = {
                    extraMillis += 10_000L
                    lastShown = countdownSeconds(plannedSeconds * 1_000L + extraMillis - stopwatch.elapsedMillis)
                },
                onSkip = onClose,
            )
        }
    }
}
