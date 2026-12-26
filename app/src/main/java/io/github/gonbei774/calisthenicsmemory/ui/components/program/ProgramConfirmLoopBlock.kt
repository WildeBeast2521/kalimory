package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepper
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestion
import io.github.gonbei774.calisthenicsmemory.ui.theme.*

/**
 * Loop block (group in an orange frame).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProgramConfirmLoopBlock(
    loop: ProgramLoop,
    limitMinutes: Int?,
    onLimitChange: (Int?) -> Unit,
    exercises: List<Triple<Int, ProgramExercise, Exercise>>,  // exerciseIndex, pe, exercise
    session: ProgramExecutionSession,
    isExpanded: Boolean,
    expandedExercises: Set<Int>,
    suggestions: Map<Long, Suggestion>,
    nextSteps: Map<Long, Suggestion>,
    onNextStep: (exerciseIndex: Int, next: Suggestion) -> Unit,
    onToggleLoopExpanded: () -> Unit,
    onToggleExerciseExpanded: (Int) -> Unit,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateInterval: (Int, Int) -> Unit,
    onUpdateSetCount: (Int, Int) -> Unit,
    onUpdateSetWeightG: (Int, Int?) -> Unit,
    onUpdateSetDistanceCm: (Int, Int?) -> Unit,
    onUpdateSetAssistanceG: (Int, Int?) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val isSuperset = isSupersetShape(exercises.map { it.second.sets })
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "loopChevron"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, cs.primary, MaterialTheme.shapes.large),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column {
            // Loop header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleLoopExpanded() }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Loop icon
                Icon(if (isSuperset) AppIcons.Invert else AppIcons.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))

                // Label and badges wrap together when text is large; the chevron stays at the end.
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                Text(
                    text = stringResource(if (isSuperset) R.string.superset_label else R.string.loop_label),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.primary
                )

                // Rounds badge
                Box(
                    modifier = Modifier
                        .background(cs.secondaryContainer, MaterialTheme.shapes.small)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        // The label beside it already says superset.
                        text = if (isSuperset) {
                            pluralStringResource(R.plurals.set_count, loop.rounds, loop.rounds)
                        } else {
                            pluralStringResource(R.plurals.loop_round_count, loop.rounds, loop.rounds)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSecondaryContainer
                    )
                }

                // Rest between rounds badge
                if (loop.restBetweenRounds > 0) {
                    Box(
                        modifier = Modifier
                            .background(cs.surfaceContainerHigh, MaterialTheme.shapes.small)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.program_interval_format, loop.restBetweenRounds),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
                }

                // Chevron
                Icon(
                    AppIcons.ExpandMore,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            // Exercises in the loop (collapsible)
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(Spacing.xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Text(
                            stringResource(R.string.program_loop_time_limit),
                            modifier = Modifier.padding(horizontal = Spacing.xs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                        KalStepper(
                            value = limitMinutes ?: 0,
                            onValueChange = { onLimitChange(it.takeIf { minutes -> minutes > 0 }) },
                            range = 0..120,
                            valueText = restText((limitMinutes ?: 0) * 60),
                            unit = "",
                            decreaseLabel = stringResource(R.string.nav_step_decrement),
                            increaseLabel = stringResource(R.string.nav_step_increment),
                            modifier = Modifier.heightIn(min = KalSpace.barHeight),
                        )
                    }
                    exercises.forEach { (exerciseIndex, pe, exercise) ->
                        val setsForExercise = session.sets.filter { it.exerciseIndex == exerciseIndex }
                        val firstRoundSets = setsForExercise.filter { it.roundNumber == 1 }
                        val displaySets = if (exercise.laterality == "Unilateral") {
                            firstRoundSets.filter { it.side == "Right" }
                        } else {
                            firstRoundSets
                        }

                        // Exercise card inside a loop (with a left border).
                        Row(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Orange left border.
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .fillMaxHeight()
                                    .background(cs.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            ProgramConfirmExerciseCard(
                                exerciseIndex = exerciseIndex,
                                exercise = exercise,
                                programExercise = pe,
                                sets = displaySets,
                                allSets = session.sets,
                                isExpanded = exerciseIndex in expandedExercises,
                                loopRounds = null,  // Shown in the loop header, so not needed here.
                                suggestion = suggestions[exercise.id],
                                nextStep = nextSteps[exercise.id],
                                onNextStep = { onNextStep(exerciseIndex, it) },
                                onToggleExpanded = { onToggleExerciseExpanded(exerciseIndex) },
                                onUpdateValue = onUpdateTargetValue,
                                onUpdateInterval = { newInterval ->
                                    onUpdateInterval(exerciseIndex, newInterval)
                                },
                                onUpdateSetCount = { newSetCount ->
                                    onUpdateSetCount(exerciseIndex, newSetCount)
                                },
                                onUpdateWeightG = onUpdateSetWeightG,
                                onUpdateDistanceCm = onUpdateSetDistanceCm,
                                onUpdateAssistanceG = onUpdateSetAssistanceG
                            )
                        }
                    }
                }
            }
        }
    }
}
