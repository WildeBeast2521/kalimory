package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BeatenBestTest {
    private val history = listOf(HistorySet(HistorySource.LEGACY, null, emptyList(), 1L, "2026-01-01", "10:00", 1, 10, null, "", null, null, null))

    @Test
    fun aRecordIsMoreThanEveryEarlierPlainSet() {
        assertEquals(10, beatenBest(history, 1L, emptyList(), 11))
        assertEquals(12, beatenBest(history, 1L, listOf(12), 13))
        assertNull(beatenBest(history, 1L, listOf(12), 12))
    }

    @Test
    fun aFirstSessionBeatsNothing() = assertNull(beatenBest(history, 2L, listOf(5), 8))
}
