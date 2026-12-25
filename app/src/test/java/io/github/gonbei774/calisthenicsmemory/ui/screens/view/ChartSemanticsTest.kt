package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.util.Locale

/** A chart is a picture; a screen reader gets its date range, latest and highest values instead. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class ChartSemanticsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `the line chart says what it shows`() {
        compose.setContent {
            CalisthenicsMemoryTheme {
                Box(Modifier.size(300.dp)) {
                    DayChart(
                        title = "Reps per day",
                        data = listOf(GraphDataPoint("2026-03-01", 10f), GraphDataPoint("2026-03-05", 16f), GraphDataPoint("2026-03-09", 14f)),
                        period = null,
                        scale = { calculateYAxisLabels(0f, yAxisTop(it)) },
                        format = { "${it.toInt()} reps" },
                        emptyHint = "",
                    )
                }
            }
        }
        compose.onNodeWithContentDescription("Chart from ${formatStoredDate("2026-03-01", Locale.US)} to ${formatStoredDate("2026-03-09", Locale.US)}. Latest 14, highest 16.").assertExists()
    }

    @Test fun `a date that cannot be read leaves its point out`() {
        compose.setContent {
            CalisthenicsMemoryTheme {
                DayChart(
                    title = "Reps per day",
                    data = listOf(GraphDataPoint("2026-03-01", 10f, valueLeft = 8f, distanceCm = 40f), GraphDataPoint("soon", 12f)),
                    period = null,
                    scale = { calculateYAxisLabels(0f, yAxisTop(it)) },
                    format = { "${it.toInt()} reps" },
                    emptyHint = "",
                )
            }
        }
        compose.onNodeWithContentDescription("Chart from", substring = true).performTouchInput { click() }.captureToImage()
        compose.onNodeWithText("Distance").assertExists()
    }

    @Test fun `a year of weekly bars is drawn and read by touch, right to left too`() {
        val weeks = (0L until 52L).map { VolumeWeek(LocalDate.of(2026, 1, 5).plusWeeks(it), 100f + it, 90f, 80f) }
        compose.setContent {
            CalisthenicsMemoryTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Box(Modifier.size(300.dp)) { VolumeBars(weeks) } }
            }
        }
        val chart = compose.onNodeWithContentDescription("Volume per day", substring = true)
        val before = chart.captureToImage().toPixelMap()
        val after = chart.performTouchInput { click() }.captureToImage().toPixelMap()
        val changed = (0 until before.height).any { y -> (0 until before.width).any { x -> before[x, y] != after[x, y] } }
        assertTrue("touching the chart shows a value", changed)
    }
}
