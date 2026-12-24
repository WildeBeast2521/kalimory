package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.ui.unit.Dp
import org.junit.Assert.assertEquals
import org.junit.Test

class CairnStoneTest {
    @Test
    fun aTallPileShrinksToTheHeaderAndAShortOneDoesNot() {
        assertEquals(CairnSize.Small.stone, cairnStone(CairnSize.Small, 3, HeaderCairnHeight))
        val stone = cairnStone(CairnSize.Small, 13, HeaderCairnHeight)
        assertEquals(HeaderCairnHeight.value, stone.value * (0.84f * 12 + 1.1f), 0.01f)
        assertEquals(CairnSize.Large.stone, cairnStone(CairnSize.Large, 13, Dp.Unspecified))
    }

    @Test
    fun aStonesWidthFollowsItsTargetFromSevenTenthsToFull() {
        assertEquals(1f, stoneFill(5, null), 0f)
        assertEquals(1f, stoneFill(5, 0), 0f)
        assertEquals(0.7f, stoneFill(0, 12), 0f)
        assertEquals(0.75f, stoneFill(9, 12), 0f)
        assertEquals(1f, stoneFill(20, 12), 0f)
    }
}
