package io.github.gonbei774.calisthenicsmemory.ui.design.component

import io.github.gonbei774.calisthenicsmemory.ui.theme.contrastRatio
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.FloatingActionButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FAB_TAG
import io.github.gonbei774.calisthenicsmemory.ui.theme.Opacity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Switch
import androidx.compose.material3.SheetState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipBox
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.RowScope
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

/** One entry of the Start menu. */
data class KalFabAction(val label: String, val icon: ImageVector, val onClick: () -> Unit)

/**
 * The Start button at the top of the side rail. The rail is too narrow for the FAB menu, which it
 * would cut, so the same actions open in the app's dropdown menu beside it.
 */
@Composable
fun KalRailStartFab(actions: List<KalFabAction>, description: String) {
    var open by remember { mutableStateOf(false) }
    // Level with the icons of the rail items below it.
    Box(Modifier.padding(start = KalSpace.m)) {
        FloatingActionButton(
            onClick = { open = true },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.testTag(FAB_TAG),
        ) { Icon(AppIcons.Play, contentDescription = description) }
        KalDropdownMenu(open, { open = false }, actions.map { KalMenuEntry(it.label, it.icon, it.onClick) })
    }
}

/**
 * The Start button on Today: a toggle FAB that opens a menu of what to start. The word "Start" is
 * its [description] for screen readers; the hero card always carries a labelled Start as well.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun KalStartFab(
    actions: List<KalFabAction>,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    // False while the page scrolls down, so the button never sits on what is being read.
    visible: Boolean = true,
) {
    val fixedContainer = MaterialTheme.colorScheme.primaryContainer
    // The toggle button does not pick a content colour to match, and its default vanishes at raised contrast.
    val fixedContent = MaterialTheme.colorScheme.onPrimaryContainer
    FloatingActionButtonMenu(
        expanded = expanded,
        modifier = modifier,
        button = {
            // Long press names the button.
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text(description) } },
                state = rememberTooltipState(),
            ) {
            ToggleFloatingActionButton(
                checked = expanded,
                onCheckedChange = onExpandedChange,
                // The same colour open or closed, so pressing it never drains it.
                containerColor = { fixedContainer },
                modifier = Modifier.animateFloatingActionButton(visible = visible || expanded, alignment = Alignment.BottomEnd)
                    .testTag(FAB_TAG).semantics { contentDescription = description },
            ) { Icon(if (expanded) AppIcons.Close else AppIcons.Play, contentDescription = null, tint = fixedContent) }
            }
        },
    ) {
        // Bottom to top: the first action is the one nearest the thumb.
        actions.asReversed().forEachIndexed { index, a ->
            key(index) {
                FloatingActionButtonMenuItem(
                    onClick = { onExpandedChange(false); a.onClick() },
                    modifier = Modifier.testTag(FAB_TAG),
                    text = { Text(a.label) },
                    icon = { Icon(a.icon, contentDescription = null) },
                )
            }
        }
    }
}

/** A filter or choice chip; selected shows a check, so colour is never the only signal. */
@Composable
fun KalChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) = FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, style = MaterialTheme.typography.labelLarge) },
    modifier = modifier,
    leadingIcon = if (selected) { { Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp)) } } else null,
)

/**
 * The only bottom sheet: choices and short forms (docs/ux.md). It opens fully, pads its
 * content by 24 dp and closes by drag, scrim tap or Back. The content owns its own scrolling.
 * [padded] is off only for a sheet that is a whole list of its own (What's new).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KalSheet(onDismiss: () -> Unit, modifier: Modifier = Modifier, title: String? = null, scrolls: Boolean = false, content: @Composable ColumnScope.() -> Unit) =
    KalSheet(rememberModalBottomSheetState(skipPartiallyExpanded = true), onDismiss, modifier, title, scrolls = scrolls, content = content)

/** The same sheet for a caller that watches its state. */
@ExperimentalMaterial3Api
@Composable
fun KalSheet(
    sheetState: SheetState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    padded: Boolean = true,
    // For a body with no scrolling of its own: without it, a short screen squeezes the last rows together.
    scrolls: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier, sheetState = sheetState) {
        if (title != null) {
            Text(
                title,
                Modifier.fillMaxWidth().padding(horizontal = KalSpace.l).padding(bottom = KalSpace.s).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
        }
        Column(
            (if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .then(if (padded) Modifier.padding(horizontal = KalSpace.l).padding(bottom = KalSpace.l) else Modifier),
            verticalArrangement = Arrangement.spacedBy(KalSpace.m),
        ) { content() }
    }
}


/**
 * Nothing here yet: one outlined stone, a title, a sentence on what will appear, and at most one action.
 * It sits under the screen's title and scrolls with large text.
 */
@Composable
fun KalEmptyState(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(KalSpace.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KalSpace.m),
    ) {
        KalCairn(emptyList(), description = "", cairnSize = CairnSize.Medium, modifier = Modifier.clearAndSetSemantics {})
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        KalTonalButton(actionLabel, onAction)
    }
}

/** Planning progress: wavy while in progress, flat when done. The weekly goal uses it; it is progress, not an achievement. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalProgressBar(progress: () -> Float, modifier: Modifier = Modifier) =
    LinearWavyProgressIndicator(
        progress = progress, modifier = modifier.fillMaxWidth(), waveSpeed = if (motionEnabled()) 30.dp else 0.dp,
        trackColor = MaterialTheme.colorScheme.progressTrack(),
    )

/** The fill must stand out from the track: the default one is nearly the fill's colour at raised contrast in the dark. */
internal fun ColorScheme.progressTrack(): Color =
    if (contrastRatio(primary, secondaryContainer) >= 3) secondaryContainer else surfaceContainerHighest

/** The floating toolbar of the workout: up to four 64 dp icon actions above the primary button. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalWorkoutToolbar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        // 64 dp high, as its buttons: the default padding above and below took height from the dial.
        contentPadding = PaddingValues(horizontal = KalSpace.xs),
        content = content,
    )

/**
 * A setting that is one switch: the whole row toggles, the switch itself is only the picture. A row
 * inside a padded card passes a [horizontalPadding] of zero.
 */
@Composable
fun KalSwitchRow(
    label: String,
    supporting: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = KalSpace.m,
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = KalSpace.minTarget)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = horizontalPadding, vertical = KalSpace.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(KalSpace.m),
    ) {
        Column(Modifier.weight(1f).alpha(if (enabled) 1f else Opacity.DISABLED)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** A workout the system interrupted: continue it, throw it away or leave it for later. Both buttons span the dialog. */
@Composable
fun KalResumeDialog(
    title: String,
    resumeLabel: String,
    discardLabel: String,
    onResume: () -> Unit,
    onDiscard: () -> Unit,
    /** Back: leave with the workout kept. A tap beside the dialog does nothing. */
    onLeave: () -> Unit,
    message: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onLeave,
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(title) },
        text = message,
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(KalSpace.s)) {
                KalButton(resumeLabel, onResume, Modifier.fillMaxWidth())
                KalOutlinedButton(discardLabel, onDiscard, Modifier.fillMaxWidth())
            }
        },
    )
}
