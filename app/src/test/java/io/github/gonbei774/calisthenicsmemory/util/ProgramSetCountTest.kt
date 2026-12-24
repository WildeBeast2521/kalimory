package io.github.gonbei774.calisthenicsmemory.util

import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProgramSetCountTest {
    private val exercise = ProgramExercise(id = 1, programId = 1, exerciseId = 1, sortOrder = 0, sets = 1, targetValue = 10, intervalSeconds = 30)

    private fun set(side: String?, weight: Int) =
        ProgramWorkoutSet(exerciseIndex = 0, setNumber = 1, side = side, targetValue = 8, intervalSeconds = 30, weightG = weight)

    @Test fun `changing the set count keeps each side's own load, and a new set takes its side's`() {
        val sets = listOf(set("Right", 5_000), set("Left", 3_000)).withSetCount(0, 2, exercise, unilateral = true)!!
        assertEquals(listOf("Right" to 5_000, "Left" to 3_000, "Right" to 5_000, "Left" to 3_000), sets.map { it.side to it.weightG })
        assertEquals(listOf(8, 8, 8, 8), sets.map { it.targetValue })
    }

    @Test fun `the same count changes nothing`() {
        assertNull(listOf(set(null, 1_000)).withSetCount(0, 1, exercise, unilateral = false))
    }

    @Test fun `a set added again shows last time's value for it`() {
        val last = listOf(
            HistorySet(HistorySource.LEGACY, 1, emptyList(), 1, "2026-01-01", "10:00", 2, 7, 6, "", null, null, null),
        )
        val sets = listOf(set("Right", 0), set("Left", 0)).withSetCount(0, 2, exercise, unilateral = true, last)!!
        assertEquals(listOf(null, null, 7, 6), sets.map { it.previousValue })
        assertEquals(listOf(8, 8, 8, 8), sets.map { it.targetValue })
        val previous = listOf(set("Right", 0), set("Left", 0)).withSetCount(0, 2, exercise, unilateral = true, last, fromLast = true)!!
        assertEquals(listOf(8, 8, 7, 6), previous.map { it.targetValue })
    }
}
