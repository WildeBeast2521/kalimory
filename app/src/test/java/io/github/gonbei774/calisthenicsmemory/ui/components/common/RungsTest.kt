package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertIsDisplayed
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class RungsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `done sets come first, then the one happening now, then those ahead`() {
        assertEquals(listOf(RungState.Done, RungState.Done, RungState.Now, RungState.Ahead), rungStates(total = 4, done = 2, now = true))
        assertEquals(listOf(RungState.Done, RungState.Ahead, RungState.Ahead), rungStates(total = 3, done = 1))
    }

    @Test fun `more done than total is capped and nothing is now when all are done`() {
        assertEquals(List(3) { RungState.Done }, rungStates(total = 3, done = 5, now = true))
        assertEquals(emptyList<RungState>(), rungStates(total = -1, done = 0))
    }

    @Test fun `the bar is one item with a spoken description`() {
        compose.setContent {
            CalisthenicsMemoryTheme { Rungs(rungStates(3, 1, now = true), description = "1 of 3 sets done") }
        }
        compose.onNodeWithContentDescription("1 of 3 sets done").assertIsDisplayed()
    }

    @Test fun `a fraction fills in proportion and is full only at 1`() {
        assertEquals(0, fractionRungs(0f).count { it == RungState.Done })
        assertEquals(3, fractionRungs(0.37f).count { it == RungState.Done })
        assertEquals(9, fractionRungs(0.99f).count { it == RungState.Done })
        assertEquals(10, fractionRungs(1f).count { it == RungState.Done })
        assertEquals(RungState.Now, fractionRungs(0.5f, now = true)[5])
        assertEquals(0, fractionRungs(1f, now = true).count { it == RungState.Now })
    }
}
