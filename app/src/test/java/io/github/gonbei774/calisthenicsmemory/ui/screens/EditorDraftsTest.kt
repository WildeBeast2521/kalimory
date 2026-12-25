package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.data.IntervalProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.ui.components.common.PastDates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EditorDraftsTest {
    private val rows = (1L..3L).map { IntervalProgramExercise(id = it, programId = 1, exerciseId = it, sortOrder = it.toInt() - 1) }

    @Test fun `a dragged exercise takes the place of the row it is dropped on`() {
        val moved = rows.moved("ex_1", "ex_3")
        assertEquals(listOf(2L, 3L, 1L), moved.map { it.id })
        assertEquals(listOf(0, 1, 2), moved.map { it.sortOrder })
    }

    @Test fun `dragging over a heading moves nothing`() {
        assertSame(rows, rows.moved("ex_1", "exercises_header"))
        assertSame(rows, rows.moved(4, "ex_1"))
    }

    @Test fun `a day cycle needs a day within its length, weekdays need none`() {
        val draft = RepeatDraft(TodoRepeat(), LocalDate.of(2026, 12, 1))
        assertFalse(draft.needsDay)
        draft.cycle = true
        assertTrue(draft.needsDay)
        draft.cycleDays = setOf(5)
        assertFalse(draft.needsDay)
        draft.length = 3
        assertTrue(draft.needsDay)
    }

    @Test fun `a workout cannot be dated after today`() {
        val today = LocalDate.of(2026, 12, 1)
        val dates = PastDates(today)
        assertTrue(dates.isSelectableDate(today.toEpochDay() * 86_400_000))
        assertFalse(dates.isSelectableDate((today.toEpochDay() + 1) * 86_400_000))
        assertFalse(dates.isSelectableYear(2027))
    }
}
