@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDialog
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.components.common.expandedState
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import io.github.gonbei774.calisthenicsmemory.ui.design.component.segmentShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.semantics.role
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Checkbox
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DialogSystemBars
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Notice
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseCheckRow
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.intervalSummary
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar

internal enum class AddKind(@StringRes val label: Int) {
    EXERCISES(R.string.todo_tab_exercises),
    GROUPS(R.string.todo_tab_groups),
    PROGRAMS(R.string.todo_tab_programs),
    INTERVALS(R.string.todo_tab_intervals),
}

/**
 * Adding to the list, in the same full-screen window as the exercise picker of the Program and Interval
 * editors: kinds to choose from (only those with something left to add), the rows, and an Add button that
 * counts everything ticked, across kinds.
 */
@Composable
internal fun AddItemsDialog(
    viewModel: TrainingViewModel,
    exercises: List<Exercise>,
    groups: List<ExerciseGroup>,
    programs: List<Program>,
    intervalPrograms: List<IntervalProgram>,
    intervalExerciseCounts: Map<Long, Int>,
    onDismiss: () -> Unit
) {
    // Every kind stays on offer, and an item may be listed more than once, for example on different days.
    val kinds = AddKind.entries

    var selectedExercises by rememberSaveable { mutableStateOf(setOf<Long>()) }
    var selectedGroups by rememberSaveable { mutableStateOf(setOf<Long>()) }
    var selectedPrograms by rememberSaveable { mutableStateOf(setOf<Long>()) }
    var selectedIntervals by rememberSaveable { mutableStateOf(setOf<Long>()) }
    val count = selectedExercises.size + selectedGroups.size + selectedPrograms.size + selectedIntervals.size
    var chosen by rememberSaveable { mutableStateOf(AddKind.EXERCISES) }
    val kind = chosen

    KalDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        DialogSystemBars()
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                KalTopBar(title = stringResource(R.string.todo_add_items), onBack = onDismiss, backIcon = AppIcons.Close, backDescription = stringResource(R.string.cancel))
                KalConnectedChoice(
                    options = kinds,
                    selected = kind,
                    onSelect = { it?.let { next -> chosen = next } },
                    label = { stringResource(it.label) },
                    modifier = Modifier.padding(horizontal = Spacing.l).padding(bottom = Spacing.m),
                )
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val emptyNote = when (kind) {
                        AddKind.EXERCISES -> if (exercises.isEmpty()) R.string.no_exercises_available else null
                        AddKind.GROUPS -> if (groups.isEmpty()) R.string.todo_no_groups else null
                        AddKind.PROGRAMS -> if (programs.isEmpty()) R.string.share_no_programs else null
                        AddKind.INTERVALS -> if (intervalPrograms.isEmpty()) R.string.share_no_intervals else null
                    }
                    if (emptyNote != null) Notice(stringResource(emptyNote), modifier = Modifier.padding(Spacing.l))
                    else when (kind) {
                        AddKind.EXERCISES -> ExercisesList(
                            viewModel = viewModel,
                            available = exercises,
                            selectedIds = selectedExercises,
                            onToggle = { id -> selectedExercises = if (id in selectedExercises) selectedExercises - id else selectedExercises + id },
                        )
                        AddKind.GROUPS -> CheckList(
                            rows = groups.map { group ->
                                val n = exercises.count { it.group == group.name }
                                Triple(group.id, group.name, pluralStringResource(R.plurals.exercise_count, n, n))
                            },
                            selectedIds = selectedGroups,
                            onToggle = { id -> selectedGroups = if (id in selectedGroups) selectedGroups - id else selectedGroups + id },
                        )
                        AddKind.PROGRAMS -> CheckList(
                            rows = programs.map { Triple(it.id, it.name, null) },
                            selectedIds = selectedPrograms,
                            onToggle = { id -> selectedPrograms = if (id in selectedPrograms) selectedPrograms - id else selectedPrograms + id },
                        )
                        AddKind.INTERVALS -> CheckList(
                            rows = intervalPrograms.map { Triple(it.id, it.name, intervalSummary(it, intervalExerciseCounts[it.id] ?: 0)) },
                            selectedIds = selectedIntervals,
                            onToggle = { id -> selectedIntervals = if (id in selectedIntervals) selectedIntervals - id else selectedIntervals + id },
                        )
                    }
                }
                KalButton(if (count == 0) stringResource(R.string.add) else pluralStringResource(R.plurals.todo_add_count, count, count), {
                        if (selectedExercises.isNotEmpty()) viewModel.addTodoTasks(selectedExercises.toList())
                        if (selectedGroups.isNotEmpty()) viewModel.addTodoTaskGroups(selectedGroups.toList())
                        if (selectedPrograms.isNotEmpty()) viewModel.addTodoTaskPrograms(selectedPrograms.toList())
                        if (selectedIntervals.isNotEmpty()) viewModel.addTodoTaskIntervals(selectedIntervals.toList())
                        onDismiss()
                    }, modifier = Modifier.fillMaxWidth().padding(Spacing.l), enabled = count > 0)
                if (count > 1) {
                    KalOutlinedButton(stringResource(R.string.todo_add_together), {
                            val items = selectedExercises.map { TodoTask.TYPE_EXERCISE to it } + selectedGroups.map { TodoTask.TYPE_GROUP to it } +
                                selectedPrograms.map { TodoTask.TYPE_PROGRAM to it } + selectedIntervals.map { TodoTask.TYPE_INTERVAL to it }
                            viewModel.addTodoTogether(items, null)
                            onDismiss()
                        }, modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l).padding(bottom = Spacing.l))
                }
            }
        }
    }
}

/** Exercises under their groups, each group closable and tickable as a whole; a search lists matches with their group. */
@Composable
private fun ExercisesList(
    viewModel: TrainingViewModel,
    available: List<Exercise>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
) {
    val hierarchicalData by viewModel.hierarchicalExercises.collectAsState()
    val collapsedGroups by viewModel.collapsedPickerGroups.collectAsState()
    var query by remember { mutableStateOf("") }
    val results = remember(available, query) { SearchUtils.searchExercises(available, query) }
    val listState = rememberLazyListState()
    LaunchedEffect(query, results) {
        if (query.isNotBlank() && results.isNotEmpty()) listState.scrollToItem(0)
    }
    val availableIds = remember(available) { available.map { it.id }.toSet() }
    Column(Modifier.fillMaxSize()) {
        CalmSearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = stringResource(R.string.search_placeholder),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            if (query.isNotBlank()) {
                if (results.isEmpty()) {
                    item { Text(stringResource(R.string.no_results), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(Spacing.l)) }
                } else {
                    itemsIndexed(results, key = { _, e -> e.id }) { i, exercise ->
                        ExerciseCheckRow(exercise, shape = segmentShape(i, results.size), isSelected = exercise.id in selectedIds, onToggle = onToggle, showGroup = true)
                    }
                }
            } else {
                hierarchicalData.forEach { group ->
                    val inGroup = group.exercises.filter { it.id in availableIds }
                    if (inGroup.isEmpty()) return@forEach
                    val key = group.groupName ?: TrainingViewModel.NO_GROUP_KEY
                    val open = key !in collapsedGroups
                    val ids = inGroup.map { it.id }
                    val all = ids.all { it in selectedIds }
                    // One card per group with its exercises inside, as on Exercises and groups.
                    item(key = "group-$key") {
                        val title = group.groupName ?: stringResource(R.string.no_group)
                        // The rows expand and shrink under their header, as on Exercises and groups.
                        Column(Modifier.animateItem().enterStagger(), verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                            KalListRow(
                                title,
                                ListItemDefaults.segmentedShapes(0, if (open) 1 + inGroup.size else 1),
                                { viewModel.togglePickerGroup(key) },
                                modifier = Modifier.expandedState(open),
                                supporting = pluralStringResource(R.plurals.exercise_count, ids.size, ids.size),
                                leading = { Icon(if (open) AppIcons.ExpandMore else AppIcons.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) },
                                trailing = {
                                    Checkbox(
                                        checked = all,
                                        onCheckedChange = { ids.forEach { id -> if (all || id !in selectedIds) onToggle(id) } },
                                        modifier = Modifier.semantics { contentDescription = title },
                                    )
                                },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                            AnimatedVisibility(open, enter = expandVertically(), exit = shrinkVertically()) {
                                Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                                    inGroup.forEachIndexed { i, exercise ->
                                        ExerciseCheckRow(exercise, shape = segmentShape(i + 1, 1 + inGroup.size), isSelected = exercise.id in selectedIds, onToggle = onToggle)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One card per item, each ticked by a tap anywhere on it: a checkbox, a name and what it holds. */
@Composable
internal fun CheckList(rows: List<Triple<Long, String, String?>>, selectedIds: Set<Long>, onToggle: (Long) -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.s),
    ) {
        KalListGroup(rows.size) { index, shapes ->
            val (id, name, supporting) = rows[index]
            val on = id in selectedIds
            KalListRow(
                name, shapes, { onToggle(id) },
                modifier = Modifier.semantics { role = Role.Checkbox; toggleableState = ToggleableState(on) },
                supporting = supporting,
                leading = { Checkbox(checked = on, onCheckedChange = null) },
            )
        }
    }
}
