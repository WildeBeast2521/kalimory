package io.github.gonbei774.calisthenicsmemory.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class HoldRingProgressTest {
    @Test fun `the ring moves between whole seconds and stops at empty`() {
        assertEquals(0.975f, holdRingProgress(20, 500), 0.0001f)
        assertEquals(0.95f, holdRingProgress(20, 1_000), 0.0001f)
        assertEquals(0f, holdRingProgress(20, 25_000), 0f)
        assertEquals(0f, holdRingProgress(0, 500), 0f)
    }
}
