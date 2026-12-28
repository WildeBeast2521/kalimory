package io.github.gonbei774.calisthenicsmemory.ui.design.component

import io.github.gonbei774.calisthenicsmemory.ui.theme.enterStagger
import androidx.compose.foundation.layout.Box
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Shape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import io.github.gonbei774.calisthenicsmemory.ui.theme.Opacity
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxWidth
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace

/**
 * A titled group of rows drawn as connected segments: outer corners on the first and last row,
 * tighter corners between (the Material 3 Expressive list look). [row] gets each index and the shape
 * that position needs. Give a lazy list stable keys from database IDs, never positions.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalListGroup(
    count: Int,
    modifier: Modifier = Modifier,
    header: String? = null,
    row: @Composable (index: Int, shapes: ListItemShapes) -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        if (header != null) Text(header, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = KalSpace.xs).semantics { heading() })
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            repeat(count) { index ->
                Box(Modifier.enterStagger(), propagateMinConstraints = true) { row(index, ListItemDefaults.segmentedShapes(index, count)) }
            }
        }
    }
}

/** The shape of item [index] of [count] in a segmented list: round outer corners, tight inner ones. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun segmentShape(index: Int, count: Int): Shape = ListItemDefaults.segmentedShapes(index, count).shape

/** The gap between segments. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val SegmentGap get() = ListItemDefaults.SegmentedGap

/** One row of a [KalListGroup]: leading, headline, supporting text, trailing. The whole row is the tap target. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalListRow(
    headline: String,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    // A group's own header row sits on a higher surface than the rows under it.
    containerColor: Color = segmentColor(),
    enabled: Boolean = true,
    // The row whose page is open beside the list.
    selected: Boolean = false,
) = SegmentedListItem(
    onClick = onClick,
    shapes = shapes,
    modifier = if (selected) modifier.semantics { this.selected = true } else modifier,
    // Material top-aligns a tall row, which leaves the arrow and glyph off centre.
    verticalAlignment = Alignment.CenterVertically,
    enabled = enabled,
    colors = ListItemDefaults.segmentedColors(containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else containerColor),
    leadingContent = leading,
    trailingContent = trailing,
    supportingContent = supporting?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
) { Text(headline, style = MaterialTheme.typography.titleMedium) }

/** A choice with a fixed trailing radio indicator and a highlighted selected surface. */
@Composable
fun KalSingleChoice(
    title: String,
    description: String,
    checked: Boolean,
    onClick: () -> Unit,
) = KalListRow(
    headline = title,
    supporting = description,
    shapes = middleSegmentShapes(),
    onClick = onClick,
    modifier = Modifier.semantics {
        role = Role.RadioButton
        selected = checked
    },
    selected = checked,
    trailing = { RadioButton(selected = checked, onClick = null) },
)

/** The shapes of a row in a group that already clips its own outer corners. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun middleSegmentShapes(): ListItemShapes = ListItemDefaults.segmentedShapes(1, 3)

/** A row of a [KalListGroup] that is not itself a button: no ripple of its own, only the controls in it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalInfoRow(
    headline: String,
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
) = Surface(modifier.fillMaxWidth(), shape = shapes.shape, color = segmentColor()) {
    Row(
        Modifier.heightIn(min = Sizes.row).padding(horizontal = KalSpace.m, vertical = KalSpace.s),
        verticalAlignment = Alignment.CenterVertically,
        // The gap a KalListRow leaves, so both kinds of row line their text up.
        horizontalArrangement = Arrangement.spacedBy(KalSpace.s),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f).alpha(if (enabled) 1f else Opacity.DISABLED)) {
            Text(headline, style = MaterialTheme.typography.titleMedium)
            if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        trailing?.invoke()
    }
}

/** The colour of segments; a sheet, itself the usual segment colour, provides a higher one. */
/** The corners of the list row being drawn: its place in a segmented group, or a lone card. */
val LocalRowShape = compositionLocalOf<Shape?> { null }

@Composable
fun rowShape(): Shape = LocalRowShape.current ?: MaterialTheme.shapes.large

/** Draws [content] as segment [index] of [count]. */
@Composable
fun SegmentRow(index: Int, count: Int, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalRowShape provides segmentShape(index, count), content = content)

/**
 * A part of a form list that stands apart. The list itself leaves only [SegmentGap] between items, so that its
 * rows read as one group.
 */
fun LazyListScope.section(content: @Composable ColumnScope.() -> Unit) =
    item { Column(Modifier.fillMaxWidth().padding(top = Spacing.l), content = content) }

val LocalSegmentColor = compositionLocalOf<Color?> { null }

@Composable
fun segmentColor(): Color = LocalSegmentColor.current ?: MaterialTheme.colorScheme.surfaceContainerLow

/** Rows as one segmented group: round outer corners, tight inner ones, a thin gap between. */
@Composable
fun SegmentGroup(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(MaterialTheme.shapes.large), verticalArrangement = Arrangement.spacedBy(SegmentGap), content = content)

/** A segment holding more than one line of controls: same corners and colour as the rows beside it. */
@Composable
fun SegmentSurface(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Surface(modifier.fillMaxWidth(), shape = middleSegmentShapes().shape, color = segmentColor()) {
        Column(Modifier.fillMaxWidth(), content = content)
    }
