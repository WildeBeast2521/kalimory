package io.github.gonbei774.calisthenicsmemory.ui.design.space

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Spacing on a 4 dp grid, and the workout's reach sizes (docs/ux.md). Screens read these, never dp literals. */
@Immutable
object KalSpace {
    val hair: Dp = 2.dp
    val xxs: Dp = 4.dp
    val xs: Dp = 8.dp
    val s: Dp = 12.dp
    val m: Dp = 16.dp
    val l: Dp = 24.dp
    val xl: Dp = 32.dp
    val xxl: Dp = 48.dp
    val giant: Dp = 64.dp

    /** The smallest tap target, counting Compose's widening. */
    val minTarget: Dp = 48.dp
    val workoutPrimaryHeight: Dp = 96.dp
    val workoutSecondaryHeight: Dp = 64.dp
    val workoutCompactSecondaryHeight: Dp = 56.dp
    // The workout's context and action zones are at least this high, so the dial and the main button
    // stay where they are from phase to phase.
    /** The least height of the small top bar. */
    val barHeight: Dp = 64.dp
    /** The collapsed large bar at large text, with room for two lines. */
    val barHeightLargeText: Dp = 112.dp
    val workoutContextHeight: Dp = 156.dp
    val workoutShortContextHeight: Dp = 112.dp
    val workoutCompactContextHeight: Dp = 88.dp
    val workoutActionsHeight: Dp = 248.dp
    val workoutCompactActionsHeight: Dp = 192.dp
    val workoutEffortHeight: Dp = 88.dp
}
