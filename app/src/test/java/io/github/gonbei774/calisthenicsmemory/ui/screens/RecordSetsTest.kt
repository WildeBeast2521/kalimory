package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorSet
import org.junit.Assert.assertEquals
import org.junit.Test

/** What the sets typed into "Log a past workout" record. */
class RecordSetsTest {
    private val both = Exercise(name = "Squat", type = "Dynamic")
    private val sided = Exercise(name = "Row", type = "Dynamic", laterality = "Unilateral", weightTrackingEnabled = true)

    @Test
    fun `zero is a set, a blank is none, and marks stay with their set`() {
        val sets = manualSets(both, listOf(EditorSet(value = "0"), EditorSet(value = ""), EditorSet(value = "8", warmUp = true, effortLeft = 2)))
        assertEquals(listOf(0, 8), sets.map { it.valueRight })
        assertEquals(listOf(false, true), sets.map { it.warmUp })
        assertEquals(listOf(null, 2), sets.map { it.effortLeft })
    }

    @Test
    fun `a one-sided set needs its right side, and a blank left load is left unset`() {
        val sets = manualSets(sided, listOf(EditorSet(value = "", valueLeft = "5"), EditorSet(value = "6", valueLeft = "", weightKg = "12,5")))
        assertEquals(1, sets.size)
        assertEquals(6, sets[0].valueRight)
        assertEquals(null, sets[0].valueLeft)
        assertEquals(12_500, sets[0].weightG)
        assertEquals(null, sets[0].weightLeftG)
    }

    @Test
    fun `a two-sided exercise records nothing for the left`() {
        val set = manualSets(both, listOf(EditorSet(value = "3", valueLeft = "9", weightLeftKg = "1"))).single()
        assertEquals(null, set.valueLeft)
        assertEquals(null, set.weightLeftG)
    }
}
