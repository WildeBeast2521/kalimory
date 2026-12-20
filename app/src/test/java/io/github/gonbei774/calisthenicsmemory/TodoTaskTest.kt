package io.github.gonbei774.calisthenicsmemory

import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoTaskTest {
    private fun task(repeatDays: String) = TodoTask(id = 1, referenceId = 1, sortOrder = 0, repeatDays = repeatDays)

    @Test fun `parses well-formed schedules`() {
        assertEquals(emptyList<Int>(), TodoTask.parseRepeatDays(""))
        assertEquals(listOf(1, 3, 7), TodoTask.parseRepeatDays("1, 3,7"))
        assertEquals(listOf(1, 3, 7), task("1,3,7").getRepeatDayNumbers())
    }

    @Test fun `ignores malformed tokens instead of throwing`() {
        assertEquals(emptyList<Int>(), TodoTask.parseRepeatDays("x"))
        assertEquals(listOf(2), TodoTask.parseRepeatDays("0,2,8"))
        assertEquals(listOf(1, 2), TodoTask.parseRepeatDays("1,,2"))
        assertEquals(listOf(1), TodoTask.parseRepeatDays("1,1"))
        assertEquals(listOf(5), task("5,monday").getRepeatDayNumbers())
    }

    @Test fun `recognizes exactly the schedules the app writes`() {
        assertTrue(TodoTask.isValidRepeatDays(""))
        assertTrue(TodoTask.isValidRepeatDays("1, 3,7"))
        for (bad in listOf("x", "0", "8", "1,,2", "1,1", " ")) {
            assertFalse(bad, TodoTask.isValidRepeatDays(bad))
        }
    }

    @Test fun `reports whether the referenced item exists`() {
        val ids = setOf(1L)
        fun has(type: String, id: Long) = TodoTask(1, type, id, 0).hasTarget(ids, ids, ids, ids)
        for (type in listOf(TodoTask.TYPE_EXERCISE, TodoTask.TYPE_GROUP, TodoTask.TYPE_PROGRAM, TodoTask.TYPE_INTERVAL)) {
            assertEquals(type, true, has(type, 1))
            assertEquals(type, false, has(type, 2))
        }
        assertEquals(null, has("RETIRED_TYPE", 1))
    }

    @Test fun `due today follows the schedule and today's completion`() {
        val wednesday = java.time.LocalDate.of(2026, 9, 23)
        assertTrue(task("").isDueOn(wednesday))
        assertTrue(task("").copy(lastCompletedDate = "2026-09-23").isDueOn(wednesday))
        assertTrue(task("1,3").isDueOn(wednesday))
        assertFalse(task("1,3").copy(lastCompletedDate = "2026-09-23").isDueOn(wednesday))
        assertTrue(task("1,3").copy(lastCompletedDate = "2026-09-21").isDueOn(wednesday))
        assertFalse(task("1,2").isDueOn(wednesday))
        // A schedule with no valid day is never due, as before.
        assertFalse(task("x").isDueOn(wednesday))
    }

    private fun cycle(days: String, length: Int, start: String, done: String? = null) =
        TodoTask(id = 1, referenceId = 1, sortOrder = 0, repeatDays = days, lastCompletedDate = done, cycleLength = length, cycleStart = start)

    @Test fun `a cycle is due on its days of the cycle and not on weekdays`() {
        val nineDays = cycle("1,4,7", 9, "2026-12-01")
        val due = (0..17).map { java.time.LocalDate.of(2026, 12, 1).plusDays(it.toLong()) }.filter { nineDays.isDueOn(it) }
        assertEquals(listOf("2026-12-01", "2026-12-04", "2026-12-07", "2026-12-10", "2026-12-13", "2026-12-16"), due.map { it.toString() })
        assertEquals(4, nineDays.cycleDayOn(java.time.LocalDate.of(2026, 12, 13)))
    }

    @Test fun `dates before the start count back through the cycle`() {
        val t = cycle("9", 9, "2026-12-10")
        assertEquals(9, t.cycleDayOn(java.time.LocalDate.of(2026, 12, 9)))
        assertTrue(t.isDueOn(java.time.LocalDate.of(2026, 11, 30)))
    }

    @Test fun `the cycle does not drift across a daylight saving change`() {
        val t = cycle("1", 14, "2026-03-20")
        assertTrue(t.isDueOn(java.time.LocalDate.of(2026, 4, 3)))
        assertFalse(t.isDueOn(java.time.LocalDate.of(2026, 4, 2)))
    }

    @Test fun `a cycle entry done today is not due again today`() {
        assertFalse(cycle("1", 9, "2026-12-01", done = "2026-12-10").isDueOn(java.time.LocalDate.of(2026, 12, 10)))
    }

    @Test fun `cycle days are checked against the cycle length`() {
        assertEquals(listOf(1, 9), cycle("1,9,10", 9, "2026-12-01").getRepeatDayNumbers())
        assertTrue(TodoTask.isValidRepeatDays("1,9", 9))
        assertFalse(TodoTask.isValidRepeatDays("10", 9))
        assertTrue(TodoTask.isValidCycle(null, null))
        assertTrue(TodoTask.isValidCycle(14, "2026-12-01"))
        for ((length, start) in listOf(1 to "2026-12-01", 15 to "2026-12-01", 9 to "soon", 9 to null, null to "2026-12-01")) {
            assertFalse("$length $start", TodoTask.isValidCycle(length, start))
        }
    }

    @Test fun `an entry without a cycle stays weekly`() {
        val weekly = task("4")
        assertEquals(null, weekly.cycleDayOn(java.time.LocalDate.of(2026, 12, 10)))
        assertTrue(weekly.isDueOn(java.time.LocalDate.of(2026, 12, 10)))
    }
}
