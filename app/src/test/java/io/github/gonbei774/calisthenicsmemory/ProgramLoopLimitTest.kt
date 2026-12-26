package io.github.gonbei774.calisthenicsmemory

import io.github.gonbei774.calisthenicsmemory.data.AfterSet
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoopLimit
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.endLoop
import io.github.gonbei774.calisthenicsmemory.data.shouldEndLoopAt
import io.github.gonbei774.calisthenicsmemory.data.afterSet
import io.github.gonbei774.calisthenicsmemory.data.canSkipAtLoopCutoff
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramLoopLimitTest {
    @Test
    fun savedLimitKeepsRemainingTimeWhenResumedLater() {
        val active = ProgramLoopLimit(minutes = 14).start(nowMillis = 1_000L)
        assertEquals(active, active.start(nowMillis = 60_000L))
        val saved = Json.decodeFromString<ProgramLoopLimit>(Json.encodeToString(active.pause(nowMillis = 61_000L)))
        assertEquals(780_000L, saved.timeLeft(nowMillis = 2_000_000L))
        val resumed = saved.start(nowMillis = 2_000_000L)
        assertEquals(1L, resumed.timeLeft(nowMillis = 2_779_999L))
        assertEquals(0L, resumed.timeLeft(nowMillis = 2_780_000L))
    }

    @Test
    fun cutoffWaitsForBothSidesOfASet() {
        val sets = listOf(
            ProgramWorkoutSet(0, 1, "Right", 8, isCompleted = true, intervalSeconds = 15, loopId = 1),
            ProgramWorkoutSet(0, 1, "Left", 8, intervalSeconds = 15, loopId = 1),
            ProgramWorkoutSet(1, 1, null, 8, intervalSeconds = 15, loopId = 1),
        )
        assertFalse(sets.shouldEndLoopAt(0, loopId = 1))
        assertTrue(sets.shouldEndLoopAt(1, loopId = 1))
        assertTrue(sets.canSkipAtLoopCutoff(0))
        assertFalse(sets.canSkipAtLoopCutoff(1))
        assertTrue(sets.canSkipAtLoopCutoff(2))
    }

    @Test
    fun manualSkipOfTheFirstSideStillAllowsTheSecondSide() {
        val sets = listOf(
            ProgramWorkoutSet(0, 1, "Right", 8, isSkipped = true, intervalSeconds = 15, loopId = 1),
            ProgramWorkoutSet(0, 1, "Left", 8, intervalSeconds = 15, loopId = 1),
        )
        assertFalse(sets.shouldEndLoopAt(0, loopId = 1))
        assertFalse(sets.canSkipAtLoopCutoff(1))
    }

    @Test
    fun finalRestRemainsWhenThereAreNoPendingSetsInTheLoop() {
        val sets = listOf(
            ProgramWorkoutSet(0, 1, null, 8, isCompleted = true, intervalSeconds = 15, loopId = 1),
            ProgramWorkoutSet(1, 1, null, 60, intervalSeconds = 0),
        )
        assertFalse(sets.shouldEndLoopAt(0, loopId = 1))
        assertEquals(AfterSet.Kind.REST, afterSet(sets, 0, false, 0).kind)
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
