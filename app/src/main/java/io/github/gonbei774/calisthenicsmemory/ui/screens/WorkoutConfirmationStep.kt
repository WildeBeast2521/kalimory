package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.stoneKinds
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.ReviewCairn
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.shortWindow
import androidx.compose.ui.Alignment
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetFields
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EmptyCounts
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LiveSetRow
import io.github.gonbei774.calisthenicsmemory.util.kgStringToG
import io.github.gonbei774.calisthenicsmemory.util.isKgText
import io.github.gonbei774.calisthenicsmemory.util.kgText
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardInsets
import androidx.compose.runtime.getValue
import io.github.gonbei774.calisthenicsmemory.ui.components.common.MetricStepper
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.v2.BodySide
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.Laterality
import io.github.gonbei774.calisthenicsmemory.data.v2.SingleWorkout
import io.github.gonbei774.calisthenicsmemory.data.v2.SingleWorkoutSet

// Confirmation screen (one row per set for one-sided exercises).
@Composable
fun ConfirmationStep(
    session: WorkoutSession,
    onConfirm: (WorkoutSession) -> Unit,
    onAddSet: (WorkoutSession, Int) -> Unit
) {
    // Kept for this workout only, should Android recreate the screen.
    var comment by key(session.startedAtWallMillis) { rememberSaveable { mutableStateOf(session.comment) } }
    var showAddSetDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val showWarmUp = remember { WorkoutPreferences(context).isWarmUpMarkingEnabled() }
    val showEffort = remember { WorkoutPreferences(context).isEffortRatingEnabled() }

    // One side at a time: grouped by set number.
    val displaySets = remember(session) {
        if (session.exercise.laterality == "Unilateral") {
            session.sets.groupBy { it.setNumber }.map { (setNumber, sets) ->
                val rightSet = sets.firstOrNull { it.side == "Right" }
                val leftSet = sets.firstOrNull { it.side == "Left" }
                Triple(setNumber, rightSet, leftSet)
            }
        } else {
            emptyList()
        }
    }

    val empties = remember { EmptyCounts() }

    // Whether any set is 0.
    var edits by remember { mutableIntStateOf(0) }
    val hasZeroSets = remember(session.sets, edits) {
        if (session.exercise.laterality == "Unilateral") {
            // One-sided: whether any set is 0 on both sides.
            session.sets.groupBy { it.setNumber }.any { (_, sets) ->
                val rightValue = sets.firstOrNull { it.side == "Right" }?.actualValue ?: 0
                val leftValue = sets.firstOrNull { it.side == "Left" }?.actualValue ?: 0
                rightValue == 0 && leftValue == 0
            }
        } else {
            // Both sides: any set with 0.
            session.sets.any { it.actualValue == 0 }
        }
    }

    // On a short screen "Add another set" scrolls with the sets and only Record stays pinned.
    val short = shortWindow()
    val addSet: @Composable () -> Unit = {
        KalTonalButton(stringResource(R.string.add_extra_set_button), { showAddSetDialog = true }, modifier = Modifier.fillMaxWidth())
    }

    // On a short screen the warning scrolls with the sets: pinned, it left them a sliver.
    val warning: @Composable () -> Unit = {
        // Warn about 0 sets.
        if (hasZeroSets) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Text(
                    text = stringResource(R.string.program_result_zero_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        val exercise = session.exercise
        val fields = SetFields(
            dynamic = exercise.type != "Isometric", unilateral = exercise.laterality == "Unilateral",
            distance = exercise.distanceTrackingEnabled, weight = exercise.weightTrackingEnabled,
            assistance = exercise.assistanceTrackingEnabled, warmUp = showWarmUp, effort = showEffort,
        )
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SegmentGap)
        ) {
            // The heading scrolls with the sets: pinned, it left none of them on screen in landscape.
            item(key = "heading") {
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.workout_review_title),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        ReviewCairn(session.exercise.id, stoneKinds(session.sets), session.exercise.name)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text(stringResource(R.string.comment_label)) },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary
                        )
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            if (fields.unilateral) {
                items(displaySets.size) { index ->
                    val (setNumber, rightSet, leftSet) = displaySets[index]
                    SegmentRow(index, displaySets.size) { LiveSetRow(setNumber, rightSet, leftSet, fields, empties, onChanged = { edits++ }) }
                }
            } else {
                items(session.sets.size) { index ->
                    val set = session.sets[index]
                    // A skipped set has nothing to mark.
                    SegmentRow(index, session.sets.size) { LiveSetRow(set.setNumber, set, null, if (set.isSkipped) fields.copy(marks = false) else fields, empties, onChanged = { edits++ }) }
                }
            }
            if (short) item(key = "add-set") { addSet() }
            if (short && hasZeroSets) item(key = "zero-warning") { warning() }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!short) warning()

        if (!empties.none) {
            Text(stringResource(R.string.enter_a_number), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        KalButton(stringResource(R.string.record_workout), {
                session.comment = comment
                onConfirm(session)
            }, enabled = empties.none, modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp))

        if (!short) {
            Spacer(Modifier.height(8.dp))
            addSet()
        }
    }

    if (showAddSetDialog) {
        AddExtraSetDialog(
            session = session,
            onDismiss = { showAddSetDialog = false },
            onConfirm = { nextIndex ->
                showAddSetDialog = false
                session.comment = comment
                onAddSet(session, nextIndex)
            }
        )
    }
}

// A sheet on the result screen that adds one more set.
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AddExtraSetDialog(
    session: WorkoutSession,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val exercise = session.exercise

    // Prefill from the set just before (its right side when one-sided).
    val lastSet = remember(session.sets.size) {
        if (exercise.laterality == "Unilateral") {
            session.sets.lastOrNull { it.side == "Right" }
        } else {
            session.sets.lastOrNull()
        }
    }

    // The left side keeps its own load unless a field was changed.
    val lastLeft = remember(session.sets.size) { session.sets.lastOrNull { it.side == "Left" } }

    var targetValueStr by remember {
        mutableStateOf((lastSet?.targetValue ?: session.targetValue).toString())
    }
    var distanceStr by remember {
        mutableStateOf(lastSet?.distanceCm?.toString() ?: "")
    }
    var weightStr by remember {
        mutableStateOf(lastSet?.weightG?.let { kgText(it) } ?: "")
    }
    var assistanceStr by remember {
        mutableStateOf(lastSet?.assistanceG?.let { kgText(it) } ?: "")
    }

    val isValid = targetValueStr.toIntOrNull()?.let { it > 0 } == true

    // A form collects input, so it is a sheet (docs/ux.md).
    KalSheet(onDismiss = onDismiss, title = stringResource(R.string.add_extra_set_title), scrolls = true) {
        Column(
            modifier = Modifier.keyboardInsets(),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            run {
                MetricStepper(
                    label = stringResource(
                                if (exercise.type == "Dynamic") R.string.target_reps_label
                                else R.string.target_duration_label
                            ),
                    value = targetValueStr,
                    onValueChange = {
                        if (it.isEmpty() || it.all { c -> c.isDigit() }) targetValueStr = it
                    },
                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.fillMaxWidth(),
                )

                if (exercise.distanceTrackingEnabled) {
                    MetricStepper(
                        label = stringResource(R.string.distance_input_label),
                        value = distanceStr,
                        onValueChange = { value ->
                            val normalized = value
                                .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                .replace("．", ".").replace("－", "-")
                            if (normalized.isEmpty() || normalized == "-" || normalized.toIntOrNull() != null) {
                                distanceStr = normalized
                            }
                        },
                        keyboardType = KeyboardType.Number,
                                            modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (exercise.weightTrackingEnabled) {
                    MetricStepper(
                        label = stringResource(R.string.weight_input_label),
                        value = weightStr,
                        onValueChange = { value ->
                            val normalized = value
                                .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                .replace("．", ".")
                            val isValidDecimal = normalized.isEmpty() ||
                                normalized == "." ||
                                isKgText(normalized)
                            if (isValidDecimal) weightStr = normalized
                        },
                        keyboardType = KeyboardType.Decimal,
                        decimals = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (exercise.assistanceTrackingEnabled) {
                    MetricStepper(
                        label = stringResource(R.string.assistance_input_label),
                        value = assistanceStr,
                        onValueChange = { value ->
                            val normalized = value
                                .replace(Regex("[０-９]")) { (it.value[0].code - '０'.code + '0'.code).toChar().toString() }
                                .replace("．", ".")
                            val isValidDecimal = normalized.isEmpty() ||
                                normalized == "." ||
                                isKgText(normalized)
                            if (isValidDecimal) assistanceStr = normalized
                        },
                        keyboardType = KeyboardType.Decimal,
                        decimals = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
                KalOutlinedButton(stringResource(R.string.cancel), onDismiss, modifier = Modifier.weight(1f))
            KalButton(stringResource(R.string.add_extra_set_confirm), {
                    val target = targetValueStr.toIntOrNull() ?: return@KalButton
                    val distanceCm = distanceStr.ifEmpty { null }?.toIntOrNull()
                    val weightG = kgStringToG(weightStr)
                    val assistanceG = kgStringToG(assistanceStr)

                    val nextIndex = session.sets.size
                    val newSetNumber = session.totalSets + 1
                    session.totalSets = newSetNumber

                    if (exercise.laterality == "Unilateral") {
                        session.sets.add(WorkoutSet(
                            setNumber = newSetNumber,
                            side = "Right",
                            targetValue = target,
                            distanceCm = distanceCm,
                            weightG = weightG,
                            assistanceG = assistanceG
                        ))
                        session.sets.add(WorkoutSet(
                            setNumber = newSetNumber,
                            side = "Left",
                            targetValue = target,
                            distanceCm = leftLoad(distanceCm, lastSet?.distanceCm, lastLeft) { it.distanceCm },
                            weightG = leftLoad(weightG, lastSet?.weightG, lastLeft) { it.weightG },
                            assistanceG = leftLoad(assistanceG, lastSet?.assistanceG, lastLeft) { it.assistanceG }
                        ))
                    } else {
                        session.sets.add(WorkoutSet(
                            setNumber = newSetNumber,
                            side = null,
                            targetValue = target,
                            distanceCm = distanceCm,
                            weightG = weightG,
                            assistanceG = assistanceG
                        ))
                    }
                    onConfirm(nextIndex)
                }, modifier = Modifier.weight(1f), enabled = isValid)
            }
        }
    }
}

/**
 * This finished workout as one v2 session. Every set is kept: those without a value become
 * skipped sets, which the legacy save dropped. Group links resolve through [groups].
 */
fun WorkoutSession.toSingleWorkout(
    groups: List<ExerciseGroup>,
    savedAtWallMillis: Long
): SingleWorkout {
    val group = exercise.group?.let { name -> groups.find { it.name == name } }
    return SingleWorkout(
        exerciseId = exercise.id,
        exerciseName = exercise.name,
        kind = if (exercise.type == "Isometric") ExerciseKind.ISOMETRIC else ExerciseKind.DYNAMIC,
        laterality = if (exercise.laterality == "Unilateral") Laterality.UNILATERAL else Laterality.BILATERAL,
        groupId = group?.id,
        groupName = exercise.group,
        targetSets = totalSets,
        targetValue = targetValue,
        sets = sets.map { set ->
            SingleWorkoutSet(
                setNumber = set.setNumber,
                side = when (set.side) {
                    "Right" -> BodySide.RIGHT
                    "Left" -> BodySide.LEFT
                    else -> BodySide.BILATERAL
                },
                value = set.actualValue.coerceAtLeast(0),
                targetValue = set.targetValue,
                distanceCm = set.distanceCm,
                weightG = set.weightG,
                assistanceG = set.assistanceG,
                completedAtWallMillis = set.completedAtWallMillis,
                warmUp = set.isWarmUp,
                effortLeft = set.effortLeft,
            )
        },
        // Only what the user wrote: an automatic "Workout Mode" note read as their own comment.
        comment = comment,
        startedAtWallMillis = startedAtWallMillis,
        savedAtWallMillis = savedAtWallMillis,
    )
}

/** The left side's load for an added set: its own last one while the field still shows the right side's [prefill]. */
internal fun leftLoad(typed: Int?, prefill: Int?, lastLeft: WorkoutSet?, own: (WorkoutSet) -> Int?): Int? =
    if (lastLeft != null && typed == prefill) own(lastLeft) else typed
