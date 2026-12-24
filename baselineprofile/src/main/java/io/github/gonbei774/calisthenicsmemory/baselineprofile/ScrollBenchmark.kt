package io.github.gonbei774.calisthenicsmemory.baselineprofile

import android.os.Build
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Frame times while scrolling the exercise catalogue, the longest list a fresh install has
 * (P90 under 16 ms, P99 under 24 ms). Run on an English device.
 */
// shortcut: Today and the Progress list are empty on a fresh install; add them once a benchmark build can seed data.
@RunWith(AndroidJUnit4::class)
class ScrollBenchmark {
    @get:Rule
    val rule = MacrobenchmarkRule()

    @Test
    fun scrollCatalogue() {
        // As in StartupBenchmark: API 29 records no frame timeline.
        assumeTrue(Build.VERSION.SDK_INT >= 31)
        rule.measureRepeated(
            packageName = PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
            startupMode = StartupMode.WARM,
            iterations = 10,
            setupBlock = {
                pressHome()
                startActivityAndWait()
                waitForToday()
                for (label in listOf("Library", "Exercise catalogue")) {
                    checkNotNull(device.wait(Until.findObject(By.text(label)), 5_000L)) { "no $label" }.click()
                    device.waitForIdle()
                }
            },
        ) {
            device.wait(Until.hasObject(By.scrollable(true)), 5_000L)
            // The tallest scroller is the list; the filter chip rows scroll sideways inside it.
            val list = checkNotNull(device.findObjects(By.scrollable(true)).maxByOrNull { it.visibleBounds.height() }) { "no list" }
            // Keeps the fling clear of the system's back gesture at the edges.
            list.setGestureMargin(device.displayWidth / 5)
            list.fling(Direction.DOWN)
            list.fling(Direction.UP)
            device.waitForIdle()
        }
    }
}
