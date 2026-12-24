package io.github.gonbei774.calisthenicsmemory.ui.screens.year

import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class YearHeatmapTest {
    private val today = LocalDate.of(2026, 3, 12) // a Thursday

    private fun set(date: String, warmUp: Boolean = false) =
        HistorySet(HistorySource.V2, null, emptyList(), 1L, date, "07:00", 1, 10, null, "", null, null, null, warmUp = warmUp)

    private fun days(heat: YearHeat) = heat.weeks.flatten().filterNotNull()

    @Test fun `the grid is whole weeks from the first day of the week and ends today`() {
        val heat = YearHeatmap.of(today, DayOfWeek.MONDAY, emptyList(), emptyList())
        assertTrue(heat.weeks.all { it.size == 7 })
        assertEquals(DayOfWeek.MONDAY, heat.weeks.first().first()!!.date.dayOfWeek)
        assertEquals(today, days(heat).last().date)
        // Friday to Sunday of the last week have not happened.
        assertNull(heat.weeks.last()[4])
        assertTrue(days(heat).size >= 365)
    }

    @Test fun `the first day of the week follows the setting`() {
        val heat = YearHeatmap.of(today, DayOfWeek.SUNDAY, emptyList(), emptyList())
        assertEquals(DayOfWeek.SUNDAY, heat.weeks.first().first()!!.date.dayOfWeek)
    }

    @Test fun `levels are relative to the busiest day, warm-ups and bad dates are left out`() {
        val history = List(8) { set("2026-03-10") } + List(2) { set("2026-03-11") } + set("2026-03-09", warmUp = true) + set("not a date")
        val heat = YearHeatmap.of(today, DayOfWeek.MONDAY, history, emptyList())
        val byDate = days(heat).associateBy { it.date }
        assertEquals(4, byDate.getValue(LocalDate.of(2026, 3, 10)).level)
        assertEquals(1, byDate.getValue(LocalDate.of(2026, 3, 11)).level)
        assertEquals(0, byDate.getValue(LocalDate.of(2026, 3, 9)).level)
        assertEquals(2, heat.daysTrained)
    }

    @Test fun `interval sets count on their day and months are newest first`() {
        val history = listOf(set("2026-01-05"), set("2026-03-02"))
        val heat = YearHeatmap.of(today, DayOfWeek.MONDAY, history, listOf("2026-03-03" to 6))
        assertEquals(listOf(YearMonth.of(2026, 3), YearMonth.of(2026, 1)), heat.months.map { it.month })
        val march = heat.months.first()
        assertEquals(2, march.days)
        assertEquals(7, march.sets)
        // Its trained days, newest first, add up to the month.
        assertEquals(listOf(LocalDate.of(2026, 3, 3), LocalDate.of(2026, 3, 2)), march.trainedDays.map { it.date })
        assertEquals(march.sets, march.trainedDays.sumOf { it.sets })
    }

    @Test fun `a month label sits on the week holding the 1st`() {
        val heat = YearHeatmap.of(today, DayOfWeek.MONDAY, emptyList(), emptyList())
        val (week, month) = heat.monthStarts.last()
        assertEquals(YearMonth.of(2026, 3), month)
        assertTrue(heat.weeks[week].filterNotNull().any { it.date == LocalDate.of(2026, 3, 1) })
        assertEquals(heat.monthStarts.size, heat.monthStarts.map { it.second }.distinct().size)
    }

    @Test fun `a month with only warm-ups is left out`() {
        val heat = YearHeatmap.of(today, DayOfWeek.MONDAY, listOf(set("2026-02-10", warmUp = true)), emptyList())
        assertEquals(emptyList<MonthTotal>(), heat.months)
    }

    @Test fun `no training gives an empty month list`() {
        val heat = YearHeatmap.of(today, DayOfWeek.MONDAY, emptyList(), emptyList())
        assertEquals(emptyList<MonthTotal>(), heat.months)
        assertEquals(0, heat.daysTrained)
    }

    @Test
    fun legendRangesMatchTheShading() {
        for (busiest in 1..40) for (sets in 1..busiest) {
            val level = ((sets * 4 + busiest - 1) / busiest).coerceIn(1, 4)
            Assert.assertTrue("$sets of $busiest", sets in YearHeatmap.setsFor(level, busiest))
        }
    }
}
