package io.github.gonbei774.calisthenicsmemory.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * The app's motion, in one place. Motion has a job: a press answers a touch, a state change shows
 * what changed, a page shows where you went, a rung fills when work is done. Nothing loops except a
 * running clock, no list staggers, and nothing bounces on data. With the system's animations off
 * ([motionEnabled] is false) everything shows its end state at once.
 */
object Motion {
    /** Entering content decelerates and leaving content accelerates (Material's emphasized curves). */
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** A change of state: a switch, a selection, a chip. */
    const val STATE_MS = 200

    /** A rung or segment filling when work is done. */
    const val RUNG_MS = 250

    const val PAGE_ENTER_MS = 400
    const val PAGE_FADE_IN_MS = 250
    const val PAGE_FADE_IN_DELAY_MS = 50
    const val PAGE_EXIT_MS = 250
    const val PAGE_FADE_OUT_MS = 150

    /** Peer tabs fade through instead of sliding. */
    const val TAB_IN_MS = 210
    const val TAB_IN_DELAY_MS = 90
    const val TAB_OUT_MS = 90
}

/**
 * Whether the system's animations are on: false when "Remove animations" or the animator duration
 * scale is 0. Read once per composition site; this is the only place the setting is read.
 */
@Composable
fun motionEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }
}
