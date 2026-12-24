package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FAB_TAG

/**
 * What the text and tap audits cannot see: two things drawn on top of each other. One line per problem.
 *  - A tappable element overlapping another that does not contain it (Today's button covered "See
 *    progress"; a touch lands on only one of them).
 *  - Text running past the left or right edge of the window.
 * Parts scrolled out of view are skipped: their bounds are clipped, so they are not measured.
 */
internal fun layoutProblems(compose: SemanticsNodeInteractionsProvider, windowWidthPx: Int): List<String> {
    val problems = mutableListOf<String>()
    // A floating button sits over content at rest; whether content can scroll clear of it is fabClearanceProblems.
    val taps = compose.onAllNodes(hasClickAction() and !hasTestTag(FAB_TAG), useUnmergedTree = false).fetchSemanticsNodes()
        .filter { it.boundsInRoot.width > 0 && it.boundsInRoot.height > 0 }
    for (i in taps.indices) for (j in i + 1 until taps.size) {
        val a = taps[i].boundsInRoot
        val b = taps[j].boundsInRoot
        if (a.contains(b) || b.contains(a)) continue
        val overlap = a.intersect(b)
        // A few pixels of overlap are rounding or a shadow; a hand's width is a covered control.
        if (overlap.width > 8 && overlap.height > 8) problems += "${label(taps[i])} overlaps ${label(taps[j])}"
    }
    val texts = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
    for (node in texts) {
        val bounds = node.boundsInRoot
        if (bounds.width <= 0) continue
        if (bounds.left < -1f || bounds.right > windowWidthPx + 1f) problems += "\"${text(node).take(40)}\" runs past the screen edge"
    }
    return problems.distinct()
}

private fun Rect.contains(other: Rect) = left <= other.left + 1 && top <= other.top + 1 && right >= other.right - 1 && bottom >= other.bottom - 1

private fun text(node: SemanticsNode) =
    node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()

private fun label(node: SemanticsNode): String {
    val t = text(node).ifEmpty { node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ").orEmpty() }
    return "\"${t.take(40)}\""
}

/**
 * With a floating button on screen: scroll the content to its end, then nothing tappable or readable
 * may sit under the button. Today's button covered "See progress" at the end of the list in all
 * three themes. Empty when the screen has no floating button.
 */
internal fun fabClearanceProblems(compose: SemanticsNodeInteractionsProvider): List<String> {
    if (compose.onAllNodes(hasTestTag(FAB_TAG)).fetchSemanticsNodes().isEmpty()) return emptyList()
    val scrollers = compose.onAllNodes(hasScrollAction())
    // Content that does not scroll is already at its end.
    if (scrollers.fetchSemanticsNodes().isNotEmpty()) repeat(8) { scrollers.onFirst().performTouchInput { swipeUp() } }
    val fab = compose.onAllNodes(hasTestTag(FAB_TAG)).fetchSemanticsNodes().first().boundsInRoot
    val others = compose.onAllNodes(hasClickAction() and !hasTestTag(FAB_TAG), useUnmergedTree = false).fetchSemanticsNodes() +
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes()
    // The extended button's own label sits inside it; that is not content under the button.
    fun inside(r: Rect) = r.left >= fab.left && r.right <= fab.right && r.top >= fab.top && r.bottom <= fab.bottom
    return others.filter { it.boundsInRoot.width > 0 && !inside(it.boundsInRoot) }
        .filter { val o = it.boundsInRoot.intersect(fab); o.width > 8 && o.height > 8 }
        .map { "${label(it)} is under the floating button at the end of the list" }.distinct()
}
