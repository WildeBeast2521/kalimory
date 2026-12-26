package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalWorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import androidx.compose.ui.res.pluralStringResource
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.layout.heightIn
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutHeader
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.TimerDial
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.GetReady
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStage
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.formatClock
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.formatCountdown
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.WorkoutButtonTone

// ========================================
// Confirm Screen
// ========================================

@Composable
internal fun IntervalConfirmContent(
    program: IntervalProgram,
    exercises: List<IntervalExerciseInfo>,
    onStart: () -> Unit,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val exerciseCount = exercises.size
    // Rounded like every other estimate in the app ("~4 min").
    val estimatedMinutes = ProgramTimeEstimator.formatMinutes(ProgramTimeEstimator.estimateIntervalSeconds(program, exerciseCount))

    Scaffold(
        topBar = { KalTopBar(title = program.name, onBack = onBack) }
    ) { paddingValues ->
        // The plan scrolls; Start stays pinned at the bottom, within thumb reach (as in a program).
        Column(Modifier.fillMaxSize().padding(paddingValues)) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.l),
                contentPadding = PaddingValues(vertical = Spacing.l),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Program name
                // Settings summary
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ConfirmSettingRow(
                                label = stringResource(R.string.interval_work_seconds),
                                value = stringResource(R.string.value_with_unit, program.workSeconds, stringResource(R.string.interval_seconds_suffix))
                            )
                            // Rest between exercises only exists with two or more, as in the editor.
                            if (exerciseCount > 1) {
                                ConfirmSettingRow(
                                    label = stringResource(R.string.interval_rest_seconds),
                                    value = stringResource(R.string.value_with_unit, program.restSeconds, stringResource(R.string.interval_seconds_suffix))
                                )
                            }
                            ConfirmSettingRow(
                                label = stringResource(R.string.interval_rounds),
                                value = stringResource(R.string.value_with_unit, program.rounds, stringResource(R.string.interval_rounds_suffix))
                            )
                            if (program.roundRestSeconds > 0) {
                                ConfirmSettingRow(
                                    label = stringResource(R.string.interval_round_rest_seconds),
                                    value = stringResource(R.string.value_with_unit, program.roundRestSeconds, stringResource(R.string.interval_seconds_suffix))
                                )
                            }
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                            ConfirmSettingRow(
                                label = stringResource(R.string.interval_total_time),
                                value = stringResource(R.string.program_estimated_time, estimatedMinutes),
                                isBold = true
                            )
                        }
                    }
                }

                // Exercise list
                item {
                    Text(
                        text = stringResource(R.string.interval_exercises),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                if (exercises.isEmpty()) item {
                    Text(
                        stringResource(R.string.interval_exercises_required),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
                itemsIndexed(exercises) { index, exercise ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = cs.primary,
                                modifier = Modifier.width(28.dp),
                                textAlign = TextAlign.Center
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = exercise.name,
                                    fontSize = 15.sp,
                                    color = cs.onSurface
                                )
                                if (!exercise.description.isNullOrBlank()) {
                                    Text(
                                        text = exercise.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            WorkoutPrimaryButton(
                text = stringResource(R.string.start_workout),
                onClick = onStart,
                // Its exercises may have been deleted from the library.
                enabled = exercises.isNotEmpty(),
                icon = AppIcons.Play,
                modifier = Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m),
            )
        }
    }
}

@Composable
private fun ConfirmSettingRow(
    label: String,
    value: String,
    isBold: Boolean = false
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            color = cs.onSurface
        )
    }
}

// ========================================
// Prepare Countdown Screen
// ========================================

@Composable
internal fun IntervalPrepareContent(
    exercises: List<IntervalExerciseInfo>,
    remainingSeconds: Int,
    totalSeconds: Int,
    dialProgress: Float,
    isPaused: Boolean,
    onPauseToggle: () -> Unit,
    onSkip: () -> Unit,
) {
    GetReady(
        remainingSeconds = remainingSeconds,
        progress = dialProgress,
        paused = isPaused,
        onPauseToggle = onPauseToggle,
        onSkip = onSkip,
    ) {
        Text(
            text = exercises.firstOrNull()?.name.orEmpty(),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.s),
        )
    }
}

// ========================================
// Timer Screen (Work / Rest / RoundRest)
// ========================================

internal data class NextPreviewInfo(
    val label: String,
    val exerciseName: String,
    val description: String?
)

@Composable
internal fun IntervalTimerContent(
    program: IntervalProgram,
    exercises: List<IntervalExerciseInfo>,
    round: Int,
    exerciseIndex: Int,
    remainingSeconds: Int,
    totalSeconds: Int,
    dialProgress: Float,
    phaseColor: Color,
    phaseLabel: String,
    exerciseName: String?,
    nextPreview: NextPreviewInfo?,
    isPaused: Boolean,
    onPauseToggle: () -> Unit,
    onSkip: (() -> Unit)?,
    roundCompleteMessage: String? = null
) {
    val cs = MaterialTheme.colorScheme
    val progress = dialProgress

    val resting = exerciseName == null
    WorkoutStage(
        context = {
        // The exercise and where the run is, with one segment per round.
        val position = if (exerciseName != null) {
            stringResource(R.string.interval_exercise_format, exerciseIndex + 1, exercises.size) +
                " · " + stringResource(R.string.interval_round_format, round, program.rounds)
        } else {
            roundCompleteMessage ?: stringResource(R.string.interval_round_format, round, program.rounds)
        }
        WorkoutHeader(
            exerciseName = exerciseName ?: phaseLabel,
            setLabel = position,
            setNumber = round,
            totalSets = program.rounds,
            accent = phaseColor,
        )

        },
        hero = {
            TimerDial(
                progress = progress,
                value = formatCountdown(remainingSeconds),
                description = androidx.compose.ui.res.pluralStringResource(R.plurals.spoken_seconds, remainingSeconds, remainingSeconds),
                accent = phaseColor,
                paused = isPaused,
                onToggle = onPauseToggle,
                // A rest's title already says "Rest".
                phaseLabel = phaseLabel.takeUnless { resting },
                targetLabel = stringResource(R.string.workout_of_target, formatClock(totalSeconds)),
                ready = resting && remainingSeconds in 1..10,
            )
        },
        actions = {
        // One line, as on the single and program rest screens.
        val upNext = nextPreview?.let { "${it.label}: ${it.exerciseName}" }
            ?: exercises.getOrNull(exerciseIndex + 1)?.takeIf { exerciseName != null }?.let { "${stringResource(R.string.interval_next)}: ${it.name}" }
        if (upNext != null) {
            Text(upNext, style = MaterialTheme.typography.bodyLarge, color = cs.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }

            // Work has no main button, which is what carries the toolbar on every other phase.
            if (onSkip == null) {
                LocalWorkoutToolbar.current?.let { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { it() } }
            } else {
                WorkoutPrimaryButton(
                    text = stringResource(R.string.workout_skip_rest),
                    onClick = onSkip,
                    tone = WorkoutButtonTone.Rest,
                    icon = AppIcons.SkipNext,
                )
            }
        },
    )
}

// ========================================
// Complete Screen
// ========================================

@Composable
internal fun IntervalCompleteContent(
    program: IntervalProgram,
    exercises: List<IntervalExerciseInfo>,
    completedRounds: Int,
    completedExercisesInLastRound: Int,
    isFullCompletion: Boolean,
    onSave: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val statusColor = cs.primary
    var comment by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                color = cs.background
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isFullCompletion) stringResource(R.string.interval_complete_title)
                        else stringResource(R.string.interval_ended_title),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Status icon
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Icon(
                    imageVector = if (isFullCompletion) AppIcons.Check else AppIcons.Close,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(64.dp)
                )
            }

            // Program name
            item {
                Text(
                    text = program.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    textAlign = TextAlign.Center
                )
            }

            // Completion stats
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isFullCompletion) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.interval_full_complete_format,
                                    program.rounds,
                                    completedRounds,
                                    program.rounds
                                ),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        } else {
                            Text(
                                // Whole rounds read like history ("2/3 rounds"); a part round adds its exercises.
                                text = if (completedExercisesInLastRound == 0) {
                                    pluralStringResource(R.plurals.interval_rounds_progress, program.rounds, completedRounds, program.rounds)
                                } else stringResource(
                                    R.string.interval_partial_format,
                                    pluralStringResource(R.plurals.interval_rounds_progress, program.rounds, completedRounds, program.rounds),
                                    pluralStringResource(
                                        R.plurals.interval_exercises_progress, exercises.size, completedExercisesInLastRound, exercises.size
                                    )
                                ),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                            Text(
                                text = stringResource(R.string.interval_partial_note),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp)
                        )

                        Text(
                            text = stringResource(
                                R.string.interval_settings_format,
                                program.workSeconds,
                                countText(R.plurals.exercise_count, exercises.size),
                                countText(R.plurals.loop_round_count, program.rounds)
                            ),
                            fontSize = 13.sp,
                            color = cs.onSurfaceVariant
                        )

                    }
                }
            }

            // Exercise list with per-exercise round count
            item {
                Text(
                    text = stringResource(R.string.interval_exercises_done),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = cs.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }

            itemsIndexed(exercises) { index, exercise ->
                val doneRounds = if (isFullCompletion) {
                    program.rounds
                } else if (index < completedExercisesInLastRound) {
                    completedRounds + 1
                } else {
                    completedRounds
                }
                val isComplete = doneRounds == program.rounds

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isComplete) cs.onSurface
                        else cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$doneRounds/${program.rounds}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isComplete) cs.primary
                        else cs.onSurfaceVariant
                    )
                }
            }

            // Comment input
            item {
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(stringResource(R.string.interval_comment_label)) },
                    placeholder = { Text(stringResource(R.string.interval_comment_placeholder)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface,
                        focusedBorderColor = cs.primary,
                        unfocusedBorderColor = cs.onSurfaceVariant,
                        focusedLabelColor = cs.primary,
                        unfocusedLabelColor = cs.onSurfaceVariant,
                        cursorColor = cs.primary
                    ),
                    shape = MaterialTheme.shapes.small
                )
            }

            // Buttons
            item {
                Spacer(modifier = Modifier.height(8.dp))
                KalButton(stringResource(R.string.interval_save_and_finish), { onSave(comment) }, modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp))
            }

        }
    }
}
