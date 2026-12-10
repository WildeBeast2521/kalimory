package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DestructiveButton
import io.github.gonbei774.calisthenicsmemory.data.defaultPlan
import io.github.gonbei774.calisthenicsmemory.data.catalogue.recommendedRestSeconds
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingsCard
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExercisePicker
import io.github.gonbei774.calisthenicsmemory.ui.components.common.TopBarAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
import androidx.compose.material3.LoadingIndicator
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape
import io.github.gonbei774.calisthenicsmemory.data.nextProgramSortOrder
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ExerciseSettingsDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.program.LoopBlock
import io.github.gonbei774.calisthenicsmemory.ui.components.program.LoopSettingsDialog
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExerciseItem
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramListItem
import io.github.gonbei774.calisthenicsmemory.viewmodel.ProgramDraft

@Composable
fun ProgramEditScreen(
    viewModel: TrainingViewModel,
    programId: Long?,  // null = new program
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val exercises by viewModel.exercises.collectAsState()
    val workoutPreferences = remember { WorkoutPreferences(context) }
    val lazyListState = rememberLazyListState()

    // Load existing program if editing
    var program by remember { mutableStateOf<Program?>(null) }
    var programExercises by remember { mutableStateOf<List<ProgramExercise>>(emptyList()) }
    var programLoops by remember { mutableStateOf<List<ProgramLoop>>(emptyList()) }
    var isLoading by remember { mutableStateOf(programId != null) }

    // Form state
    var name by remember { mutableStateOf("") }

    // Loop expanded states (for collapse/expand)
    var expandedLoopIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    // Dialog states
    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showExerciseSettingsDialog by remember { mutableStateOf<ProgramExercise?>(null) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showDiscardConfirmDialog by remember { mutableStateOf(false) }
    var showLoopSettingsDialog by remember { mutableStateOf<ProgramLoop?>(null) }
    var showAddLoopDialog by remember { mutableStateOf(false) }
    var showAddSupersetPicker by remember { mutableStateOf(false) }
    var showDeleteLoopConfirmDialog by remember { mutableStateOf<ProgramLoop?>(null) }
    var showAddExerciseToLoopDialog by remember { mutableStateOf<ProgramLoop?>(null) }

    // Track original values for existing programs (to detect changes)
    var originalName by remember { mutableStateOf("") }
    var originalProgramExercises by remember { mutableStateOf<List<ProgramExercise>>(emptyList()) }
    var originalProgramLoops by remember { mutableStateOf<List<ProgramLoop>>(emptyList()) }

    // Load existing program data
    LaunchedEffect(programId) {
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

    // Handle back button press
    fun handleBackPress() {
        if (hasUnsavedChanges) {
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

    val hasIncompleteExercises = programExercises.any { it.sets == 0 }
    val isValid = name.isNotBlank() && programExercises.isNotEmpty() && !hasIncompleteExercises

    Scaffold(
        topBar = {
            CalmTopBar(
                title = stringResource(if (programId == null) R.string.new_program else R.string.edit_program),
                onBack = { handleBackPress() },
                scrollBehavior = null,
                compact = true,
            ) {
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Program Name
                    item {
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
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        singleLine = true
                    )
}
                }

                // Exercises Section
                item {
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
                    item {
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
                                        ProgramExerciseItem(
                                            programExercise = pe,
                                            exercise = exercise,
                                            isDragging = isDragging,
                                            elevation = elevation,
                                            onEdit = { showExerciseSettingsDialog = pe },
                                            onDelete = {
                                                programExercises = programExercises.filter { it != pe }
                                            },
                                            dragHandle = { Modifier.longPressDraggableHandle() }
                                        )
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
                                        onDelete = {
                                            // Delete loop and its exercises
                                            programExercises = programExercises.filter { it.loopId != loop.id }
                                            programLoops = programLoops.filter { it.id != loop.id }
                                        },
                                        onAddExercise = { showAddExerciseToLoopDialog = loop },
                                        onExerciseEdit = { pe -> showExerciseSettingsDialog = pe },
                                        onExerciseDelete = { pe ->
                                            programExercises = programExercises.filter { it != pe }
                                        },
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

                // Add exercise button
                item {
                    FilledTonalButton(
                        onClick = { showAddExerciseDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            AppIcons.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.add_exercise_to_program))
                    }
                }

                // Add loop button
                item {
                    FilledTonalButton(
                        onClick = { showAddLoopDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(AppIcons.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.add_loop))
                    }
                }

                // Add superset button
                item {
                    FilledTonalButton(
                        onClick = { showAddSupersetPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(AppIcons.Invert, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(Spacing.s))
                        Text(stringResource(R.string.add_superset))
                    }
                }

                // Delete program button (only for existing programs)
                if (programId != null) {
                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                        DestructiveButton(
                            text = stringResource(R.string.delete_program),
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
                val defaultInterval = if (workoutPreferences.isSetIntervalEnabled())
                    workoutPreferences.getSetInterval() else 0
                val baseSortOrder = nextProgramSortOrder(programExercises, programLoops)
                showAddExerciseDialog = false
                coroutineScope.launch {
                    // One set, with the reps of the last session when the exercise has no target of its own.
                    val newPes = selectedExercisesList.mapIndexed { index, exercise ->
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
                    programExercises = programExercises + newPes
                    // 追加後に最下部へスクロール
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
                // Delete loop and its exercises
                programExercises = programExercises.filter { it.loopId != loop.id }
                programLoops = programLoops.filter { it.id != loop.id }
                showLoopSettingsDialog = null
            }
        )
    }

    // Discard Changes Confirmation Dialog
    if (showDiscardConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirmDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.discard_changes_title),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.discard_changes_message),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirmDialog = false
                        onNavigateBack()
                    }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) {
                    Text(stringResource(R.string.discard))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDiscardConfirmDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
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