package io.github.gonbei774.calisthenicsmemory.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutPhase
import io.github.gonbei774.calisthenicsmemory.workout.WorkoutProgress
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The lock screen offers "Skip rest" only on a rest the screen can end. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutNotificationActionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val open = PendingIntent.getActivity(context, 0, Intent(), PendingIntent.FLAG_IMMUTABLE)

    private fun actions(progress: WorkoutProgress) =
        buildWorkoutNotification(context, "test", open, progress).actions?.size ?: 0

    private fun rest(canSkip: Boolean, paused: Boolean = false) = WorkoutProgress(
        title = "Push-up", detail = "Set 2 of 3", phase = WorkoutPhase.REST,
        countdownEndsAtMillis = if (paused) null else 60_000L, pausedRemainingMillis = if (paused) 30_000L else null,
        paused = paused, stepsDone = 1, stepsTotal = 3, canSkipRest = canSkip,
    )

    @Test fun `a skippable rest has the Skip rest button`() = assertEquals(1, actions(rest(canSkip = true)))

    @Test fun `a rest the screen cannot end has none`() = assertEquals(0, actions(rest(canSkip = false)))

    @Test fun `a paused rest has none`() = assertEquals(0, actions(rest(canSkip = true, paused = true)))

    @Test fun `work has none`() = assertEquals(
        0,
        actions(WorkoutProgress(title = "Push-up", detail = "Set 2", phase = WorkoutPhase.WORK, countdownEndsAtMillis = 30_000L, canSkipRest = true)),
    )
}
