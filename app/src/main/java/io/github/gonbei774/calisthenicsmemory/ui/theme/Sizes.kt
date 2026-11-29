package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.ui.unit.dp

/**
 * Fixed sizes with a name. [Spacing] is the gap between things; this is the size of the things.
 * A value that fits an element here is used from here, not typed again as a literal.
 */
object Sizes {
    /** The smallest touch target. */
    val touch = 48.dp
    /** The shortest list row. */
    val row = 56.dp
    /** A step button of a stepper. */
    val stepButton = 48.dp
    /** The width of a stepper's number, wide enough for four digits at a large font. */
    val stepperValue = 72.dp
    /** A round badge at the start of a row. */
    val badge = 40.dp
    val icon = 24.dp
    /** An icon inside a button. */
    val iconInButton = 18.dp
    /** Space left under the last item of a list that has a floating button. */
    val fabClearance = 96.dp
    /** One segment of a rung bar, and the gap between segments. */
    val rung = 6.dp
    val rungGap = 3.dp
    /** A hairline: the outline of a ghost, a divider. */
    val hairline = 1.dp
}
