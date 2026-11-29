package io.github.gonbei774.calisthenicsmemory.ui.components.common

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
    // At a large font a word can be wider than its share of the row, and shrinking it out of reach
    // cut "Not worked" to "Not" (body map, 200 %). The options stack and the label wraps instead.
    if (fill && isLargeFontScale()) {
        Column(modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            options.forEach { option ->
                val checked = option == selected
                val spoken = description?.invoke(option)
                ToggleButton(
                    checked = checked,
                    onCheckedChange = { onSelect(if (checked && allowNone) null else option) },
                    modifier = Modifier.fillMaxWidth().semantics {
                        role = Role.RadioButton
                        if (spoken != null) contentDescription = spoken
                    },
                    colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                ) { Text(label(option), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center) }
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
