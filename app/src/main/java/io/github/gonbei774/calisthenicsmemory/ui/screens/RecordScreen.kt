package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.design.component.BlockFolderSyncWhile
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalAlertDialog
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatTime
import io.github.gonbei774.calisthenicsmemory.ui.components.common.PastDates
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DiscardDialog
import io.github.gonbei774.calisthenicsmemory.ui.theme.enterStagger
import io.github.gonbei774.calisthenicsmemory.ui.navigation.GuardLeaving
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalEmptyState
import io.github.gonbei774.calisthenicsmemory.data.v2.resultsText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.Laterality
import io.github.gonbei774.calisthenicsmemory.data.v2.ManualSet
import io.github.gonbei774.calisthenicsmemory.data.v2.ManualWorkout
import io.github.gonbei774.calisthenicsmemory.data.v2.leftAssistanceG
import io.github.gonbei774.calisthenicsmemory.data.v2.leftDistanceCm
import io.github.gonbei774.calisthenicsmemory.data.v2.leftWeightG
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExercisePickList
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetFields
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SetRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorSet
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.util.kgStringToG
import io.github.gonbei774.calisthenicsmemory.util.kgText
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import io.github.gonbei774.calisthenicsmemory.ui.components.common.jsonSaver
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val MAX_SETS = 10

/** One exercise of the past workout being typed in; [initial] is what it opened with. */
@Serializable
private data class RecordEntry(
    val key: Int,
    val exercise: Exercise,
    val sets: List<EditorSet>,
    val initial: List<EditorSet>,
    val previous: List<HistorySet>,
)

/**
 * Log a past workout (docs/ux.md): a date, a time and a comment, then each exercise with its
 * sets, and "Save workout" fixed at the bottom. One workout has one date, time and comment.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onOpenLibrary: () -> Unit = onNavigateBack,
    initialExerciseId: Long? = null,
    fromToDo: Boolean = false
) {
    val context = LocalContext.current
    val preferences = remember { WorkoutPreferences(context) }
    val scope = rememberCoroutineScope()
    val exercises by viewModel.exercises.collectAsState()
    val groups by viewModel.groups.collectAsState()

    var entries by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf(listOf<RecordEntry>()) }
    var nextKey by rememberSaveable { mutableIntStateOf(0) }
    var picking by rememberSaveable { mutableStateOf(initialExerciseId == null) }
    var date by rememberSaveable { mutableStateOf(AppClock.today()) }
    var time by rememberSaveable { mutableStateOf(AppClock.timeNow()) }
    val openedAt = rememberSaveable { date to time }
    var comment by rememberSaveable { mutableStateOf("") }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    suspend fun add(exercise: Exercise) {
        val session = viewModel.getLatestSession(exercise.id)
        val sets = startingSets(exercise, session, preferences.isPrefillPreviousRecordEnabled())
        entries = entries + RecordEntry(nextKey++, exercise, sets, sets, session)
        picking = false
    }

    val initialExercise = exercises.find { it.id == initialExerciseId }
    LaunchedEffect(initialExercise?.id) { if (initialExercise != null && entries.isEmpty()) add(initialExercise) }

    val dirty = comment.isNotBlank() || entries.size > 1 || entries.any { it.sets != it.initial } || (date to time) != openedAt
    // Where a confirmed discard goes: back, or where the rail was tapped.
    var afterDiscard by remember { mutableStateOf<(() -> Unit)?>(null) }
    GuardLeaving { go ->
        if (dirty) {
            // The question stands over the form, not over the exercise list.
            picking = false
            afterDiscard = go
            discard = true
        } else {
            go()
        }
    }

    if (picking) {
        // With something already typed in, back returns to it.
        val back: () -> Unit = { if (entries.isEmpty()) onNavigateBack() else picking = false }
        BackHandler(onBack = back)
        ExerciseSelectionScreen(exercises, back, onOpenLibrary) { scope.launch { add(it) } }
        return
    }

    val leave: () -> Unit = {
        afterDiscard = null
        if (dirty) discard = true else onNavigateBack()
    }
    BackHandler(onBack = leave)

    val workouts = entries.mapNotNull { entry ->
        manualSets(entry.exercise, entry.sets).takeIf { it.isNotEmpty() }
            ?.let { manualWorkout(entry.exercise, groups, date, time, comment, it) }
    }
    val showWarmUp = remember { preferences.isWarmUpMarkingEnabled() }
    val showEffort = remember { preferences.isEffortRatingEnabled() }
    fun change(key: Int, sets: List<EditorSet>) {
        entries = entries.map { if (it.key == key) it.copy(sets = sets) else it }
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.training_record), onBack = leave, scrollBehavior = topBarScroll) },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(KalSpace.m), horizontalAlignment = Alignment.CenterHorizontally) {
                    // Why saving is not possible yet, said where the button is.
                    // A set without a count would be left out of the save without a word, so it holds saving back.
                    val incomplete = entries.any { manualSets(it.exercise, it.sets).size < it.sets.size || leftEmpty(it.exercise, it.sets) }
                    if (workouts.isEmpty()) {
                        Text(stringResource(R.string.record_add_set_to_save), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (incomplete) {
                        Text(stringResource(R.string.enter_a_number), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    }
                    KalButton(
                        stringResource(R.string.record_save_workout),
                        {
                            saving = true
                            // The form closes once the workout is saved, so a failed save loses nothing typed.
                            scope.launch {
                                if (viewModel.recordManualWorkouts(workouts, initialExerciseId.takeIf { id -> fromToDo && workouts.any { it.exerciseId == id } }).await()) onNavigateBack() else saving = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = KalSpace.barHeight),
                        icon = AppIcons.Check,
                        enabled = workouts.isNotEmpty() && !incomplete && !saving,
                    )
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(KalSpace.m),
            verticalArrangement = Arrangement.spacedBy(KalSpace.m),
        ) {
            item(key = "when") {
                Column(verticalArrangement = Arrangement.spacedBy(KalSpace.s)) {
                    val day = date.format(DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM))
                    KalOutlinedButton(stringResource(R.string.date_format, day), { pickDate = true }, modifier = Modifier.fillMaxWidth())
                    KalOutlinedButton(stringResource(R.string.time_format, formatTime(context, time)), { pickTime = true }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(comment, { comment = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.comment_optional)) }, maxLines = 3)
                }
            }
            itemsIndexed(entries, key = { _, entry -> entry.key }) { entryIndex, entry ->
                Column(Modifier.testTag("record-exercise-$entryIndex").animateItem().enterStagger()) {
                    val exercise = entry.exercise
                    val fields = SetFields(
                        dynamic = exercise.type != "Isometric", unilateral = exercise.laterality == "Unilateral",
                        distance = exercise.distanceTrackingEnabled, weight = exercise.weightTrackingEnabled,
                        assistance = exercise.assistanceTrackingEnabled, warmUp = showWarmUp, effort = showEffort,
                    )
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(KalSpace.m), verticalArrangement = Arrangement.spacedBy(KalSpace.m)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(exercise.name, style = MaterialTheme.typography.titleMedium)
                                    if (entry.previous.isNotEmpty()) {
                                        val last = resultsText(entry.previous)
                                        Text(stringResource(R.string.last_record_short, last), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                KalIconButton(AppIcons.Delete, stringResource(R.string.workout_edit_remove_exercise, exercise.name), { entries = entries.filterNot { it.key == entry.key } })
                            }
                            entry.sets.forEachIndexed { index, set ->
                                if (index > 0) HorizontalDivider()
                                SetRow(
                                    index + 1, set, fields,
                                    onChange = { new -> change(entry.key, entry.sets.toMutableList().also { it[index] = new }) },
                                    onRemove = if (entry.sets.size > 1) ({ change(entry.key, entry.sets.filterIndexed { i, _ -> i != index }) }) else null,
                                )
                            }
                            if (entry.sets.size < MAX_SETS) {
                                // The last set's values again, never its marks.
                                KalTonalButton(stringResource(R.string.workout_edit_add_set), {
                                    change(entry.key, entry.sets + (entry.sets.lastOrNull()?.copy(warmUp = false, effortLeft = null) ?: EditorSet()))
                                }, icon = AppIcons.Add)
                            }
                        }
                    }
                }
            }
            item(key = "add") {
                KalTonalButton(stringResource(R.string.record_add_exercise), { picking = true }, modifier = Modifier.fillMaxWidth(), icon = AppIcons.Add)
            }
        }
    }

    if (discard) {
        DiscardDialog(
            onDiscard = {
                discard = false
                (afterDiscard ?: onNavigateBack)()
            },
            onKeepEditing = { discard = false },
        )
    }
    if (pickDate) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = date.toEpochDay() * 86_400_000, selectableDates = PastDates())
        BlockFolderSyncWhile()
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                    picker.selectedDateMillis?.let { date = LocalDate.ofEpochDay(it / 86_400_000) }
                    time = AppClock.notInFuture(date, time)
                    pickDate = false
                })
            },
            dismissButton = { KalOutlinedButton(stringResource(R.string.cancel), { pickDate = false }) },
        ) { DatePicker(state = picker) }
    }
    if (pickTime) {
        val picker = rememberTimePickerState(initialHour = time.hour, initialMinute = time.minute, is24Hour = android.text.format.DateFormat.is24HourFormat(context))
        KalAlertDialog(
            onDismissRequest = { pickTime = false },
            confirmButton = {
                KalButton(stringResource(R.string.ok), {
                    time = AppClock.notInFuture(date, LocalTime.of(picker.hour, picker.minute))
                    pickTime = false
                })
            },
            dismissButton = { KalOutlinedButton(stringResource(R.string.cancel), { pickTime = false }) },
            text = { TimePicker(state = picker) },
        )
    }
}

/** As many sets as the exercise plans (else one); with [prefill], each starts from last time's same set. */
internal fun startingSets(exercise: Exercise, last: List<HistorySet>, prefill: Boolean): List<EditorSet> =
    // A warm-up is not a set of the plan, and its mark would be lost here.
    last.filter { it.countsAsWork }.let { work ->
        List(exercise.targetSets?.takeIf { it > 0 } ?: 1) { i ->
            if (prefill && work.isNotEmpty()) prefilled(exercise, work.getOrElse(i) { work.last() }) else EditorSet()
        }
    }

/** A set as last time's [set] was; the marks are never prefilled. */
private fun prefilled(exercise: Exercise, set: HistorySet): EditorSet {
    val distance = exercise.distanceTrackingEnabled
    val weight = exercise.weightTrackingEnabled
    val assistance = exercise.assistanceTrackingEnabled
    return EditorSet(
        // A set done on the left alone stays on the left; the blank right side holds Save back until typed.
        value = if (set.leftOnly) "" else set.valueRight.toString(),
        valueLeft = if (set.leftOnly) set.valueRight.toString() else set.valueLeft?.toString() ?: "",
        distanceCm = set.distanceCm?.takeIf { distance }?.toString() ?: "",
        weightKg = set.weightG?.takeIf { weight }?.let { kgText(it) } ?: "",
        assistanceKg = set.assistanceG?.takeIf { assistance }?.let { kgText(it) } ?: "",
        distanceLeftCm = set.leftDistanceCm?.takeIf { distance }?.toString() ?: "",
        weightLeftKg = set.leftWeightG?.takeIf { weight }?.let { kgText(it) } ?: "",
        assistanceLeftKg = set.leftAssistanceG?.takeIf { assistance }?.let { kgText(it) } ?: "",
    )
}

/** A one-sided set with no count typed for its left side. */
internal fun leftEmpty(exercise: Exercise, sets: List<EditorSet>): Boolean =
    exercise.laterality == "Unilateral" && sets.any { it.valueLeft.trim().toIntOrNull() == null }

/**
 * What the typed sets record. A set without a count is left out, 0 is a count, and a one-sided set needs
 * its right side. A blank load on the left means the same as the right.
 */
internal fun manualSets(exercise: Exercise, sets: List<EditorSet>): List<ManualSet> {
    val unilateral = exercise.laterality == "Unilateral"
    fun count(text: String) = text.trim().toIntOrNull()?.takeIf { it >= 0 }
    fun distance(text: String) = text.trim().toIntOrNull()
    return sets.mapNotNull { set ->
        val value = count(set.value) ?: return@mapNotNull null
        ManualSet(
            value, if (unilateral) count(set.valueLeft) else null,
            distance(set.distanceCm), kgStringToG(set.weightKg), kgStringToG(set.assistanceKg),
            warmUp = set.warmUp, effortLeft = set.effortLeft,
            distanceLeftCm = if (unilateral) distance(set.distanceLeftCm) else null,
            weightLeftG = if (unilateral) kgStringToG(set.weightLeftKg) else null,
            assistanceLeftG = if (unilateral) kgStringToG(set.assistanceLeftKg) else null,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExerciseSelectionScreen(
    exercises: List<Exercise>,
    onNavigateBack: () -> Unit,
    onOpenLibrary: () -> Unit,
    onExerciseSelected: (Exercise) -> Unit,
) {
    val viewModel: TrainingViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val hierarchicalData by viewModel.hierarchicalExercises.collectAsState()
    val collapsedGroups by viewModel.collapsedPickerGroups.collectAsState()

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

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.training_record), onBack = onNavigateBack, scrollBehavior = topBarScroll) }
    ) { paddingValues ->
        if (exercises.isEmpty()) {
            KalEmptyState(
                title = stringResource(R.string.no_exercises_yet_workout),
                body = stringResource(R.string.empty_exercise_body),
                modifier = Modifier.padding(paddingValues),
                actionLabel = stringResource(R.string.open_library),
                onAction = onOpenLibrary,
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.select_exercise),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                ExercisePickList(
                    hierarchicalData = hierarchicalData,
                    searchResults = searchResults,
                    searchQuery = searchQuery,
                    onQueryChange = { searchQuery = it },
                    collapsedGroups = collapsedGroups,
                    onToggleGroup = { viewModel.togglePickerGroup(it) },
                    onPick = onExerciseSelected,
                    listState = listState,
                    noGroupLabel = stringResource(R.string.no_group),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Sets entered by hand for [exercise], as one v2 manual session. Group links resolve through [groups]. */
private fun manualWorkout(
    exercise: Exercise,
    groups: List<ExerciseGroup>,
    date: LocalDate,
    time: LocalTime,
    comment: String,
    sets: List<ManualSet>
) = ManualWorkout(
    exerciseId = exercise.id,
    exerciseName = exercise.name,
    kind = if (exercise.type == "Isometric") ExerciseKind.ISOMETRIC else ExerciseKind.DYNAMIC,
    laterality = if (exercise.laterality == "Unilateral") Laterality.UNILATERAL else Laterality.BILATERAL,
    groupId = exercise.group?.let { name -> groups.find { it.name == name }?.id },
    groupName = exercise.group,
    date = date,
    time = time,
    sets = sets,
    comment = comment,
    savedAtWallMillis = System.currentTimeMillis()
)
