package io.github.gonbei774.calisthenicsmemory.workout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A step is spoken once, when it starts, and never while paused. */
class SpokenCueTest {
    private val now = 1_000_000L

    private fun reps(set: SpokenSet?, done: Int = 0, title: String = "Push-up", paused: Boolean = false, stepsDone: Int = 0) =
        WorkoutProgress(title, "x", WorkoutPhase.REPS, repsDone = done, repsTarget = 10, paused = paused, stepsDone = stepsDone, stepsTotal = 6, set = set)

    private fun rest(seconds: Int, stepsDone: Int = 1, paused: Boolean = false) =
        WorkoutProgress("Push-up", "x", WorkoutPhase.REST, countdownEndsAtMillis = now + seconds * 1000L, paused = paused, stepsDone = stepsDone, stepsTotal = 6)

    private fun ready(set: SpokenSet? = null) =
        WorkoutProgress("Push-up", "x", WorkoutPhase.GET_READY, countdownEndsAtMillis = now + 4000, stepsTotal = 6, set = set)

    private val second = SpokenSet(2, 3, null)

    @Test fun `a set is announced after getting ready`() =
        assertEquals(SpokenCue.Set(second), selectSpokenCue(ready(), reps(second), now))

    @Test fun `counting reps does not repeat the set`() =
        assertNull(selectSpokenCue(reps(second, 1), reps(second, 2), now))

    @Test fun `a set after a rest is announced, also when it is the same set again`() {
        assertEquals(SpokenCue.Set(second), selectSpokenCue(rest(45), reps(second), now))
        assertEquals(SpokenCue.Set(SpokenSet(3, 3, null)), selectSpokenCue(reps(second, 10), reps(SpokenSet(3, 3, null)), now))
    }

    @Test fun `the other side of a one-sided set is a new set`() =
        assertEquals(
            SpokenCue.Set(SpokenSet(1, 3, "Left")),
            selectSpokenCue(reps(SpokenSet(1, 3, "Right")), reps(SpokenSet(1, 3, "Left")), now),
        )

    @Test fun `two exercises of a superset with the same set number are told apart by name`() =
        assertEquals(
            SpokenCue.Set(SpokenSet(1, 3, null)),
            selectSpokenCue(reps(SpokenSet(1, 3, null), title = "Push-up"), reps(SpokenSet(1, 3, null), title = "Row"), now),
        )

    @Test fun `a step with no set says nothing`() = assertNull(selectSpokenCue(ready(), reps(null), now))

    @Test fun `a rest is announced with its time and not again when time is added`() {
        assertEquals(SpokenCue.Rest(45), selectSpokenCue(reps(second, 10), rest(45), now))
        assertNull(selectSpokenCue(rest(45), rest(55), now))
    }

    @Test fun `two rests in a row are each announced`() =
        assertEquals(SpokenCue.Rest(60), selectSpokenCue(rest(45, stepsDone = 1), rest(60, stepsDone = 2), now))

    @Test fun `nothing is said while paused or resumed into the same step`() {
        assertNull(selectSpokenCue(reps(second, 3), reps(second, 3, paused = true), now))
        assertNull(selectSpokenCue(reps(second, 3, paused = true), reps(second, 3), now))
        assertNull(selectSpokenCue(rest(45), rest(30, paused = true), now))
    }

    @Test fun `a rest with no time left says nothing`() =
        assertNull(selectSpokenCue(reps(second, 10), rest(0), now))

    @Test fun `interval work is announced when each work step starts`() {
        fun work(step: Int) = WorkoutProgress("Intervals", "x", WorkoutPhase.WORK, countdownEndsAtMillis = now + 30_000, stepsDone = step, stepsTotal = 8)
        assertEquals(SpokenCue.Work(30), selectSpokenCue(null, work(0), now))
        assertNull(selectSpokenCue(work(0), work(0), now))
        assertEquals(SpokenCue.Work(30), selectSpokenCue(rest(10), work(2), now))
    }

    @Test fun `the first publish of a running set is announced`() =
        assertEquals(SpokenCue.Set(second), selectSpokenCue(null, reps(second), now))
}
