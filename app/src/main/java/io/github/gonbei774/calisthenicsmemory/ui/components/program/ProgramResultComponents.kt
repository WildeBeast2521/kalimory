package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.components.workout.shortWindow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.ReviewCairn
import androidx.compose.ui.Alignment
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetFields
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EmptyCounts
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LiveSetRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton

import io.github.gonbei774.calisthenicsmemory.data.isSupersetSet
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.ui.theme.*

@Composable
internal fun ProgramResultStep(
    session: ProgramExecutionSession,
    onSave: () -> Unit
) {
    // Kept for this workout only, should Android recreate the screen.
    var comment by key(session.startedAtWallMillis) { rememberSaveable { mutableStateOf(session.comment) } }
    val context = LocalContext.current
    val showWarmUp = remember { WorkoutPreferences(context).isWarmUpMarkingEnabled() }
    val showEffort = remember { WorkoutPreferences(context).isEffortRatingEnabled() }

    val empties = remember { EmptyCounts() }

    // Whether any set is 0.
    var edits by remember { mutableIntStateOf(0) }
    val hasZeroSets = remember(session.sets, edits) {
        session.exercises.mapIndexed { exerciseIndex, (_, exercise) ->
            val setsForExercise = session.sets.filter { it.exerciseIndex == exerciseIndex && (it.isCompleted || it.isSkipped) }
            if (exercise.laterality == "Unilateral") {
                // One-sided: any set with 0 on both sides (grouped by round and set number).
                setsForExercise.groupBy { it.roundNumber to it.setNumber }.any { (_, sets) ->
                    val rightValue = sets.firstOrNull { it.side == "Right" }?.actualValue ?: 0
                    val leftValue = sets.firstOrNull { it.side == "Left" }?.actualValue ?: 0
                    rightValue == 0 && leftValue == 0
                }
            } else {
                // Both sides: any set with 0.
                setsForExercise.any { it.actualValue == 0 }
            }
        }.any { it }
    }

    val short = shortWindow()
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
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(SegmentGap)
        ) {
            // The heading scrolls with the sets: pinned, it left none of them on screen in landscape.
            item(key = "heading") {
                Column {
                    Text(
                        text = stringResource(R.string.workout_review_title),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        session.exercises.forEachIndexed { index, (_, done) ->
                            val mine = session.sets.filter { it.exerciseIndex == index && (it.isCompleted || it.isSkipped) }
                            if (mine.isNotEmpty()) ReviewCairn(done.id, programStones(mine), done.name, session.exercises.take(index).count { it.second.id == done.id })
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = comment,
                        onValueChange = {
                            comment = it
                            session.comment = it
                        },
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
            session.exercises.forEachIndexed { exerciseIndex, (_, exercise) ->
                val fields = SetFields(
                    dynamic = exercise.type != "Isometric", unilateral = exercise.laterality == "Unilateral",
                    distance = exercise.distanceTrackingEnabled, weight = exercise.weightTrackingEnabled,
                    assistance = exercise.assistanceTrackingEnabled, warmUp = showWarmUp, effort = showEffort,
                )
                val setsForExercise = session.sets.filter { it.exerciseIndex == exerciseIndex }
                val totalRounds = setsForExercise.firstOrNull()?.totalRounds ?: 1
                // In a superset a round is a set, so the rounds are not shown as headers.
                val superset = setsForExercise.firstOrNull()?.let { session.sets.isSupersetSet(it) } == true

                item(key = "header-$exerciseIndex") {
                    Text(
                        text = exercise.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = if (exerciseIndex > 0) 8.dp else 0.dp)
                    )
                }

                val groupedByRound = setsForExercise.groupBy { it.roundNumber }
                groupedByRound.toSortedMap().forEach { (roundNumber, setsInRound) ->
                    // Round header, only with more than one round.
                    if (totalRounds > 1 && !superset) {
                        item(key = "exercise-$exerciseIndex-round-$roundNumber-header") {
                            Text(
                                text = stringResource(R.string.loop_round_current, roundNumber, totalRounds),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 4.dp, start = 8.dp)
                            )
                        }
                    }

                    if (exercise.laterality == "Unilateral") {
                        val groupedSets = setsInRound.groupBy { it.setNumber }
                        groupedSets.toSortedMap().forEach { (setNumber, sets) ->
                            val rightSet = sets.firstOrNull { it.side == "Right" }
                            val leftSet = sets.firstOrNull { it.side == "Left" }

                            item(key = "exercise-$exerciseIndex-round-$roundNumber-set-$setNumber") {
                                SegmentRow(groupedSets.keys.sorted().indexOf(setNumber), groupedSets.size) {
                                val skipped = rightSet?.isSkipped == true && leftSet?.isSkipped == true
                                LiveSetRow(if (superset) roundNumber else setNumber, rightSet, leftSet, if (skipped) fields.copy(marks = false) else fields, empties, onChanged = { edits++ })
                                }
                            }
                        }
                    } else {
                        val ordered = setsInRound.sortedBy { it.setNumber }
                        ordered.forEachIndexed { row, set ->
                            item(key = "exercise-$exerciseIndex-round-$roundNumber-set-${set.setNumber}") {
                                SegmentRow(row, ordered.size) {
                                    LiveSetRow(if (superset) roundNumber else set.setNumber, set, null, if (set.isSkipped) fields.copy(marks = false) else fields, empties, onChanged = { edits++ })
                                }
                            }
                        }
                    }
                }
            }
            if (short && hasZeroSets) item(key = "zero-warning") { warning() }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!short) warning()

        if (!empties.none) {
            Text(stringResource(R.string.enter_a_number), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        KalButton(stringResource(R.string.record_workout), onSave, enabled = empties.none, modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp))
    }
}
