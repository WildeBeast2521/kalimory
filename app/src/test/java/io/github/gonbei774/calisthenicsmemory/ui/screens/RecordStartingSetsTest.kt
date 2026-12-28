package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert.assertEquals
import org.junit.Test

class RecordStartingSetsTest {
    private val last = listOf(12, 11).mapIndexed { i, v ->
        HistorySet(
            source = HistorySource.V2, legacyRecordId = null, setEntryIds = emptyList(), exerciseId = 1,
            date = "2026-10-01", time = "08:00", setNumber = i + 1, valueRight = v, valueLeft = null,
            comment = "", distanceCm = null, weightG = null, assistanceG = null,
        )
    }

    @Test fun `the exercise gives the set count and last time gives the values`() {
        val exercise = Exercise(id = 1, name = "Push-up", type = "Dynamic", targetSets = 3)
        assertEquals(listOf("12", "11", "11"), startingSets(exercise, last, prefill = true).map { it.value })
        assertEquals(listOf("", "", ""), startingSets(exercise, last, prefill = false).map { it.value })
        assertEquals(listOf("12"), startingSets(exercise.copy(targetSets = null), last, prefill = true).map { it.value })
    }

    @Test fun `a warm-up of last time is not prefilled as a set`() {
        val exercise = Exercise(id = 1, name = "Push-up", type = "Dynamic", targetSets = 2)
        val withWarmUp = listOf(last[0].copy(warmUp = true, valueRight = 20)) + last
        assertEquals(listOf("12", "11"), startingSets(exercise, withWarmUp, prefill = true).map { it.value })
        assertEquals(listOf("", ""), startingSets(exercise, withWarmUp.take(1), prefill = true).map { it.value })
    }
}
