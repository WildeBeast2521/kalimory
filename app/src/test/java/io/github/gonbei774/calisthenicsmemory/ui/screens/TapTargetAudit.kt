package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FAB_TAG
import kotlin.math.abs

/**
 * Every element on screen that can be tapped, checked for what TalkBack and touch need: a label (a
 * text, a description or a state), a touch area of at least 48 × 48 dp, and a place on screen where
 * neither the window's edge nor a floating button takes it away. Returns one line per problem.
 */
internal fun tapTargetProblems(compose: SemanticsNodeInteractionsProvider, density: Density): List<String> {
    val minPx = with(density) { 48.dp.toPx() } - 0.5f
    val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
    val neighbours = nodes.map { it.boundsInRoot }
    val fabs = nodes.filter { it.isFab() }
    return touchingButtons(nodes, density) + nodes.mapNotNull { node ->
        val config = node.config
        val label = listOfNotNull(
            config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text },
            config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" "),
            config.getOrNull(SemanticsProperties.StateDescription),
        ).joinToString(" ").trim()
        // An element cut off by scrolling is clipped, so its size is not measured.
        val shape = node.boundsInRoot
        val clipped = shape.width < node.size.width - 1 || shape.height < node.size.height - 1
        // The window's edge cuts an element the same way (its widened touch area is cut as well).
            || node.boundsInWindow.height < node.size.height - 1 || node.boundsInWindow.width < node.size.width - 1
        val touch = if (clipped) null else effectiveTouchArea(shape, node.touchBoundsInRoot, neighbours)
        val found = listOfNotNull(
            "cut by the window edge".takeIf { cutByWindow(node) },
            "under the floating button".takeIf { !node.isFab() && fabs.any { fab -> covers(fab, node, minPx) } },
            "no label".takeIf { label.isEmpty() },
            touch?.let { "touch area ${it.width.toInt()}×${it.height.toInt()} px, under 48 dp" }
                ?.takeIf { touch.width < minPx || touch.height < minPx },
        )
        if (found.isEmpty()) null else "\"${label.take(50)}\" — ${found.joinToString(", ")}"
    }
}

private fun SemanticsNode.isFab() = config.getOrNull(SemanticsProperties.TestTag) == FAB_TAG

/**
 * Cut by the window where nothing scrolls it back into view: a real fault, not a scroll position.
 * Only scrolling along the cut helps, so a button cut at the side of a page that scrolls down counts.
 */
private fun cutByWindow(node: SemanticsNode): Boolean {
    val seen = node.boundsInWindow
    val ancestors = generateSequence(node) { it.parent }.toList()
    val scrollsDown = ancestors.any { SemanticsProperties.VerticalScrollAxisRange in it.config }
    val scrollsSideways = ancestors.any { SemanticsProperties.HorizontalScrollAxisRange in it.config }
    val cutHeight = seen.height < node.size.height - 1
    val cutWidth = seen.width < node.size.width - 1
    // Wholly out of view, both are zero and either direction may bring it back.
    if (seen.height <= 0f || seen.width <= 0f) return (cutHeight || cutWidth) && !scrollsDown && !scrollsSideways
    return cutHeight && !scrollsDown || cutWidth && !scrollsSideways
}

/**
 * Whether the floating [button] lies over [node] as the screen is first seen, wherever it could be scrolled to later. A
 * button may not be covered at all; a row or card only so far that a full touch target stays free.
 */
private fun covers(button: SemanticsNode, node: SemanticsNode, minPx: Float): Boolean {
    // A sheet or dialog is a window of its own, in front of the button.
    if (button.root !== node.root) return false
    val fab = button.boundsInRoot
    val shape = node.boundsInRoot
    val overlap = shape.intersect(fab)
    // A few pixels are rounding or a shadow, as in layoutProblems.
    if (overlap.width <= 8 || overlap.height <= 8) return false
    if (node.config.getOrNull(SemanticsProperties.Role) == Role.Button) return true
    val freeWidth = maxOf(fab.left - shape.left, shape.right - fab.right)
    val freeHeight = maxOf(fab.top - shape.top, shape.bottom - fab.bottom)
    return freeWidth < minPx && freeHeight < minPx
}

/**
 * The area that really answers a touch. Compose widens a small target towards 48 dp ([widened]),
 * but where a neighbouring target's shape is nearer, a touch in between goes to the nearer one, so
 * the widened area stops halfway to each neighbour. Targets inside one another (a button on a
 * card) are not neighbours.
 */
internal fun effectiveTouchArea(shape: Rect, widened: Rect, others: List<Rect>): Rect {
    var left = widened.left; var top = widened.top; var right = widened.right; var bottom = widened.bottom
    for (other in others) {
        if (other == shape || other.contains(shape) || shape.contains(other)) continue
        val sameRow = other.top < bottom && other.bottom > top
        val sameColumn = other.left < right && other.right > left
        if (sameRow && other.left >= shape.right && other.left < right) right = maxOf(shape.right, (shape.right + other.left) / 2)
        if (sameRow && other.right <= shape.left && other.right > left) left = minOf(shape.left, (shape.left + other.right) / 2)
        if (sameColumn && other.top >= shape.bottom && other.top < bottom) bottom = maxOf(shape.bottom, (shape.bottom + other.top) / 2)
        if (sameColumn && other.bottom <= shape.top && other.bottom > top) top = minOf(shape.top, (shape.top + other.bottom) / 2)
    }
    return Rect(left, top, right, bottom)
}

private fun Rect.contains(other: Rect) =
    left <= other.left && top <= other.top && right >= other.right && bottom >= other.bottom

/**
 * Two buttons side by side or one above the other need a gap (4 dp at least), or a press can land on the wrong
 * one and the pair reads as one block. Buttons inside one another are not neighbours; segmented choices are
 * not buttons (they are radio buttons and tabs), and a strip of five or more equal cells (the calendar) is flush by design.
 */
internal fun touchingButtons(nodes: List<SemanticsNode>, density: Density, minGapDp: Float = 4f): List<String> {
    val gap = with(density) { minGapDp.dp.toPx() }
    val buttons = nodes.filter { it.config.getOrNull(SemanticsProperties.Role) == Role.Button }
        .filter { n -> n.boundsInRoot.width >= n.size.width - 1 && n.boundsInRoot.height >= n.size.height - 1 }
    fun label(n: SemanticsNode) = n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
        ?: n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: "?"
    fun stripCells(r: Rect) = buttons.count { abs(it.boundsInRoot.top - r.top) < 2f && abs(it.boundsInRoot.height - r.height) < 2f }
    val problems = mutableListOf<String>()
    for (i in buttons.indices) for (j in i + 1 until buttons.size) {
        val a = buttons[i].boundsInRoot; val b = buttons[j].boundsInRoot
        if (a.contains(b) || b.contains(a)) continue
        // A strip or grid of five or more cells in one row (the calendar's days) is flush by design.
        if (stripCells(a) >= 5 && abs(a.top - b.top) < 2f && abs(a.height - b.height) < 2f) continue
        val horizontalGap = maxOf(b.left - a.right, a.left - b.right)
        val verticalGap = maxOf(b.top - a.bottom, a.top - b.bottom)
        // Touching or overlapping: closer than the gap on both axes at once.
        if (horizontalGap < gap && verticalGap < gap) {
            problems += "\"${label(buttons[i]).take(30)}\" and \"${label(buttons[j]).take(30)}\" touch (gap ${maxOf(horizontalGap, verticalGap).toInt()} px, under 4 dp)"
        }
    }
    return problems
}
