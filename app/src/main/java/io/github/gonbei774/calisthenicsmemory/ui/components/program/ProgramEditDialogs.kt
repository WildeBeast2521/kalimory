@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.components.program

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DestructiveButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LabelledNumberStepper
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseCheckRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseBadges
import io.github.gonbei774.calisthenicsmemory.ui.components.common.GroupBadge
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import io.github.gonbei774.calisthenicsmemory.ui.components.targetText
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseSettingsDialog(
    programExercise: ProgramExercise,
    exercise: Exercise,
    availableLoops: List<ProgramLoop>,
    onDismiss: () -> Unit,
    onSave: (ProgramExercise) -> Unit
) {
    var sets by remember {
        mutableStateOf(if (programExercise.sets == 0) "" else programExercise.sets.toString())
    }
    var targetValue by remember {
        mutableStateOf(if (programExercise.targetValue == 0) "" else programExercise.targetValue.toString())
    }
    var intervalSeconds by remember { mutableStateOf(programExercise.intervalSeconds.toString()) }

    // Loop selection state (only for standalone exercises)
    var selectedLoopId by remember { mutableStateOf<Long?>(programExercise.loopId) }
    var loopDropdownExpanded by remember { mutableStateOf(false) }

    // Show loop selection whenever loops exist, so exercises can be moved into,
    // between, or out of (via "None") a loop
    val showLoopSelection = availableLoops.isNotEmpty()

    // A form collects input, so it is a sheet (docs/ux.md).
    AppSheet(onDismissRequest = onDismiss, title = stringResource(R.string.exercise_settings)) {
        Column(Modifier.padding(horizontal = Spacing.l).keyboardInsets().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                LabelledNumberStepper(
                    label = stringResource(R.string.sets_label),
                    value = sets,
                    onValueChange = { sets = it },
                    range = 1..99,
                    unit = "",
                )

                LabelledNumberStepper(
                    label = stringResource(R.string.target_value_label),
                    value = targetValue,
                    onValueChange = { targetValue = it },
                    range = 1..999,
                    unit = stringResource(if (exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds),
                )

                LabelledNumberStepper(
                    label = stringResource(R.string.interval_seconds_label),
                    value = intervalSeconds,
                    onValueChange = { intervalSeconds = it },
                    range = 0..600,
                    unit = stringResource(R.string.unit_seconds),
                    step = 5,
                )

                // Loop selection dropdown (only for standalone exercises)
                if (showLoopSelection) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.move_to_loop),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = loopDropdownExpanded,
                        onExpandedChange = { loopDropdownExpanded = it }
                    ) {
                        val loopTitle = stringResource(R.string.move_to_loop)
                        val loopValue = selectedLoopId?.let { id ->
                                val loopIndex = availableLoops.indexOfFirst { it.id == id }
                                if (loopIndex >= 0) {
                                    stringResource(R.string.loop_number_format, loopIndex + 1)
                                } else {
                                    stringResource(R.string.none)
                                }
                            } ?: stringResource(R.string.none)
                        OutlinedTextField(
                            value = loopValue,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = loopDropdownExpanded)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                // The title above the field is a separate text: name the dropdown itself and read its value.
                                .semantics { contentDescription = loopTitle; stateDescription = loopValue },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                focusedLabelColor = MaterialTheme.colorScheme.primary,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = loopDropdownExpanded,
                            onDismissRequest = { loopDropdownExpanded = false }
                        ) {
                            // None option
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.none)) },
                                onClick = {
                                    selectedLoopId = null
                                    loopDropdownExpanded = false
                                }
                            )
                            // Loop options
                            availableLoops.forEachIndexed { index, loop ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            stringResource(R.string.loop_number_format, index + 1) +
                                                " (${loop.rounds}x)"
                                        )
                                    },
                                    onClick = {
                                        selectedLoopId = loop.id
                                        loopDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

            val setsValue = sets.toIntOrNull()
            // An empty target is saved as 0, which means no target.
            val targetValueValue = if (targetValue.isEmpty()) 0 else targetValue.toIntOrNull()
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        onSave(
                            programExercise.copy(
                                sets = setsValue!!,
                                targetValue = targetValueValue!!,
                                intervalSeconds = intervalSeconds.toIntOrNull() ?: 0,
                                loopId = selectedLoopId,
                            )
                        )
                    },
                    enabled = setsValue != null && targetValueValue != null,
                ) { Text(stringResource(R.string.save)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoopSettingsDialog(
    loop: ProgramLoop?,
    onDismiss: () -> Unit,
    onSave: (rounds: Int, restBetweenRounds: Int) -> Unit,
    onDelete: (() -> Unit)? = null,
    superset: Boolean = false
) {
    var rounds by remember(loop) { mutableStateOf(loop?.rounds?.toString() ?: "3") }
    var restBetweenRounds by remember(loop) { mutableStateOf(loop?.restBetweenRounds?.toString() ?: "60") }

    // A form collects input, so it is a sheet (docs/ux.md).
    AppSheet(onDismissRequest = onDismiss, title = stringResource(if (superset) R.string.superset_settings else R.string.loop_settings)) {
        Column(Modifier.padding(horizontal = Spacing.l).keyboardInsets(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                LabelledNumberStepper(
                    label = stringResource(if (superset) R.string.superset_sets_label else R.string.loop_rounds),
                    value = rounds,
                    onValueChange = { rounds = it },
                    range = 1..99,
                    unit = "",
                )

                LabelledNumberStepper(
                    label = stringResource(if (superset) R.string.superset_rest_label else R.string.loop_rest_between_rounds),
                    value = restBetweenRounds,
                    onValueChange = { restBetweenRounds = it },
                    range = 0..600,
                    unit = stringResource(R.string.unit_seconds),
                    step = 5,
                )

                // Delete button (only for existing loops)
                if (onDelete != null) {
                    DestructiveButton(
                        text = stringResource(R.string.delete),
                        onClick = onDelete,
                        modifier = Modifier.fillMaxWidth(),
                        icon = AppIcons.Delete,
                    )
                }

            val roundsValue = rounds.toIntOrNull()
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.cancel)) }
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onSave(roundsValue!!, restBetweenRounds.toIntOrNull() ?: 0) },
                    enabled = roundsValue != null && roundsValue > 0,
                ) { Text(stringResource(R.string.save)) }
            }
        }
    }
}
