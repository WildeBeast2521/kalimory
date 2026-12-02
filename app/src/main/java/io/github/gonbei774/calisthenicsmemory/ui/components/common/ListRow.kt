package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Dp
import io.github.gonbei774.calisthenicsmemory.ui.theme.Opacity
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * The app's list row: an optional [leading] icon or badge, a [title] with optional [supporting] text
 * that takes the remaining width, and a [trailing] control. A row without a leading part has no empty
 * slot: its text starts at the row's own inset, like a heading's text starts at the page gutter. Rows
 * of one group are either all with a leading part or all without; a group that mixes them passes
 * [leadingSize] so the titles still line up (docs/ux.md, Indentation). With
 * [onClick] the whole row is the button; without it, the controls inside are. A name wraps and is never
 * cut; [titleLines] caps it only where a row must stay short. With [stackTrailing], a trailing control made of buttons moves
 * under the text at a large font, so a name keeps the whole width; small controls such as a switch or
 * a chevron stay at the end. Rows sit in a group card ([SettingsCard], [RowGroup]) without fill of
 * their own.
 */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    leadingSize: Dp? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    titleLines: Int = Int.MAX_VALUE,
    stackTrailing: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val text: @Composable (Modifier) -> Unit = { m ->
        Column(m.alpha(if (enabled) 1f else Opacity.DISABLED)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = titleLines)
            if (supporting != null) {
                Text(supporting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    val slot = leadingSize ?: if (leading != null) Sizes.icon else null
    val lead: @Composable () -> Unit = { if (slot != null) Box(Modifier.size(slot), contentAlignment = Alignment.Center) { leading?.invoke() } }
    val padded = modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = Sizes.row)
        .let { if (onClick != null) it.clickable(enabled = enabled, onClick = onClick) else it }
        .padding(horizontal = Spacing.l, vertical = Spacing.m)
    if (stackTrailing && trailing != null && isLargeFontScale()) {
        Column(padded, verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                lead()
                text(Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { trailing() }
        }
    } else {
        Row(padded, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
            lead()
            text(Modifier.weight(1f))
            trailing?.invoke()
        }
    }
}
