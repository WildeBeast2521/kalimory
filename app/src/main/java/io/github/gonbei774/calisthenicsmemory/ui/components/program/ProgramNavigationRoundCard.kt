package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.data.isSupersetSet
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.workoutAccent

/**
 * Round card (one round of a loop)
 */
@Composable
internal fun NavigationRoundCard(
    roundNumber: Int,
    totalRounds: Int,
    sets: List<ProgramWorkoutSet>,
    allSets: List<ProgramWorkoutSet>,
    exercises: List<Pair<ProgramExercise, Exercise>>,
    currentSetIndex: Int,
    editingSetIndex: Int,
    editingMetric: EditingMetric,
    onToggleEditing: (Int, EditingMetric) -> Unit,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateActualValue: (Int, Int) -> Unit,
    onUpdateSetWeightG: (Int, Int?) -> Unit,
    onUpdateSetDistanceCm: (Int, Int?) -> Unit,
    onUpdateSetAssistanceG: (Int, Int?) -> Unit,
    onJumpToSet: (Int) -> Unit,
    onRedoSet: (Int) -> Unit,
    onToggleComplete: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val roundStatus = when {
        sets.all { it.isCompleted } -> ExerciseStatus.DONE
        sets.any { allSets.indexOf(it) == currentSetIndex } -> ExerciseStatus.CURRENT
        else -> ExerciseStatus.PENDING
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.border(
            width = 2.dp,
            color = LocalKalColors.current.border,
            shape = MaterialTheme.shapes.large
        )
    ) {
        Column {
            // Round header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        drawLine(
                            color = cs.surfaceContainerHighest,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Round badge
                Box(
                    modifier = Modifier
                        .background(cs.secondary, MaterialTheme.shapes.extraSmall)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        // A superset counts its rounds as sets (Set 2/3), as on the run screens.
                        text = if (sets.firstOrNull()?.let { allSets.isSupersetSet(it) } == true) {
                            stringResource(R.string.set_format, roundNumber, totalRounds)
                        } else {
                            stringResource(R.string.loop_current_round, roundNumber, totalRounds)
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSecondary
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Status badge
                when (roundStatus) {
                    ExerciseStatus.DONE -> {
                        Box(
                            modifier = Modifier
                                .background(cs.primaryContainer, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.status_complete),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onPrimaryContainer
                            )
                        }
                    }
                    ExerciseStatus.CURRENT -> {
                        Box(
                            modifier = Modifier
                                .background(accentTrack(), RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.nav_current),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = workoutAccent()
                            )
                        }
                    }
                    ExerciseStatus.PENDING -> { /* no badge */ }
                }
            }

            // The round's exercises in running order
            sets.forEachIndexed { index, set ->
                val setIndex = allSets.indexOf(set)
                val isCurrent = setIndex == currentSetIndex
                val exercise = exercises.getOrNull(set.exerciseIndex)?.second
                val isIsometric = exercise?.type == "Isometric"
                val isEditing = editingSetIndex == setIndex
                val isEditorOpen = isEditing && !set.isSkipped

                NavigationRoundSetRow(
                    set = set,
                    setIndex = setIndex,
                    exercise = exercise,
                    isCurrent = isCurrent,
                    isIsometric = isIsometric,
                    isEditing = isEditing,
                    editingMetric = editingMetric,
                    onTogglePillEditing = onToggleEditing,
                    onJumpToSet = onJumpToSet,
                    onRedoSet = onRedoSet,
                    onToggleComplete = onToggleComplete,
                    isLast = index == sets.lastIndex && !isEditorOpen
                )
                if (isEditorOpen) {
                    InlineBilateralEditor(
                        set = set,
                        setIndex = setIndex,
                        isIsometric = isIsometric,
                        editingMetric = editingMetric,
                        onUpdateTargetValue = onUpdateTargetValue,
                        onUpdateActualValue = onUpdateActualValue,
                        onUpdateSetWeightG = onUpdateSetWeightG,
                        onUpdateSetDistanceCm = onUpdateSetDistanceCm,
                        onUpdateSetAssistanceG = onUpdateSetAssistanceG,
                        isLast = index == sets.lastIndex
                    )
                }
            }
        }
    }
}

/**
 * Set rows of a round.
 */
@Composable
private fun NavigationRoundSetRow(
    set: ProgramWorkoutSet,
    setIndex: Int,
    exercise: Exercise?,
    isCurrent: Boolean,
    isIsometric: Boolean,
    isEditing: Boolean,
    editingMetric: EditingMetric,
    onTogglePillEditing: (Int, EditingMetric) -> Unit,
    onJumpToSet: (Int) -> Unit,
    onRedoSet: (Int) -> Unit,
    onToggleComplete: (Int) -> Unit,
    isLast: Boolean
) {
    val cs = MaterialTheme.colorScheme
    val accentNow = workoutAccent()
    val setStatus = when {
        set.isCompleted -> SetStatus.COMPLETED
        set.isSkipped -> SetStatus.SKIPPED
        isCurrent -> SetStatus.CURRENT
        else -> SetStatus.PENDING
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isCurrent) {
                    Modifier
                        .background(accentTrack())
                        .drawBehind {
                            drawLine(
                                color = accentNow,
                                start = Offset(startEdge(), 0f),
                                end = Offset(startEdge(), size.height),
                                strokeWidth = 3.dp.toPx()
                            )
                        }
                } else if (set.isSkipped) {
                    Modifier.background(cs.surfaceContainerHigh)
                } else {
                    Modifier
                }
            )
            .then(
                if (!isLast) {
                    Modifier.drawBehind {
                        drawLine(
                            color = cs.surfaceContainerHighest,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                } else Modifier
            )
            .padding(
                start = if (isCurrent) 13.dp else 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SetStatusIcon(
            status = setStatus,
            onClick = { onToggleComplete(setIndex) }
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = listOfNotNull(
                    exercise?.name,
                    set.side?.let { stringResource(if (it == "Right") R.string.side_right else R.string.side_left) },
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                color = when (setStatus) {
                    SetStatus.COMPLETED -> cs.onSurface
                    SetStatus.CURRENT -> workoutAccent()
                    SetStatus.PENDING, SetStatus.SKIPPED -> cs.onSurfaceVariant
                }
            )
            Spacer(modifier = Modifier.height(2.dp))
            SetValueText(
                set = set,
                setIndex = setIndex,
                exercise = exercise,
                status = setStatus,
                isIsometric = isIsometric,
                isEditing = isEditing,
                editingMetric = editingMetric,
                onTogglePillEditing = if (setStatus != SetStatus.SKIPPED) onTogglePillEditing else null
            )
        }

        SetActionButton(
            setStatus = setStatus,
            setIndex = setIndex,
            onJumpToSet = onJumpToSet,
            onRedoSet = onRedoSet
        )
    }
}
