package io.github.gonbei774.calisthenicsmemory.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** A new loop or exercise goes after everything in the program, as loops and standalone exercises share one order. */
class ProgramSortOrderTest {
    private fun exercise(order: Int, loopId: Long? = null) =
        ProgramExercise(programId = 1, exerciseId = 1, sortOrder = order, targetValue = 10, loopId = loopId)

    private fun loop(order: Int) = ProgramLoop(programId = 1, sortOrder = order, rounds = 3, restBetweenRounds = 60)

    @Test fun `an empty program starts at zero`() = assertEquals(0, nextProgramSortOrder(emptyList(), emptyList()))

    @Test fun `it follows the last standalone exercise`() =
        assertEquals(3, nextProgramSortOrder(listOf(exercise(0), exercise(1), exercise(2)), emptyList()))

    @Test fun `it follows a loop that comes last`() =
        assertEquals(5, nextProgramSortOrder(listOf(exercise(0), exercise(1)), listOf(loop(4))))

    @Test fun `a loop's own exercises do not count`() =
        assertEquals(2, nextProgramSortOrder(listOf(exercise(0), exercise(9, loopId = 7)), listOf(loop(1))))
}
