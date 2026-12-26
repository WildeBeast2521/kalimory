package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepper
import androidx.compose.ui.focus.onFocusChanged
import io.github.gonbei774.calisthenicsmemory.ui.design.component.middleSegmentShapes
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalInfoRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentSurface
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/*
 * The rows of a settings screen. A screen is a few groups, each a heading above one card whose rows sit
 * inside it, as on the Library tab, and every row is built the same way: a leading icon, a title with an
 * optional description under it, and a control at the end. A heading sits on the card's left edge, and a
 * row without an icon has no empty icon slot (docs/ux.md).
 */

/** One card that holds related rows, for a screen whose title already names them. */
@Composable
fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.xs), content = content)
    }
}

/** A heading above one card that holds related rows. */
@Composable
fun SettingsGroup(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { heading() },
        )
        SegmentGroup(content = content)
    }
}

/**
 * One row: [icon], [title], an optional [description] and a [trailing] control. With [onClick] the whole
 * row is the button; otherwise the control inside it is.
 */
@Composable
fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val leading: (@Composable () -> Unit)? = icon?.let { { Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) } }
    if (onClick != null) {
        KalListRow(title, middleSegmentShapes(), onClick, modifier, description, leading, trailing, enabled = enabled)
    } else {
        KalInfoRow(title, middleSegmentShapes(), modifier, description, leading, trailing, enabled)
    }
}

/** A row that opens somewhere: the chevron says so. */
@Composable
fun SettingLinkRow(title: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, description: String? = null) {
    SettingRow(
        title = title, modifier = modifier, icon = icon, description = description, onClick = onClick,
        trailing = { Icon(AppIcons.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
    )
}

/**
 * An on/off setting: the whole row toggles, and TalkBack reads one control with its state. With [onTest],
 * a button to try the cue sits on a line of its own under the text, while [testShown].
 */
@Composable
fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    enabled: Boolean = true,
    onTest: (() -> Unit)? = null,
    testShown: Boolean = true,
    testLabel: String? = null,
) {
    val row: @Composable (Modifier) -> Unit = { outer ->
        SettingRow(
            title = title, icon = icon, description = description, enabled = enabled,
            modifier = outer.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange),
            trailing = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        )
    }
    if (onTest == null) return row(modifier)
    SegmentSurface(modifier) {
        row(Modifier)
        if (testShown) {
            // Past the row's padding and icon, so it starts where the title does.
            val start = if (icon == null) KalSpace.m else KalSpace.m + KalSpace.l + KalSpace.s
            KalTonalButton(
                testLabel ?: stringResource(R.string.settings_cue_test), onTest,
                Modifier.padding(start = start, end = KalSpace.m, bottom = KalSpace.s), icon = AppIcons.Play,
            )
        }
    }
}

/**
 * An on/off setting with a number: while it is on, a − value + stepper sits under it, so the value is not
 * a dialog hidden behind a row that looks like a plain switch.
 */
@Composable
fun SettingValueRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    value: Int,
    onValueChange: (Int) -> Unit,
    unit: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    description: String? = null,
    min: Int = 1,
    max: Int = 999,
    step: Int = 1,
    /** Seconds shown and stepped as minutes and seconds, as a rest is everywhere else. */
    clock: Boolean = false,
) {
    SegmentSurface(modifier) {
        SettingSwitchRow(title = title, checked = checked, onCheckedChange = onCheckedChange, icon = icon, description = description)
        if (checked && clock) {
            KalStepper(
                value = value,
                onValueChange = onValueChange,
                range = min..max,
                valueText = "%d:%02d".format(value / 60, value % 60),
                unit = "",
                decreaseLabel = stringResource(R.string.nav_step_decrement),
                increaseLabel = stringResource(R.string.nav_step_increment),
                step = step,
                label = title,
                modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s),
            )
        } else if (checked) {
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
                modifier = Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s)
                    .onFocusChanged { if (!it.hasFocus) text = value.toString() },
            )
        }
    }
}

/** A setting chosen from a few options shown in place, under its title. */
@Composable
fun SettingChoiceRow(
    title: String,
    description: String?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    choices: @Composable () -> Unit,
) {
    SegmentSurface(modifier) {
        SettingRow(title = title, icon = icon, description = description)
        Column(Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.m)) { choices() }
    }
}
