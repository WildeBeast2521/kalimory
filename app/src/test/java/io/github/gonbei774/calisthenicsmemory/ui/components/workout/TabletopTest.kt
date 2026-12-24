package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.window.layout.FoldingFeature.Orientation
import androidx.window.layout.FoldingFeature.State
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabletopTest {
    @Test fun `a half-open fold with a horizontal hinge is a tabletop`() {
        assertTrue(isTabletop(State.HALF_OPENED, Orientation.HORIZONTAL))
    }

    @Test fun `a flat fold or a vertical hinge is not`() {
        assertFalse(isTabletop(State.FLAT, Orientation.HORIZONTAL))
        assertFalse(isTabletop(State.HALF_OPENED, Orientation.VERTICAL))
    }

    @Test
    fun `the panes meet at the hinge, not at the middle of the stage`() {
        assertEquals(900f to 40f, tabletopPanes(stageTop = 100f, stageHeight = 2000f, foldTop = 1000f, foldBottom = 1040f))
        // A fold off the stage still leaves each half a quarter of it.
        assertEquals(500f to 0f, tabletopPanes(stageTop = 100f, stageHeight = 2000f, foldTop = 0f, foldBottom = 0f))
        assertEquals(1500f to 0f, tabletopPanes(stageTop = 100f, stageHeight = 2000f, foldTop = 3000f, foldBottom = 3040f))
    }
}
