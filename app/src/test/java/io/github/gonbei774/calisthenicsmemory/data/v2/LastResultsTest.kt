package io.github.gonbei774.calisthenicsmemory.data.v2

import org.junit.Assert.assertEquals
import org.junit.Test

class LastResultsTest {
    private fun set(date: String, number: Int, right: Int, left: Int? = null, session: Long? = null, exercise: Long = 1) = HistorySet(
        source = HistorySource.LEGACY, legacyRecordId = null, setEntryIds = emptyList(), exerciseId = exercise, date = date, time = "10:00",
        setNumber = number, valueRight = right, valueLeft = left, comment = "", distanceCm = null, weightG = null, assistanceG = null,
        workoutSessionId = session,
    )

    @Test fun `each exercise says the counts of its last workout, in set order`() {
        val history = listOf(
            set("2026-01-01", 1, 9),
            set("2026-01-02", 2, 4), set("2026-01-02", 1, 5),
            set("2026-01-01", 1, 8, left = 7, session = 3, exercise = 2),
        )
        assertEquals(mapOf(1L to "5, 4", 2L to "8/7"), lastResults(history))
    }
}
