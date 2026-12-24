@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.navigation.startsWorkout
import androidx.compose.foundation.layout.Column
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import androidx.compose.ui.semantics.stateDescription
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import androidx.compose.material3.Icon
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.components.common.InfoActionRow
import android.annotation.SuppressLint
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.TodoItem
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import androidx.compose.ui.text.style.TextDecoration
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator
import io.github.gonbei774.calisthenicsmemory.ui.design.component.ButtonSize

@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
internal fun ActiveTaskContent(
    task: TodoTask,
    items: List<TodoItem>,
    exerciseMap: Map<Long, Exercise>,
    groupMap: Map<Long, ExerciseGroup>,
    groupExercisesMap: Map<Long, List<Exercise>>,
    groupExerciseCompletions: Map<Long, Set<Long>>,
    programMap: Map<Long, Program>,
    programEstimatedSeconds: Map<Long, Int>,
    intervalProgramMap: Map<Long, IntervalProgram>,
    intervalExerciseCounts: Map<Long, Int>,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onNavigateToRecord: (Long) -> Unit,
    onNavigateToWorkout: (Long) -> Unit,
    onNavigateToProgramPreview: (Long) -> Unit,
    onNavigateToIntervalPreview: (Long) -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
) {
    if (task.hasTarget(exerciseMap.keys, groupMap.keys, programMap.keys, intervalProgramMap.keys) != true) {
        UnavailableTaskCard(isDragging = isDragging, elevation = elevation) {
            DragHandleAndTick(isDragging, dragHandleModifier)
        }
        return
    }
    if (items.size > 1) {
        val nameOf = { item: TodoItem ->
            when (item.type) {
                TodoTask.TYPE_GROUP -> groupMap[item.referenceId]?.name
                TodoTask.TYPE_PROGRAM -> programMap[item.referenceId]?.name
                TodoTask.TYPE_INTERVAL -> intervalProgramMap[item.referenceId]?.name
                else -> exerciseMap[item.referenceId]?.name
            }
        }
        val today = AppClock.today().toString()
        MultiItemTask(
            task = task,
            rows = items.mapNotNull { item ->
                val name = nameOf(item) ?: return@mapNotNull null
                val done = if (task.isRepeating()) item.lastCompletedDate == today else item.lastCompletedDate != null
                Triple(item, name, done)
            },
            isDragging = isDragging,
            elevation = elevation,
            dragHandleModifier = dragHandleModifier,
            onStart = { item ->
                when (item.type) {
                    TodoTask.TYPE_PROGRAM -> onNavigateToProgramPreview(item.referenceId)
                    TodoTask.TYPE_INTERVAL -> onNavigateToIntervalPreview(item.referenceId)
                    TodoTask.TYPE_GROUP -> groupExercisesMap[item.referenceId]?.firstOrNull()?.let { onNavigateToWorkout(it.id) }
                    else -> onNavigateToWorkout(item.referenceId)
                }
            },
            onLongClick = onLongClick,
            onDelete = onDelete,
        )
        return
    }
    when (task.type) {
        TodoTask.TYPE_EXERCISE -> {
            val exercise = exerciseMap[task.referenceId]
            if (exercise != null) {
                var showModeDialog by remember { mutableStateOf(false) }
                ExerciseTaskCard(
                    exercise = exercise,
                    task = task,
                    isDragging = isDragging,
                    elevation = elevation,
                    dragHandleModifier = dragHandleModifier,
                    onStart = { showModeDialog = true },
                    onLongClick = onLongClick,
                    onDelete = onDelete
                )
                if (showModeDialog) {
                    AlertDialog(
                        onDismissRequest = { showModeDialog = false },
                        title = {
                            Text(
                                text = stringResource(R.string.todo_choose_mode),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                KalTonalButton(stringResource(R.string.todo_mode_record), {
                                        showModeDialog = false
                                        onNavigateToRecord(task.referenceId)
                                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
                                KalTonalButton(stringResource(R.string.todo_mode_workout), {
                                        showModeDialog = false
                                        onNavigateToWorkout(task.referenceId)
                                    }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            KalOutlinedButton(stringResource(R.string.cancel), { showModeDialog = false })
                        }
                    )
                }
            }
        }
        TodoTask.TYPE_GROUP -> {
            val group = groupMap[task.referenceId]
            if (group != null) {
                GroupTaskCard(
                    group = group,
                    groupExercises = groupExercisesMap[group.id] ?: emptyList(),
                    completedExerciseIds = groupExerciseCompletions[group.id] ?: emptySet(),
                    repeat = task.repeat,
                    isDragging = isDragging,
                    elevation = elevation,
                    dragHandleModifier = dragHandleModifier,
                    onNavigateToRecord = onNavigateToRecord,
                    onNavigateToWorkout = onNavigateToWorkout,
                    onLongClick = onLongClick,
                    onDelete = onDelete
                )
            }
        }
        TodoTask.TYPE_PROGRAM -> {
            val program = programMap[task.referenceId]
            if (program != null) {
                ProgramTaskCard(
                    program = program,
                    estimatedSeconds = programEstimatedSeconds[program.id],
                    repeat = task.repeat,
                    isDragging = isDragging,
                    elevation = elevation,
                    dragHandleModifier = dragHandleModifier,
                    onNavigate = { onNavigateToProgramPreview(program.id) },
                    onLongClick = onLongClick,
                    onDelete = onDelete
                )
            }
        }
        TodoTask.TYPE_INTERVAL -> {
            val intervalProgram = intervalProgramMap[task.referenceId]
            if (intervalProgram != null) {
                IntervalTaskCard(
                    intervalProgram = intervalProgram,
                    exerciseCount = intervalExerciseCounts[intervalProgram.id] ?: 0,
                    repeat = task.repeat,
                    isDragging = isDragging,
                    elevation = elevation,
                    dragHandleModifier = dragHandleModifier,
                    onNavigate = { onNavigateToIntervalPreview(intervalProgram.id) },
                    onLongClick = onLongClick,
                    onDelete = onDelete
                )
            }
        }
    }
}

/** One entry that holds several items: its name (or the first item and a count) and each item with its own start. */
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
private fun MultiItemTask(
    task: TodoTask,
    rows: List<Triple<TodoItem, String, Boolean>>,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onStart: (TodoItem) -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val title = task.name ?: rows.firstOrNull()?.second?.let { first ->
        pluralStringResource(R.plurals.todo_first_and_more, rows.size - 1, first, rows.size - 1)
    } ?: stringResource(R.string.todo_missing_item)
    val doneCount = rows.count { it.third }
    var expanded by androidx.compose.runtime.saveable.rememberSaveable(task.id) { mutableStateOf(false) }
    val state = stringResource(if (expanded) R.string.whats_new_expanded else R.string.whats_new_collapsed)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = rowShape(),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Column(Modifier.padding(Spacing.m)) {
            InfoActionRow(
                infoModifier = Modifier.combinedClickable(onClick = { expanded = !expanded }, onLongClick = LocalTodoSelect.current).semantics { stateDescription = state },
                leading = {
                    DragHandleAndTick(isDragging, dragHandleModifier)
                },
                info = {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        pluralStringResource(R.plurals.todo_items_done, rows.size, doneCount, rows.size),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RepeatDaysLabel(repeat = task.repeat)
                },
                actions = {
                    Icon(if (expanded) AppIcons.ExpandLess else AppIcons.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
                },
            )
            AnimatedVisibility(expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column {
                    rows.forEach { (item, name, done) ->
                        InfoActionRow(
                            modifier = Modifier.padding(top = Spacing.s),
                            info = {
                                Text(
                                    name, style = MaterialTheme.typography.bodyMedium,
                                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    textDecoration = if (done) TextDecoration.LineThrough else null,
                                )
                            },
                            actions = { if (!done) KalButton(stringResource(R.string.start_workout), { onStart(item) }, Modifier.startsWorkout(), icon = AppIcons.Play, size = ButtonSize.Small) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun InactiveTaskContent(
    task: TodoTask,
    exerciseMap: Map<Long, Exercise>,
    groupMap: Map<Long, ExerciseGroup>,
    groupExercisesMap: Map<Long, List<Exercise>>,
    groupExerciseCompletions: Map<Long, Set<Long>>,
    programMap: Map<Long, Program>,
    programEstimatedSeconds: Map<Long, Int>,
    intervalProgramMap: Map<Long, IntervalProgram>,
    intervalExerciseCounts: Map<Long, Int>,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
) {
    if (task.hasTarget(exerciseMap.keys, groupMap.keys, programMap.keys, intervalProgramMap.keys) != true) {
        UnavailableTaskCard(isDragging = false, elevation = 0.dp)
        return
    }
    when (task.type) {
            TodoTask.TYPE_EXERCISE -> {
                val exercise = exerciseMap[task.referenceId]
                if (exercise != null) {
                    ExerciseTaskCard(
                        exercise = exercise,
                        task = task,
                        isDragging = false,
                        elevation = 0.dp,
                        dragHandleModifier = Modifier,
                        onStart = {},
                        onLongClick = onLongClick,
                        onDelete = onDelete,
                        showStartButton = false
                    )
                }
            }
            TodoTask.TYPE_GROUP -> {
                val group = groupMap[task.referenceId]
                if (group != null) {
                    GroupTaskCard(
                        group = group,
                        groupExercises = groupExercisesMap[group.id] ?: emptyList(),
                        completedExerciseIds = groupExerciseCompletions[group.id] ?: emptySet(),
                        repeat = task.repeat,
                        isDragging = false,
                        elevation = 0.dp,
                        dragHandleModifier = Modifier,
                        onNavigateToRecord = {},
                        onNavigateToWorkout = {},
                        onLongClick = onLongClick,
                        onDelete = onDelete,
                        showStartButton = false
                    )
                }
            }
            TodoTask.TYPE_PROGRAM -> {
                val program = programMap[task.referenceId]
                if (program != null) {
                    ProgramTaskCard(
                        program = program,
                        estimatedSeconds = programEstimatedSeconds[program.id],
                        repeat = task.repeat,
                        isDragging = false,
                        elevation = 0.dp,
                        dragHandleModifier = Modifier,
                        onNavigate = {},
                        onLongClick = onLongClick,
                        onDelete = onDelete,
                        showStartButton = false
                    )
                }
            }
            TodoTask.TYPE_INTERVAL -> {
                val intervalProgram = intervalProgramMap[task.referenceId]
                if (intervalProgram != null) {
                    IntervalTaskCard(
                        intervalProgram = intervalProgram,
                        exerciseCount = intervalExerciseCounts[intervalProgram.id] ?: 0,
                        repeat = task.repeat,
                        isDragging = false,
                        elevation = 0.dp,
                        dragHandleModifier = Modifier,
                        onNavigate = {},
                        onLongClick = onLongClick,
                        onDelete = onDelete,
                        showStartButton = false
                    )
                }
            }
        }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
private fun GroupTaskCard(
    group: ExerciseGroup,
    groupExercises: List<Exercise>,
    completedExerciseIds: Set<Long>,
    repeat: TodoRepeat,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onNavigateToRecord: (Long) -> Unit,
    onNavigateToWorkout: (Long) -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    showStartButton: Boolean = true
) {
    var isExpanded by remember { mutableStateOf(true) }
    val completedCount = completedExerciseIds.size
    val totalCount = groupExercises.size

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = rowShape(),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Column(modifier = Modifier.alpha(if (showStartButton) 1f else 0.4f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DragHandleAndTick(isDragging, dragHandleModifier)

                Column(modifier = Modifier.weight(1f).combinedClickable(onClick = { isExpanded = !isExpanded }, onLongClick = LocalTodoSelect.current)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    androidx.compose.foundation.layout.FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.todo_tab_groups),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$completedCount/$totalCount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val groupTotalSeconds = remember(groupExercises, completedExerciseIds) {
                            groupExercises
                                .filter { it.id !in completedExerciseIds }
                                .sumOf { ProgramTimeEstimator.estimateExerciseSeconds(it) ?: 0 }
                        }
                        val hasAnyEstimable = remember(groupExercises, completedExerciseIds) {
                            groupExercises.any {
                                it.id !in completedExerciseIds &&
                                    ProgramTimeEstimator.estimateExerciseSeconds(it) != null
                            }
                        }
                        if (hasAnyEstimable) {
                            Text(
                                text = stringResource(R.string.program_estimated_time, ProgramTimeEstimator.formatMinutes(groupTotalSeconds)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    RepeatDaysLabel(repeat = repeat)
                }

                IconButton(onClick = { isExpanded = !isExpanded }) {
                    Icon(
                        imageVector = if (isExpanded) AppIcons.ExpandLess
                            else AppIcons.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
            }

            AnimatedVisibility(isExpanded && groupExercises.isNotEmpty(), enter = expandVertically(), exit = shrinkVertically()) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier.padding(start = 48.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)
                    ) {
                        groupExercises.forEach { exercise ->
                            val isCompleted = exercise.id in completedExerciseIds
                            var showModeDialog by remember { mutableStateOf(false) }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .let { mod ->
                                        if (showStartButton && !isCompleted) {
                                            mod.clickable { showModeDialog = true }
                                        } else mod
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = exercise.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .alpha(if (isCompleted) 0.4f else 1f)
                                )
                                val memberEstSeconds = ProgramTimeEstimator.estimateExerciseSeconds(exercise)
                                if (memberEstSeconds != null) {
                                    Text(
                                        text = stringResource(R.string.program_estimated_time, ProgramTimeEstimator.formatMinutes(memberEstSeconds)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .padding(end = 8.dp)
                                            .alpha(if (isCompleted) 0.4f else 1f)
                                    )
                                }
                                if (isCompleted) {
                                    Icon(
                                        AppIcons.Check,
                                        contentDescription = stringResource(R.string.status_complete),
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                } else if (showStartButton) {
                                    KalButton(stringResource(R.string.start_workout), { showModeDialog = true }, Modifier.startsWorkout(), icon = AppIcons.Play, size = ButtonSize.Small)
                                }
                            }

                            if (showModeDialog) {
                                AlertDialog(
                                    onDismissRequest = { showModeDialog = false },
                                    title = {
                                        Text(
                                            text = exercise.name
                                        )
                                    },
                                    text = {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            KalTonalButton(stringResource(R.string.todo_mode_record), {
                                                    showModeDialog = false
                                                    onNavigateToRecord(exercise.id)
                                                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
                                            KalTonalButton(stringResource(R.string.todo_mode_workout), {
                                                    showModeDialog = false
                                                    onNavigateToWorkout(exercise.id)
                                                }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
                                        }
                                    },
                                    confirmButton = {},
                                    dismissButton = {
                                        KalOutlinedButton(stringResource(R.string.cancel), { showModeDialog = false })
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
