package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import android.graphics.Rect
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect as Bounds
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import kotlin.math.hypot
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What every dial keeps to, whatever it shows: a number that fills the ring without touching it, and is never covered. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h842dp-xhdpi")
class WorkoutDialSizeTest {
    @get:Rule
    val compose = createComposeRule()

    private fun bounds(tag: String): Bounds =
        compose.onNode(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private var value by mutableStateOf("8")
    private var paused by mutableStateOf(false)

    private fun show(fold: Rect? = null) = compose.setContent {
        CalisthenicsMemoryTheme {
            CompositionLocalProvider(LocalWorkoutToolbar provides { WorkoutToolbar(paused, {}, {}) }) {
                WorkoutStage(
                    context = { Text("Push-up") },
                    hero = { TimerDial(0.5f, value, WorkoutTone.rest, paused, {}, phaseLabel = "Rest", targetLabel = "of 1:30") },
                    actions = { RestToolbar({}, {}, {}) },
                    fold = fold,
                )
            }
        }
    }

    @Test
    fun everyNumberFillsItsRingWithoutTouchingIt() {
        show()
        // Overtime and rests of ten minutes are the longest a dial shows.
        listOf("8", "88", "+88", "240", "8:00", "+120", "10:00", "+1:28").forEach {
            value = it
            compose.mainClock.advanceTimeBy(1_000)
            val ring = bounds("dialRing").width
            val number = bounds("dialNumeral")
            val diagonal = hypot(number.width, number.height * 0.63f) / ring
            assertTrue("$it spans $diagonal of its ring", diagonal in (if (it.length == 1) 0.4f else 0.6f)..0.77f)
        }
    }

    @Test
    fun aPausedNumberIsNotCovered() {
        paused = true
        show()
        listOf("17", "1:17", "+1:28").forEach {
            value = it
            compose.mainClock.advanceTimeBy(1_000)
            val number = bounds("dialNumeral")
            // Below the digits themselves, which are 0.63 of their line, and inside the ring's stroke.
            val badge = bounds("dialPaused")
            assertTrue("$it: the play badge covers the number", badge.top >= number.center.y + number.height * 0.63f / 2)
            assertTrue("$it: the play badge touches the ring", badge.bottom <= bounds("dialRing").bottom - 16 * compose.density.density)
        }
    }

    @Test
    fun aHalfOpenFoldGivesTheDialTheWholeUpperHalf() {
        val d = 2
        show(Rect(0, 421 * d, 411 * d, 421 * d))
        compose.waitForIdle()
        val ring = bounds("dialRing")
        assertTrue("the ring is ${ring.width / d} dp", ring.width / d >= 340)
        assertTrue("the ring crosses the hinge", ring.bottom <= 421 * d)
    }
}
