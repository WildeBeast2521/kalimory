package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/** The outline of what will appear once there is something, drawn quietly above an empty screen's message. */
enum class EmptyGhost { Rows, Rungs, Chart }

/**
 * What a list shows when it has nothing yet: a ghost outline of what will appear, one sentence that
 * says what is empty (never which button to tap), and the button for the obvious next step. The
 * action is required: an empty screen is an invitation, not a dead end. It sits near the top of the
 * screen under the title, not floating in the middle of an empty page.
 */
@Composable
fun EmptyState(
    text: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    ghost: EmptyGhost = EmptyGhost.Rows,
) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.xxl, start = Spacing.xl, end = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            Ghost(ghost)
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            FilledTonalButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/** Decoration only: TalkBack skips it, and the message below says everything. */
@Composable
private fun Ghost(kind: EmptyGhost) {
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth().clearAndSetSemantics {}, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        when (kind) {
            EmptyGhost.Rows -> repeat(3) {
                Box(Modifier.fillMaxWidth().height(Sizes.row).border(Sizes.hairline, line, MaterialTheme.shapes.large))
            }
            EmptyGhost.Rungs -> Rungs(rungStates(total = 7, done = 0), description = null)
            EmptyGhost.Chart -> Canvas(Modifier.fillMaxWidth().height(Sizes.row * 2)) {
                val stroke = Stroke(Sizes.hairline.toPx(), cap = StrokeCap.Round)
                drawLine(line, Offset(0f, 0f), Offset(0f, size.height), stroke.width)
                drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), stroke.width)
                drawLine(
                    line, Offset(size.width * 0.05f, size.height * 0.75f), Offset(size.width * 0.95f, size.height * 0.2f), stroke.width,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(Spacing.s.toPx(), Spacing.s.toPx())),
                )
            }
        }
    }
}
