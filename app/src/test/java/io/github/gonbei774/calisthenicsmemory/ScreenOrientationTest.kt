package io.github.gonbei774.calisthenicsmemory

import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_USER
import org.junit.Assert.assertEquals
import org.junit.Test

/** A phone turns only during a workout; a tablet turns everywhere (docs/ux.md). */
class ScreenOrientationTest {
    @Test
    fun onlyWorkoutsAndTabletsTurn() {
        assertEquals(SCREEN_ORIENTATION_PORTRAIT, screenOrientationFor(inWorkout = false, smallestScreenWidthDp = 411))
        assertEquals(SCREEN_ORIENTATION_USER, screenOrientationFor(inWorkout = true, smallestScreenWidthDp = 411))
        assertEquals(SCREEN_ORIENTATION_USER, screenOrientationFor(inWorkout = false, smallestScreenWidthDp = 600))
    }
}
