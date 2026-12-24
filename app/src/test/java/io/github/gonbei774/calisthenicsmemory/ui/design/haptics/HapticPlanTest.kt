package io.github.gonbei774.calisthenicsmemory.ui.design.haptics

import android.os.VibrationEffect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The haptic map (docs/ux.md) routes the same cue differently on API 26, 30, 31 and 34. */
class HapticPlanTest {
    private val all: (Int) -> Boolean = { true }
    private val none: (Int) -> Boolean = { false }

    @Test fun `below API 30 every cue is a waveform even if a primitive were reported`() {
        HapticCue.entries.forEach { assertFalse(HapticPlan.usesPrimitives(26, all, it)) }
    }

    @Test fun `from API 30 primitives play when the phone supports them all, else the waveform`() {
        HapticCue.entries.forEach {
            assertTrue(HapticPlan.usesPrimitives(30, all, it))
            assertFalse(HapticPlan.usesPrimitives(34, none, it))
        }
    }

    @Test fun `go is a thud from API 31 and a click on API 30`() {
        assertEquals(VibrationEffect.Composition.PRIMITIVE_CLICK, HapticPlan.primitivePulses(HapticCue.Go, 30).single().primitive)
        assertEquals(VibrationEffect.Composition.PRIMITIVE_THUD, HapticPlan.primitivePulses(HapticCue.Go, 31).single().primitive)
        assertEquals(VibrationEffect.Composition.PRIMITIVE_THUD, HapticPlan.primitivePulses(HapticCue.Go, 34).single().primitive)
    }

    @Test fun `a personal best is two clicks 120 ms apart and a hold target two clicks 80 ms apart`() {
        assertEquals(listOf(0L, 120L), HapticPlan.primitivePulses(HapticCue.PersonalBest, 34).map { it.delayMs })
        assertEquals(listOf(0L, 80L), HapticPlan.primitivePulses(HapticCue.HoldTarget, 34).map { it.delayMs })
    }

    @Test fun `the waveform fallbacks match the map`() {
        assertEquals(listOf(0L to 20L), HapticPlan.waveform(HapticCue.Tick))
        assertEquals(listOf(0L to 40L), HapticPlan.waveform(HapticCue.Confirm))
        assertEquals(listOf(0L to 40L, 120L to 40L), HapticPlan.waveform(HapticCue.PersonalBest))
        assertEquals(listOf(0L to 80L), HapticPlan.waveform(HapticCue.Go))
        assertEquals(listOf(0L to 40L, 80L to 40L), HapticPlan.waveform(HapticCue.HoldTarget))
    }
}
