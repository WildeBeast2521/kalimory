package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import io.github.gonbei774.calisthenicsmemory.ui.design.haptics.HapticCue
import org.junit.Assert.assertEquals
import org.junit.Test

/** The start of a set vibrates with its own, stronger cue, and only when turned on. */
class CountdownHapticsTest {
    private val played = mutableListOf<HapticCue>()
    private val buzzer = object : Buzzer {
        override fun tick() { played += HapticCue.Tick }
        override fun confirm() { played += HapticCue.Confirm }
        override fun play(cue: HapticCue) { played += cue }
    }

    @Test
    fun goPlaysTheGoCue() {
        CountdownHaptics({ true }, buzzer).go()
        CountdownHaptics({ false }, buzzer).go()
        assertEquals(listOf(HapticCue.Go), played)
    }
}
