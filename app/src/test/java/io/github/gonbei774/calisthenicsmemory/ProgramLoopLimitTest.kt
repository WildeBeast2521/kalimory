package io.github.gonbei774.calisthenicsmemory

import io.github.gonbei774.calisthenicsmemory.data.AfterSet
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoopLimit
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.endLoop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramLoopLimitTest {
    @Test
    fun countdownStartsOnceAndExpiresAtTheDeadline() {
        val unstarted = ProgramLoopLimit(minutes = 14)
        assertFalse(unstarted.hasExpired(Long.MAX_VALUE))
        val active = unstarted.start(nowMillis = 1_000L)
        assertEquals(active, active.start(nowMillis = 60_000L))
        assertFalse(active.hasExpired(nowMillis = 840_999L))
        assertTrue(active.hasExpired(nowMillis = 841_000L))
    }

    @Test
    fun endingLoopPreservesCompletedSetsAndMovesToCooldownWithoutRest() {
        val sets = mutableListOf(
            ProgramWorkoutSet(0, 1, null, 60, actualValue = 60, isCompleted = true, intervalSeconds = 0),
            ProgramWorkoutSet(1, 1, null, 12, actualValue = 13, isCompleted = true, intervalSeconds = 20, loopId = 1),
            ProgramWorkoutSet(2, 1, null, 8, intervalSeconds = 15, loopId = 1, loopRestAfterSeconds = 45),
            ProgramWorkoutSet(3, 1, null, 60, intervalSeconds = 0),
        )

        val next = sets.endLoop(loopId = 1, countdown = 0)

        assertEquals(AfterSet(AfterSet.Kind.RUN, 3, redoMode = false), next)
        assertEquals(13, sets[1].actualValue)
        assertTrue(sets[2].isSkipped)
        assertFalse(sets[3].isSkipped)
    }
}
