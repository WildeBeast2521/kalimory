package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.util.kgStringToG
import io.github.gonbei774.calisthenicsmemory.util.isKgText
import io.github.gonbei774.calisthenicsmemory.util.kgText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.SideEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalSetEntry
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalActionsScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTextButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalToggleButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalWorkoutButton
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepper
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StepperSize

/**
 * Confirms or corrects the counted value when a set ends.
 * A timer's count is an estimate, so + and - fix the reps or seconds before saving.
 *
 * Tracked weight, distance and assistance can be entered here too.
 *
 * @param initialValue the timer's count
 * @param unit reps or s
 * @param targetValue the set's target, offered in one tap; 0 for none
 * @param weightTrackingEnabled whether to show the weight field
 * @param distanceTrackingEnabled whether to show the distance field
 * @param assistanceTrackingEnabled whether to show the assistance field
 * @param initialWeightG starting weight (g)
 * @param initialDistanceCm starting distance (cm)
 * @param initialAssistanceG starting assistance (g)
 * @param previousWeightG last weight (g), shown as a hint
 * @param previousDistanceCm last distance (cm), shown as a hint
 * @param previousAssistanceG last assistance (g), shown as a hint
 * @param onConfirm saves the corrected reps or seconds, weight (g), distance (cm) and assistance (g)
 * @param onDismiss cancels, back to the exercise
 */
@Composable
fun RecordAdjustPanel(
    initialValue: Int,
    unit: String,
    targetValue: Int = 0,
    weightTrackingEnabled: Boolean = false,
    distanceTrackingEnabled: Boolean = false,
    assistanceTrackingEnabled: Boolean = false,
    initialWeightG: Int? = null,
    initialDistanceCm: Int? = null,
    initialAssistanceG: Int? = null,
    previousWeightG: Int? = null,
    previousDistanceCm: Int? = null,
    previousAssistanceG: Int? = null,
    initialWarmUp: Boolean = false,
    /** False where the set cannot be marked as a warm-up (program sets). */
    allowWarmUp: Boolean = true,
    onConfirm: (value: Int, weightG: Int?, distanceCm: Int?, assistanceG: Int?, warmUp: Boolean) -> Unit,
    onCancel: () -> Unit,
) {
    var value by remember { mutableIntStateOf(initialValue) }

    var weightStr by remember { mutableStateOf(initialWeightG?.let { kgText(it) } ?: "") }
    var distanceStr by remember { mutableStateOf(initialDistanceCm?.toString() ?: "") }
    var assistanceStr by remember { mutableStateOf(initialAssistanceG?.let { kgText(it) } ?: "") }

    val context = LocalContext.current
    val showWarmUp = allowWarmUp && remember { WorkoutPreferences(context).isWarmUpMarkingEnabled() }
    var warmUp by remember { mutableStateOf(initialWarmUp) }
    // The value also stands large in the hero zone.
    LocalSetEntry.current?.let { entry ->
        SideEffect {
            entry.value = value
            entry.unit = unit
        }
    }
    // At large text or beside the number (a short, wide window) there is no room for a heading: the stepper says the unit, and Warm-up sits beside Cancel.
    val tight = isLargeFontScale() || LocalActionsScroll.current
    val warmUpToggle: @Composable () -> Unit = { KalToggleButton(stringResource(R.string.set_warm_up), warmUp, { warmUp = it }) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KalSpace.xs)) {
        // Where the whole action column scrolls, a second scroll inside it would only trap the finger.
        val ownScroll = !LocalActionsScroll.current
        Box(if (ownScroll) Modifier.heightIn(max = 260.dp) else Modifier) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (ownScroll) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(KalSpace.xs),
            ) {
                if (!tight) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(KalSpace.xs),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(if (unit == stringResource(R.string.unit_reps)) R.string.workout_reps_in_set else R.string.workout_seconds_in_set),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (showWarmUp) warmUpToggle()
                    }
                }
                KalStepper(
                    value = value,
                    onValueChange = { value = it },
                    range = 0..9999,
                    valueText = "$value",
                    unit = unit,
                    decreaseLabel = stringResource(R.string.workout_count_decrease),
                    increaseLabel = stringResource(R.string.workout_count_increase),
                    size = StepperSize.Workout,
                )
                if (targetValue > 0) {
                    KalTonalButton(stringResource(R.string.record_set_to_target, targetValue, unit), { value = targetValue }, enabled = value != targetValue)
                }
                if (distanceTrackingEnabled) {
                    TrackedStepper(stringResource(R.string.distance_input_label), previousDistanceCm?.toString(), distanceStr) { input ->
                        val normalized = normalizeNumber(input)
                        if (normalized.isEmpty() || normalized.toIntOrNull() != null) distanceStr = normalized
                    }
                }
                if (weightTrackingEnabled) {
                    TrackedStepper(stringResource(R.string.weight_input_label), previousWeightG?.let { kgText(it) }, weightStr, decimals = true) { input ->
                        val normalized = normalizeNumber(input)
                        if (isKgText(normalized)) weightStr = normalized
                    }
                }
                if (assistanceTrackingEnabled) {
                    TrackedStepper(stringResource(R.string.assistance_input_label), previousAssistanceG?.let { kgText(it) }, assistanceStr, decimals = true) { input ->
                        val normalized = normalizeNumber(input)
                        if (isKgText(normalized)) assistanceStr = normalized
                    }
                }
            }
        }
        KalWorkoutButton(
            label = stringResource(R.string.workout_save_set),
            icon = AppIcons.Check,
            onClick = {
                onConfirm(
                    value,
                    if (weightTrackingEnabled) kgStringToG(weightStr) else null,
                    if (distanceTrackingEnabled) distanceStr.toIntOrNull() else null,
                    if (assistanceTrackingEnabled) kgStringToG(assistanceStr) else null,
                    if (showWarmUp) warmUp else initialWarmUp,
                )
            },
        )
        if (tight && showWarmUp) {
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, itemVerticalAlignment = Alignment.CenterVertically) {
                warmUpToggle()
                KalTextButton(stringResource(R.string.cancel), onCancel)
            }
        } else {
            KalTextButton(stringResource(R.string.cancel), onCancel, Modifier.fillMaxWidth())
        }
    }
}

/** A tracked load or distance, with last session's value when there is one. */
@Composable
private fun TrackedStepper(label: String, previous: String?, value: String, decimals: Boolean = false, onValueChange: (String) -> Unit) {
    MetricStepper(
        label = if (previous == null) label else label + " · " + stringResource(R.string.previous_value_format, previous),
        value = value,
        onValueChange = onValueChange,
        keyboardType = if (decimals) KeyboardType.Decimal else KeyboardType.Number,
        decimals = decimals,
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun normalizeNumber(s: String): String = s
    .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
    .replace("．", ".")
