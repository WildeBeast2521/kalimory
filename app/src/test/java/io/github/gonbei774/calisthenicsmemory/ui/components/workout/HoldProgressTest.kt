package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import io.github.gonbei774.calisthenicsmemory.workout.WorkoutPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HoldProgressTest {
    private fun hold(started: Boolean, paused: Boolean = false) =
        holdProgress(10_000L, "Plank", "Set 1 of 3", 30, 0, paused, 0, 3, started = started)

    @Test fun `a hold waiting for its tap reads as get ready with no timer`() {
        val progress = hold(started = false)
        assertEquals(WorkoutPhase.GET_READY, progress.phase)
        assertNull(progress.countdownEndsAtMillis)
        assertNull(progress.pausedRemainingMillis)
    }

    @Test fun `a started hold counts down as before`() {
        val progress = hold(started = true)
        assertEquals(WorkoutPhase.HOLD, progress.phase)
        assertEquals(40_000L, progress.countdownEndsAtMillis)
    }
}
