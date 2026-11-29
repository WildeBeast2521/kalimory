package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.theme.Numerals
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * One statistic: a number in [Numerals.stat] with an optional quiet [unit] on its baseline, and a
 * [label] below. TalkBack reads it as one phrase, "Total sets: 18".
 */
@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier, unit: String? = null) {
    val spoken = listOfNotNull(value, unit).joinToString(" ")
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = "$label: $spoken" }) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(value, Modifier.alignByBaseline(), style = Numerals.stat, color = MaterialTheme.colorScheme.onSurface)
            if (unit != null) {
                Text(unit, Modifier.alignByBaseline(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Tiles side by side that wrap onto the next line when a large font leaves no room, instead of being squeezed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatTiles(modifier: Modifier = Modifier, content: @Composable FlowRowScope.() -> Unit) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
        content = content,
    )
}
