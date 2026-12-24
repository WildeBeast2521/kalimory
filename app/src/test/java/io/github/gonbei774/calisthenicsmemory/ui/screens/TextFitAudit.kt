package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.Hyphens

/**
 * Every text on screen whose words do not fit the space it was given (cut off, or shortened with
 * "…", or losing words to a line limit), as the large font sizes in Android's settings make it. One line per text.
 */
internal fun textFitProblems(compose: SemanticsNodeInteractionsProvider): List<String> {
    val texts = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
    return texts.mapNotNull { node ->
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        val layout = results.firstOrNull() ?: return@mapNotNull null
        val shortened = (0 until layout.lineCount).any { layout.isLineEllipsized(it) }
        // A line wider than the text's box, or below its bottom, is cut off on screen. Centred and
        // right-aligned lines are placed within the width offered, so compare widths, not edges.
        val cut = (0 until layout.lineCount).any { line ->
            layout.getLineRight(line) - layout.getLineLeft(line) > layout.size.width + 1 ||
                layout.getLineBottom(line) > layout.size.height + 1
        }
        // Text clipped by its own box, or with lines dropped by maxLines: nothing is ellipsized, yet
        // the reader loses words ("Not worked" shown as "Not"). FitText once passed this audit.
        val dropped = (layout.lineCount > 0 && layout.getLineEnd(layout.lineCount - 1, visibleEnd = false) < layout.layoutInput.text.length)
        // A word split across two lines ("Mo" / "n") means the space is too narrow for it.
        val source = layout.layoutInput.text.text
        val hyphenated = layout.layoutInput.style.hyphens == Hyphens.Auto
        val splitWord = !hyphenated && (0 until layout.lineCount - 1).any { line ->
            val end = layout.getLineEnd(line)
            end in 1 until source.length && source[end - 1].isLetterOrDigit() && source[end].isLetterOrDigit()
        }
        if (!shortened && !cut && !splitWord && !dropped) return@mapNotNull null
        val text = source.replace("\n", " ")
        val what = when {
            shortened -> "is shortened with …"
            splitWord -> "splits a word across lines"
            dropped && !cut -> "loses words to a line limit or clipping"
            else -> "is cut off"
        }
        "\"${text.take(60)}\" $what"
    }
}
