package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import org.junit.Assert.assertEquals
import org.junit.Test

/** A hold's quick wave runs for its last fifth, and never less than five seconds. */
class FinalPushTest {
    @Test
    fun aShortHoldStillGetsFiveSeconds() {
        assertEquals(0.5f, finalPushShare(10), 0.001f)
        assertEquals(0.2f, finalPushShare(60), 0.001f)
        assertEquals(0.2f, finalPushShare(0), 0.001f)
    }
}
