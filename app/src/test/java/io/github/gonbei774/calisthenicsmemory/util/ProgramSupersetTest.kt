package io.github.gonbei774.calisthenicsmemory.util

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.isSupersetSet
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape
import io.github.gonbei774.calisthenicsmemory.data.setPosition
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

    private fun planFor(setsA: Int, setsB: Int, third: Boolean = false): List<io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet> {
        val a = Exercise(id = 1, name = "Pull-up", type = "Dynamic")
        val b = Exercise(id = 2, name = "Dip", type = "Dynamic")
        val c = Exercise(id = 3, name = "Row", type = "Dynamic")
        val loop = ProgramLoop(id = 7, programId = 1, sortOrder = 0, rounds = 3, restBetweenRounds = 90)
        fun pe(e: Exercise, order: Int, sets: Int) = ProgramExercise(programId = 1, exerciseId = e.id, sortOrder = order, sets = sets, targetValue = 8, intervalSeconds = 0, loopId = 7)
        val members = listOfNotNull(pe(a, 0, setsA) to a, pe(b, 1, setsB) to b, if (third) pe(c, 2, 1) to c else null)
        return ProgramSetPlanner.plan(members, listOf(loop), emptyMap(), prefill = false)
    }

    @Test fun `a superset counts its rounds as sets`() {
        val sets = planFor(1, 1)
        assertTrue(sets.isSupersetSet(sets[0]))
        // Round 2 of the first exercise is set 2 of 3.
        assertEquals(2 to 3, sets.setPosition(sets[2]))
        assertEquals(3 to 3, sets.setPosition(sets.last()))
    }

    @Test fun `other loops keep the set of the exercise`() {
        val twoSets = planFor(2, 1)
        assertFalse(twoSets.isSupersetSet(twoSets[0]))
        assertEquals(2 to 2, twoSets.setPosition(twoSets[1]))
        val circuit = planFor(1, 1, third = true)
        assertFalse(circuit.isSupersetSet(circuit[0]))
        assertEquals(1 to 1, circuit.setPosition(circuit[3]))
    }
}
