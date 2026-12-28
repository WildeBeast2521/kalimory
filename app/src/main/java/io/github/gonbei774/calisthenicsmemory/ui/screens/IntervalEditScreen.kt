@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.LayoutDirection
import io.github.gonbei774.calisthenicsmemory.ui.components.common.rememberSwipeToDelete
import io.github.gonbei774.calisthenicsmemory.ui.components.common.showUndo
import io.github.gonbei774.calisthenicsmemory.ui.components.common.jsonSaver
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.design.component.section
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import io.github.gonbei774.calisthenicsmemory.ui.navigation.GuardLeaving
import io.github.gonbei774.calisthenicsmemory.ui.components.common.NumberStepper
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.viewmodel.MAX_NUMERIC_VALUE
import io.github.gonbei774.calisthenicsmemory.viewmodel.MAX_REST_SECONDS
import io.github.gonbei774.calisthenicsmemory.workout.StepKind
import io.github.gonbei774.calisthenicsmemory.workout.IntervalWorkoutPlan
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestructiveButton


import io.github.gonbei774.calisthenicsmemory.ui.components.common.DiscardDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingsGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingsCard
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExercisePicker
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwipeToDeleteBackground
import io.github.gonbei774.calisthenicsmemory.ui.design.component.TopBarAction
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.LoadingIndicator
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.height
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgramExercise
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import io.github.gonbei774.calisthenicsmemory.viewmodel.IntervalProgramDraft
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar

@Composable
fun IntervalEditScreen(
    viewModel: TrainingViewModel,
    programId: Long?,  // null = new program
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val exercises by viewModel.exercises.collectAsState()
    val lazyListState = rememberLazyListState()

    // Load existing program if editing
    var program by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<IntervalProgram?>(null) }
    var programExercises by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<List<IntervalProgramExercise>>(emptyList()) }
    // False once the program is read; a screen Android recreates then keeps the draft instead of reading it again.
    var isLoading by rememberSaveable { mutableStateOf(programId != null) }

    // Form state
    var name by rememberSaveable { mutableStateOf("") }
    var workSeconds by rememberSaveable { mutableStateOf("40") }
    var restSeconds by rememberSaveable { mutableStateOf("20") }
    var rounds by rememberSaveable { mutableStateOf("3") }
    var roundRestSeconds by rememberSaveable { mutableStateOf("60") }

    // Dialog states
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }

    // Track original values for existing programs
    var originalName by rememberSaveable { mutableStateOf("") }
    var originalWorkSeconds by rememberSaveable { mutableStateOf("40") }
    var originalRestSeconds by rememberSaveable { mutableStateOf("20") }
    var originalRounds by rememberSaveable { mutableStateOf("3") }
    var originalRoundRestSeconds by rememberSaveable { mutableStateOf("60") }
    var originalProgramExercises by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<List<IntervalProgramExercise>>(emptyList()) }

    // Load existing program data
    LaunchedEffect(programId) {
        if (programId != null && isLoading) {
            program = viewModel.getIntervalProgramById(programId)
            program?.let {
                name = it.name
                workSeconds = it.workSeconds.toString()
                restSeconds = it.restSeconds.toString()
                rounds = it.rounds.toString()
                roundRestSeconds = it.roundRestSeconds.toString()
                originalName = it.name
                originalWorkSeconds = it.workSeconds.toString()
                originalRestSeconds = it.restSeconds.toString()
                originalRounds = it.rounds.toString()
                originalRoundRestSeconds = it.roundRestSeconds.toString()
            }
            val loadedExercises = viewModel.getIntervalProgramExercisesSync(programId)
            programExercises = loadedExercises
            originalProgramExercises = loadedExercises
            isLoading = false
        }
    }

    // Check for unsaved changes; a new interval is compared with the values it starts with.
    val hasUnsavedChanges = name != originalName ||
        workSeconds != originalWorkSeconds ||
        restSeconds != originalRestSeconds ||
        rounds != originalRounds ||
        roundRestSeconds != originalRoundRestSeconds ||
        programExercises != originalProgramExercises

    // Where a confirmed discard goes: back, or where the rail was tapped.
    var afterDiscard by remember { mutableStateOf<(() -> Unit)?>(null) }
    GuardLeaving { go ->
        if (hasUnsavedChanges) {
            afterDiscard = go
            showDiscardConfirmDialog = true
        } else {
            go()
        }
    }

    fun handleBackPress() {
        if (hasUnsavedChanges) {
            afterDiscard = null
            showDiscardConfirmDialog = true
        } else {
            onNavigateBack()
        }
    }

    BackHandler { handleBackPress() }

    // Exercise map for display
    val exerciseMap = remember(exercises) {
        exercises.associateBy { it.id }
    }

    // One save at a time: a second tap while saving would apply the same changes twice.
    var saving by remember { mutableStateOf(false) }
    fun saveProgram() {
        if (saving) return
        saving = true
        coroutineScope.launch {
            val draft = IntervalProgramDraft(
                program = program,
                name = name,
                workSeconds = workSeconds.toIntOrNull() ?: 40,
                // An emptied rest means no rest, as the timeline shows it.
                restSeconds = restSeconds.toIntOrNull() ?: 0,
                rounds = rounds.toIntOrNull() ?: 3,
                roundRestSeconds = roundRestSeconds.toIntOrNull() ?: 0,
                originalExercises = originalProgramExercises,
                exercises = programExercises,
            )
            if (viewModel.saveIntervalProgramDraft(programId, draft)) onSaved() else saving = false
        }
    }

    val snackbar = remember { SnackbarHostState() }
    val removedText = stringResource(R.string.item_removed)
    val undoText = stringResource(R.string.undo)
    fun removeWithUndo(gone: IntervalProgramExercise) {
        val at = programExercises.indexOfFirst { it.id == gone.id }
        if (at < 0) return
        programExercises = programExercises.filter { it.id != gone.id }.inOrder()
        coroutineScope.launch {
            if (snackbar.showUndo(removedText, undoText)) {
                programExercises = programExercises.toMutableList().apply { add(at.coerceAtMost(size), gone) }.inOrder()
            }
        }
    }

    val isValid = name.isNotBlank() && programExercises.isNotEmpty() &&
        (workSeconds.toIntOrNull() ?: 0) > 0 &&
        (restSeconds.toIntOrNull() ?: 0) >= 0 &&
        (rounds.toIntOrNull() ?: 0) > 0 &&
        (roundRestSeconds.toIntOrNull() ?: 0) >= 0

    Scaffold(
        snackbarHost = { KalSnackbarHost(snackbar) },
        topBar = {
            KalTopBar(title = stringResource(if (programId == null) R.string.new_interval_program else R.string.edit_interval_program), onBack = { handleBackPress() }) {
                TopBarAction(stringResource(R.string.save), enabled = isValid && !saving) { saveProgram() }
            }
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                LoadingIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
                programExercises = programExercises.moved(from.key, to.key)
            }

            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(SegmentGap)
            ) {
                // Program Name
                section {
                    SettingsCard {
OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.interval_program_name)) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            focusedLabelColor = MaterialTheme.colorScheme.primary,
                            cursorColor = MaterialTheme.colorScheme.primary,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unfocusedBorderColor = LocalKalColors.current.border
                        ),
                        singleLine = true
                    )
}
                }

                // Timer settings: one card of rows (rest between exercises only with two or more)
                section {
                    SettingsGroup(title = stringResource(R.string.interval_timer_settings)) {
                    TimerSettingRow(
                        label = stringResource(R.string.interval_work_seconds),
                        value = workSeconds,
                        onValueChange = { workSeconds = it.filter { c -> c.isDigit() } },
                        suffix = stringResource(R.string.interval_seconds_suffix)
                    )
                    if (programExercises.size > 1) {
                        TimerSettingRow(
                            label = stringResource(R.string.interval_rest_seconds),
                            value = restSeconds,
                            onValueChange = { restSeconds = it.filter { c -> c.isDigit() } },
                            suffix = stringResource(R.string.interval_seconds_suffix),
                            max = MAX_REST_SECONDS,
                        )
                    }
                    TimerSettingRow(
                        label = stringResource(R.string.interval_rounds),
                        value = rounds,
                        onValueChange = { rounds = it.filter { c -> c.isDigit() } },
                        suffix = stringResource(R.string.interval_rounds_suffix),
                        step = 1,
                        min = 1
                    )
                    TimerSettingRow(
                        label = stringResource(R.string.interval_round_rest_seconds),
                        value = roundRestSeconds,
                        onValueChange = { roundRestSeconds = it.filter { c -> c.isDigit() } },
                        suffix = stringResource(R.string.interval_seconds_suffix),
                        max = MAX_REST_SECONDS,
                    )
                    }
                }

                // The shape of the workout before starting: work and rest to scale (docs/ux.md).
                section {
                    val work = workSeconds.toIntOrNull() ?: 0
                    if (work > 0 && programExercises.isNotEmpty()) IntervalTimeline(
                        work,
                        restSeconds.toIntOrNull() ?: 0,
                        rounds.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                        roundRestSeconds.toIntOrNull() ?: 0,
                        programExercises.size,
                    )
                }

                // Exercises Section
                section {
                    Text(
                        text = stringResource(R.string.interval_exercises),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // Exercise list
                if (programExercises.isEmpty()) {
                    section {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text(
                                text = stringResource(R.string.interval_exercises_required),
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    items(
                        count = programExercises.size,
                        key = { index -> programExercises[index].rowKey }
                    ) { index ->
                        val pe = programExercises[index]
                        val exercise = exerciseMap[pe.exerciseId]
                        if (exercise != null) {
                            ReorderableItem(reorderableLazyListState, key = pe.rowKey) { isDragging ->
                                val elevation by animateDpAsState(
                                    targetValue = if (isDragging) 4.dp else 0.dp,
                                    label = "elevation"
                                )
                                val dismissState = rememberSwipeToDelete { removeWithUndo(pe) }
                                SegmentRow(index, programExercises.size) {
                                SwipeToDismissBox(
                                    state = dismissState,
                                    backgroundContent = { SwipeToDeleteBackground(dismissState, rowShape()) },
                                    enableDismissFromStartToEnd = false,
                                    enableDismissFromEndToStart = true
                                ) {
                                    IntervalExerciseItem(
                                        index = index + 1,
                                        exercise = exercise,
                                        isDragging = isDragging,
                                        elevation = elevation,
                                        onDelete = { removeWithUndo(pe) },
                                        dragHandle = { Modifier.longPressDraggableHandle() }
                                    )
                                }
                                }
                            }
                        }
                    }
                }

                // Add exercise button
                section {
                    KalTonalButton(stringResource(R.string.interval_add_exercise), { showAddExerciseDialog = true }, modifier = Modifier.fillMaxWidth(), icon = AppIcons.Add)
                }

                // Note about no recording
                section {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text(
                            text = stringResource(R.string.interval_no_record_note),
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Delete program button (only for existing programs)
                if (programId != null) {
                    section {
                        Spacer(modifier = Modifier.height(16.dp))
                        KalDestructiveButton(
                            label = stringResource(R.string.interval_delete_program),
                            onClick = { showDeleteConfirmDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            icon = AppIcons.Delete,
                        )
                    }
                }
            }
        }
    }

    // Add Exercise Dialog (batch selection with checkboxes)
    if (showAddExerciseDialog) {
        ExercisePicker(
            viewModel = viewModel,
            exercises = exercises,
            alreadyAdded = programExercises.map { it.exerciseId }.toSet(),
            title = stringResource(R.string.interval_add_exercise),
            onDismiss = { showAddExerciseDialog = false },
            onAdd = { selectedExercisesList ->
                val newEntries = selectedExercisesList.mapIndexed { index, exercise ->
                    IntervalProgramExercise(
                        id = System.currentTimeMillis() + index,
                        programId = programId ?: 0L,
                        exerciseId = exercise.id,
                        sortOrder = programExercises.size + index
                    )
                }
                programExercises = programExercises + newEntries
                showAddExerciseDialog = false
                coroutineScope.launch {
                    lazyListState.animateScrollToItem(lazyListState.layoutInfo.totalItemsCount - 1)
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.interval_delete_program),
            message = stringResource(R.string.interval_delete_program_warning, name),
            onConfirm = {
                programId?.let { viewModel.deleteIntervalProgram(it) }
                showDeleteConfirmDialog = false
                onNavigateBack()
            },
            onDismiss = { showDeleteConfirmDialog = false },
        )
    }

    if (showDiscardConfirmDialog) {
        DiscardDialog(
            onDiscard = {
                showDiscardConfirmDialog = false
                (afterDiscard ?: onNavigateBack)()
            },
            onKeepEditing = { showDiscardConfirmDialog = false },
        )
    }
}

private val IntervalProgramExercise.rowKey get() = "ex_$id"

private fun List<IntervalProgramExercise>.inOrder() = mapIndexed { index, exercise -> exercise.copy(sortOrder = index) }

/** The row dragged from [from] to the place of [to], both by list key: anything else in the list, such as a heading, moves nothing. */
internal fun List<IntervalProgramExercise>.moved(from: Any, to: Any): List<IntervalProgramExercise> {
    val fromIndex = indexOfFirst { it.rowKey == from }
    val toIndex = indexOfFirst { it.rowKey == to }
    if (fromIndex < 0 || toIndex < 0) return this
    return toMutableList().apply { add(toIndex, removeAt(fromIndex)) }.inOrder()
}

/** One number of the timer, at most what a shared interval program may hold. */
@Composable
private fun TimerSettingRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    suffix: String,
    step: Int = 5,
    min: Int = 0,
    max: Int = MAX_NUMERIC_VALUE,
) {
    val large = isLargeFontScale()
    val labelText: @Composable (Modifier) -> Unit = { modifier ->
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = modifier
        )
    }
    val stepper: @Composable (Modifier) -> Unit = { modifier ->
        NumberStepper(value = value, onValueChange = onValueChange, unit = suffix, modifier = modifier, step = step, min = min, max = max)
    }
    // At large text the label goes above the stepper, so neither is squeezed or clipped.
    if (large) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            labelText(Modifier.fillMaxWidth())
            stepper(Modifier)
        }
    } else {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            labelText(Modifier.weight(1f))
            // One width, so every row's controls sit in one column.
            stepper(Modifier.widthIn(max = 216.dp))
        }
    }
}

@Composable
private fun IntervalExerciseItem(
    index: Int,
    exercise: Exercise,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    onDelete: () -> Unit,
    dragHandle: @Composable () -> Modifier
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = rowShape(),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Drag handle
            Icon(
                AppIcons.DragHandle,
                contentDescription = stringResource(R.string.todo_drag_to_reorder),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .then(dragHandle())
            )

            // Number
            Text(
                text = "$index.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Exercise info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!exercise.description.isNullOrBlank()) {
                    Text(
                        text = exercise.description,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            KalIconButton(AppIcons.Close, stringResource(R.string.delete), onDelete)
        }
    }
}

/** One round as coloured segments: ember for work, glacier for rest, each as wide as its time. */
@Composable
internal fun IntervalTimeline(work: Int, rest: Int, rounds: Int, roundRest: Int, exercises: Int) {
    val colors = LocalKalColors.current
    // shortcut: past 12 exercises or 20 rounds the pieces are too thin to read, so the picture stops there.
    val steps = IntervalWorkoutPlan.build(work, rest, rounds.coerceAtMost(20), roundRest, exercises.coerceAtMost(12)).drop(1)
    val lengths = steps.map { (it.kind as StepKind.Countdown).durationMillis }
    val total = lengths.sum()
    val description = pluralStringResource(R.plurals.exercise_count, exercises, exercises) + " · " + stringResource(R.string.interval_summary_format, work, rest, pluralStringResource(R.plurals.loop_round_count, rounds, rounds))
    androidx.compose.foundation.Canvas(
        Modifier.fillMaxWidth().height(14.dp).semantics { contentDescription = description }
    ) {
        val gap = 2.dp.toPx()
        // Time runs the way the language is read.
        val mirror = if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
        scale(mirror, 1f) {
            var x = 0f
            steps.zip(lengths).forEach { (step, millis) ->
                val w = size.width * millis / total
                val color = if (step.id.startsWith("work")) colors.workNumeral else colors.restNumeral
                drawRoundRect(color, androidx.compose.ui.geometry.Offset(x, 0f), androidx.compose.ui.geometry.Size((w - gap).coerceAtLeast(1f), size.height), androidx.compose.ui.geometry.CornerRadius(7.dp.toPx()))
                x += w
            }
        }
    }
}
