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

    @Test fun `choosing nothing fits every step, as no profile does`() {
        assertTrue(EquipmentFit.fits(floorOnly, emptySet()))
        assertTrue(EquipmentFit.fits(pullUp, emptySet()))
    }

    @Test fun `a step needing a band and a door anchor fits only when both are owned`() {
        val doorRow = Catalogue.step("band_pull.door_row")!!
        assertTrue(EquipmentFit.fits(doorRow, setOf(Equipment.RESISTANCE_BAND, Equipment.DOOR_ANCHOR)))
        assertFalse(EquipmentFit.fits(doorRow, setOf(Equipment.RESISTANCE_BAND)))
        assertFalse(EquipmentFit.fits(doorRow, setOf(Equipment.DOOR_ANCHOR)))
    }
}
