package io.github.gonbei774.calisthenicsmemory.ui.design.motion

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

/** Kalimory's own motion on top of the expressive motion scheme (docs/ux.md). */
object KalMotion {
    /** A stone landing on the cairn: lively, a little overshoot. */
    fun <T> landing(): SpringSpec<T> = spring(dampingRatio = 0.5f, stiffness = 500f)

    const val PulseMillis = 360
    const val PhaseColorMillis = 600
    /** Choosing another theme. */
    const val ThemeMillis = 300
    const val RollMillis = 500
    const val CountUpMillis = 800

    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
}
