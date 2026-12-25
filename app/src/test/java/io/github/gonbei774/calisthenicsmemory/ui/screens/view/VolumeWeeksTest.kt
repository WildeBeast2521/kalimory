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

    @Test
    fun theBestWeekBeforeThePeriodLeavesItsOwnWeekOut() {
        val data = listOf(VolumeDataPoint("2026-12-01", 10f), VolumeDataPoint("2026-12-02", 15f), VolumeDataPoint("2026-12-08", 20f), VolumeDataPoint("2026-12-14", 90f))
        assertEquals(25f, bestWeekBefore(data, DayOfWeek.MONDAY, LocalDate.parse("2026-12-16")))
        assertEquals(0f, bestWeekBefore(data, DayOfWeek.MONDAY, LocalDate.parse("2026-12-01")))
    }

    @Test
    fun theBestBeforeThePeriodComesFromEarlierDaysOnly() {
        val all = listOf(GraphDataPoint("2026-12-01", 30f), GraphDataPoint("2026-12-05", 12f), GraphDataPoint("2026-12-10", 40f))
        assertEquals(30f, bestBefore(all.drop(1), all))
        assertEquals(null, bestBefore(all, all))
        assertEquals(null, bestBefore(emptyList(), all))
    }

    @Test
    fun bodyWeightsSitAtTheirDates() {
        assertEquals(listOf(0f, 0.1f, 1f), datePositions(listOf("2026-12-01", "2026-12-02", "2026-12-11")))
        assertEquals(listOf(0f, 0.5f, 1f), datePositions(listOf("2026-12-01", "soon", "2026-12-11")))
        assertEquals(listOf(0f), datePositions(listOf("2026-12-01")))
    }
}
