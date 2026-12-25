package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.data.isSupersetSet
import androidx.compose.foundation.background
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
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.workoutAccent

@Composable
internal fun NavigationExerciseCard(
    displayNumber: Int,
    exercise: Exercise,
    exerciseStatus: ExerciseStatus,
    sets: List<ProgramWorkoutSet>,
    allSets: List<ProgramWorkoutSet>,
    currentSetIndex: Int,
    totalSets: Int,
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
    val isUnilateral = exercise.laterality == "Unilateral"
    val exerciseType = exercise.type
    Card(
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column {
            NavigationExerciseHeader(
                displayNumber = displayNumber,
                exerciseName = exercise.name,
                exerciseType = exerciseType,
                exerciseStatus = exerciseStatus
            )

            if (isUnilateral) {
                // One side at a time: grouped by set number.
                val setsByNumber = sets.groupBy { it.setNumber }
                val groupedEntries = setsByNumber.entries.toList()
                groupedEntries.forEachIndexed { groupIndex, (setNumber, sideSets) ->
                    val rightSet = sideSets.find { it.side == "Right" }
                    val leftSet = sideSets.find { it.side == "Left" }
                    val rightSetIndex = rightSet?.let { allSets.indexOf(it) } ?: -1
                    val leftSetIndex = leftSet?.let { allSets.indexOf(it) } ?: -1

                    // Whether either side is the current set.
                    val isCurrent = rightSetIndex == currentSetIndex || leftSetIndex == currentSetIndex
                    val isEditingRight = editingSetIndex == rightSetIndex && rightSetIndex >= 0
                    val isEditingLeft = editingSetIndex == leftSetIndex && leftSetIndex >= 0
                    val isEitherEditing = isEditingRight || isEditingLeft
                    val pairSkipped = (rightSet?.isSkipped == true) || (leftSet?.isSkipped == true)
                    val isEditorOpen = isEitherEditing && !pairSkipped
                    val isLastGroup = groupIndex == groupedEntries.lastIndex

                    NavigationUnilateralSetRow(
                        setNumber = setNumber,
                        totalSets = totalSets,
                        superset = (rightSet ?: leftSet)?.let { allSets.isSupersetSet(it) } == true,
                        rightSet = rightSet,
                        leftSet = leftSet,
                        exercise = exercise,
                        isCurrent = isCurrent,
                        rightSetIndex = rightSetIndex,
                        leftSetIndex = leftSetIndex,
                        currentSetIndex = currentSetIndex,
                        isIsometric = exerciseType == "Isometric",
                        editingRight = isEditingRight,
                        editingLeft = isEditingLeft,
                        editingMetric = editingMetric,
                        onTogglePillEditing = onToggleEditing,
                        onJumpToSet = onJumpToSet,
                        onRedoSet = onRedoSet,
                        onToggleComplete = onToggleComplete,
                        isLast = isLastGroup && !isEditorOpen
                    )
                    if (isEditorOpen) {
                        InlineUnilateralEditor(
                            rightSet = rightSet,
                            leftSet = leftSet,
                            rightSetIndex = rightSetIndex,
                            leftSetIndex = leftSetIndex,
                            editingRight = isEditingRight,
                            editingLeft = isEditingLeft,
                            editingMetric = editingMetric,
                            isIsometric = exerciseType == "Isometric",
                            onUpdateTargetValue = onUpdateTargetValue,
                            onUpdateActualValue = onUpdateActualValue,
                            onUpdateSetWeightG = onUpdateSetWeightG,
                            onUpdateSetDistanceCm = onUpdateSetDistanceCm,
                            onUpdateSetAssistanceG = onUpdateSetAssistanceG,
                            isLast = isLastGroup
                        )
                    }
                }
            } else {
                // Both sides together: one row per set.
                sets.forEachIndexed { index, set ->
                    val setIndex = allSets.indexOf(set)
                    val isCurrent = setIndex == currentSetIndex
                    val isEditing = editingSetIndex == setIndex
                    val isEditorOpen = isEditing && !set.isSkipped

                    NavigationBilateralSetRow(
                        set = set,
                        setIndex = setIndex,
                        exercise = exercise,
                        totalSets = totalSets,
                        superset = allSets.isSupersetSet(set),
                        isCurrent = isCurrent,
                        isIsometric = exerciseType == "Isometric",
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
                            isIsometric = exerciseType == "Isometric",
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
}

@Composable
private fun NavigationExerciseHeader(
    displayNumber: Int,
    exerciseName: String,
    exerciseType: String,
    exerciseStatus: ExerciseStatus
) {
    val cs = MaterialTheme.colorScheme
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
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(workoutAccent(), MaterialTheme.shapes.extraSmall),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = displayNumber.toString(),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = cs.surface
            )
        }

        Text(
            text = exerciseName,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface,
            modifier = Modifier.weight(1f)
        )

        Box(
            modifier = Modifier
                .background(cs.surfaceContainerHighest, RoundedCornerShape(4.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(
                text = stringResource(
                    if (exerciseType == "Isometric") R.string.nav_type_isometric_short
                    else R.string.nav_type_dynamic_short
                ),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurfaceVariant
            )
        }

        when (exerciseStatus) {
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
            ExerciseStatus.PENDING -> { /*  */ }
        }
    }
}

/**
 * Set row, both sides together.
 */
@Composable
private fun NavigationBilateralSetRow(
    set: ProgramWorkoutSet,
    setIndex: Int,
    exercise: Exercise,
    totalSets: Int,
    superset: Boolean,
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
                top = 12.dp,
                bottom = 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SetStatusIcon(
            status = setStatus,
            onClick = { onToggleComplete(setIndex) }
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (superset) stringResource(R.string.set_format, set.roundNumber, set.totalRounds) else stringResource(R.string.set_format, set.setNumber, totalSets),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    color = when (setStatus) {
                        SetStatus.COMPLETED -> cs.onSurface
                        SetStatus.CURRENT -> workoutAccent()
                        SetStatus.PENDING, SetStatus.SKIPPED -> cs.onSurfaceVariant
                    }
                )
                // A round badge for sets in a loop.
                if (set.loopId != null && set.totalRounds > 1 && !superset) {
                    Box(
                        modifier = Modifier
                            .background(cs.secondaryContainer, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.round_badge, set.roundNumber),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSecondaryContainer
                        )
                    }
                }
            }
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

/**
 * Set row, one side at a time.
 */
@Composable
private fun NavigationUnilateralSetRow(
    setNumber: Int,
    totalSets: Int,
    superset: Boolean,
    rightSet: ProgramWorkoutSet?,
    leftSet: ProgramWorkoutSet?,
    exercise: Exercise,
    isCurrent: Boolean,
    rightSetIndex: Int,
    leftSetIndex: Int,
    currentSetIndex: Int,
    isIsometric: Boolean,
    editingRight: Boolean,
    editingLeft: Boolean,
    editingMetric: EditingMetric,
    onTogglePillEditing: (Int, EditingMetric) -> Unit,
    onJumpToSet: (Int) -> Unit,
    onRedoSet: (Int) -> Unit,
    onToggleComplete: (Int) -> Unit,
    isLast: Boolean
) {
    val cs = MaterialTheme.colorScheme
    val accentNow = workoutAccent()
    // COMPLETED when both are, SKIPPED when either is, CURRENT when running.
    val setStatus = when {
        rightSet?.isCompleted == true && leftSet?.isCompleted == true -> SetStatus.COMPLETED
        rightSet?.isSkipped == true || leftSet?.isSkipped == true -> SetStatus.SKIPPED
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
                } else if (setStatus == SetStatus.SKIPPED) {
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
                top = 12.dp,
                bottom = 12.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SetStatusIcon(
            status = setStatus,
            onClick = {
                // The side at currentSetIndex comes first, so the caller can tell CURRENT.
                val targetIdx = when {
                    rightSetIndex == currentSetIndex -> rightSetIndex
                    leftSetIndex == currentSetIndex -> leftSetIndex
                    rightSetIndex >= 0 -> rightSetIndex
                    else -> leftSetIndex
                }
                onToggleComplete(targetIdx)
            }
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (superset) {
                        val round = (rightSet ?: leftSet)
                        stringResource(R.string.set_format, round?.roundNumber ?: setNumber, round?.totalRounds ?: totalSets)
                    } else {
                        stringResource(R.string.set_format, setNumber, totalSets)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                    color = when (setStatus) {
                        SetStatus.COMPLETED -> cs.onSurface
                        SetStatus.CURRENT -> workoutAccent()
                        SetStatus.PENDING, SetStatus.SKIPPED -> cs.onSurfaceVariant
                    }
                )
                // A round badge for sets in a loop (from rightSet).
                val loopSet = rightSet ?: leftSet
                if (loopSet != null && loopSet.loopId != null && loopSet.totalRounds > 1 && !superset) {
                    Box(
                        modifier = Modifier
                            .background(cs.secondaryContainer, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.round_badge, loopSet.roundNumber),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSecondaryContainer
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            UnilateralValueText(
                rightSet = rightSet,
                leftSet = leftSet,
                rightSetIndex = rightSetIndex,
                leftSetIndex = leftSetIndex,
                exercise = exercise,
                status = setStatus,
                isIsometric = isIsometric,
                rightIsCurrent = rightSetIndex == currentSetIndex,
                leftIsCurrent = leftSetIndex == currentSetIndex,
                editingRight = editingRight,
                editingLeft = editingLeft,
                editingMetric = editingMetric,
                onTogglePillEditing = onTogglePillEditing
            )
        }

        // Action buttons (use the right side's set index).
        SetActionButton(
            setStatus = setStatus,
            setIndex = if (rightSetIndex >= 0) rightSetIndex else leftSetIndex,
            onJumpToSet = onJumpToSet,
            onRedoSet = onRedoSet
        )
    }
}
