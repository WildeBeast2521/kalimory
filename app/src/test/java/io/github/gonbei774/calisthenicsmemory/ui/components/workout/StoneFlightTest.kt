package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Set complete (docs/ux.md): the stone lands first, and only then does a best turn into its burst. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class StoneFlightTest {
    @get:Rule
    val compose = createComposeRule()

    private fun launchAndLand(personalBest: Boolean): StoneFlight {
        val flight = StoneFlight().apply { target = Offset(100f, 100f) }
        compose.mainClock.autoAdvance = false
        compose.setContent { CalisthenicsMemoryTheme { StoneFlightLayer(flight) } }
        compose.runOnIdle { flight.launch(Offset(100f, 400f), personalBest) }
        compose.waitForIdle()
        var frames = 0
        while (flight.landings == 0 && frames++ < 300) compose.mainClock.advanceTimeByFrame()
        assertEquals(1, flight.landings)
        // The landing and what follows it are one step; let it take effect.
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        return flight
    }

    @Test fun `a best lands as its stone, then becomes the burst, then joins the pile`() {
        val flight = launchAndLand(personalBest = true)
        assertTrue(flight.bursting)
        assertTrue("the cairn holds the stone back meanwhile", flight.inFlight)
        compose.mainClock.advanceTimeBy(5_000)
        assertFalse(flight.bursting)
        assertFalse(flight.inFlight)
        assertEquals(1, flight.landings)
    }

    @Test fun `any other stone joins the pile as it lands`() {
        val flight = launchAndLand(personalBest = false)
        assertFalse(flight.bursting)
        assertFalse(flight.inFlight)
    }

    @Test fun `an outline half way between two circles is the circle between them`() {
        val large = stoneOutline(Path().apply { addOval(Rect(0f, 0f, 1f, 1f)) })
        val small = stoneOutline(Path().apply { addOval(Rect(0.25f, 0.25f, 0.75f, 0.75f)) })
        large.forEach { assertEquals(0.5f, it, 0.01f) }
        small.forEach { assertEquals(0.25f, it, 0.01f) }
        val between = blendedOutline(large, small, 0.5f).getBounds()
        assertEquals(0.75f, between.width, 0.02f)
        assertEquals(0.75f, between.height, 0.02f)
    }
}
