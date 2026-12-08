package io.github.gonbei774.calisthenicsmemory.util

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A superset is a loop of two exercises at one set each (ADR 0018); the planner already runs it as A B A B. */
class ProgramSupersetTest {
    @Test fun `only two exercises at one set each make a superset`() {
        assertTrue(isSupersetShape(listOf(1, 1)))
        assertFalse(isSupersetShape(listOf(1, 1, 1)))
        assertFalse(isSupersetShape(listOf(1)))
        assertFalse(isSupersetShape(listOf(2, 1)))
        assertFalse(isSupersetShape(emptyList()))
    }

    @Test fun `a superset alternates its exercises and rests after each pair`() {
        val a = Exercise(id = 1, name = "Pull-up", type = "Dynamic")
        val b = Exercise(id = 2, name = "Dip", type = "Dynamic")
        val loop = ProgramLoop(id = 7, programId = 1, sortOrder = 0, rounds = 3, restBetweenRounds = 90)
        fun pe(e: Exercise, order: Int) = ProgramExercise(programId = 1, exerciseId = e.id, sortOrder = order, sets = 1, targetValue = 8, intervalSeconds = 0, loopId = 7)

        val sets = ProgramSetPlanner.plan(listOf(pe(a, 0) to a, pe(b, 1) to b), listOf(loop), emptyMap(), prefill = false)

        assertEquals(listOf(0, 1, 0, 1, 0, 1), sets.map { it.exerciseIndex })
        assertEquals(listOf(0, 90, 0, 90, 0, 90), sets.map { it.loopRestAfterSeconds })
        assertEquals(listOf(1, 1, 2, 2, 3, 3), sets.map { it.roundNumber })
    }
}
