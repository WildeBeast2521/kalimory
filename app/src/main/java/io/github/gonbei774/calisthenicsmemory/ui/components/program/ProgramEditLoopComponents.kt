package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwipeToDeleteBackground
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.core.animateDpAsState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoopBlock(
    loop: ProgramLoop,
    exercises: List<Pair<ProgramExercise, Exercise>>,
    isExpanded: Boolean,
    isDragging: Boolean,
    elevation: Dp,
    onExpandToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAddExercise: () -> Unit,
    onExerciseEdit: (ProgramExercise) -> Unit,
    onExerciseDelete: (ProgramExercise) -> Unit,
    onLoopExercisesReordered: (List<ProgramExercise>) -> Unit,
    dragHandle: @Composable () -> Modifier
) {
    // State for loop exercise reordering
    var loopExerciseList by remember(exercises) {
        mutableStateOf(exercises.map { it.first })
    }

    var pendingDelete by remember { mutableStateOf(false) }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) { pendingDelete = true; true } else false
        }
    )
    // Wait for the swipe to finish before the loop and its exercises go.
    LaunchedEffect(pendingDelete) {
        if (pendingDelete) {
            kotlinx.coroutines.delay(300)
            onDelete()
        }
    }
    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { SwipeToDeleteBackground(dismissState, MaterialTheme.shapes.large) },
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 2.dp,
                    color = if (isDragging) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.large
                ),
            colors = CardDefaults.cardColors(
                containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.large,
            elevation = CardDefaults.cardElevation(defaultElevation = elevation)
        ) {
            Column {
                // Loop header
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.Transparent,
                    onClick = onExpandToggle
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            // Drag handle
                            Icon(
                                AppIcons.DragHandle,
                                contentDescription = stringResource(R.string.todo_drag_to_reorder),
                                tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(24.dp)
                                    .then(dragHandle())
                            )
                            // Loop icon; a superset has its own
                            Icon(if (isSupersetShape(exercises.map { it.first.sets })) AppIcons.Invert else AppIcons.Repeat, contentDescription = null, modifier = Modifier.size(18.dp))
                            // Badges wrap together on a narrow or enlarged screen, never inside the (n) count.
                            FlowRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                itemVerticalAlignment = Alignment.CenterVertically,
                            ) {
                            // Rounds badge
                            Text(
                                text = if (isSupersetShape(exercises.map { it.first.sets })) {
                                    pluralStringResource(R.plurals.superset_set_count, loop.rounds, loop.rounds)
                                } else {
                                    pluralStringResource(R.plurals.loop_round_count, loop.rounds, loop.rounds)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                            // Rest between rounds
                            if (loop.restBetweenRounds > 0) {
                                Text(
                                    text = stringResource(R.string.loop_rest_format, loop.restBetweenRounds),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            // Exercise count
                            // A superset is always two exercises, so it needs no count.
                            if (!isSupersetShape(exercises.map { it.first.sets })) {
                                Text(
                                    text = "(${exercises.size})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                )
                            }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Edit button
                            IconButton(onClick = onEdit) {
                                Icon(AppIcons.Edit, contentDescription = stringResource(R.string.edit), tint = MaterialTheme.colorScheme.primary)
                            }
                            // Expand/collapse icon
                            Icon(
                                imageVector = if (isExpanded)
                                    AppIcons.ExpandMore
                                else
                                    AppIcons.Forward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Loop exercises
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (exercises.isEmpty()) {
                            // Empty state
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        shape = MaterialTheme.shapes.extraSmall
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                        shape = MaterialTheme.shapes.extraSmall
                                    )
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.loop_empty),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        } else {
                            // Exercise list with reordering
                            ReorderableLoopExerciseList(
                                exercises = exercises,
                                exerciseList = loopExerciseList,
                                onReorder = { fromIndex, toIndex ->
                                    val reordered = loopExerciseList.toMutableList()
                                    val item = reordered.removeAt(fromIndex)
                                    reordered.add(toIndex, item)
                                    // Update sortOrder
                                    val updated = reordered.mapIndexed { index, pe ->
                                        pe.copy(sortOrder = index)
                                    }
                                    loopExerciseList = updated
                                    onLoopExercisesReordered(updated)
                                },
                                onExerciseEdit = onExerciseEdit,
                                onExerciseDelete = onExerciseDelete
                            )
                        }

                        // Add exercise to loop button
                        FilledTonalButton(
                            onClick = onAddExercise,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                AppIcons.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.add_exercise_to_loop),
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReorderableLoopExerciseList(
    exercises: List<Pair<ProgramExercise, Exercise>>,
    exerciseList: List<ProgramExercise>,
    onReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onExerciseEdit: (ProgramExercise) -> Unit,
    onExerciseDelete: (ProgramExercise) -> Unit
) {
    val exerciseMap = remember(exercises) {
        exercises.associate { it.first.id to it.second }
    }

    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        onReorder(from.index, to.index)
    }

    // Calculate height based on item count (each item ~72dp + 8dp spacing)
    val itemHeight = 72.dp
    val spacing = 8.dp
    val totalHeight = (exerciseList.size * (itemHeight.value + spacing.value) - spacing.value).dp

    LazyColumn(
        state = lazyListState,
        modifier = Modifier.height(totalHeight.coerceAtLeast(itemHeight)),
        verticalArrangement = Arrangement.spacedBy(spacing),
        userScrollEnabled = false
    ) {
        items(
            items = exerciseList,
            key = { it.id }
        ) { pe ->
            val exercise = exerciseMap[pe.id]
            if (exercise != null) {
                ReorderableItem(reorderableState, key = pe.id) { isDragging ->
                    val elevation by animateDpAsState(
                        targetValue = if (isDragging) 4.dp else 0.dp,
                        label = "elevation"
                    )
                    LoopExerciseItemWithDrag(
                        programExercise = pe,
                        exercise = exercise,
                        isDragging = isDragging,
                        elevation = elevation,
                        onEdit = { onExerciseEdit(pe) },
                        onDelete = { onExerciseDelete(pe) },
                        dragHandle = { Modifier.longPressDraggableHandle() }
                    )
                }
            }
        }
    }
}

@Composable
private fun LoopExerciseItemWithDrag(
    programExercise: ProgramExercise,
    exercise: Exercise,
    isDragging: Boolean,
    elevation: Dp,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    dragHandle: @Composable () -> Modifier
) {
    var pendingDelete by remember { mutableStateOf(false) }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                pendingDelete = true
                true
            } else {
                false
            }
        }
    )

    LaunchedEffect(pendingDelete) {
        if (pendingDelete) {
            kotlinx.coroutines.delay(300)
            onDelete()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { SwipeToDeleteBackground(dismissState, MaterialTheme.shapes.large) },
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true
    ) {
        Card(
            onClick = onEdit,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.extraSmall
                ),
            colors = CardDefaults.cardColors(
                containerColor = if (isDragging) MaterialTheme.colorScheme.outline.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerHigh
            ),
            shape = MaterialTheme.shapes.extraSmall,
            elevation = CardDefaults.cardElevation(defaultElevation = elevation)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Drag handle
                Icon(
                    AppIcons.DragHandle,
                    contentDescription = stringResource(R.string.todo_drag_to_reorder),
                    tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .then(dragHandle())
                )

                // Exercise info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Text(
                            text = countText(R.plurals.set_count, programExercise.sets),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (programExercise.targetValue > 0) {
                            Text(
                                text = stringResource(
                                    R.string.program_target_format,
                                    programExercise.targetValue,
                                    stringResource(if (exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds)
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = stringResource(R.string.program_interval_format, programExercise.intervalSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}