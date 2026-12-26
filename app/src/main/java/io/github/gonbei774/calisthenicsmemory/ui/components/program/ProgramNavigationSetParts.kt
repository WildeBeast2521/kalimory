package io.github.gonbei774.calisthenicsmemory.ui.components.program

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.util.kgText
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.workoutAccent

/**
 * With onClick it is tappable within a 48 dp target.
 * A11y: "mark not done" when COMPLETED, else "mark done".
 */
@Composable
internal fun SetStatusIcon(
    status: SetStatus,
    onClick: (() -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val description = stringResource(
        if (status == SetStatus.COMPLETED) R.string.nav_uncheck_set
        else R.string.nav_check_set
    )
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .then(if (onClick != null) Modifier.semantics { contentDescription = description }.clickable(role = Role.Button) { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .then(
                    when (status) {
                        SetStatus.COMPLETED -> Modifier.background(cs.primary, CircleShape)
                        SetStatus.CURRENT -> Modifier.background(workoutAccent(), CircleShape)
                        SetStatus.PENDING -> Modifier.border(2.dp, cs.outline, CircleShape)
                        SetStatus.SKIPPED -> Modifier.background(cs.outline, CircleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when (status) {
                SetStatus.COMPLETED -> {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = null,
                        tint = cs.surface,
                        modifier = Modifier.size(14.dp)
                    )
                }
                SetStatus.CURRENT -> {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(cs.surface, CircleShape)
                    )
                }
                SetStatus.SKIPPED -> {
                    Text(
                        text = "−",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurfaceVariant
                    )
                }
                SetStatus.PENDING -> { /*  */ }
            }
        }
    }
}

/**
 * The reps or seconds pill and one pill per tracked value.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SetValueText(
    set: ProgramWorkoutSet,
    setIndex: Int,
    exercise: Exercise?,
    status: SetStatus,
    isIsometric: Boolean,
    isEditing: Boolean = false,
    editingMetric: EditingMetric = EditingMetric.REPS,
    onTogglePillEditing: ((Int, EditingMetric) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val unit = stringResource(if (isIsometric) R.string.unit_seconds else R.string.unit_reps)

    if (status == SetStatus.SKIPPED) {
        Text(
            text = stringResource(R.string.nav_skipped),
            fontSize = 13.sp,
            fontStyle = FontStyle.Italic,
            color = cs.onSurfaceVariant
        )
        return
    }

    val (valueText, valueColor) = when (status) {
        SetStatus.COMPLETED -> "${set.actualValue}" to cs.primary
        SetStatus.CURRENT -> (if (set.targetValue > 0) "${set.actualValue}/${set.targetValue}" else "${set.actualValue}") to cs.onSurfaceVariant
        SetStatus.PENDING -> (if (set.targetValue > 0) "${set.targetValue}" else "") to cs.onSurfaceVariant
        SetStatus.SKIPPED -> "" to cs.onSurfaceVariant
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ValuePill(
            valueText = valueText,
            valueColor = valueColor,
            unit = unit,
            isEditing = isEditing && editingMetric == EditingMetric.REPS,
            onClick = onTogglePillEditing?.let { cb -> { cb(setIndex, EditingMetric.REPS) } }
        )
        TrackingPills(
            set = set,
            setIndex = setIndex,
            exercise = exercise,
            isEditing = isEditing,
            editingMetric = editingMetric,
            onTogglePillEditing = onTogglePillEditing
        )
    }
}

/**
 * Weight, distance and assistance pills, only those the exercise tracks.
 */
@Composable
private fun TrackingPills(
    set: ProgramWorkoutSet,
    setIndex: Int,
    exercise: Exercise?,
    isEditing: Boolean,
    editingMetric: EditingMetric,
    onTogglePillEditing: ((Int, EditingMetric) -> Unit)?
) {
    val cs = MaterialTheme.colorScheme
    if (exercise == null) return
    if (exercise.weightTrackingEnabled) {
        TrackingPill(
            prefix = stringResource(R.string.workout_label_weight),
            valueText = set.weightG?.let { kgText(it) } ?: "–",
            unit = stringResource(R.string.unit_kg),
            accentColor = workoutAccent(),
            isEditing = isEditing && editingMetric == EditingMetric.WEIGHT,
            onClick = onTogglePillEditing?.let { cb -> { cb(setIndex, EditingMetric.WEIGHT) } }
        )
    }
    if (exercise.distanceTrackingEnabled) {
        TrackingPill(
            prefix = stringResource(R.string.workout_label_distance),
            valueText = set.distanceCm?.toString() ?: "–",
            unit = stringResource(R.string.unit_cm),
            accentColor = cs.secondary,
            isEditing = isEditing && editingMetric == EditingMetric.DISTANCE,
            onClick = onTogglePillEditing?.let { cb -> { cb(setIndex, EditingMetric.DISTANCE) } }
        )
    }
    if (exercise.assistanceTrackingEnabled) {
        TrackingPill(
            prefix = stringResource(R.string.workout_label_assistance),
            valueText = set.assistanceG?.let { kgText(it) } ?: "–",
            unit = stringResource(R.string.unit_kg),
            accentColor = workoutAccent(),
            isEditing = isEditing && editingMetric == EditingMetric.ASSISTANCE,
            onClick = onTogglePillEditing?.let { cb -> { cb(setIndex, EditingMetric.ASSISTANCE) } }
        )
    }
}

/** Where a line begins: the left edge, or the right one in a right-to-left language. */
internal fun DrawScope.startEdge(): Float = if (layoutDirection == LayoutDirection.Rtl) size.width else 0f

/** The small pill keeps its look inside a 48 dp target and is read as one button, value and unit together. */
@Composable
private fun Modifier.pillAction(onClick: (() -> Unit)?, spoken: String): Modifier {
    if (onClick == null) return this
    val edit = stringResource(R.string.edit)
    return minimumInteractiveComponentSize()
        .clickable(onClickLabel = edit, role = Role.Button, onClick = onClick)
        .clearAndSetSemantics { contentDescription = spoken }
}

/**
 * The border colour tells the values apart.
 */
@Composable
private fun TrackingPill(
    prefix: String,
    valueText: String,
    unit: String,
    accentColor: Color,
    isEditing: Boolean,
    onClick: (() -> Unit)?
) {
    val cs = MaterialTheme.colorScheme
    val shownUnit = unitFor(valueText.toIntOrNull() ?: 0, unit)
    val borderColor = if (isEditing) cs.primary else LocalKalColors.current.border
    val pillModifier = Modifier
        .pillAction(onClick, "$prefix $valueText $shownUnit")
        .border(1.dp, borderColor, RoundedCornerShape(6.dp))
        .padding(horizontal = 8.dp, vertical = 3.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = pillModifier
    ) {
        Text(
            text = prefix,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = accentColor
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(text = valueText, fontSize = 13.sp, color = cs.onSurface)
        Spacer(modifier = Modifier.width(3.dp))
        Text(text = shownUnit, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        if (onClick != null) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(AppIcons.Edit, contentDescription = null, modifier = Modifier.size(11.dp), tint = if (isEditing) cs.primary else cs.outline)
        }
    }
}

/**
 * Tappable value pill with an edit icon.
 */
@Composable
private fun ValuePill(
    valueText: String,
    valueColor: Color,
    unit: String,
    isEditing: Boolean,
    onClick: (() -> Unit)?,
    label: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    val shownUnit = unitFor(valueText.toIntOrNull() ?: 0, unit)
    val borderColor = if (isEditing) cs.primary else cs.outline
    val pillModifier = Modifier
        .pillAction(onClick, listOfNotNull(label, valueText, shownUnit).joinToString(" "))
        .border(1.dp, borderColor, RoundedCornerShape(6.dp))
        .padding(horizontal = 8.dp, vertical = 3.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = pillModifier
    ) {
        Text(text = valueText, fontSize = 13.sp, color = valueColor)
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = shownUnit, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        if (onClick != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(AppIcons.Edit, contentDescription = null, modifier = Modifier.size(11.dp), tint = if (isEditing) cs.primary else cs.outline)
        }
    }
}

/**
 * A reps pill for each side and shared tracking pills.
 * Tracked values are shared by both sides, so edits go through the right side's index.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun UnilateralValueText(
    rightSet: ProgramWorkoutSet?,
    leftSet: ProgramWorkoutSet?,
    rightSetIndex: Int,
    leftSetIndex: Int,
    exercise: Exercise,
    status: SetStatus,
    isIsometric: Boolean,
    rightIsCurrent: Boolean,
    leftIsCurrent: Boolean,
    editingRight: Boolean,
    editingLeft: Boolean,
    editingMetric: EditingMetric,
    onTogglePillEditing: (Int, EditingMetric) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val unit = stringResource(if (isIsometric) R.string.unit_seconds else R.string.unit_reps)

    if (status == SetStatus.SKIPPED) {
        Text(
            text = stringResource(R.string.nav_skipped),
            fontSize = 13.sp,
            fontStyle = FontStyle.Italic,
            color = cs.onSurfaceVariant
        )
        return
    }

    val onClickRightReps: (() -> Unit)? = if (rightSet != null && !rightSet.isSkipped && rightSetIndex >= 0) {
        { onTogglePillEditing(rightSetIndex, EditingMetric.REPS) }
    } else null
    val onClickLeftReps: (() -> Unit)? = if (leftSet != null && !leftSet.isSkipped && leftSetIndex >= 0) {
        { onTogglePillEditing(leftSetIndex, EditingMetric.REPS) }
    } else null

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        // The second side drops to its own line rather than running under the row's button.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            UnilateralSidePill(
                side = stringResource(R.string.side_right),
                sideLabel = stringResource(R.string.right_short),
                set = rightSet,
                isCurrent = rightIsCurrent,
                unit = unit,
                isEditing = editingRight && editingMetric == EditingMetric.REPS,
                onClick = onClickRightReps
            )
            UnilateralSidePill(
                side = stringResource(R.string.side_left),
                sideLabel = stringResource(R.string.left_short),
                set = leftSet,
                isCurrent = leftIsCurrent,
                unit = unit,
                isEditing = editingLeft && editingMetric == EditingMetric.REPS,
                onClick = onClickLeftReps
            )
        }
        // Shared by both sides; edits start from the right one,
        // and onUpdateSet*G writes both.
        val representativeSet = rightSet ?: leftSet
        val representativeIndex = if (rightSetIndex >= 0) rightSetIndex else leftSetIndex
        val isPairEditing = (editingRight || editingLeft)
        if (representativeSet != null && representativeIndex >= 0) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TrackingPills(
                    set = representativeSet,
                    setIndex = representativeIndex,
                    exercise = exercise,
                    isEditing = isPairEditing,
                    editingMetric = editingMetric,
                    onTogglePillEditing = onTogglePillEditing
                )
            }
        }
    }
}

@Composable
private fun UnilateralSidePill(
    side: String,
    sideLabel: String,
    set: ProgramWorkoutSet?,
    isCurrent: Boolean,
    unit: String,
    isEditing: Boolean,
    onClick: (() -> Unit)?
) {
    val cs = MaterialTheme.colorScheme
    val sideStatus = when {
        set == null -> SetStatus.PENDING
        set.isCompleted -> SetStatus.COMPLETED
        set.isSkipped -> SetStatus.SKIPPED
        isCurrent -> SetStatus.CURRENT
        else -> SetStatus.PENDING
    }
    val (valueText, valueColor) = when (sideStatus) {
        SetStatus.COMPLETED -> "${set?.actualValue ?: 0}" to cs.primary
        SetStatus.CURRENT -> "${set?.actualValue ?: 0}/${set?.targetValue ?: 0}" to cs.onSurfaceVariant
        SetStatus.PENDING -> "${set?.targetValue ?: 0}" to cs.onSurfaceVariant
        SetStatus.SKIPPED -> "-" to cs.onSurfaceVariant
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = sideLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurfaceVariant,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Spacer(modifier = Modifier.width(4.dp))
        ValuePill(
            label = side,
            valueText = valueText,
            valueColor = valueColor,
            unit = unit,
            isEditing = isEditing,
            onClick = onClick
        )
    }
}

@Composable
internal fun SetActionButton(
    setStatus: SetStatus,
    setIndex: Int,
    onJumpToSet: (Int) -> Unit,
    onRedoSet: (Int) -> Unit
) {
    when (setStatus) {
        SetStatus.COMPLETED -> {
            KalTonalButton(stringResource(R.string.nav_redo), { onRedoSet(setIndex) }, modifier = Modifier.heightIn(min = 48.dp))
        }
        SetStatus.PENDING, SetStatus.SKIPPED -> {
            KalTonalButton(stringResource(R.string.nav_jump), { onJumpToSet(setIndex) }, modifier = Modifier.heightIn(min = 48.dp))
        }
        // The set in progress needs no action: it is already where the workout is.
        SetStatus.CURRENT -> Unit
    }
}

/** The track of the colour [workoutAccent] is showing, so accent text on it stays readable in both phases. */
@Composable
internal fun accentTrack(): Color {
    val kal = LocalKalColors.current
    return if (workoutAccent() == kal.restNumeral) kal.restTrack else kal.workTrack
}
