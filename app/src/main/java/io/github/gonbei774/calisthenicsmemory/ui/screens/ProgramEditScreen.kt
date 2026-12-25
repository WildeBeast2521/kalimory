package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.components.common.showUndo
import io.github.gonbei774.calisthenicsmemory.ui.components.common.jsonSaver
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DiscardDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.design.component.section
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentRow
import io.github.gonbei774.calisthenicsmemory.ui.navigation.GuardLeaving
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestructiveButton


import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.defaultPlan
import io.github.gonbei774.calisthenicsmemory.data.catalogue.recommendedRestSeconds
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingsCard
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExercisePicker
import io.github.gonbei774.calisthenicsmemory.ui.design.component.TopBarAction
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape
import io.github.gonbei774.calisthenicsmemory.data.nextProgramSortOrder
import io.github.gonbei774.calisthenicsmemory.data.replacedBy
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.first
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ExerciseSettingsDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.program.LoopBlock
import io.github.gonbei774.calisthenicsmemory.ui.components.program.LoopSettingsDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExerciseItem
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramListItem
import io.github.gonbei774.calisthenicsmemory.viewmodel.ProgramDraft
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar

@Composable
fun ProgramEditScreen(
    viewModel: TrainingViewModel,
    programId: Long?,  // null = new program
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit,
    // Asked for from the exercise's own page: added as the program opens, and kept only if saved.
    addExerciseId: Long? = null,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val exercises by viewModel.exercises.collectAsState()
    val workoutPreferences = remember { WorkoutPreferences(context) }
    val lazyListState = rememberLazyListState()

    // Load existing program if editing
    var program by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<Program?>(null) }
    var programExercises by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<List<ProgramExercise>>(emptyList()) }
    var programLoops by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<List<ProgramLoop>>(emptyList()) }
    var isLoading by rememberSaveable { mutableStateOf(programId != null) }
    // The program is read once; a screen Android recreates keeps the draft instead.
    var opened by rememberSaveable { mutableStateOf(false) }

    // Form state
    var name by rememberSaveable { mutableStateOf("") }

    // Loop expanded states (for collapse/expand)
    var expandedLoopIds by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<Set<Long>>(emptySet()) }

    // Dialog states
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showExerciseSettingsDialog by remember { mutableStateOf<ProgramExercise?>(null) }
    var showReplacePicker by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }
    var showLoopSettingsDialog by remember { mutableStateOf<ProgramLoop?>(null) }
    var showAddLoopDialog by remember { mutableStateOf(false) }
    var showAddSupersetPicker by remember { mutableStateOf(false) }
    var showAddExerciseToLoopDialog by remember { mutableStateOf<ProgramLoop?>(null) }

    // Track original values for existing programs (to detect changes)
    var originalName by rememberSaveable { mutableStateOf("") }
    var originalProgramExercises by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<List<ProgramExercise>>(emptyList()) }
    var originalProgramLoops by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<List<ProgramLoop>>(emptyList()) }

    suspend fun addExercises(picked: List<Exercise>) {
        val defaultInterval = if (workoutPreferences.isSetIntervalEnabled()) workoutPreferences.getSetInterval() else 0
        val baseSortOrder = nextProgramSortOrder(programExercises, programLoops)
        // One set, with the reps of the last session when the exercise has no target of its own.
        programExercises = programExercises + picked.mapIndexed { index, exercise ->
            val plan = defaultPlan(exercise.targetSets, exercise.targetValue, viewModel.getLatestSession(exercise.id))
            ProgramExercise(
                id = System.currentTimeMillis() + index, // Temporary ID for new items
                programId = programId ?: 0L,
                exerciseId = exercise.id,
                sortOrder = baseSortOrder + index,
                sets = plan.sets,
                targetValue = plan.value ?: 0,
                intervalSeconds = exercise.restInterval ?: exercise.recommendedRestSeconds() ?: defaultInterval
            )
        }
    }

    // Load existing program data
    LaunchedEffect(programId) {
        if (opened) return@LaunchedEffect
        if (programId != null) {
            program = viewModel.getProgramById(programId)
            program?.let {
                name = it.name
                originalName = it.name
            }
            val loadedExercises = viewModel.getProgramExercisesSync(programId)
            programExercises = loadedExercises
            originalProgramExercises = loadedExercises

            // Load loops
            val loadedLoops = viewModel.getProgramLoopsSync(programId)
            programLoops = loadedLoops
            originalProgramLoops = loadedLoops
            // Expand all loops by default
            expandedLoopIds = loadedLoops.map { it.id }.toSet()

            isLoading = false
        }
        if (addExerciseId != null && programExercises.none { it.exerciseId == addExerciseId }) {
            addExercises(listOf(viewModel.exercises.mapNotNull { all -> all.find { it.id == addExerciseId } }.first()))
        }
        opened = true
    }

    // Check if there are unsaved changes
    val hasUnsavedChanges = if (programId == null) {
        // New program: any input counts as unsaved
        name.isNotBlank() || programExercises.isNotEmpty() || programLoops.isNotEmpty()
    } else {
        // Existing program: check if settings, exercises, or loops differ from original
        val settingsChanged = name != originalName
        val exercisesChanged = programExercises != originalProgramExercises
        val loopsChanged = programLoops != originalProgramLoops
        settingsChanged || exercisesChanged || loopsChanged
    }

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

    // Handle back button press
    fun handleBackPress() {
        if (hasUnsavedChanges) {
            afterDiscard = null
            showDiscardConfirmDialog = true
        } else {
            onNavigateBack()
        }
    }

    // BackHandler for system back button
    BackHandler {
        handleBackPress()
    }

    // Exercise map for display
    val exerciseMap = remember(exercises) {
        exercises.associateBy { it.id }
    }

    // Build combined list of standalone exercises and loops
    val programListItems = remember(programExercises, programLoops) {
        val standaloneExercises = programExercises.filter { it.loopId == null }
            .map { ProgramListItem.ExerciseItem(it) }
        val loops = programLoops.map { ProgramListItem.LoopItem(it) }
        (standaloneExercises + loops).sortedBy { it.sortOrder }
    }

    // One save at a time: a second tap while saving would apply the same changes twice.
    var saving by remember { mutableStateOf(false) }
    fun saveProgram() {
        if (saving) return
        saving = true
        coroutineScope.launch {
            val draft = ProgramDraft(
                program = program,
                name = name,
                originalLoops = originalProgramLoops,
                loops = programLoops,
                originalExercises = originalProgramExercises,
                exercises = programExercises,
            )
            if (viewModel.saveProgramDraft(programId, draft)) onSaved() else saving = false
        }
    }

    val snackbar = remember { SnackbarHostState() }
    val removedText = stringResource(R.string.item_removed)
    val undoText = stringResource(R.string.undo)
    // Takes an exercise, or a loop with all of its exercises, out of the draft and offers it back.
    fun removeWithUndo(gone: List<ProgramExercise>, loop: ProgramLoop? = null) {
        val ids = gone.map { it.id }.toSet()
        if (programExercises.none { it.id in ids } && loop !in programLoops) return
        programExercises = programExercises.filter { it.id !in ids }
        programLoops = programLoops.filter { it.id != loop?.id }
        coroutineScope.launch {
            if (snackbar.showUndo(removedText, undoText)) {
                programExercises = programExercises + gone
                if (loop != null) programLoops = programLoops + loop
            }
        }
    }

    val hasIncompleteExercises = programExercises.any { it.sets == 0 }
    val isValid = name.isNotBlank() && programExercises.isNotEmpty() && !hasIncompleteExercises

    Scaffold(
        snackbarHost = { KalSnackbarHost(snackbar) },
        topBar = {
            KalTopBar(title = stringResource(if (programId == null) R.string.new_program else R.string.edit_program), onBack = { handleBackPress() }) {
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
            // Number of header items before the exercise list (Program Name + Exercises Section)
            val headerItemCount = 2

            val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
                val fromIndex = from.index - headerItemCount
                val toIndex = to.index - headerItemCount
                if (fromIndex >= 0 && toIndex >= 0 && fromIndex < programListItems.size && toIndex < programListItems.size) {
                    // Reorder the combined list
                    val reorderedItems = programListItems.toMutableList()
                    val item = reorderedItems.removeAt(fromIndex)
                    reorderedItems.add(toIndex, item)

                    // Update sortOrder for all items based on new positions
                    val updatedExercises = mutableListOf<ProgramExercise>()
                    val updatedLoops = mutableListOf<ProgramLoop>()

                    reorderedItems.forEachIndexed { index, listItem ->
                        when (listItem) {
                            is ProgramListItem.ExerciseItem -> {
                                updatedExercises.add(listItem.programExercise.copy(sortOrder = index))
                            }
                            is ProgramListItem.LoopItem -> {
                                updatedLoops.add(listItem.loop.copy(sortOrder = index))
                            }
                        }
                    }

                    // Keep loop exercises unchanged, update standalone exercises
                    val loopExercises = programExercises.filter { it.loopId != null }
                    programExercises = updatedExercises + loopExercises
                    programLoops = updatedLoops
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (hasIncompleteExercises) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.error
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onError,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.program_validation_missing_sets),
                                color = MaterialTheme.colorScheme.onError,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(SegmentGap)
                ) {
                    // Program Name
                    section {
                        SettingsCard {
OutlinedTextField(
                            value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.program_name)) },
                        placeholder = { Text(stringResource(R.string.program_name_hint)) },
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

                // Exercises Section
                section {
                    Column {
                        Text(
                            text = stringResource(R.string.program_exercises),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (programListItems.isNotEmpty()) {
                            val estimatedMinutes = remember(programExercises, programLoops, exerciseMap) {
                                val countdownSeconds = ProgramTimeEstimator.startCountdownSeconds(workoutPreferences)
                                val seconds = ProgramTimeEstimator.estimateSeconds(programExercises, programLoops, exerciseMap, countdownSeconds)
                                ProgramTimeEstimator.formatMinutes(seconds)
                            }
                            Text(
                                text = stringResource(R.string.program_estimated_time, estimatedMinutes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                // Combined list with exercises and loops
                if (programListItems.isEmpty()) {
                    section {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Text(
                                text = stringResource(R.string.program_exercises_required),
                                modifier = Modifier.padding(16.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    items(
                        count = programListItems.size,
                        key = { index ->
                            when (val item = programListItems[index]) {
                                is ProgramListItem.ExerciseItem -> "ex_${item.programExercise.id}"
                                is ProgramListItem.LoopItem -> "loop_${item.loop.id}"
                            }
                        }
                    ) { index ->
                        when (val item = programListItems[index]) {
                            is ProgramListItem.ExerciseItem -> {
                                val pe = item.programExercise
                                val exercise = exerciseMap[pe.exerciseId]
                                if (exercise != null) {
                                    ReorderableItem(reorderableLazyListState, key = "ex_${pe.id}") { isDragging ->
                                        val elevation by animateDpAsState(
                                            targetValue = if (isDragging) 4.dp else 0.dp,
                                            label = "elevation"
                                        )
                                        SegmentRow(index, programListItems.size) {
                                        ProgramExerciseItem(
                                            programExercise = pe,
                                            exercise = exercise,
                                            isDragging = isDragging,
                                            elevation = elevation,
                                            onEdit = { showExerciseSettingsDialog = pe },
                                            onDelete = { removeWithUndo(listOf(pe)) },
                                            dragHandle = { Modifier.longPressDraggableHandle() }
                                        )
                                        }
                                    }
                                }
                            }
                            is ProgramListItem.LoopItem -> {
                                val loop = item.loop
                                // Get exercises for this loop
                                val loopExercises = programExercises
                                    .filter { it.loopId == loop.id }
                                    .sortedBy { it.sortOrder }
                                    .mapNotNull { pe ->
                                        exerciseMap[pe.exerciseId]?.let { ex -> pe to ex }
                                    }

                                ReorderableItem(reorderableLazyListState, key = "loop_${loop.id}") { isDragging ->
                                    val elevation by animateDpAsState(
                                        targetValue = if (isDragging) 4.dp else 0.dp,
                                        label = "elevation"
                                    )
                                    SegmentRow(index, programListItems.size) {
                                    LoopBlock(
                                        loop = loop,
                                        exercises = loopExercises,
                                        isExpanded = loop.id in expandedLoopIds,
                                        isDragging = isDragging,
                                        elevation = elevation,
                                        onExpandToggle = {
                                            expandedLoopIds = if (loop.id in expandedLoopIds) {
                                                expandedLoopIds - loop.id
                                            } else {
                                                expandedLoopIds + loop.id
                                            }
                                        },
                                        onEdit = { showLoopSettingsDialog = loop },
                                        onDelete = { removeWithUndo(programExercises.filter { it.loopId == loop.id }, loop) },
                                        onAddExercise = { showAddExerciseToLoopDialog = loop },
                                        onExerciseEdit = { pe -> showExerciseSettingsDialog = pe },
                                        onExerciseDelete = { pe -> removeWithUndo(listOf(pe)) },
                                        onLoopExercisesReordered = { reorderedExercises ->
                                            // Update loop exercises with new order
                                            val otherExercises = programExercises.filter { it.loopId != loop.id }
                                            programExercises = otherExercises + reorderedExercises
                                        },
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
                    KalTonalButton(stringResource(R.string.add_exercise_to_program), { showAddExerciseDialog = true }, modifier = Modifier.fillMaxWidth(), icon = AppIcons.Add)
                }

                // Add loop button
                section {
                    KalTonalButton(stringResource(R.string.add_loop), { showAddLoopDialog = true }, modifier = Modifier.fillMaxWidth(), icon = AppIcons.Repeat)
                }

                // Add superset button
                section {
                    KalTonalButton(stringResource(R.string.add_superset), { showAddSupersetPicker = true }, modifier = Modifier.fillMaxWidth(), icon = AppIcons.Invert)
                }

                // Delete program button (only for existing programs)
                if (programId != null) {
                    section {
                        Spacer(modifier = Modifier.height(16.dp))
                        KalDestructiveButton(
                            label = stringResource(R.string.delete_program),
                            onClick = { showDeleteConfirmDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            icon = AppIcons.Delete,
                        )
                    }
                }
                }
            }
        }
    }

    // Add Exercise Dialog
    if (showAddExerciseDialog) {
        ExercisePicker(
            viewModel = viewModel,
            exercises = exercises,
            alreadyAdded = programExercises.map { it.exerciseId }.toSet(),
            title = stringResource(R.string.add_exercise_to_program),
            onDismiss = { showAddExerciseDialog = false },
            onAdd = { selectedExercisesList ->
                showAddExerciseDialog = false
                coroutineScope.launch {
                    addExercises(selectedExercisesList)
                    // Scroll to the bottom after adding.
                    lazyListState.animateScrollToItem(lazyListState.layoutInfo.totalItemsCount - 1)
                }
            }
        )
    }

    // Exercise Settings Dialog
    showExerciseSettingsDialog?.let { pe ->
        val exercise = exerciseMap[pe.exerciseId]
        if (exercise != null) {
            ExerciseSettingsDialog(
                programExercise = pe,
                exercise = exercise,
                availableLoops = programLoops,
                onDismiss = { showExerciseSettingsDialog = null },
                onReplace = { showReplacePicker = true },
                onDelete = {
                    removeWithUndo(programExercises.filter { it.id == pe.id })
                    showExerciseSettingsDialog = null
                },
                onSave = { updatedPe ->
                    val finalPe = when {
                        // Moving into a loop (or to a different loop): append to that loop
                        updatedPe.loopId != null && updatedPe.loopId != pe.loopId -> {
                            val loopExerciseCount = programExercises.count {
                                it.loopId == updatedPe.loopId && it.id != updatedPe.id
                            }
                            updatedPe.copy(sortOrder = loopExerciseCount)
                        }
                        // Moving out of a loop: append to the end of the standalone list
                        // (standalone exercises and loops share the same sortOrder space)
                        updatedPe.loopId == null && pe.loopId != null -> {
                            val maxStandaloneOrder = (
                                programExercises
                                    .filter { it.loopId == null && it.id != updatedPe.id }
                                    .map { it.sortOrder } +
                                    programLoops.map { it.sortOrder }
                                ).maxOrNull() ?: -1
                            updatedPe.copy(sortOrder = maxStandaloneOrder + 1)
                        }
                        else -> updatedPe
                    }
                    programExercises = programExercises.map {
                        if (it.id == finalPe.id) finalPe else it
                    }
                    showExerciseSettingsDialog = null
                }
            )
            // Over the sheet, which then shows the replacement; nothing changes until the sheet is saved.
            if (showReplacePicker) {
                ExercisePicker(
                    viewModel = viewModel,
                    exercises = exercises,
                    alreadyAdded = programExercises.filter { it.id != pe.id }.map { it.exerciseId }.toSet() + pe.exerciseId,
                    title = stringResource(R.string.replace_exercise),
                    exactly = 1,
                    confirmLabel = stringResource(R.string.replace_exercise),
                    onDismiss = { showReplacePicker = false },
                    onAdd = { picked ->
                        coroutineScope.launch {
                            val replacement = picked.single()
                            // From the step as the program holds it, so choosing twice is the same as choosing once.
                            val step = programExercises.first { it.id == pe.id }
                            showExerciseSettingsDialog = step.replacedBy(exerciseMap.getValue(step.exerciseId), replacement, viewModel.getLatestSession(replacement.id))
                            showReplacePicker = false
                        }
                    }
                )
            }
        }
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_program),
            message = stringResource(R.string.delete_program_warning, name),
            onConfirm = {
                programId?.let { viewModel.deleteProgram(it) }
                showDeleteConfirmDialog = false
                onNavigateBack()
            },
            onDismiss = { showDeleteConfirmDialog = false },
        )
    }

    // Add Loop Dialog
    if (showAddLoopDialog) {
        LoopSettingsDialog(
            loop = null,
            onDismiss = { showAddLoopDialog = false },
            onSave = { rounds, restBetweenRounds ->
                val newLoop = ProgramLoop(
                    id = System.currentTimeMillis(), // Temporary ID
                    programId = programId ?: 0L,
                    sortOrder = nextProgramSortOrder(programExercises, programLoops),
                    rounds = rounds,
                    restBetweenRounds = restBetweenRounds
                )
                programLoops = programLoops + newLoop
                expandedLoopIds = expandedLoopIds + newLoop.id
                showAddLoopDialog = false
            }
        )
    }

    // Add Superset: the picked exercises become one loop, one set each, so a round is a set of the superset.
    if (showAddSupersetPicker) {
        ExercisePicker(
            viewModel = viewModel,
            exercises = exercises,
            alreadyAdded = programExercises.map { it.exerciseId }.toSet(),
            title = stringResource(R.string.superset_pick_title),
            exactly = 2,
            onDismiss = { showAddSupersetPicker = false },
            onAdd = { picked ->
                showAddSupersetPicker = false
                coroutineScope.launch {
                    val plans = picked.map { it to defaultPlan(it.targetSets, it.targetValue, viewModel.getLatestSession(it.id)) }
                    val rests = picked.map { it.restInterval ?: it.recommendedRestSeconds() ?: 0 }
                    val loopId = System.currentTimeMillis()
                    val newLoop = ProgramLoop(
                        id = loopId, // Temporary ID
                        programId = programId ?: 0L,
                        sortOrder = nextProgramSortOrder(programExercises, programLoops),
                        rounds = plans.maxOf { it.second.sets }.takeIf { it > 1 } ?: 3,
                        restBetweenRounds = rests.max().takeIf { it > 0 } ?: 60,
                    )
                    // Interval 0 runs the second exercise straight after the first; the rest follows the pair.
                    val members = plans.mapIndexed { index, (exercise, plan) ->
                        ProgramExercise(
                            id = loopId + 1 + index,
                            programId = programId ?: 0L,
                            exerciseId = exercise.id,
                            sortOrder = index,
                            sets = 1,
                            targetValue = plan.value ?: 0,
                            intervalSeconds = 0,
                            loopId = loopId,
                        )
                    }
                    programLoops = programLoops + newLoop
                    programExercises = programExercises + members
                    expandedLoopIds = expandedLoopIds + loopId
                }
            }
        )
    }

    // Edit Loop Settings Dialog
    showLoopSettingsDialog?.let { loop ->
        LoopSettingsDialog(
            superset = isSupersetShape(programExercises.filter { it.loopId == loop.id }.map { it.sets }),
            loop = loop,
            onDismiss = { showLoopSettingsDialog = null },
            onSave = { rounds, restBetweenRounds ->
                programLoops = programLoops.map {
                    if (it.id == loop.id) it.copy(rounds = rounds, restBetweenRounds = restBetweenRounds)
                    else it
                }
                showLoopSettingsDialog = null
            },
            onDelete = {
                removeWithUndo(programExercises.filter { it.loopId == loop.id }, loop)
                showLoopSettingsDialog = null
            }
        )
    }

    // Discard Changes Confirmation Dialog
    if (showDiscardConfirmDialog) {
        DiscardDialog(
            onDiscard = {
                showDiscardConfirmDialog = false
                (afterDiscard ?: onNavigateBack)()
            },
            onKeepEditing = { showDiscardConfirmDialog = false },
        )
    }

    // Add Exercise to Loop Dialog
    showAddExerciseToLoopDialog?.let { targetLoop ->
        ExercisePicker(
            viewModel = viewModel,
            exercises = exercises,
            alreadyAdded = programExercises.map { it.exerciseId }.toSet(),
            title = stringResource(R.string.add_exercise_to_program),
            onDismiss = { showAddExerciseToLoopDialog = null },
            onAdd = { selectedExercisesList ->
                val defaultInterval = if (workoutPreferences.isSetIntervalEnabled())
                    workoutPreferences.getSetInterval() else 0
                val inLoop = programExercises.filter { it.loopId == targetLoop.id }
                val baseSortOrder = inLoop.size
                // One exercise at one set plus one more makes a superset, so the new one joins it as a single set.
                val completesSuperset = isSupersetShape(inLoop.map { it.sets } + 1)
                showAddExerciseToLoopDialog = null
                coroutineScope.launch {
                    val newPes = selectedExercisesList.mapIndexed { index, exercise ->
                        val plan = defaultPlan(exercise.targetSets, exercise.targetValue, viewModel.getLatestSession(exercise.id))
                        ProgramExercise(
                            id = System.currentTimeMillis() + index,
                            programId = programId ?: 0L,
                            exerciseId = exercise.id,
                            sortOrder = baseSortOrder + index,
                            sets = if (completesSuperset && selectedExercisesList.size == 1) 1 else plan.sets,
                            targetValue = plan.value ?: 0,
                            intervalSeconds = if (completesSuperset && selectedExercisesList.size == 1) 0 else exercise.restInterval ?: exercise.recommendedRestSeconds() ?: defaultInterval,
                            loopId = targetLoop.id
                        )
                    }
                    programExercises = programExercises + newPes
                }
            }
        )
    }
}