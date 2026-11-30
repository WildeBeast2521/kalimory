package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/**
 * A single choice as an Expressive connected button group: the buttons sit edge to edge, and the
 * selected one rounds fully and fills. With [allowNone], tapping the selected option clears it.
 * With [fill], the group spans the width and the options share it; without it, each option takes
 * its own width, so the group can sit in a scrolling row.
 */
@Composable
fun <T> ConnectedChoices(
    options: List<T>,
    selected: T?,
    onSelect: (T?) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    // Read aloud instead of a short visible label, such as "4 of 7 days" for "4".
    description: (@Composable (T) -> String)? = null,
    allowNone: Boolean = false,
    fill: Boolean = true,
) {
    // A label wider than its share of the row used to shrink ("Not worked" next to "Sets"), so the
    // neighbours came out in different sizes, or it was cut to "Not" at 200 %. The options flow into
    // as many per row as fit at full size: all in one row, then two by two, then one under another.
    if (fill) {
        BoxWithConstraints(modifier.fillMaxWidth()) {
            val measurer = rememberTextMeasurer()
            val style = MaterialTheme.typography.labelLarge
            val labels = options.map { label(it) }
            val density = LocalDensity.current
            val longest = with(density) { labels.maxOfOrNull { measurer.measure(it, style).size.width }?.toDp() ?: 0.dp }
            val gap = ButtonGroupDefaults.ConnectedSpaceBetween
            // The button's own padding is 8 dp on each side.
            fun fits(perRow: Int) = longest + 16.dp <= (maxWidth - gap * (perRow - 1)) / perRow
            val widest = (options.size downTo 1).firstOrNull { fits(it) } ?: 1
            // Four options that do not fit in a row are two by two, not three and an orphan.
            val perRow = if (options.size % widest == 0) widest else (widest - 1 downTo 2).firstOrNull { options.size % it == 0 } ?: widest
            Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(gap)) {
                options.indices.chunked(perRow).forEach { rowIndices ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        rowIndices.forEachIndexed { position, index ->
                            val option = options[index]
                            val checked = option == selected
                            val spoken = description?.invoke(option)
                            ToggleButton(
                                checked = checked,
                                onCheckedChange = { onSelect(if (checked && allowNone) null else option) },
                                modifier = Modifier.weight(1f).semantics {
                                    role = Role.RadioButton
                                    if (spoken != null) contentDescription = spoken
                                },
                                shapes = when {
                                    position == 0 && rowIndices.size > 1 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    position == rowIndices.lastIndex && rowIndices.size > 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                },
                                // The unselected state sits on a higher surface than the cards under it, or it vanishes in dark.
                                colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            ) { Text(labels[index], style = style, textAlign = TextAlign.Center) }
                        }
                    }
                }
            }
        }
        return
    }
    Row(
        (if (fill) modifier.fillMaxWidth() else modifier).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, option ->
            val checked = option == selected
            val spoken = description?.invoke(option)
            ToggleButton(
                checked = checked,
                onCheckedChange = { onSelect(if (checked && allowNone) null else option) },
                modifier = (if (fill) Modifier.weight(1f) else Modifier)
                    .semantics {
                        role = Role.RadioButton
                        if (spoken != null) contentDescription = spoken
                    },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                // The unselected state sits on a higher surface than the cards under it, or it vanishes in dark.
                colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                // Narrow padding so up to six options fit a phone width.
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
            ) {
                // Long labels ("Follow system" beside three others) shrink before they are cut.
                FitText(label(option), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
