package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.design.component.segmentShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.lastDoneText
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDate

/**
 * Choosing one exercise, wherever it is done (start a workout, log a past one): a search field, then
 * either the matching exercises in one flat list or the groups, each opening to its exercises. Every
 * row is the shared [ExercisePickRow], so the two pickers look alike. [lastDone] adds when each was last
 * done; [noGroupLabel] names the group of exercises with none.
 */
@Composable
fun ExercisePickList(
    hierarchicalData: List<TrainingViewModel.GroupWithExercises>,
    searchResults: List<Exercise>,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    collapsedGroups: Set<String>,
    onToggleGroup: (String) -> Unit,
    onPick: (Exercise) -> Unit,
    listState: LazyListState,
    noGroupLabel: String,
    modifier: Modifier = Modifier,
    lastDone: Map<Long, LocalDate> = emptyMap(),
) {
    Column(modifier) {
        CalmSearchField(
            query = searchQuery,
            onQueryChange = onQueryChange,
            placeholder = stringResource(R.string.search_placeholder),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(Spacing.m))
        LazyColumn(state = listState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
            if (searchQuery.isNotBlank()) {
                if (searchResults.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.no_results),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(Spacing.l),
                        )
                    }
                } else {
                    itemsIndexed(searchResults, key = { _, e -> e.id }) { i, exercise ->
                        ExercisePickRow(exercise, shape = segmentShape(i, searchResults.size), onClick = { onPick(exercise) }, showGroup = true, lastDone = lastDoneText(lastDone[exercise.id]))
                    }
                }
            } else {
                // The last five exercises done come first, so the usual choice is one tap away (docs/ux.md).
                val recent = hierarchicalData.flatMap { it.exercises }.distinctBy { it.id }
                    .filter { lastDone[it.id] != null }.sortedByDescending { lastDone[it.id] }.take(5)
                if (recent.isNotEmpty()) {
                    item(key = "recent-heading") {
                        Text(stringResource(R.string.picker_recent), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = Spacing.s))
                    }
                    itemsIndexed(recent, key = { _, e -> "recent-" + e.id }) { i, exercise ->
                        ExercisePickRow(exercise, shape = segmentShape(i, recent.size), onClick = { onPick(exercise) }, showGroup = true, lastDone = lastDoneText(lastDone[exercise.id]))
                    }
                }
                itemsIndexed(hierarchicalData, key = { _, g -> "group-" + (g.groupName ?: TrainingViewModel.NO_GROUP_KEY) }) { gi, group ->
                    val key = group.groupName ?: TrainingViewModel.NO_GROUP_KEY
                    ExercisePickGroup(group, position = gi, total = hierarchicalData.size, expanded = key !in collapsedGroups, onToggle = { onToggleGroup(key) }, onPick = onPick, lastDone = lastDone, noGroupLabel = noGroupLabel)
                }
            }
        }
    }
}

@Composable
private fun ExercisePickGroup(
    group: TrainingViewModel.GroupWithExercises,
    position: Int,
    total: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPick: (Exercise) -> Unit,
    lastDone: Map<Long, LocalDate>,
    noGroupLabel: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
        run {
            Surface(onClick = onToggle, modifier = Modifier.fillMaxWidth().expandedState(expanded), color = MaterialTheme.colorScheme.surfaceContainerLow, shape = if (expanded) segmentShape(0, 1 + group.exercises.size) else segmentShape(position, total)) {
                Row(Modifier.fillMaxWidth().padding(Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (expanded) AppIcons.ExpandMore else AppIcons.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                    Text(
                        when (group.groupName) {
                            TrainingViewModel.FAVORITE_GROUP_KEY -> stringResource(R.string.favorite)
                            null -> noGroupLabel
                            else -> group.groupName
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        pluralStringResource(R.plurals.exercise_count, group.exercises.size, group.exercises.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                    group.exercises.forEachIndexed { i, exercise ->
                        ExercisePickRow(exercise, shape = segmentShape(i + 1, 1 + group.exercises.size), onClick = { onPick(exercise) }, lastDone = lastDoneText(lastDone[exercise.id]))
                    }
                }
            }
        }
    }
}
