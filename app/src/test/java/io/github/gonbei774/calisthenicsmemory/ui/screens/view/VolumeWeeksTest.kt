package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class VolumeWeeksTest {
    @Test
    fun weeksAreSummedAndComparedWithTheSpanBefore() {
        val data = listOf(
            VolumeDataPoint("2026-12-01", 10f),
            VolumeDataPoint("2026-12-14", 20f),
            VolumeDataPoint("2026-12-15", 5f),
        )
        val weeks = volumeWeeks(data, DayOfWeek.MONDAY, LocalDate.parse("2026-12-14"), LocalDate.parse("2026-12-22"), compare = true)
        assertEquals(listOf("2026-12-14", "2026-12-21"), weeks.map { it.start.toString() })
        assertEquals(listOf(25f, 0f), weeks.map { it.right })
        // Two weeks back from the 14th is the week of 30 November, which holds 1 December.
        assertEquals(listOf(10f, 0f), weeks.map { it.previous })
    }
}
