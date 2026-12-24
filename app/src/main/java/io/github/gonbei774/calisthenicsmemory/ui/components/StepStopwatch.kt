package io.github.gonbei774.calisthenicsmemory.ui.components

import io.github.gonbei774.calisthenicsmemory.workout.MonotonicClock
import io.github.gonbei774.calisthenicsmemory.workout.StepKind
import io.github.gonbei774.calisthenicsmemory.workout.StepTimer
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutEvent
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutReducer
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutState
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutStep
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay

/**
 * Pause-exact elapsed time for one set or rest, kept by [WorkoutReducer] against a
 * [MonotonicClock]. Unlike a counter advanced after each delay(1000), it does not
 * drift and keeps partial seconds across pauses.
 */
@Stable
class StepStopwatch(private val clock: MonotonicClock, startPaused: Boolean = false) {
    private var state by mutableStateOf(
        WorkoutReducer.reduce(WorkoutState(listOf(WorkoutStep("step", StepKind.Stopwatch))), WorkoutEvent.Start(clock.nowMillis())).state
    )
    private var nowMillis by mutableLongStateOf(clock.nowMillis())

    init {
        if (startPaused) setPaused(true)
    }

    /** Elapsed time, excluding pauses, as of the last [tick] or pause change. */
    val elapsedMillis: Long get() = state.elapsedInStep(nowMillis)

    /** Whole seconds elapsed, as a count-up display shows them. */
    val elapsedSeconds: Int get() = (elapsedMillis / 1_000).toInt()

    val isPaused: Boolean get() = state.timer is StepTimer.Paused

    fun setPaused(paused: Boolean) {
        val now = clock.nowMillis()
        val event = if (paused) WorkoutEvent.Pause(now) else WorkoutEvent.Resume(now)
        // Pausing while paused, or resuming while running, is rejected and changes nothing.
        state = WorkoutReducer.reduce(state, event).state
        nowMillis = now
    }

    fun tick() {
        val now = clock.nowMillis()
        state = WorkoutReducer.reduce(state, WorkoutEvent.Tick(now)).state
        nowMillis = now
    }
}

/**
 * What a timed set's dial shows: the seconds left, "0" at the target and "+12" once the hold runs past it, so the
 * number tells how much longer it was held. A set with no target (0) just counts up.
 */
fun holdDialValue(targetSeconds: Int, elapsedSeconds: Int): String = when {
    targetSeconds <= 0 -> "$elapsedSeconds"
    elapsedSeconds > targetSeconds -> "+${elapsedSeconds - targetSeconds}"
    else -> "${targetSeconds - elapsedSeconds}"
}

/** Whole seconds a countdown shows for [remainingMillis]: 0.1 s left still shows 1. */
fun countdownSeconds(remainingMillis: Long): Int = ((remainingMillis.coerceAtLeast(0) + 999) / 1_000).toInt()

/**
 * A [StepStopwatch] that follows [paused] and refreshes every 100 ms while in the
 * composition. [onTick] runs in the ticking coroutine after every refresh, so sounds
 * and automatic completion keep working while the screen is off and nothing
 * recomposes. The stopwatch restarts when [key] changes or when the caller is
 * placed under a new `key(...)`.
 */
@Composable
fun rememberStepStopwatch(
    paused: Boolean,
    key: Any? = null,
    clock: MonotonicClock = MonotonicClock.SYSTEM,
    onTick: CoroutineScope.(StepStopwatch) -> Unit = {},
): StepStopwatch {
    val stopwatch = remember(key) { StepStopwatch(clock, startPaused = paused) }
    val currentOnTick by rememberUpdatedState(onTick)
    LaunchedEffect(stopwatch, paused) { stopwatch.setPaused(paused) }
    LaunchedEffect(stopwatch) {
        while (true) {
            stopwatch.tick()
            currentOnTick(stopwatch)
            delay(100L)
        }
    }
    return stopwatch
}

/** How much of a timed hold is left, 1 to 0, in milliseconds so the ring flows instead of stepping once a second. */
internal fun holdRingProgress(targetSeconds: Int, elapsedMillis: Long): Float =
    if (targetSeconds > 0) (1f - elapsedMillis / (targetSeconds * 1_000f)).coerceIn(0f, 1f) else 0f
