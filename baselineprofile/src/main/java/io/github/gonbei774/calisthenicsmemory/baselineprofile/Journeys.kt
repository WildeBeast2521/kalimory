package io.github.gonbei774.calisthenicsmemory.baselineprofile

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until

const val PACKAGE = "io.github.wildebeast2521.kalimory"
private const val TIMEOUT_MS = 5_000L
private const val GUIDE_TIMEOUT_MS = 1_500L

/**
 * Waits until the primary navigation bar is on screen: Today has drawn its first frame. A fresh
 * install first shows the welcome guide, which is skipped.
 */
fun MacrobenchmarkScope.waitForToday() {
    if (device.wait(Until.hasObject(By.text("Skip")), GUIDE_TIMEOUT_MS) == true) {
        device.findObject(By.text("Skip"))?.click()
    }
    device.wait(Until.hasObject(By.text("Climb")), TIMEOUT_MS)
}

/**
 * Visits each primary destination, the path most people take after launch. Labels are the
 * English ones, so run on an English device.
 */
fun MacrobenchmarkScope.visitDestinations() {
    for (label in listOf("Climb", "Progress", "Library", "Today")) {
        device.findObject(By.text(label))?.click()
        device.waitForIdle()
    }
}

/** Opens Today's Start menu and closes it again: the toggle button and its menu are drawn for the first time. */
fun MacrobenchmarkScope.openStartMenu() {
    val start = device.findObject(By.desc("Start")) ?: return
    start.click()
    device.waitForIdle()
    device.pressBack()
    device.waitForIdle()
}
