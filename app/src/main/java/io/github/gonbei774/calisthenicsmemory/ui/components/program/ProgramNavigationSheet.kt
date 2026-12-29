package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestructiveButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Rungs
import io.github.gonbei774.calisthenicsmemory.ui.components.common.fractionRungs
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.shortWindow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.rungStates
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DialogSystemBars
import androidx.compose.ui.res.pluralStringResource
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise

/**
 * Full-screen workout overview.
 *
 * The whole program run at a glance, with skip and redo per set.
 */
@Composable
fun ProgramNavigationSheet(
    session: ProgramExecutionSession,
    currentSetIndex: Int,
    isFromResult: Boolean = false,
    onDismiss: () -> Unit,
    onJumpToSet: (Int) -> Unit,
    onRedoSet: (Int) -> Unit,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateActualValue: (Int, Int) -> Unit,
    onUpdateSetWeightG: (Int, Int?) -> Unit,
    onUpdateSetDistanceCm: (Int, Int?) -> Unit,
    onUpdateSetAssistanceG: (Int, Int?) -> Unit,
    onToggleComplete: (Int) -> Unit,
    onFinish: () -> Unit,
    onSaveAndExit: () -> Unit,
    onDiscard: () -> Unit
) {
    val cs = MaterialTheme.colorScheme

    // Index of the edited set and which value (reps, weight, distance, assistance).
    // Tapping the same pill again closes it (-1).
    var editingSetIndex by remember { mutableIntStateOf(-1) }
    var editingMetric by remember { mutableStateOf(EditingMetric.REPS) }

    // Progress.
    val completedSets = session.sets.count { it.isCompleted }
    val totalSets = session.sets.size
    val progress = if (totalSets > 0) completedSets.toFloat() / totalSets else 0f

    SyncAwareDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        DialogSystemBars()
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = cs.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
            ) {
                NavigationSheetHeader(onDismiss = onDismiss)

                // In a short window it scrolls with the sets, so they keep the height.
                val progressSection: @Composable () -> Unit = {
                    NavigationProgressSection(completedSets = completedSets, totalSets = totalSets, progress = progress)
                }
                val short = shortWindow()
                if (!short) progressSection()

                // Set list and footer (the footer is at the end of the list).
                NavigationSetsList(
                    session = session,
                    currentSetIndex = currentSetIndex,
                    editingSetIndex = editingSetIndex,
                    editingMetric = editingMetric,
                    onToggleEditing = { setIdx, metric ->
                        if (editingSetIndex == setIdx && editingMetric == metric) {
                            editingSetIndex = -1
                        } else {
                            editingSetIndex = setIdx
                            editingMetric = metric
                        }
                    },
                    onUpdateTargetValue = { setIdx, newValue ->
                        onUpdateTargetValue(setIdx, newValue)
                    },
                    onUpdateActualValue = { setIdx, newValue ->
                        onUpdateActualValue(setIdx, newValue)
                    },
                    onUpdateSetWeightG = onUpdateSetWeightG,
                    onUpdateSetDistanceCm = onUpdateSetDistanceCm,
                    onUpdateSetAssistanceG = onUpdateSetAssistanceG,
                    onJumpToSet = onJumpToSet,
                    onRedoSet = onRedoSet,
                    onToggleComplete = onToggleComplete,
                    showFooter = !isFromResult,
                    onFinish = onFinish,
                    onSaveAndExit = onSaveAndExit,
                    onDiscard = onDiscard,
                    header = progressSection.takeIf { short },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun NavigationSheetHeader(
    onDismiss: () -> Unit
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
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.nav_program_overview),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = cs.onSurface
        )
        KalIconButton(AppIcons.Close, stringResource(R.string.whats_new_close), onDismiss)
    }
}

/**
 * Progress: X/Y sets and a bar.
 */
@Composable
private fun NavigationProgressSection(
    completedSets: Int,
    totalSets: Int,
    progress: Float
) {
    val cs = MaterialTheme.colorScheme
    Column(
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
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.nav_overall_progress),
            style = MaterialTheme.typography.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = pluralStringResource(R.plurals.nav_sets_format, totalSets, completedSets, totalSets),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            // One rung a set, so the bar agrees with the count beside it; a very long program falls back to tenths.
            val rungs = if (totalSets in 1..20) rungStates(totalSets, completedSets) else fractionRungs(progress)
            Rungs(rungs, description = null, modifier = Modifier.weight(1f))
        }
    }
}

/**
 * What is listed: an exercise outside loops, or a round.
 */
private sealed class NavigationDisplayItem {
    data class StandaloneExercise(
        val exerciseIndex: Int,
        val exercise: Exercise,
        val programExercise: ProgramExercise,
        val sets: List<ProgramWorkoutSet>
    ) : NavigationDisplayItem()

    data class LoopRound(
        val loopId: Long,
        val roundNumber: Int,
        val totalRounds: Int,
        val sets: List<ProgramWorkoutSet>
    ) : NavigationDisplayItem()
}

/**
 * Build the listed items and their display numbers.
 */
private fun buildNavigationItems(session: ProgramExecutionSession): Pair<List<NavigationDisplayItem>, Map<Int, Int>> {
    val items = mutableListOf<NavigationDisplayItem>()
    val processedLoopRounds = mutableSetOf<Pair<Long, Int>>() // (loopId, roundNumber)
    val exerciseDisplayNumbers = mutableMapOf<Int, Int>()  // exerciseIndex to display number.
    var nextDisplayNumber = 1

    // Walk the sets in the order done.
    for (set in session.sets) {
        // Give a display number if it has none yet.
        if (set.exerciseIndex !in exerciseDisplayNumbers) {
            exerciseDisplayNumbers[set.exerciseIndex] = nextDisplayNumber
            nextDisplayNumber++
        }

        if (set.loopId == null) {
            // Outside loops: one item per exercise.
            val existingItem = items.filterIsInstance<NavigationDisplayItem.StandaloneExercise>()
                .find { it.exerciseIndex == set.exerciseIndex }

            if (existingItem == null) {
                val (pe, exercise) = session.exercises[set.exerciseIndex]
                val allSetsForExercise = session.sets.filter {
                    it.exerciseIndex == set.exerciseIndex && it.loopId == null
                }
                items.add(
                    NavigationDisplayItem.StandaloneExercise(
                        exerciseIndex = set.exerciseIndex,
                        exercise = exercise,
                        programExercise = pe,
                        sets = allSetsForExercise
                    )
                )
            }
        } else {
            // Inside loops: one item per round.
            val key = Pair(set.loopId, set.roundNumber)
            if (key !in processedLoopRounds) {
                processedLoopRounds.add(key)
                val setsForRound = session.sets.filter {
                    it.loopId == set.loopId && it.roundNumber == set.roundNumber
                }
                items.add(
                    NavigationDisplayItem.LoopRound(
                        loopId = set.loopId,
                        roundNumber = set.roundNumber,
                        totalRounds = set.totalRounds,
                        sets = setsForRound
                    )
                )
            }
        }
    }

    return Pair(items, exerciseDisplayNumbers)
}

/**
 * Set list, as round cards.
 */
@Composable
private fun NavigationSetsList(
    session: ProgramExecutionSession,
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
    onToggleComplete: (Int) -> Unit,
    showFooter: Boolean,
    onFinish: () -> Unit,
    onSaveAndExit: () -> Unit,
    onDiscard: () -> Unit,
    header: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier
) {
    val lazyListState = rememberLazyListState()
    val (displayItems, exerciseDisplayNumbers) = buildNavigationItems(session)

    // Index of the item holding the current set.
    val currentItemIndex = if (currentSetIndex in session.sets.indices) {
        val currentSet = session.sets[currentSetIndex]
        displayItems.indexOfFirst { item ->
            when (item) {
                is NavigationDisplayItem.StandaloneExercise ->
                    item.exerciseIndex == currentSet.exerciseIndex && currentSet.loopId == null
                is NavigationDisplayItem.LoopRound ->
                    item.loopId == currentSet.loopId && item.roundNumber == currentSet.roundNumber
            }
        }
    } else 0

    // Scroll to the current item when the sheet opens.
    LaunchedEffect(currentItemIndex) {
        if (currentItemIndex > 0) {
            lazyListState.animateScrollToItem(currentItemIndex + if (header != null) 1 else 0)
        }
    }

    LazyColumn(
        state = lazyListState,
        modifier = modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (header != null) item { header() }
        items(displayItems.size) { index ->
            when (val item = displayItems[index]) {
                is NavigationDisplayItem.StandaloneExercise -> {
                    val exerciseStatus = getExerciseStatus(item.sets, session.sets, currentSetIndex)
                    val actualTotalSets = item.sets.maxOfOrNull { it.setNumber } ?: item.programExercise.sets
                    val displayNumber = exerciseDisplayNumbers[item.exerciseIndex] ?: (item.exerciseIndex + 1)

                    NavigationExerciseCard(
                        displayNumber = displayNumber,
                        exercise = item.exercise,
                        exerciseStatus = exerciseStatus,
                        sets = item.sets,
                        allSets = session.sets,
                        currentSetIndex = currentSetIndex,
                        totalSets = actualTotalSets,
                        editingSetIndex = editingSetIndex,
                        editingMetric = editingMetric,
                        onToggleEditing = onToggleEditing,
                        onUpdateTargetValue = onUpdateTargetValue,
                        onUpdateActualValue = onUpdateActualValue,
                        onUpdateSetWeightG = onUpdateSetWeightG,
                        onUpdateSetDistanceCm = onUpdateSetDistanceCm,
                        onUpdateSetAssistanceG = onUpdateSetAssistanceG,
                        onJumpToSet = onJumpToSet,
                        onRedoSet = onRedoSet,
                        onToggleComplete = onToggleComplete
                    )
                }
                is NavigationDisplayItem.LoopRound -> {
                    NavigationRoundCard(
                        roundNumber = item.roundNumber,
                        totalRounds = item.totalRounds,
                        sets = item.sets,
                        allSets = session.sets,
                        exercises = session.exercises,
                        currentSetIndex = currentSetIndex,
                        editingSetIndex = editingSetIndex,
                        editingMetric = editingMetric,
                        onToggleEditing = onToggleEditing,
                        onUpdateTargetValue = onUpdateTargetValue,
                        onUpdateActualValue = onUpdateActualValue,
                        onUpdateSetWeightG = onUpdateSetWeightG,
                        onUpdateSetDistanceCm = onUpdateSetDistanceCm,
                        onUpdateSetAssistanceG = onUpdateSetAssistanceG,
                        onJumpToSet = onJumpToSet,
                        onRedoSet = onRedoSet,
                        onToggleComplete = onToggleComplete
                    )
                }
            }
        }
        if (showFooter) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                NavigationSheetFooter(
                    onFinish = onFinish,
                    onSaveAndExit = onSaveAndExit,
                    onDiscard = onDiscard,
                    showTopDivider = false
                )
            }
        }
    }
}

/**
 * Footer: Finish, Save and exit, Discard.
 */
@Composable
private fun NavigationSheetFooter(
    onFinish: () -> Unit,
    onSaveAndExit: () -> Unit,
    onDiscard: () -> Unit,
    showTopDivider: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (showTopDivider) {
                    Modifier.drawBehind {
                        drawLine(
                            color = cs.surfaceContainerHighest,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx()
                        )
                    }
                } else Modifier
            )
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        KalButton(stringResource(R.string.nav_finish), onFinish, modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Save & Exit
            KalOutlinedButton(stringResource(R.string.nav_save_and_exit), onSaveAndExit, modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp))

            // Discard
            KalDestructiveButton(
                label = stringResource(R.string.nav_discard),
                onClick = onDiscard,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// --- Helper Types ---

internal enum class ExerciseStatus {
    DONE, CURRENT, PENDING
}

internal enum class SetStatus {
    COMPLETED, CURRENT, PENDING, SKIPPED
}

/**
 * The value being edited, switched by tapping a pill.
 * REPS edits targetValue or actualValue (by the set's status);
 * WEIGHT, DISTANCE and ASSISTANCE edit their tracked value.
 */
internal enum class EditingMetric { REPS, WEIGHT, DISTANCE, ASSISTANCE }

private fun getExerciseStatus(
    setsForExercise: List<ProgramWorkoutSet>,
    allSets: List<ProgramWorkoutSet>,
    currentSetIndex: Int
): ExerciseStatus {
    val allCompleted = setsForExercise.all { it.isCompleted }
    val hasCurrent = setsForExercise.any { allSets.indexOf(it) == currentSetIndex }

    return when {
        allCompleted -> ExerciseStatus.DONE
        hasCurrent -> ExerciseStatus.CURRENT
        else -> ExerciseStatus.PENDING
    }
}
