package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalPaneSelection
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ListItemShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.review.WeeklyReview
import io.github.gonbei774.calisthenicsmemory.ui.components.targetText
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDropdownMenu
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalMenuEntry
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.PatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.glyph
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.icon

/** An exercise: its movement's glyph, its name, and what was done last (else its target). */
@Composable
fun ExerciseListRow(
    exercise: Exercise,
    last: String?,
    shapes: ListItemShapes,
    modifier: Modifier,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val family = WeeklyReview.familyOf(exercise)
    val sets = exercise.targetSets
    val value = exercise.targetValue
    val supporting = when {
        last != null -> stringResource(R.string.last_record_short, last)
        sets != null && value != null -> targetText(sets, value, dynamic = exercise.type == "Dynamic", unilateral = exercise.laterality == "Unilateral")
        else -> null
    }
    KalListRow(
        headline = exercise.name,
        supporting = supporting,
        shapes = shapes,
        onClick = onOpen,
        selected = LocalPaneSelection.current == exercise.id,
        modifier = modifier.heightIn(min = 72.dp),
        leading = { KalPatternGlyph(family?.glyph() ?: PatternGlyph.Own, family?.icon() ?: AppIcons.Exercise) },
        trailing = {
            var menuExpanded by remember { mutableStateOf(false) }
            Box {
                KalIconButton(AppIcons.More, stringResource(R.string.menu), { menuExpanded = true })
                KalDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    entries = listOf(
                        KalMenuEntry(stringResource(R.string.edit), AppIcons.Edit, { onEdit() }),
                        KalMenuEntry(stringResource(R.string.delete), AppIcons.Delete, { onDelete() }, destructive = true),
                    ),
                )
            }
        },
    )
}
