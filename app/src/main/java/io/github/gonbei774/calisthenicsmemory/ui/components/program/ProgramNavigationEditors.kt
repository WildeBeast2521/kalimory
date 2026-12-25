package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.util.kgText
import io.github.gonbei774.calisthenicsmemory.ui.components.common.NumberStepButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.workoutAccent

/**
 * Inline editor, both sides together: one row of minus, value, plus.
 *
 * A COMPLETED set edits actualValue, others targetValue.
 */
@Composable
internal fun InlineBilateralEditor(
    set: ProgramWorkoutSet,
    setIndex: Int,
    isIsometric: Boolean,
    editingMetric: EditingMetric,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateActualValue: (Int, Int) -> Unit,
    onUpdateSetWeightG: (Int, Int?) -> Unit,
    onUpdateSetDistanceCm: (Int, Int?) -> Unit,
    onUpdateSetAssistanceG: (Int, Int?) -> Unit,
    isLast: Boolean
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(cs.surfaceContainerHigh)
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        when (editingMetric) {
            EditingMetric.REPS -> {
                val unit = stringResource(if (isIsometric) R.string.unit_seconds else R.string.unit_reps)
                val isEditingActual = set.isCompleted
                val currentValue = if (isEditingActual) set.actualValue else set.targetValue
                InlineValueEditorCore(
                    value = currentValue,
                    unit = unit,
                    onChange = { newValue ->
                        if (isEditingActual) onUpdateActualValue(setIndex, newValue)
                        else onUpdateTargetValue(setIndex, newValue)
                    },
                    compact = false,
                    // A set done may count nothing; a target may not.
                    min = if (isEditingActual) 0 else 1
                )
            }
            EditingMetric.WEIGHT -> InlineWeightEditor(
                valueG = set.weightG,
                onChange = { onUpdateSetWeightG(setIndex, it) }
            )
            EditingMetric.DISTANCE -> InlineDistanceEditor(
                valueCm = set.distanceCm,
                onChange = { onUpdateSetDistanceCm(setIndex, it) }
            )
            EditingMetric.ASSISTANCE -> InlineAssistanceEditor(
                valueG = set.assistanceG,
                onChange = { onUpdateSetAssistanceG(setIndex, it) }
            )
        }
    }
}

/**
 * Inline editor, one side at a time: R and L edited apart.
 */
@Composable
internal fun InlineUnilateralEditor(
    rightSet: ProgramWorkoutSet?,
    leftSet: ProgramWorkoutSet?,
    rightSetIndex: Int,
    leftSetIndex: Int,
    editingRight: Boolean,
    editingLeft: Boolean,
    editingMetric: EditingMetric,
    isIsometric: Boolean,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateActualValue: (Int, Int) -> Unit,
    onUpdateSetWeightG: (Int, Int?) -> Unit,
    onUpdateSetDistanceCm: (Int, Int?) -> Unit,
    onUpdateSetAssistanceG: (Int, Int?) -> Unit,
    isLast: Boolean
) {
    val cs = MaterialTheme.colorScheme
    val unit = stringResource(if (isIsometric) R.string.unit_seconds else R.string.unit_reps)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(cs.surfaceContainerHigh)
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (editingMetric) {
            EditingMetric.REPS -> {
                if (editingRight && rightSet != null && rightSetIndex >= 0 && !rightSet.isSkipped) {
                    UnilateralEditorBlock(
                        sideLabel = stringResource(R.string.right_short),
                        set = rightSet,
                        setIndex = rightSetIndex,
                        unit = unit,
                        onUpdateTargetValue = onUpdateTargetValue,
                        onUpdateActualValue = onUpdateActualValue,
                        compact = false
                    )
                } else if (editingLeft && leftSet != null && leftSetIndex >= 0 && !leftSet.isSkipped) {
                    UnilateralEditorBlock(
                        sideLabel = stringResource(R.string.left_short),
                        set = leftSet,
                        setIndex = leftSetIndex,
                        unit = unit,
                        onUpdateTargetValue = onUpdateTargetValue,
                        onUpdateActualValue = onUpdateActualValue,
                        compact = false
                    )
                }
            }
            EditingMetric.WEIGHT -> {
                // Shared by R and L: the right set stands for both, and the callback writes both.
                val repSet = rightSet ?: leftSet
                val repIndex = if (rightSetIndex >= 0) rightSetIndex else leftSetIndex
                if (repSet != null && repIndex >= 0) {
                    InlineWeightEditor(
                        valueG = repSet.weightG,
                        onChange = { onUpdateSetWeightG(repIndex, it) }
                    )
                }
            }
            EditingMetric.DISTANCE -> {
                val repSet = rightSet ?: leftSet
                val repIndex = if (rightSetIndex >= 0) rightSetIndex else leftSetIndex
                if (repSet != null && repIndex >= 0) {
                    InlineDistanceEditor(
                        valueCm = repSet.distanceCm,
                        onChange = { onUpdateSetDistanceCm(repIndex, it) }
                    )
                }
            }
            EditingMetric.ASSISTANCE -> {
                val repSet = rightSet ?: leftSet
                val repIndex = if (rightSetIndex >= 0) rightSetIndex else leftSetIndex
                if (repSet != null && repIndex >= 0) {
                    InlineAssistanceEditor(
                        valueG = repSet.assistanceG,
                        onChange = { onUpdateSetAssistanceG(repIndex, it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun UnilateralEditorBlock(
    sideLabel: String,
    set: ProgramWorkoutSet,
    setIndex: Int,
    unit: String,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateActualValue: (Int, Int) -> Unit,
    compact: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    val isEditingActual = set.isCompleted
    val currentValue = if (isEditingActual) set.actualValue else set.targetValue
    val onChange: (Int) -> Unit = { newValue ->
        if (isEditingActual) onUpdateActualValue(setIndex, newValue)
        else onUpdateTargetValue(setIndex, newValue)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$sideLabel:",
            fontSize = if (compact) 12.sp else 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(if (compact) 6.dp else 10.dp))
        InlineValueEditorCore(
            value = currentValue,
            unit = unit,
            onChange = onChange,
            compact = compact,
            min = if (isEditingActual) 0 else 1
        )
    }
}

@Composable
private fun InlineValueEditorCore(
    value: Int,
    unit: String,
    onChange: (Int) -> Unit,
    compact: Boolean,
    min: Int
) {
    val cs = MaterialTheme.colorScheme
    val buttonSize = if (compact) 32.dp else 36.dp
    val valueMinWidth = if (compact) 56.dp else 72.dp
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        RepeatableStepButton(
            label = "−",
            size = buttonSize,
            enabled = value > min,
            contentDescription = stringResource(R.string.nav_step_decrement),
            onStep = {
                val next = (value - 1).coerceAtLeast(min)
                if (next != value) {
                    onChange(next); true
                } else false
            }
        )
        Box(
            modifier = Modifier.widthIn(min = valueMinWidth),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value.toString(),
                    fontSize = if (compact) 16.sp else 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = unitFor(value, unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        RepeatableStepButton(
            label = "+",
            size = buttonSize,
            enabled = true,
            contentDescription = stringResource(R.string.nav_step_increment),
            onStep = {
                onChange(value + 1); true
            }
        )
    }
}

/**
 * Weight editor (shown in kg, stored in g, steps of 1000 g).
 */
@Composable
private fun InlineWeightEditor(
    valueG: Int?,
    onChange: (Int?) -> Unit
) {
    InlineTrackingEditorCore(
        valueDisplay = valueG?.let { kgText(it) } ?: "–",
        unit = stringResource(R.string.unit_kg),
        accentColor = workoutAccent(),
        decrementEnabled = (valueG ?: 0) > 0,
        onDecrement = {
            val next = ((valueG ?: 0) - 1000).coerceAtLeast(0)
            if (next != (valueG ?: 0)) {
                onChange(next); true
            } else false
        },
        onIncrement = {
            onChange(((valueG ?: 0) + 1000).coerceAtLeast(0)); true
        }
    )
}

/**
 * Distance editor (cm, steps of 1).
 */
@Composable
private fun InlineDistanceEditor(
    valueCm: Int?,
    onChange: (Int?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    InlineTrackingEditorCore(
        valueDisplay = valueCm?.toString() ?: "–",
        unit = stringResource(R.string.unit_cm),
        accentColor = cs.secondary,
        decrementEnabled = (valueCm ?: 0) > 0,
        onDecrement = {
            val next = ((valueCm ?: 0) - 1).coerceAtLeast(0)
            if (next != (valueCm ?: 0)) {
                onChange(next); true
            } else false
        },
        onIncrement = {
            onChange(((valueCm ?: 0) + 1).coerceAtLeast(0)); true
        }
    )
}

/**
 * Assistance editor (shown in kg, stored in g, steps of 1000 g).
 */
@Composable
private fun InlineAssistanceEditor(
    valueG: Int?,
    onChange: (Int?) -> Unit
) {
    InlineTrackingEditorCore(
        valueDisplay = valueG?.let { kgText(it) } ?: "–",
        unit = stringResource(R.string.unit_kg),
        accentColor = workoutAccent(),
        decrementEnabled = (valueG ?: 0) > 0,
        onDecrement = {
            val next = ((valueG ?: 0) - 1000).coerceAtLeast(0)
            if (next != (valueG ?: 0)) {
                onChange(next); true
            } else false
        },
        onIncrement = {
            onChange(((valueG ?: 0) + 1000).coerceAtLeast(0)); true
        }
    )
}

/**
 * accentColor tints the unit to tell the values apart.
 */
@Composable
private fun InlineTrackingEditorCore(
    valueDisplay: String,
    unit: String,
    accentColor: Color,
    decrementEnabled: Boolean,
    onDecrement: () -> Boolean,
    onIncrement: () -> Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RepeatableStepButton(
            label = "−",
            size = 36.dp,
            enabled = decrementEnabled,
            contentDescription = stringResource(R.string.nav_step_decrement),
            onStep = onDecrement
        )
        Box(
            modifier = Modifier.widthIn(min = 80.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = valueDisplay,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
        RepeatableStepButton(
            label = "+",
            size = 36.dp,
            enabled = true,
            contentDescription = stringResource(R.string.nav_step_increment),
            onStep = onIncrement
        )
    }
}

/**
 * Round step button that repeats while held.
 * - a tap fires once, at once
 * - held 350 ms, it repeats every 80 ms
 * - repeating stops when onStep returns false (nothing left to change)
 */
@Composable
private fun RepeatableStepButton(
    label: String,
    size: androidx.compose.ui.unit.Dp,
    enabled: Boolean,
    contentDescription: String,
    onStep: () -> Boolean
) {
    NumberStepButton(increment = label == "+", contentDescription = contentDescription, enabled = enabled, size = size, onStep = onStep)
}
