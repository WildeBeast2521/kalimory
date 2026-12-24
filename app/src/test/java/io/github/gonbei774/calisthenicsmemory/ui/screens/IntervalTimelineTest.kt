package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The picture under an interval program, in its editor and in its list row. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h731dp-xhdpi")
class IntervalTimelineTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `three rounds draw three work pieces with two rests between them`() {
        var work = 0
        var rest = 0
        compose.setContent {
            CalisthenicsMemoryTheme {
                work = LocalKalColors.current.workNumeral.toArgb()
                rest = LocalKalColors.current.restNumeral.toArgb()
                Box(Modifier.width(360.dp).testTag("timeline")) {
                    IntervalTimeline(work = 40, rest = 20, rounds = 3, roundRest = 60, exercises = 1)
                }
            }
        }
        compose.waitForIdle()
        val picture = compose.onNodeWithTag("timeline").captureToImage().asAndroidBitmap()
        // One letter for each pixel of the middle row; a gap between two pieces ends a run.
        val row = (0 until picture.width).joinToString("") {
            when (picture.getPixel(it, picture.height / 2)) {
                work -> "W"
                rest -> "R"
                else -> " "
            }
        }
        val pieces = Regex("W+|R+").findAll(row).joinToString("") { it.value.take(1) }
        assertEquals("WRWRW", pieces)
    }
}
