package io.github.gonbei774.calisthenicsmemory.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSizeTest {
    @Test fun `a small cell is compact`() {
        assertTrue(NextWorkoutWidget.isCompact(158, 40))
        assertTrue(NextWorkoutWidget.isCompact(250, 60))
        assertTrue(NextWorkoutWidget.isCompact(180, 100))
    }

    @Test fun `an ordinary cell and an unreported size are not`() {
        assertFalse(NextWorkoutWidget.isCompact(215, 90))
        assertFalse(NextWorkoutWidget.isCompact(0, 0))
    }
}
