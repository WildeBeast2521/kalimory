package io.github.gonbei774.calisthenicsmemory.ui.screens.exercise

import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExerciseStatsTest {
    private fun set(date: String, number: Int, right: Int, left: Int? = null, warmUp: Boolean = false, time: String = "07:00") =
        HistorySet(HistorySource.V2, null, emptyList(), 1L, date, time, number, right, left, "", null, null, null, warmUp = warmUp)

    @Test fun `no sets means no best and no days`() {
        val stats = ExerciseStats.of(emptyList())
        assertNull(stats.best)
        assertEquals(0, stats.totalSets)
        assertEquals(emptyList<ExerciseDay>(), stats.days)
    }

    @Test fun `days come newest first with their sets in order`() {
        val stats = ExerciseStats.of(listOf(set("2026-03-09", 2, 11), set("2026-03-09", 1, 12), set("2026-03-12", 1, 10)))
        assertEquals(listOf("2026-03-12", "2026-03-09"), stats.days.map { it.date })
        assertEquals(listOf(12, 11), stats.days[1].values)
        assertEquals(3, stats.totalSets)
        assertEquals(12, stats.best)
    }

    @Test fun `warm-ups are left out of the best and the counts`() {
        val stats = ExerciseStats.of(listOf(set("2026-03-09", 1, 30, warmUp = true), set("2026-03-09", 2, 12)))
        assertEquals(12, stats.best)
        assertEquals(1, stats.totalSets)
        assertEquals(listOf(12), stats.days.single().values)
    }

    @Test fun `a one-sided set shows its weaker side and counts its stronger one as the best`() {
        val stats = ExerciseStats.of(listOf(set("2026-03-09", 1, 8, left = 6)))
        assertEquals(listOf(6), stats.days.single().values)
        assertEquals(8, stats.best)
    }
}
