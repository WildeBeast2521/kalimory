@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.navigation.startsWorkout
import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseBadges
import io.github.gonbei774.calisthenicsmemory.ui.components.common.InfoActionRow
import android.annotation.SuppressLint
import io.github.gonbei774.calisthenicsmemory.ui.components.targetText
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.intervalSummary
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator
import io.github.gonbei774.calisthenicsmemory.ui.design.component.ButtonSize

@OptIn(ExperimentalFoundationApi::class)
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
internal fun ExerciseTaskCard(
    exercise: Exercise,
    task: TodoTask,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onStart: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    showStartButton: Boolean = true
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = rowShape(),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        InfoActionRow(
            modifier = Modifier.padding(12.dp),
            infoModifier = Modifier.combinedClickable(onClick = {}, onLongClick = LocalTodoSelect.current),
            leading = {
            // Drag handle
            DragHandleAndTick(isDragging, dragHandleModifier)

            // Exercise info
            },
            info = {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // Badges row
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    ExerciseBadges(exercise)
                    val estSeconds = ProgramTimeEstimator.estimateExerciseSeconds(exercise)
                    if (estSeconds != null) {
                        Text(
                            text = stringResource(R.string.program_estimated_time, ProgramTimeEstimator.formatMinutes(estSeconds)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (exercise.targetSets != null && exercise.targetValue != null) {
                    Text(
                        text = targetText(
                            exercise.targetSets!!,
                            exercise.targetValue!!,
                            dynamic = exercise.type == "Dynamic",
                            unilateral = exercise.laterality == "Unilateral",
                        ),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                RepeatDaysLabel(repeat = task.repeat)
            },
            actions = {

            // Start button
            TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
            if (showStartButton) {
                KalButton(stringResource(R.string.start_workout), onStart, Modifier.startsWorkout(), icon = AppIcons.Play, size = ButtonSize.Small)
            }
        }
        )
    }
}

/**
 * A task whose exercise, group, or program no longer exists, or whose type this app
 * does not know. Shown so the user can still delete it; the row itself is kept.
 */
@Composable
internal fun UnavailableTaskCard(
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    onDelete: () -> Unit,
    dragHandle: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = rowShape(),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dragHandle?.invoke() ?: LocalTodoTick.current()
            Text(
                text = stringResource(R.string.todo_missing_item),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            KalIconButton(AppIcons.Delete, stringResource(R.string.delete), onDelete)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
internal fun ProgramTaskCard(
    program: Program,
    estimatedSeconds: Int?,
    repeat: TodoRepeat,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onNavigate: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    showStartButton: Boolean = true
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = rowShape(),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        InfoActionRow(
            modifier = Modifier.padding(12.dp),
            infoModifier = Modifier.combinedClickable(onClick = {}, onLongClick = LocalTodoSelect.current),
            leading = {
            // Drag handle
            DragHandleAndTick(isDragging, dragHandleModifier)

            // Program info
            },
            info = {
                Text(
                    text = program.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // Wraps: at large text the handle and box leave too little for both words on one line.
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.todo_tab_programs),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (estimatedSeconds != null && estimatedSeconds > 0) {
                        Text(
                            text = stringResource(R.string.program_estimated_time, ProgramTimeEstimator.formatMinutes(estimatedSeconds)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                RepeatDaysLabel(repeat = repeat)
            },
            actions = {

            // Start button
            TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
            if (showStartButton) {
                KalButton(stringResource(R.string.start_workout), onNavigate, Modifier.startsWorkout(), icon = AppIcons.Play, size = ButtonSize.Small)
            }
        }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
internal fun IntervalTaskCard(
    intervalProgram: IntervalProgram,
    exerciseCount: Int,
    repeat: TodoRepeat,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onNavigate: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    showStartButton: Boolean = true
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = rowShape(),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        InfoActionRow(
            modifier = Modifier.padding(12.dp),
            infoModifier = Modifier.combinedClickable(onClick = {}, onLongClick = LocalTodoSelect.current),
            leading = {
            // Drag handle
            DragHandleAndTick(isDragging, dragHandleModifier)

            // Interval program info
            },
            info = {
                Text(
                    text = intervalProgram.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = intervalSummary(intervalProgram, exerciseCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                // The summary above already ends with the estimate ("~14 min").
                RepeatDaysLabel(repeat = repeat)
            },
            actions = {

            // Start button
            TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
            if (showStartButton) {
                KalButton(stringResource(R.string.start_workout), onNavigate, Modifier.startsWorkout(), icon = AppIcons.Play, size = ButtonSize.Small)
            }
        }
        )
    }
}
