package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSwitchRow
import androidx.compose.material3.Surface
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.key
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestion
import io.github.gonbei774.calisthenicsmemory.data.progression.SuggestionReason
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.Laterality
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.data.review.WeeklyReview
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.suggestionWhy
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorSet
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.icon
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.glyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.segmentShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.PatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepper
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.components.targetText
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LabelledNumberStepper
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetFields
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CountingChoice
import io.github.gonbei774.calisthenicsmemory.util.kgStringToG
import io.github.gonbei774.calisthenicsmemory.util.kgText
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwitchValueRow
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator

// Sealed class to represent items in the confirm list (for grouping loops)
private sealed class ConfirmListItem {
    abstract val sortOrder: Int

    data class StandaloneExercise(
        val exerciseIndex: Int,
        val pe: ProgramExercise,
        val exercise: Exercise
    ) : ConfirmListItem() {
        override val sortOrder: Int get() = pe.sortOrder
    }

    data class Loop(
        val loop: ProgramLoop,
        val exercises: List<Triple<Int, ProgramExercise, Exercise>>  // exerciseIndex, pe, exercise
    ) : ConfirmListItem() {
        override val sortOrder: Int get() = loop.sortOrder
    }
}

@Composable
internal fun ProgramConfirmStep(
    session: ProgramExecutionSession,
    onUpdateTargetValue: (Int, Int) -> Unit,
    onUpdateInterval: (Int, Int) -> Unit,  // exerciseIndex, newInterval
    onUpdateSetCount: (Int, Int) -> Unit,  // exerciseIndex, newSetCount
    onUpdateSetWeightG: (Int, Int?) -> Unit,
    onUpdateSetDistanceCm: (Int, Int?) -> Unit,
    onUpdateSetAssistanceG: (Int, Int?) -> Unit,
    onUseAllProgramValues: () -> Unit,
    onUseAllChallengeValues: () -> Unit,
    // Reads the history, so it calls back once the new sets are in place.
    onUseAllPreviousRecordValues: (onApplied: () -> Unit) -> Unit,
    // By exercise id; the choice is offered when there is any.
    suggestions: Map<Long, Suggestion>,
    onUseAllSuggestedValues: () -> Unit,
    // The step after an exercise whose standard is met, by exercise id.
    nextSteps: Map<Long, Suggestion>,
    // Adds the step when needed, so it calls back once that is over, whatever came of it.
    onTakeNextStep: (exerciseIndex: Int, next: Suggestion, text: CatalogueStepText, inProgram: Boolean, onDone: () -> Unit) -> Unit,
    // Sound settings.
    isAutoMode: Boolean,
    startCountdownSeconds: Int,
    isDynamicCountSoundEnabled: Boolean,
    isIsometricIntervalSoundEnabled: Boolean,
    isometricIntervalSeconds: Int,
    onAutoModeChange: (Boolean) -> Unit,
    onStartCountdownChange: (Int) -> Unit,
    onDynamicCountSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSecondsChange: (Int) -> Unit,
    onStart: () -> Unit,
    loopLimitMinutes: Map<Long, Int> = emptyMap(),
    onLoopLimitChange: (Long, Int?) -> Unit = { _, _ -> },
) {
    val cs = MaterialTheme.colorScheme
    var refreshKey by remember { mutableIntStateOf(0) }
    // Each exercise's expanded state lives in the parent, so scrolling keeps it.
    var expandedExercises by remember { mutableStateOf(emptySet<Int>()) }
    // Whether any exercise has its own target.
    val hasChallengeExercise = session.exercises.any { (_, exercise) -> exercise.targetValue != null }
    // Estimated time.
    val estimatedMinutes = remember(session, session.exercises, session.sets, startCountdownSeconds) {
        val seconds = ProgramTimeEstimator.estimateSeconds(session, startCountdownSeconds)
        ProgramTimeEstimator.formatMinutes(seconds)
    }

    // Which loops are expanded.
    var expandedLoopIds by remember { mutableStateOf(session.loops.map { it.id }.toSet()) }

    // Group loops apart from single exercises.
    val confirmListItems = remember(session.exercises, session.loops, refreshKey) {
        val standaloneExercises = session.exercises.mapIndexedNotNull { index, (pe, exercise) ->
            if (pe.loopId == null) {
                ConfirmListItem.StandaloneExercise(index, pe, exercise)
            } else null
        }
        val loops = session.loops.map { loop ->
            val loopExercises = session.exercises.mapIndexedNotNull { index, (pe, exercise) ->
                if (pe.loopId == loop.id) Triple(index, pe, exercise) else null
            }
            ConfirmListItem.Loop(loop, loopExercises)
        }
        (standaloneExercises + loops).sortedBy { it.sortOrder }
    }

    // The selected apply-to-all tab.
    // 0 = Program (selected first), 1 = Challenge, 2 = Previous, 3 = Suggested.
    var selectedBulkTab by remember { mutableIntStateOf(0) }

    // The next step being looked at, with the place in the program it is for.
    var offered by remember { mutableStateOf<Pair<Int, Suggestion>?>(null) }
    offered?.let { (exerciseIndex, next) ->
        NextStepSheet(
            next = next,
            place = session.exercises[exerciseIndex],
            onDismiss = { offered = null },
            onTake = { text, inProgram -> onTakeNextStep(exerciseIndex, next, text, inProgram) { offered = null; refreshKey++ } },
        )
    }

    // The plan scrolls; Start stays pinned at the bottom, within thumb reach.
    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: exercise count and estimated time.
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pluralStringResource(R.plurals.exercise_count, session.exercises.size, session.exercises.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = stringResource(R.string.program_estimated_time, estimatedMinutes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            // Settings section.
            item {
                SettingsSection(
                    isAutoMode = isAutoMode,
                    startCountdownSeconds = startCountdownSeconds,
                    isDynamicCountSoundEnabled = isDynamicCountSoundEnabled,
                    isIsometricIntervalSoundEnabled = isIsometricIntervalSoundEnabled,
                    isometricIntervalSeconds = isometricIntervalSeconds,
                    onAutoModeChange = onAutoModeChange,
                    onStartCountdownChange = onStartCountdownChange,
                    onDynamicCountSoundChange = onDynamicCountSoundChange,
                    onIsometricIntervalSoundChange = onIsometricIntervalSoundChange,
                    onIsometricIntervalSecondsChange = onIsometricIntervalSecondsChange
                )
            }

            // Apply-to-all tabs.
            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.auto_fill_target_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    // An Expressive connected group, whose labels always read on their own fill.
                    val bulkOptions = buildList {
                        add(0)
                        if (hasChallengeExercise) add(1)
                        add(2)
                        if (suggestions.isNotEmpty()) add(3)
                    }
                    KalConnectedChoice(
                        options = bulkOptions,
                        selected = selectedBulkTab,
                        onSelect = { option ->
                            when (option) {
                                0 -> {
                                    selectedBulkTab = 0
                                    onUseAllProgramValues()
                                    refreshKey++
                                }
                                1 -> {
                                    selectedBulkTab = 1
                                    onUseAllChallengeValues()
                                    refreshKey++
                                }
                                3 -> {
                                    selectedBulkTab = 3
                                    onUseAllSuggestedValues()
                                    refreshKey++
                                }
                                else -> {
                                    selectedBulkTab = 2
                                    onUseAllPreviousRecordValues { refreshKey++ }
                                }
                            }
                        },
                        label = { option ->
                            stringResource(
                                when (option) {
                                    0 -> R.string.program_use_program
                                    1 -> R.string.program_use_challenge
                                    3 -> R.string.program_use_suggested
                                    else -> R.string.program_use_previous
                                }
                            )
                        },
                    )
                    // What the chosen tab does.
                    Text(
                        text = stringResource(
                            when (selectedBulkTab) {
                                0 -> R.string.program_use_program_desc
                                1 -> R.string.program_use_challenge_desc
                                3 -> R.string.program_use_suggested_desc
                                else -> R.string.program_use_previous_desc
                            }
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
            }

            // Exercise list.
            items(
                    items = confirmListItems,
                    key = { item ->
                        when (item) {
                            is ConfirmListItem.StandaloneExercise -> "exercise-${item.exerciseIndex}-$refreshKey"
                            is ConfirmListItem.Loop -> "loop-${item.loop.id}-$refreshKey"
                        }
                    }
                ) { item ->
                    when (item) {
                        is ConfirmListItem.StandaloneExercise -> {
                            val (exerciseIndex, pe, exercise) = Triple(item.exerciseIndex, item.pe, item.exercise)
                            val setsForExercise = session.sets.filter { it.exerciseIndex == exerciseIndex }
                            val firstRoundSets = setsForExercise.filter { it.roundNumber == 1 }
                            val displaySets = if (exercise.laterality == "Unilateral") {
                                firstRoundSets.filter { it.side == "Right" }
                            } else {
                                firstRoundSets
                            }

                            ProgramConfirmExerciseCard(
                                exerciseIndex = exerciseIndex,
                                exercise = exercise,
                                programExercise = pe,
                                sets = displaySets,
                                allSets = session.sets,
                                isExpanded = exerciseIndex in expandedExercises,
                                loopRounds = null,
                                suggestion = suggestions[exercise.id].takeIf { selectedBulkTab == 3 },
                                nextStep = nextSteps[exercise.id],
                                onNextStep = { offered = exerciseIndex to it },
                                onToggleExpanded = {
                                    expandedExercises = if (exerciseIndex in expandedExercises) {
                                        expandedExercises - exerciseIndex
                                    } else {
                                        expandedExercises + exerciseIndex
                                    }
                                },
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
                        is ConfirmListItem.Loop -> {
                            val loop = item.loop
                            val isLoopExpanded = loop.id in expandedLoopIds

                            ProgramConfirmLoopBlock(
                                loop = loop,
                                limitMinutes = loopLimitMinutes[loop.id],
                                onLimitChange = { onLoopLimitChange(loop.id, it) },
                                exercises = item.exercises,
                                session = session,
                                isExpanded = isLoopExpanded,
                                expandedExercises = expandedExercises,
                                suggestions = if (selectedBulkTab == 3) suggestions else emptyMap(),
                                nextSteps = nextSteps,
                                onNextStep = { exerciseIndex, next -> offered = exerciseIndex to next },
                                onToggleLoopExpanded = {
                                    expandedLoopIds = if (loop.id in expandedLoopIds) {
                                        expandedLoopIds - loop.id
                                    } else {
                                        expandedLoopIds + loop.id
                                    }
                                },
                                onToggleExerciseExpanded = { exerciseIndex ->
                                    expandedExercises = if (exerciseIndex in expandedExercises) {
                                        expandedExercises - exerciseIndex
                                    } else {
                                        expandedExercises + exerciseIndex
                                    }
                                },
                                onUpdateTargetValue = onUpdateTargetValue,
                                onUpdateInterval = onUpdateInterval,
                                onUpdateSetCount = onUpdateSetCount,
                                onUpdateSetWeightG = onUpdateSetWeightG,
                                onUpdateSetDistanceCm = onUpdateSetDistanceCm,
                                onUpdateSetAssistanceG = onUpdateSetAssistanceG
                            )
                        }
                    }
                }
        }

        WorkoutPrimaryButton(
            text = stringResource(R.string.program_start),
            onClick = onStart,
            icon = AppIcons.Play,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

// Collapsible settings section of the confirm step.
@Composable
internal fun SettingsSection(
    isAutoMode: Boolean,
    startCountdownSeconds: Int,
    isDynamicCountSoundEnabled: Boolean,
    isIsometricIntervalSoundEnabled: Boolean,
    isometricIntervalSeconds: Int,
    onAutoModeChange: (Boolean) -> Unit,
    onStartCountdownChange: (Int) -> Unit,
    onDynamicCountSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSecondsChange: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    // Expanded by default.
    // Collapsed by default: the defaults usually fit, and Start stays in view.
    var isExpanded by remember { mutableStateOf(false) }
    // Chevron turn.
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        label = "chevron"
    )
    // Local state for typing the rest seconds.

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column {
            // Collapsible header.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isExpanded = !isExpanded }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(AppIcons.Settings, contentDescription = null, modifier = Modifier.size(14.dp), tint = cs.onSurfaceVariant)
                    Text(
                        text = stringResource(R.string.settings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant
                    )
                }
                Icon(
                    AppIcons.ExpandMore,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            // Collapsible content.
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Timer mode.
            KalSwitchRow(
                label = stringResource(R.string.auto_mode),
                supporting = stringResource(if (isAutoMode) R.string.timer_mode_on_description else R.string.timer_mode_off_description),
                checked = isAutoMode,
                onCheckedChange = onAutoModeChange,
                horizontalPadding = 0.dp,
            )

            LabelledNumberStepper(
                stringResource(R.string.workout_label_start_countdown), startCountdownSeconds.toString(),
                { text -> onStartCountdownChange(text.toIntOrNull() ?: 0) }, range = 0..600, unit = stringResource(R.string.unit_seconds_short),
            )

            CountingChoice(isDynamicCountSoundEnabled, onDynamicCountSoundChange)

            // Interval sound (holds).
            SwitchValueRow(
                title = stringResource(R.string.isometric_interval_sound_label),
                description = stringResource(R.string.isometric_interval_sound_description),
                checked = isIsometricIntervalSoundEnabled,
                onCheckedChange = onIsometricIntervalSoundChange,
                value = isometricIntervalSeconds,
                onValueChange = onIsometricIntervalSecondsChange,
                unit = stringResource(R.string.unit_seconds_short),
            )
                }
            }
        }
    }
}

@Composable
internal fun ProgramConfirmExerciseCard(
    exerciseIndex: Int,
    exercise: Exercise,
    programExercise: ProgramExercise,
    sets: List<ProgramWorkoutSet>,
    allSets: List<ProgramWorkoutSet>,
    isExpanded: Boolean,
    loopRounds: Int? = null,  // Inside a loop it is the number of rounds.
    suggestion: Suggestion? = null,  // Set while the suggested targets are chosen.
    nextStep: Suggestion? = null,  // Set when this one's standard is met.
    onNextStep: (Suggestion) -> Unit = {},
    onToggleExpanded: () -> Unit,
    onUpdateValue: (Int, Int) -> Unit,
    onUpdateInterval: (Int) -> Unit,
    onUpdateSetCount: (Int) -> Unit,
    onUpdateWeightG: (Int, Int?) -> Unit,
    onUpdateDistanceCm: (Int, Int?) -> Unit,
    onUpdateAssistanceG: (Int, Int?) -> Unit
) {
    val count = sets.maxOfOrNull { it.setNumber } ?: programExercise.sets
    val sessionInterval = sets.firstOrNull()?.intervalSeconds ?: programExercise.intervalSeconds
    // The session changes in place, so this card is not redrawn by a change to it: the stepper keeps the
    // value it shows itself, and passes each change on.
    var rest by remember(exerciseIndex, sessionInterval) { mutableIntStateOf(sessionInterval) }
    val dynamic = exercise.type != "Isometric"
    val unilateral = exercise.laterality == "Unilateral"
    val unit = stringResource(if (dynamic) R.string.unit_reps else R.string.unit_seconds_short)
    val targets = sets.map { it.targetValue }.distinct()
    val plan = if (targets.size == 1) targetText(count, targets[0], dynamic, unilateral)
    else sets.joinToString(", ") { it.targetValue.toString() } + " " + unit
    val summary = listOfNotNull(
        plan,
        restText(rest).takeIf { rest > 0 },
        loopRounds?.let { pluralStringResource(R.plurals.loop_round_count, it, it) },
    ).joinToString(" · ")
    // The reason belongs to the suggested target, so it goes once the plan is another. A loop has its own set count.
    val why = suggestion
        ?.takeIf { s -> targets.all { it == s.target.value } && (programExercise.loopId != null || count == s.target.sets) }
        ?.let { suggestionWhy(it) }
    val family = WeeklyReview.familyOf(exercise)
    val segments = 1 + (if (nextStep != null) 1 else 0) + (if (isExpanded) 1 else 0)

    Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
        KalListRow(
            headline = exercise.name,
            supporting = listOfNotNull(summary, why).joinToString("\n"),
            shapes = ListItemDefaults.segmentedShapes(0, segments),
            onClick = onToggleExpanded,
            leading = { KalPatternGlyph(family?.glyph() ?: PatternGlyph.Own, family?.icon() ?: AppIcons.Exercise) },
            trailing = { Icon(if (isExpanded) AppIcons.ExpandLess else AppIcons.ExpandMore, contentDescription = null) },
        )
        if (nextStep != null) {
            KalListRow(
                headline = stringResource(R.string.progressions_ready),
                supporting = nextStep.exercise?.name ?: stringResource(nextStep.step.name),
                shapes = ListItemDefaults.segmentedShapes(1, segments),
                onClick = { onNextStep(nextStep) },
                trailing = { Icon(AppIcons.Forward, contentDescription = null) },
            )
        }
        AnimatedVisibility(visible = isExpanded, enter = expandVertically(), exit = shrinkVertically()) {
            Surface(Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surfaceContainerLow, shape = if (nextStep != null) segmentShape(2, 3) else segmentShape(1, 2)) {
                Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    LabelledNumberStepper(
                        stringResource(R.string.target_sets_label), count.toString(),
                        { text -> text.toIntOrNull()?.let(onUpdateSetCount) }, range = 1..99, unit = "",
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Text(stringResource(R.string.workout_label_interval), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        KalStepper(
                            value = rest,
                            onValueChange = { rest = it; onUpdateInterval(it) },
                            range = 0..maxOf(3600, rest),
                            valueText = restText(rest),
                            unit = "",
                            decreaseLabel = stringResource(R.string.nav_step_decrement),
                            increaseLabel = stringResource(R.string.nav_step_increment),
                            modifier = Modifier.heightIn(min = KalSpace.barHeight),
                            step = 5,
                            label = stringResource(R.string.workout_label_interval),
                        )
                    }
                    // One row a set: a one-sided set has one target, and its own load for each side.
                    val fields = SetFields(
                        dynamic = dynamic, unilateral = false, perSideLoads = unilateral, oneCount = unilateral,
                        distance = exercise.distanceTrackingEnabled, weight = exercise.weightTrackingEnabled,
                        assistance = exercise.assistanceTrackingEnabled, marks = false,
                    )
                    sets.forEach { set ->
                        // Sets are replaced by copies on every change, so they are found by place, not identity.
                        fun indexOf(side: String?) = allSets.indexOfFirst {
                            it.exerciseIndex == set.exerciseIndex && it.setNumber == set.setNumber && it.side == side && it.roundNumber == set.roundNumber
                        }
                        val right = indexOf(set.side)
                        val left = if (unilateral) indexOf("Left") else -1
                        if (right >= 0) key(set.setNumber) {
                            ProgramTargetRow(set.setNumber, allSets[right], allSets.getOrNull(left), fields,
                                onValue = { onUpdateValue(right, it) },
                                onWeight = { isLeft, g -> onUpdateWeightG(if (isLeft) left else right, g) },
                                onDistance = { isLeft, cm -> onUpdateDistanceCm(if (isLeft) left else right, cm) },
                                onAssistance = { isLeft, g -> onUpdateAssistanceG(if (isLeft) left else right, g) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The [next] step for a [place] in the program: why, what it would be, and whether to take it today or for good. Closing it changes nothing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NextStepSheet(
    next: Suggestion,
    place: Pair<ProgramExercise, Exercise>,
    onDismiss: () -> Unit,
    onTake: (text: CatalogueStepText, inProgram: Boolean) -> Unit,
) {
    val (planned, current) = place
    val step = next.step
    val text = CatalogueStepText(stringResource(step.name), stringResource(step.description), stringResource(next.chain.name))
    val unilateral = next.exercise?.let { it.laterality == "Unilateral" } ?: (step.laterality == Laterality.UNILATERAL)
    KalSheet(onDismiss = onDismiss, title = stringResource(R.string.progressions_ready)) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Column {
                Text(next.exercise?.name ?: text.name, style = MaterialTheme.typography.titleMedium)
                Text(targetText(planned.sets, next.target.value, step.kind != ExerciseKind.ISOMETRIC, unilateral), style = MaterialTheme.typography.bodyLarge)
            }
            // Taking it here adds it, so the reason does not send the person to the catalogue.
            val reason = next.reason
            val why = suggestionWhy(if (reason is SuggestionReason.StandardMet) next.copy(reason = reason.copy(added = true)) else next)
            Text(why, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                listOfNotNull(
                    stringResource(R.string.program_next_step_place, current.name),
                    if (next.exercise == null) stringResource(R.string.program_next_step_added) else null,
                ).joinToString("\n"),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            KalButton(stringResource(R.string.program_next_step_today), { onTake(text, false) }, modifier = Modifier.fillMaxWidth())
            KalTonalButton(stringResource(R.string.program_next_step_program), { onTake(text, true) }, modifier = Modifier.fillMaxWidth())
            KalOutlinedButton(stringResource(R.string.cancel), onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

internal fun restText(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

/** One planned set: what to aim for and what to use, with last time's values under it. */
@Composable
private fun ProgramTargetRow(
    number: Int,
    right: ProgramWorkoutSet,
    left: ProgramWorkoutSet?,
    fields: SetFields,
    onValue: (Int) -> Unit,
    onWeight: (isLeft: Boolean, Int?) -> Unit,
    onDistance: (isLeft: Boolean, Int?) -> Unit,
    onAssistance: (isLeft: Boolean, Int?) -> Unit,
) {
    // What was typed, kept as text so a half-typed number is not rewritten under the cursor.
    var shown by remember {
        mutableStateOf(
            EditorSet(
                value = right.targetValue.toString(),
                distanceCm = right.distanceCm?.toString() ?: "",
                weightKg = right.weightG?.let { kgText(it) } ?: "",
                assistanceKg = right.assistanceG?.let { kgText(it) } ?: "",
                distanceLeftCm = left?.distanceCm?.toString() ?: "",
                weightLeftKg = left?.weightG?.let { kgText(it) } ?: "",
                assistanceLeftKg = left?.assistanceG?.let { kgText(it) } ?: "",
            )
        )
    }
    val cmUnit = stringResource(R.string.unit_cm)
    val kgUnit = stringResource(R.string.unit_kg)
    val previous = listOfNotNull(
        right.previousValue?.toString(),
        right.previousDistanceCm?.takeIf { fields.distance }?.let { "$it $cmUnit" },
        right.previousWeightG?.takeIf { fields.weight }?.let { "${kgText(it)} $kgUnit" },
        right.previousAssistanceG?.takeIf { fields.assistance }?.let { "${kgText(it)} $kgUnit" },
    ).joinToString(" · ")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        SetRow(number, shown, fields, onChange = { typed ->
            // A target outside its range is not taken; the field may be emptied to type another.
            val count = typed.value.toIntOrNull()
            val new = if (count != null && count !in 1..9999) typed.copy(value = shown.value) else typed
            // The right side first: it moves a left side that still equals it, and the left's own change follows.
            if (new.value != shown.value) new.value.toIntOrNull()?.let(onValue)
            if (new.distanceCm != shown.distanceCm) onDistance(false, new.distanceCm.toIntOrNull())
            if (new.weightKg != shown.weightKg) onWeight(false, kgStringToG(new.weightKg))
            if (new.assistanceKg != shown.assistanceKg) onAssistance(false, kgStringToG(new.assistanceKg))
            if (left != null) {
                if (new.distanceLeftCm != shown.distanceLeftCm) onDistance(true, new.distanceLeftCm.toIntOrNull())
                if (new.weightLeftKg != shown.weightLeftKg) onWeight(true, kgStringToG(new.weightLeftKg))
                if (new.assistanceLeftKg != shown.assistanceLeftKg) onAssistance(true, kgStringToG(new.assistanceLeftKg))
            }
            shown = new
        })
        if (previous.isNotEmpty()) {
            Text(stringResource(R.string.previous_value_format, previous), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Apply-to-all tabs (pills).
 */
