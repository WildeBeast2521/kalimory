package io.github.gonbei774.calisthenicsmemory.data.progression

import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert.assertEquals
import org.junit.Test

class PersonalBestHistoryTest {
    private fun set(date: String, number: Int, right: Int, left: Int? = null, time: String = "07:00", warmUp: Boolean = false, weightG: Int? = null) =
        HistorySet(HistorySource.V2, null, emptyList(), 1L, date, time, number, right, left, "", null, weightG, null, warmUp = warmUp)

    @Test fun `no sets means no history`() {
        assertEquals(emptyList<BestEntry>(), PersonalBestHistory.of(emptyList()))
    }

    @Test fun `each set that beats every earlier one is a best, oldest first, whatever order they arrive in`() {
        val sets = listOf(set("2026-03-12", 1, 12), set("2026-03-09", 1, 10), set("2026-03-10", 1, 9), set("2026-03-11", 2, 11))
        assertEquals(
            listOf(BestEntry("2026-03-09", 1, 10), BestEntry("2026-03-11", 2, 11), BestEntry("2026-03-12", 1, 12)),
            PersonalBestHistory.of(sets),
        )
    }

    @Test fun `a tie keeps the first set that reached the value`() {
        val sets = listOf(set("2026-03-09", 1, 10), set("2026-03-10", 1, 10))
        assertEquals(listOf(BestEntry("2026-03-09", 1, 10)), PersonalBestHistory.of(sets))
    }

    @Test fun `warm-ups and weighted sets are left out`() {
        val sets = listOf(set("2026-03-09", 1, 30, warmUp = true), set("2026-03-09", 2, 25, weightG = 5000), set("2026-03-10", 1, 8))
        assertEquals(listOf(BestEntry("2026-03-10", 1, 8)), PersonalBestHistory.of(sets))
    }

    @Test fun `a one-sided set counts its stronger side`() {
        assertEquals(listOf(BestEntry("2026-03-09", 1, 9)), PersonalBestHistory.of(listOf(set("2026-03-09", 1, 7, left = 9))))
    }
}
