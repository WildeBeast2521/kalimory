package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.ui.focus.onFocusChanged
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSwitchRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * A [KalSwitchRow] that has a number: while the setting is on, a − value + stepper sits under it, so the
 * value is never a field hidden in the same line as the switch (a row that looked like a plain switch).
 * The number stays typeable; an empty field keeps the last value until a number is typed.
 */
@Composable
fun SwitchValueRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    value: Int,
    onValueChange: (Int) -> Unit,
    unit: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    min: Int = 1,
    max: Int = 999,
    step: Int = 1,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        KalSwitchRow(title, description, checked, onCheckedChange, horizontalPadding = 0.dp)
        if (checked) {
            var text by remember(value) { mutableStateOf(value.toString()) }
            NumberStepper(
                value = text,
                onValueChange = { typed ->
                    text = typed
                    typed.toIntOrNull()?.takeIf { it in min..max }?.let(onValueChange)
                },
                unit = unit,
                step = step,
                min = min,
                max = max,
                // A number that is out of range is not kept, so leaving the field shows the one that is.
                modifier = Modifier.onFocusChanged { if (!it.hasFocus) text = value.toString() },
            )
        }
    }
}
