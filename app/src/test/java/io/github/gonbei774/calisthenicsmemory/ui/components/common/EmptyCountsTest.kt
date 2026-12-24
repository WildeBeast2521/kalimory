package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmptyCountsTest {
    private fun set() = ProgramWorkoutSet(exerciseIndex = 0, setNumber = 1, side = null, targetValue = 10, intervalSeconds = 60, actualValue = 8)

    @Test fun `saving is held back while any count is empty`() {
        val empties = EmptyCounts()
        val first = set()
        val second = set() // Equal to the first, but another set.
        empties.type(first, "")
        assertFalse(empties.none)
        assertTrue(first in empties)
        assertFalse(second in empties)
        assertEquals(8, first.actualValue)
        empties.type(second, "0")
        assertFalse(empties.none)
        empties.type(first, "12")
        assertTrue(empties.none)
        assertEquals(12, first.actualValue)
    }
}
