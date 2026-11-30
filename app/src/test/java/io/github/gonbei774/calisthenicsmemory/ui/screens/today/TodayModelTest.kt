package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TodayModelTest {
    private val monday = LocalDate.of(2026, 3, 9)
    private val week = (0L..6L).map { monday.plusDays(it) }

    private fun set(date: String, exercise: Long = 1, number: Int = 1, time: String = "07:00", warmUp: Boolean = false) =
        HistorySet(HistorySource.V2, null, emptyList(), exercise, date, time, number, 10, null, "", null, null, null, warmUp = warmUp)

    @Test fun `the week's sets leave out warm-ups and other weeks and add interval sets`() {
        val history = listOf(
            set("2026-03-09"), set("2026-03-10", number = 2), set("2026-03-10", warmUp = true),
            set("2026-03-08"), set("2026-03-16"),
        )
        assertEquals(2, TodayModel.setsInWeek(history, emptyList(), week))
        assertEquals(2 + 6, TodayModel.setsInWeek(history, listOf("2026-03-11" to 6, "2026-03-20" to 9), week))
    }

    @Test fun `only repeating to-dos plan a day, on their own weekdays`() {
        val tuesdays = TodoTask(referenceId = 1, sortOrder = 0, repeatDays = "2")
        val oneOff = TodoTask(referenceId = 2, sortOrder = 1)
        assertEquals(setOf(monday.plusDays(1)), TodayModel.plannedDays(week, listOf(tuesdays, oneOff)))
        assertEquals(emptySet<LocalDate>(), TodayModel.plannedDays(week, listOf(oneOff)))
    }

    @Test fun `done today groups by exercise in the order first done, each exercise's sets in order`() {
        val history = listOf(
            set("2026-03-09", exercise = 2, number = 1, time = "08:00"),
            set("2026-03-09", exercise = 1, number = 2, time = "07:05"),
            set("2026-03-09", exercise = 1, number = 1, time = "07:00"),
            set("2026-03-08", exercise = 3, time = "06:00"),
        )
        val done = TodayModel.doneOn(history, monday)
        assertEquals(listOf(1L, 2L), done.map { it.first })
        assertEquals(listOf(1, 2), done[0].second.map { it.setNumber })
    }
}
