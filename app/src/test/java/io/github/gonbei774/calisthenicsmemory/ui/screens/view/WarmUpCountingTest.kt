package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import io.github.gonbei774.calisthenicsmemory.ui.screens.formatRecordsForClipboard
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

/** Progress and the clipboard summary leave warm-ups out of every count and target. */
class WarmUpCountingTest {
    private val today = LocalDate.of(2026, 3, 12)
    private val pushUp = Exercise(id = 1, name = "Push-up", type = "Dynamic", targetSets = 1, targetValue = 10)

    @Before fun fixToday() { AppClock.fixed = Clock.fixed(today.atTime(18, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC) }
    @After fun freeToday() { AppClock.fixed = null }

    private fun set(date: LocalDate, value: Int, warmUp: Boolean = false, time: String = "07:00") =
        HistorySet(HistorySource.V2, null, emptyList(), pushUp.id, date.toString(), time, 1, value, null, "", null, null, null, warmUp = warmUp)

    @Test fun `statistics count only sets of work`() {
        val records = listOf(set(today, 30, warmUp = true), set(today, 12), set(today, 10))
        val stats = calculateStatistics(pushUp, records, Period.OneWeek, DayOfWeek.MONDAY)
        assertEquals(2, stats.totalSets)
        assertEquals(12, stats.max)
    }

    @Test fun `the clipboard summary lists the work and is empty for warm-ups only`() {
        assertEquals("", formatRecordsForClipboard(listOf(set(today, 9, warmUp = true)), listOf(pushUp)))
        val text = formatRecordsForClipboard(listOf(set(today, 9, warmUp = true), set(today, 12)), listOf(pushUp))
        assertTrue(text, text.contains("12"))
        assertFalse(text, text.contains("9"))
    }

    @Test fun `a deleted exercise leaves no gap in the summary and a one-sided hold says seconds`() {
        val hold = Exercise(id = 2, name = "Side plank", type = "Isometric", laterality = "Unilateral")
        val records = listOf(set(today, 5).copy(exerciseId = 9), set(today, 35).copy(exerciseId = 2, valueLeft = 32), set(today, 12))
        assertEquals("Side plank: R35 L32s, Push-up: 12", formatRecordsForClipboard(records, listOf(pushUp, hold)))
    }

    @Test fun `statistics of a period stop at today, as its graph does`() {
        val stats = calculateStatistics(pushUp, listOf(set(today, 10), set(today.plusDays(2), 40)), Period.OneWeek, DayOfWeek.MONDAY)
        assertEquals(1 to 10, stats.totalSets to stats.max)
    }

    @Test fun `assistance counts both sides`() {
        val lunge = pushUp.copy(assistanceTrackingEnabled = true)
        val record = set(today, 5).copy(valueLeft = 5, assistanceG = 5_000, assistanceLeftG = 9_000)
        assertEquals(listOf(7f), prepareAssistanceData(lunge, listOf(record), Period.OneWeek, DayOfWeek.MONDAY).map { it.assistanceKg })
        assertEquals(listOf(9f), prepareAssistanceData(lunge, listOf(record.copy(assistanceG = null)), Period.OneWeek, DayOfWeek.MONDAY).map { it.assistanceKg })
    }
}
