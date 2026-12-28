package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.AnimatedVisibility
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSwitchRow
import io.github.gonbei774.calisthenicsmemory.data.v2.resultsText
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CountingChoice
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTextButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepper
import io.github.gonbei774.calisthenicsmemory.ui.components.common.MetricField
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LabelledNumberStepper
import io.github.gonbei774.calisthenicsmemory.util.kgStringToG
import io.github.gonbei774.calisthenicsmemory.util.kgText
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExercisePickList
import androidx.compose.runtime.getValue
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwitchValueRow
import io.github.gonbei774.calisthenicsmemory.data.v2.linkedLeft
import io.github.gonbei774.calisthenicsmemory.data.v2.leftWeightG
import io.github.gonbei774.calisthenicsmemory.data.v2.leftDistanceCm
import io.github.gonbei774.calisthenicsmemory.data.v2.leftAssistanceG
import io.github.gonbei774.calisthenicsmemory.data.defaultPlan
import io.github.gonbei774.calisthenicsmemory.data.catalogue.recommendedRestSeconds
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.suggestionWhy
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestions
import io.github.gonbei774.calisthenicsmemory.data.progression.SuggestionReason
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork

// Step 1: choose the exercise (grouped).
@Composable
fun ExerciseSelectionStep(
    viewModel: TrainingViewModel,
    onExerciseSelected: (Exercise) -> Unit
) {
    val exercises by viewModel.exercises.collectAsState()
    val hierarchicalData by viewModel.hierarchicalExercises.collectAsState()
    val collapsedGroups by viewModel.collapsedPickerGroups.collectAsState()
    val lastDone by viewModel.lastDone.collectAsState()

    // Search state
    var searchQuery by remember { mutableStateOf("") }
    val searchResults = remember(exercises, searchQuery) {
        SearchUtils.searchExercises(exercises, searchQuery)
    }

    // List state for controlling scroll position
    val listState = rememberLazyListState()

    // Scroll to top when search results change
    LaunchedEffect(searchQuery, searchResults) {
        if (searchQuery.isNotBlank() && searchResults.isNotEmpty()) {
            listState.scrollToItem(0)
        }
    }

    if (hierarchicalData.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.no_exercises_yet_workout),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    } else {
        ExercisePickList(
            hierarchicalData = hierarchicalData,
            searchResults = searchResults,
            searchQuery = searchQuery,
            onQueryChange = { searchQuery = it },
            collapsedGroups = collapsedGroups,
            onToggleGroup = { viewModel.togglePickerGroup(it) },
            onPick = onExerciseSelected,
            listState = listState,
            noGroupLabel = stringResource(R.string.no_group_workout),
            lastDone = lastDone.exercises,
            modifier = Modifier.fillMaxSize().padding(Spacing.l),
        )
    }
}

// ===== Setup screen of a single workout: round steppers =====

// Step 2: setup.
@Composable
fun SettingsStep(
    exercise: Exercise,
    viewModel: TrainingViewModel,
    onStartWorkout: (WorkoutSession) -> Unit,
    suggestedTarget: Standard? = null
) {
    val context = LocalContext.current
    val workoutPrefs = remember { WorkoutPreferences(context) }

    // The exercise's own target, else one set, with the reps of the last session once it has loaded and
    // nothing at all when there is none: no number is invented. A suggestion from Today
    // comes first; the user can still change it. Start stays enabled and says what is missing.
    var sets by rememberSaveable { mutableStateOf((suggestedTarget?.sets ?: exercise.targetSets ?: 1).toString()) }
    var targetValue by rememberSaveable { mutableStateOf((suggestedTarget?.value ?: exercise.targetValue)?.toString() ?: "") }
    var repDuration by rememberSaveable {
        mutableStateOf(
            if (exercise.type == "Dynamic") {
                (exercise.repDuration ?: 5).toString()
            } else {
                ""
            }
        )
    }
    var startInterval by rememberSaveable {
        mutableStateOf(
            if (workoutPrefs.isStartCountdownEnabled()) {
                workoutPrefs.getStartCountdown().toString()
            } else {
                ""
            }
        )
    }
    var interval by rememberSaveable {
        mutableStateOf(
            when {
                // 1. The exercise's own setting wins.
                exercise.restInterval != null -> exercise.restInterval.toString()
                // 2. A catalogue exercise rests as its step suggests.
                exercise.recommendedRestSeconds() != null -> exercise.recommendedRestSeconds().toString()
                // 3. With the switch on, the settings screen's seconds.
                workoutPrefs.isSetIntervalEnabled() -> workoutPrefs.getSetInterval().toString()
                // 3. Otherwise empty.
                else -> ""
            }
        )
    }
    var distanceInput by rememberSaveable { mutableStateOf("") }
    var weightInput by rememberSaveable { mutableStateOf("") }
    var assistanceInput by rememberSaveable { mutableStateOf("") }
    // A one-sided exercise can have its own value on the left; each follows the right one until it is changed.
    var distanceLeftInput by rememberSaveable { mutableStateOf("") }
    var weightLeftInput by rememberSaveable { mutableStateOf("") }
    var assistanceLeftInput by rememberSaveable { mutableStateOf("") }

    // Auto mode follows the setting for reps and holds alike, as it does in a program.
    var isAutoMode by rememberSaveable { mutableStateOf(workoutPrefs.isAutoMode()) }
    var isDynamicCountSoundEnabled by rememberSaveable { mutableStateOf(workoutPrefs.isDynamicCountSoundEnabled()) }
    var isIsometricIntervalSoundEnabled by rememberSaveable { mutableStateOf(workoutPrefs.isIsometricIntervalSoundEnabled()) }
    var isometricIntervalSeconds by rememberSaveable { mutableIntStateOf(workoutPrefs.getIsometricIntervalSeconds()) }

    // Previous session, for the previous values.
    var previousSessionRecords by remember { mutableStateOf<List<HistorySet>>(emptyList()) }

    // Prefill: read the previous session.
    var prefilled by rememberSaveable(exercise.id) { mutableStateOf(false) }
    LaunchedEffect(exercise.id) {
        val prevSession = viewModel.getLatestSession(exercise.id)
        previousSessionRecords = prevSession
        // Once: after a recreation the values already typed stay.
        if (prefilled) return@LaunchedEffect
        prefilled = true
        // Warm-ups never decide what to start with.
        val work = prevSession.filter { it.countsAsWork }
        if (workoutPrefs.isPrefillPreviousRecordEnabled() && work.isNotEmpty()) {
            // The suggested target already builds on the last session, so it is kept.
            if (suggestedTarget == null) {
                // Prefill the target (the best of last time).
                val maxValue = work.maxOf { it.valueRight }
                targetValue = maxValue.toString()
            }
            // Prefill distance, when tracked.
            if (exercise.distanceTrackingEnabled) {
                work.first().distanceCm?.let {
                    distanceInput = it.toString()
                }
                distanceLeftInput = work.first().leftDistanceCm?.toString() ?: distanceInput
            }
            // Prefill weight, when tracked.
            if (exercise.weightTrackingEnabled) {
                work.first().weightG?.let {
                    weightInput = kgText(it)
                }
                weightLeftInput = work.first().leftWeightG?.let { kgText(it) } ?: weightInput
            }
            // Prefill assistance, when tracked.
            if (exercise.assistanceTrackingEnabled) {
                work.first().assistanceG?.let {
                    assistanceInput = kgText(it)
                }
                assistanceLeftInput = work.first().leftAssistanceG?.let { kgText(it) } ?: assistanceInput
            }
        }
        // No target of its own and none suggested: start from what was done last time, if anything.
        if (suggestedTarget == null && exercise.targetValue == null && targetValue.isEmpty()) {
            defaultPlan(exercise.targetSets, exercise.targetValue, prevSession).value?.let { targetValue = it.toString() }
        }
    }

    var moreOpen by rememberSaveable { mutableStateOf(false) }
    val repDurationMissing = exercise.type == "Dynamic" && isDynamicCountSoundEnabled && repDuration.toIntOrNull()?.let { it >= 1 } != true

    Column(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState())
            .padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.m)
    ) {
        val secUnit = stringResource(R.string.unit_seconds)
        val allExercises by viewModel.exercises.collectAsState()
        val allHistory by viewModel.history.collectAsState()
        val showSuggestions by viewModel.showSuggestions.collectAsState()

        if (previousSessionRecords.isNotEmpty()) {
            val last = resultsText(previousSessionRecords)
            Text(stringResource(R.string.last_record_short, last), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val why = if (showSuggestions && suggestedTarget != null) {
            remember(allExercises, allHistory, suggestedTarget) {
                Suggestions.all(allExercises, allHistory).firstOrNull { it.exercise?.id == exercise.id }
            }
        } else {
            null
        }
        if (why != null) {
            val reason = why.reason
            when {
                why.target == suggestedTarget -> suggestionWhy(why)
                reason is SuggestionReason.Stalled && suggestedTarget == reason.lighter -> stringResource(R.string.suggestion_why_lighter)
                else -> null
            }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        LabelledNumberStepper(stringResource(R.string.target_sets_label), sets, { sets = it }, range = 1..999, unit = "")
        LabelledNumberStepper(
            stringResource(if (exercise.type == "Dynamic") R.string.target_reps_label else R.string.target_duration_label),
            targetValue, { targetValue = it }, range = 1..9999,
            unit = if (exercise.type == "Dynamic") stringResource(R.string.unit_reps) else secUnit,
        )
        // Rest reads as minutes and seconds and steps by 15 s; an unset rest is none.
        val rest = interval.toIntOrNull() ?: 0
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(R.string.workout_label_interval), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            KalStepper(
                value = rest,
                onValueChange = { interval = it.toString() },
                range = 0..maxOf(3600, rest),
                valueText = "%d:%02d".format(rest / 60, rest % 60),
                unit = "",
                decreaseLabel = stringResource(R.string.nav_step_decrement),
                increaseLabel = stringResource(R.string.nav_step_increment),
                step = 5,
                label = stringResource(R.string.workout_label_interval),
            )
        }

        if (exercise.type == "Dynamic") {
            CountingChoice(isDynamicCountSoundEnabled) {
                isDynamicCountSoundEnabled = it
                workoutPrefs.setDynamicCountSoundEnabled(it)
            }
        }

        // A load that was filled in is said on the closed row, so none is started unseen.
        val kgUnit = stringResource(R.string.unit_kg)
        val cmUnit = stringResource(R.string.unit_cm)
        val loads = listOfNotNull(
            distanceInput.takeIf { it.isNotEmpty() && exercise.distanceTrackingEnabled }?.let { "${stringResource(R.string.workout_label_distance)} $it $cmUnit" },
            weightInput.takeIf { it.isNotEmpty() && exercise.weightTrackingEnabled }?.let { "${stringResource(R.string.workout_label_weight)} $it $kgUnit" },
            assistanceInput.takeIf { it.isNotEmpty() && exercise.assistanceTrackingEnabled }?.let { "${stringResource(R.string.workout_label_assistance)} $it $kgUnit" },
        ).joinToString(" · ")
        KalTextButton(
            stringResource(R.string.workout_more_options),
            { moreOpen = !moreOpen },
            icon = if (moreOpen) AppIcons.ExpandLess else AppIcons.ExpandMore,
        )
        if (!moreOpen && loads.isNotEmpty()) {
            Text(loads, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(moreOpen, enter = expandVertically(), exit = shrinkVertically()) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                val perSide = exercise.laterality == "Unilateral"
                val right = if (perSide) stringResource(R.string.right_colon) + " " else ""
                val left = stringResource(R.string.left_colon) + " "
                // Typing and stepping go through the same setter, so the left side follows either way.
                if (exercise.distanceTrackingEnabled) {
                    val label = stringResource(R.string.workout_label_distance)
                    MetricField(right + label, distanceInput, KeyboardType.Number, signed = true) {
                        distanceLeftInput = linkedLeft(distanceInput, it, distanceLeftInput)
                        distanceInput = it
                    }
                    if (perSide) MetricField(left + label, distanceLeftInput, KeyboardType.Number, signed = true) { distanceLeftInput = it }
                }
                if (exercise.weightTrackingEnabled) {
                    val label = stringResource(R.string.workout_label_weight)
                    MetricField(right + label, weightInput, KeyboardType.Decimal, step = 0.5) {
                        weightLeftInput = linkedLeft(weightInput, it, weightLeftInput)
                        weightInput = it
                    }
                    if (perSide) MetricField(left + label, weightLeftInput, KeyboardType.Decimal, step = 0.5) { weightLeftInput = it }
                }
                if (exercise.assistanceTrackingEnabled) {
                    val label = stringResource(R.string.workout_label_assistance)
                    MetricField(right + label, assistanceInput, KeyboardType.Decimal, step = 0.5) {
                        assistanceLeftInput = linkedLeft(assistanceInput, it, assistanceLeftInput)
                        assistanceInput = it
                    }
                    if (perSide) MetricField(left + label, assistanceLeftInput, KeyboardType.Decimal, step = 0.5) { assistanceLeftInput = it }
                }
                if (exercise.type == "Dynamic" && isDynamicCountSoundEnabled) {
                    LabelledNumberStepper(stringResource(R.string.workout_label_rep_duration), repDuration, { repDuration = it }, range = 1..60, unit = secUnit)
                }
                LabelledNumberStepper(stringResource(R.string.workout_label_start_countdown), startInterval, { startInterval = it }, range = 0..600, unit = secUnit)
                SingleWorkoutSettingsSection(
                    isAutoMode = isAutoMode,
                    isDynamicCountSoundEnabled = isDynamicCountSoundEnabled,
                    isIsometricIntervalSoundEnabled = isIsometricIntervalSoundEnabled,
                    isometricIntervalSeconds = isometricIntervalSeconds,
                    isDynamicExercise = exercise.type == "Dynamic",
                    onAutoModeChange = { value ->
                        isAutoMode = value
                        workoutPrefs.setAutoMode(value)
                    },
                    onIsometricIntervalSoundChange = { value ->
                        isIsometricIntervalSoundEnabled = value
                        workoutPrefs.setIsometricIntervalSoundEnabled(value)
                    },
                    onIsometricIntervalSecondsChange = { value ->
                        isometricIntervalSeconds = value
                        workoutPrefs.setIsometricIntervalSeconds(value)
                    }
                )
                var warmUpMarking by remember { mutableStateOf(workoutPrefs.isWarmUpMarkingEnabled()) }
                KalSwitchRow(
                    label = stringResource(R.string.settings_warm_up_sets),
                    supporting = null,
                    checked = warmUpMarking,
                    onCheckedChange = {
                        warmUpMarking = it
                        workoutPrefs.setWarmUpMarkingEnabled(it)
                    },
                    horizontalPadding = 0.dp,
                )
                // A helper for the fields above, so a tonal button: the one filled button on this screen is Start.
                KalTonalButton(stringResource(R.string.apply_exercise_settings), {
                    exercise.targetSets?.let { sets = it.toString() }
                    exercise.targetValue?.let { targetValue = it.toString() }
                    if (exercise.type == "Dynamic") exercise.repDuration?.let { repDuration = it.toString() }
                    (exercise.restInterval ?: exercise.recommendedRestSeconds())?.let { interval = it.toString() }
                }, modifier = Modifier.fillMaxWidth(), icon = AppIcons.Check)
            }
        }
    }

    // Start stays in view at the bottom; the plan scrolls above it.
    Column(Modifier.padding(horizontal = Spacing.l, vertical = Spacing.m)) {
        val isValid = (sets.toIntOrNull() ?: 0) >= 1 && (targetValue.toIntOrNull() ?: 0) >= 1 &&
                (exercise.type != "Dynamic" || !isDynamicCountSoundEnabled || repDuration.toIntOrNull()?.let { it >= 1 } == true)
        var triedToStart by remember { mutableStateOf(false) }
        if (triedToStart && !isValid) {
            Text(
                text = stringResource(R.string.enter_a_number),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = Spacing.s),
            )
        }

        WorkoutPrimaryButton(
            text = stringResource(R.string.start_workout),
            onClick = {
                if (!isValid) {
                    triedToStart = true
                    if (repDurationMissing) moreOpen = true
                    return@WorkoutPrimaryButton
                }
                val totalSets = sets.toIntOrNull() ?: 1
                val target = targetValue.toIntOrNull() ?: 1
                val repDur = if (exercise.type == "Dynamic") repDuration.toIntOrNull() ?: 5 else null
                // An empty field is the switch being off (Settings), so no countdown and no rest.
                val start = startInterval.toIntOrNull() ?: 0
                val inter = interval.toIntOrNull() ?: 0

                // Distance, weight and assistance (null when empty); the setup values are every set's default.
                val distanceCm = distanceInput.ifEmpty { null }?.toIntOrNull()
                // Weight is typed in kg and stored in g (1.5 kg is 1500 g).
                val weightG = kgStringToG(weightInput)
                // Assistance is typed in kg and stored in g (22.5 kg is 22500 g).
                val assistanceG = kgStringToG(assistanceInput)

                // The left side's own values; the same as the right when it was not changed.
                val distanceLeftCm = distanceLeftInput.ifEmpty { null }?.toIntOrNull()
                val weightLeftG = kgStringToG(weightLeftInput)
                val assistanceLeftG = kgStringToG(assistanceLeftInput)

                val workoutSets = mutableListOf<WorkoutSet>()
                if (exercise.laterality == "Unilateral") {
                    for (i in 1..totalSets) {
                        // The previous session's record with this set number.
                        val prevRecord = previousSessionRecords.find { it.setNumber == i }
                        workoutSets.add(WorkoutSet(
                            setNumber = i,
                            side = "Right",
                            targetValue = target,
                            previousValue = prevRecord?.valueRight,
                            distanceCm = distanceCm,
                            weightG = weightG,
                            assistanceG = assistanceG
                        ))
                        workoutSets.add(WorkoutSet(
                            setNumber = i,
                            side = "Left",
                            targetValue = target,
                            previousValue = prevRecord?.valueLeft,
                            distanceCm = distanceLeftCm,
                            weightG = weightLeftG,
                            assistanceG = assistanceLeftG
                        ))
                    }
                } else {
                    for (i in 1..totalSets) {
                        // The previous session's record with this set number.
                        val prevRecord = previousSessionRecords.find { it.setNumber == i }
                        workoutSets.add(WorkoutSet(
                            setNumber = i,
                            side = null,
                            targetValue = target,
                            previousValue = prevRecord?.valueRight,
                            distanceCm = distanceCm,
                            weightG = weightG,
                            assistanceG = assistanceG
                        ))
                    }
                }

                val session = WorkoutSession(
                    exercise = exercise,
                    totalSets = totalSets,
                    targetValue = target,
                    repDuration = repDur,
                    startInterval = start,
                    intervalDuration = inter,
                    sets = workoutSets,
                    isAutoMode = isAutoMode,
                    isDynamicCountSoundEnabled = isDynamicCountSoundEnabled
                )
                onStartWorkout(session)
            },
            icon = AppIcons.Play,
        )
    }
    }
}

// The next set in one line (at the bottom of the running screen).
// Setup section of a single workout.
@Composable
fun SingleWorkoutSettingsSection(
    isAutoMode: Boolean,
    isDynamicCountSoundEnabled: Boolean,
    isIsometricIntervalSoundEnabled: Boolean,
    isometricIntervalSeconds: Int,
    isDynamicExercise: Boolean,
    onAutoModeChange: (Boolean) -> Unit,
    onIsometricIntervalSoundChange: (Boolean) -> Unit,
    onIsometricIntervalSecondsChange: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        if (isDynamicExercise) {
            // Timer mode (disabled with the count sound off).
            KalSwitchRow(
                label = stringResource(R.string.auto_mode),
                supporting = stringResource(
                    when {
                        !isDynamicCountSoundEnabled -> R.string.auto_mode_disabled_hint
                        isAutoMode -> R.string.timer_mode_on_description
                        else -> R.string.timer_mode_off_description
                    }
                ),
                checked = isAutoMode && isDynamicCountSoundEnabled,
                onCheckedChange = onAutoModeChange,
                enabled = isDynamicCountSoundEnabled,
                horizontalPadding = 0.dp,
            )
        } else {
            // Holds: timer mode.
            KalSwitchRow(
                label = stringResource(R.string.auto_mode),
                supporting = stringResource(if (isAutoMode) R.string.timer_mode_on_description else R.string.timer_mode_off_description),
                checked = isAutoMode,
                onCheckedChange = onAutoModeChange,
                horizontalPadding = 0.dp,
            )

            // Holds: interval sound, with its seconds.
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
