package io.github.gonbei774.calisthenicsmemory.util

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The start screen's Suggested choice: which sets a program run gets from the suggested targets. */
class SuggestedValueSetsTest {
    private fun planned(id: Long, sets: Int, loopId: Long? = null, laterality: String = "Bilateral") =
        ProgramExercise(id = id, programId = 1, exerciseId = id, sortOrder = id.toInt(), sets = sets, targetValue = 5, intervalSeconds = 90, loopId = loopId) to
            Exercise(id = id, name = "Exercise $id", type = "Dynamic", laterality = laterality, restInterval = 30, targetSets = 4, targetValue = 20)

    private fun last(vararg values: Int) = values.mapIndexed { i, value ->
        HistorySet(HistorySource.LEGACY, i.toLong(), emptyList(), 1, "2026-01-01", "10:00", i + 1, value, value, "", null, 2_000, null)
    }

    @Test fun `the suggested sets and value replace the program's, and rest and loads stay`() {
        val exercises = listOf(planned(1, sets = 2), planned(2, sets = 2))
        val records = mapOf(1L to last(8, 8, 7))
        val plan = ProgramSetPlanner.plan(exercises, emptyList(), records)

        val sets = buildSuggestedValueSets(exercises, plan, mapOf(1L to Standard(3, 8)), records)

        val (first, second) = sets.partition { it.exerciseIndex == 0 }
        assertEquals(listOf(8, 8, 8), first.map { it.targetValue })
        assertEquals(listOf<Int?>(8, 8, 7), first.map { it.previousValue })
        assertEquals(listOf<Int?>(2_000, 2_000, 2_000), first.map { it.weightG })
        assertEquals(setOf(90), sets.map { it.intervalSeconds }.toSet())
        // No suggestion: the program's own values, not the exercise's.
        assertEquals(listOf(5, 5), second.map { it.targetValue })
        // A paused run with the suggested set count still resumes.
        assertTrue(sets.fitsPlan(plan))
    }

    @Test fun `both sides of a one-sided exercise aim at the same value`() {
        val exercises = listOf(planned(1, sets = 1, laterality = "Unilateral"))
        val plan = ProgramSetPlanner.plan(exercises, emptyList(), emptyMap())
        val sets = buildSuggestedValueSets(exercises, plan, mapOf(1L to Standard(2, 6)), emptyMap())
        assertEquals(listOf("Right" to 6, "Left" to 6, "Right" to 6, "Left" to 6), sets.map { it.side to it.targetValue })
    }

    @Test fun `a loop keeps its order, rounds and set counts`() {
        val exercises = listOf(planned(1, sets = 1, loopId = 9), planned(2, sets = 1, loopId = 9))
        val loop = ProgramLoop(id = 9, programId = 1, sortOrder = 0, rounds = 3, restBetweenRounds = 60)
        val plan = ProgramSetPlanner.plan(exercises, listOf(loop), emptyMap())

        val sets = buildSuggestedValueSets(exercises, plan, mapOf(1L to Standard(3, 9)), emptyMap())

        assertEquals(plan.map { if (it.exerciseIndex == 0) it.copy(targetValue = 9) else it }, sets)
        assertEquals(6, sets.size)
    }
}
