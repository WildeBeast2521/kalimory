package io.github.gonbei774.calisthenicsmemory.data.catalogue

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EquipmentFitTest {
    private val pullUp = Catalogue.step("pull.full")!!
    private val floorOnly = Catalogue.step("push.full")!!

    @Test fun `no profile fits every step`() {
        assertTrue(EquipmentFit.fits(pullUp, null))
        assertTrue(EquipmentFit.fits(floorOnly, null))
    }

    @Test fun `a step fits when every item it needs is owned`() {
        assertTrue(EquipmentFit.fits(pullUp, setOf(Equipment.PULL_UP_BAR, Equipment.RINGS)))
        assertFalse(EquipmentFit.fits(pullUp, setOf(Equipment.RINGS)))
    }

    @Test fun `owning nothing still fits bodyweight steps`() {
        assertTrue(EquipmentFit.fits(floorOnly, emptySet()))
        assertFalse(EquipmentFit.fits(pullUp, emptySet()))
    }
}
