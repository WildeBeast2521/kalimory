@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.material3.Icon
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DestructiveButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppSheet
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConnectedChoices
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DialogSystemBars
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Notice
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import io.github.gonbei774.calisthenicsmemory.ui.components.common.showUndo
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import io.github.gonbei774.calisthenicsmemory.ui.components.common.TopBarAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowMenu
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseCheckRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseBadges
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EmptyState
import io.github.gonbei774.calisthenicsmemory.ui.components.common.InfoActionRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.GroupBadge
import android.annotation.SuppressLint
import io.github.gonbei774.calisthenicsmemory.ui.components.targetText
import io.github.gonbei774.calisthenicsmemory.ui.components.common.StartButton
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.intervalSummary
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwipeToDeleteBackground
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppFab
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.TodoItem
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LabelledNumberStepper
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import androidx.compose.ui.text.style.TextDecoration
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import sh.calvin.reorderable.ReorderableColumn
import io.github.gonbei774.calisthenicsmemory.util.rememberToday

@Composable
fun ToDoScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToRecord: (Long) -> Unit,
    onNavigateToWorkout: (Long) -> Unit,
    onNavigateToProgramPreview: (Long) -> Unit,
    onNavigateToIntervalPreview: (Long) -> Unit
) {
    val allTodoTasks by viewModel.todoTasks.collectAsState()
    val todoTasks = allTodoTasks
    val todoItems by viewModel.todoItems.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val taskDeletedText = stringResource(R.string.todo_deleted)
    val undoText = stringResource(R.string.undo)
    // A swipe can report twice; a second report must not delete again or replace the snackbar that offers Undo.
    val justDeleted = remember { mutableSetOf<Long>() }
    val deleteTasks: (List<TodoTask>) -> Unit = delete@{ tasks ->
        val fresh = tasks.filter { it.id !in justDeleted }
        if (fresh.isEmpty()) return@delete
        justDeleted.addAll(fresh.map { it.id })
        // Gone from the database at once: waiting for the snackbar to end lost the delete when the screen was left meanwhile.
        viewModel.deleteTodoTasks(fresh.map { it.id })
        scope.launch {
            if (snackbar.showUndo(taskDeletedText, undoText)) viewModel.restoreTodoTasks(fresh)
            justDeleted.removeAll(fresh.map { it.id }.toSet())
        }
    }
    val deleteTask: (TodoTask) -> Unit = { deleteTasks(listOf(it)) }
    val exercises by viewModel.exercises.collectAsState()
    val groups by viewModel.groups.collectAsState()
    val programs by viewModel.programs.collectAsState()
    val intervalPrograms by viewModel.intervalPrograms.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var repeatDialogTask by remember { mutableStateOf<TodoTask?>(null) }
    // Selecting several To Dos to set their days or delete them together.
    var selecting by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(setOf<Long>()) }
    var repeatForPicked by remember { mutableStateOf(false) }

    // Map IDs to objects for display
    val exerciseMap = remember(exercises) {
        exercises.associateBy { it.id }
    }
    val groupMap = remember(groups) {
        groups.associateBy { it.id }
    }
    val programMap = remember(programs) {
        programs.associateBy { it.id }
    }
    val intervalProgramMap = remember(intervalPrograms) {
        intervalPrograms.associateBy { it.id }
    }

    // グループごとの所属種目
    val groupExercisesMap = remember(groups, exercises) {
        groups.associate { group ->
            group.id to exercises.filter { it.group == group.name }.sortedBy { it.displayOrder }
        }
    }

    // グループ内種目の今日の記録状態
    val todayStr = rememberToday().toString()
    val groupExerciseCompletions = remember { mutableStateMapOf<Long, Set<Long>>() }
    LaunchedEffect(todoTasks, exercises, groups, todayStr) {
        val groupTodoTasks = todoTasks.filter { it.type == TodoTask.TYPE_GROUP }
        groupTodoTasks.forEach { task ->
            val group = groupMap[task.referenceId] ?: return@forEach
            val groupExercises = exercises.filter { it.group == group.name }
            val completedIds = groupExercises.filter { ex ->
                viewModel.hasRecordOnDate(ex.id, todayStr)
            }.map { it.id }.toSet()
            groupExerciseCompletions[task.referenceId] = completedIds
        }
    }

    // Load exercise counts for interval programs
    val intervalExerciseCounts = remember { mutableStateMapOf<Long, Int>() }
    LaunchedEffect(intervalPrograms) {
        intervalPrograms.forEach { program ->
            if (program.id !in intervalExerciseCounts) {
                val exs = viewModel.getIntervalProgramExercisesSync(program.id)
                intervalExerciseCounts[program.id] = exs.size
            }
        }
    }

    // Pre-compute estimated seconds per program (for ProgramTaskCard display).
    val programEstimatedSeconds = remember { mutableStateMapOf<Long, Int>() }
    val estimateContext = androidx.compose.ui.platform.LocalContext.current
    val history by viewModel.history.collectAsState()
    LaunchedEffect(programs, exerciseMap, history) {
        val preferences = io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences(estimateContext)
        val countdown = ProgramTimeEstimator.startCountdownSeconds(preferences)
        val prefill = preferences.isPrefillPreviousRecordEnabled()
        programs.forEach { program ->
            val pes = viewModel.getProgramExercisesSync(program.id)
            val loops = viewModel.getProgramLoopsSync(program.id)
            // The same sets and values the program's start screen will open with.
            programEstimatedSeconds[program.id] = ProgramTimeEstimator.estimateNextRunSeconds(
                pes, loops, exerciseMap, countdown, prefill, viewModel::getLatestSession,
            )
        }
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = {
            CalmTopBar(title = stringResource(R.string.todo_title), onBack = onNavigateBack, scrollBehavior = topBarScroll)
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            if (!selecting) AppFab(onClick = { showAddDialog = true }, contentDescription = stringResource(R.string.add))
        }
    ) { paddingValues ->
        // Split tasks into active and inactive
        val today = rememberToday()

        val activeTasks = remember(todoTasks, today) { todoTasks.filter { it.isDueOn(today) } }
        val inactiveTasks = remember(todoTasks, today) { todoTasks.filterNot { it.isDueOn(today) } }

        if (todoTasks.isEmpty()) {
            // Empty state
            EmptyState(
                text = stringResource(R.string.todo_empty),
                actionLabel = stringResource(R.string.todo_add_items),
                onAction = { showAddDialog = true },
                modifier = Modifier.padding(paddingValues),
            )
        } else if (selecting) {
            SelectTodos(
                tasks = todoTasks,
                nameOf = { task ->
                    when (task.type) {
                        TodoTask.TYPE_GROUP -> groupMap[task.referenceId]?.name
                        TodoTask.TYPE_PROGRAM -> programMap[task.referenceId]?.name
                        TodoTask.TYPE_INTERVAL -> intervalProgramMap[task.referenceId]?.name
                        else -> exerciseMap[task.referenceId]?.name
                    }
                },
                picked = picked,
                onToggle = { id -> picked = if (id in picked) picked - id else picked + id },
                onDone = { selecting = false; picked = emptySet() },
                onRepeat = { repeatForPicked = true },
                onDelete = {
                    deleteTasks(todoTasks.filter { it.id in picked })
                    picked = emptySet()
                    selecting = false
                },
                modifier = Modifier.padding(paddingValues),
            )
        } else {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(scrollState),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { selecting = true; picked = emptySet() },
                    modifier = Modifier.align(Alignment.End),
                ) { Text(stringResource(R.string.todo_select)) }
                // Active tasks with drag-and-drop reordering
                if (activeTasks.isNotEmpty()) {
                    ReorderableColumn(
                        list = activeTasks,
                        onSettle = { fromIndex, toIndex ->
                            val reorderedActive = activeTasks.toMutableList()
                            val item = reorderedActive.removeAt(fromIndex)
                            reorderedActive.add(toIndex, item)
                            val allIds = reorderedActive.map { it.id } + inactiveTasks.map { it.id }
                            viewModel.reorderTodoTasks(allIds)
                        },
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) { index, task, isDragging ->
                        key(task.id) {
                            ReorderableItem {
                                val elevation by animateDpAsState(
                                    targetValue = if (isDragging) 4.dp else 0.dp,
                                    label = "elevation"
                                )
                                val dismissState = rememberSwipeToDismissBoxState(
                                    confirmValueChange = { value ->
                                        if (value == SwipeToDismissBoxValue.EndToStart) {
                                            deleteTask(task)
                                        }
                                        false
                                    }
                                )
                                val dragHandleModifier = Modifier.longPressDraggableHandle()
                                SwipeToDismissBox(
                                    state = dismissState,
                                    backgroundContent = { SwipeToDeleteBackground(dismissState, MaterialTheme.shapes.large) },
                                    enableDismissFromStartToEnd = false,
                                    enableDismissFromEndToStart = true
                                ) {
                                    ActiveTaskContent(
                                        task = task,
                                        items = todoItems[task.id].orEmpty(),
                                        exerciseMap = exerciseMap,
                                        groupMap = groupMap,
                                        groupExercisesMap = groupExercisesMap,
                                        groupExerciseCompletions = groupExerciseCompletions,
                                        programMap = programMap,
                                        programEstimatedSeconds = programEstimatedSeconds,
                                        intervalProgramMap = intervalProgramMap,
                                        intervalExerciseCounts = intervalExerciseCounts,
                                        isDragging = isDragging,
                                        elevation = elevation,
                                        dragHandleModifier = dragHandleModifier,
                                        onNavigateToRecord = onNavigateToRecord,
                                        onNavigateToWorkout = onNavigateToWorkout,
                                        onNavigateToProgramPreview = onNavigateToProgramPreview,
                                        onNavigateToIntervalPreview = onNavigateToIntervalPreview,
                                        onLongClick = { repeatDialogTask = task },
                                        onDelete = { deleteTask(task) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Inactive tasks (grayed out, no start button)
                if (inactiveTasks.isNotEmpty()) {
                    if (activeTasks.isNotEmpty()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    inactiveTasks.forEach { task ->
                        key(task.id) {
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.EndToStart) {
                                        deleteTask(task)
                                    }
                                    false
                                }
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = { SwipeToDeleteBackground(dismissState, MaterialTheme.shapes.large) },
                                enableDismissFromStartToEnd = false,
                                enableDismissFromEndToStart = true
                            ) {
                                InactiveTaskContent(
                                    task = task,
                                    exerciseMap = exerciseMap,
                                    groupMap = groupMap,
                                    groupExercisesMap = groupExercisesMap,
                                    groupExerciseCompletions = groupExerciseCompletions,
                                    programMap = programMap,
                                    programEstimatedSeconds = programEstimatedSeconds,
                                    intervalProgramMap = intervalProgramMap,
                                    intervalExerciseCounts = intervalExerciseCounts,
                                    onLongClick = { repeatDialogTask = task },
                                        onDelete = { deleteTask(task) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    // Edit sheet: the item a To Do points at, and the days it repeats
    repeatDialogTask?.let { task ->
        val kind: Int
        val current: Pair<String, String?>?
        val choices: List<Pair<Long, String>>
        when (task.type) {
            TodoTask.TYPE_GROUP -> {
                kind = R.string.todo_tab_groups
                current = groupMap[task.referenceId]?.let { it.name to null }
                choices = groups.map { it.id to it.name }
            }
            TodoTask.TYPE_PROGRAM -> {
                kind = R.string.todo_tab_programs
                current = programMap[task.referenceId]?.let { it.name to null }
                choices = programs.map { it.id to it.name }
            }
            TodoTask.TYPE_INTERVAL -> {
                kind = R.string.todo_tab_intervals
                current = intervalProgramMap[task.referenceId]?.let { it.name to null }
                choices = intervalPrograms.map { it.id to it.name }
            }
            else -> {
                kind = R.string.todo_tab_exercises
                current = exerciseMap[task.referenceId]?.let { it.name to null }
                choices = exercises.map { it.id to it.name }
            }
        }
        EditTaskSheet(
            kindLabel = stringResource(kind),
            currentName = current?.first,
            currentRepeat = task.repeat,
            currentId = task.referenceId,
            choices = choices,
            onSave = { newId, newRepeat ->
                viewModel.updateTodoTask(task.id, newId, newRepeat)
                repeatDialogTask = null
            },
            onDismiss = { repeatDialogTask = null }
        )
    }

    if (repeatForPicked) {
        RepeatSheet(
            onSave = { repeat ->
                viewModel.updateTodoRepeatDays(picked, repeat)
                repeatForPicked = false
                picked = emptySet()
                selecting = false
            },
            onDismiss = { repeatForPicked = false }
        )
    }

    // Add items dialog (tabbed)
    if (showAddDialog) {
        AddItemsDialog(
            viewModel = viewModel,
            exercises = exercises,
            groups = groups,
            programs = programs,
            intervalPrograms = intervalPrograms,
            intervalExerciseCounts = intervalExerciseCounts,
            onDismiss = { showAddDialog = false }
        )
    }
}

@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
private fun ActiveTaskContent(
    task: TodoTask,
    items: List<TodoItem>,
    exerciseMap: Map<Long, Exercise>,
    groupMap: Map<Long, ExerciseGroup>,
    groupExercisesMap: Map<Long, List<Exercise>>,
    groupExerciseCompletions: Map<Long, Set<Long>>,
    programMap: Map<Long, Program>,
    programEstimatedSeconds: Map<Long, Int>,
    intervalProgramMap: Map<Long, IntervalProgram>,
    intervalExerciseCounts: Map<Long, Int>,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onNavigateToRecord: (Long) -> Unit,
    onNavigateToWorkout: (Long) -> Unit,
    onNavigateToProgramPreview: (Long) -> Unit,
    onNavigateToIntervalPreview: (Long) -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
) {
    if (task.hasTarget(exerciseMap.keys, groupMap.keys, programMap.keys, intervalProgramMap.keys) != true) {
        UnavailableTaskCard(isDragging = isDragging, elevation = elevation) {
            Icon(
                AppIcons.DragHandle,
                contentDescription = stringResource(R.string.todo_drag_to_reorder),
                tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp).then(dragHandleModifier)
            )
        }
        return
    }
    if (items.size > 1) {
        val nameOf = { item: TodoItem ->
            when (item.type) {
                TodoTask.TYPE_GROUP -> groupMap[item.referenceId]?.name
                TodoTask.TYPE_PROGRAM -> programMap[item.referenceId]?.name
                TodoTask.TYPE_INTERVAL -> intervalProgramMap[item.referenceId]?.name
                else -> exerciseMap[item.referenceId]?.name
            }
        }
        val today = AppClock.today().toString()
        MultiItemTask(
            task = task,
            rows = items.mapNotNull { item ->
                val name = nameOf(item) ?: return@mapNotNull null
                val done = if (task.isRepeating()) item.lastCompletedDate == today else item.lastCompletedDate != null
                Triple(item, name, done)
            },
            isDragging = isDragging,
            elevation = elevation,
            dragHandleModifier = dragHandleModifier,
            onStart = { item ->
                when (item.type) {
                    TodoTask.TYPE_PROGRAM -> onNavigateToProgramPreview(item.referenceId)
                    TodoTask.TYPE_INTERVAL -> onNavigateToIntervalPreview(item.referenceId)
                    TodoTask.TYPE_GROUP -> groupExercisesMap[item.referenceId]?.firstOrNull()?.let { onNavigateToWorkout(it.id) }
                    else -> onNavigateToWorkout(item.referenceId)
                }
            },
            onLongClick = onLongClick,
            onDelete = onDelete,
        )
        return
    }
    when (task.type) {
        TodoTask.TYPE_EXERCISE -> {
            val exercise = exerciseMap[task.referenceId]
            if (exercise != null) {
                var showModeDialog by remember { mutableStateOf(false) }
                ExerciseTaskCard(
                    exercise = exercise,
                    task = task,
                    isDragging = isDragging,
                    elevation = elevation,
                    dragHandleModifier = dragHandleModifier,
                    onStart = { showModeDialog = true },
                    onLongClick = onLongClick,
                    onDelete = onDelete
                )
                if (showModeDialog) {
                    AlertDialog(
                        onDismissRequest = { showModeDialog = false },
                        title = {
                            Text(
                                text = stringResource(R.string.todo_choose_mode),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        showModeDialog = false
                                        onNavigateToRecord(task.referenceId)
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.todo_mode_record),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        showModeDialog = false
                                        onNavigateToWorkout(task.referenceId)
                                    },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.todo_mode_workout),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }
                            }
                        },
                        confirmButton = {},
                        dismissButton = {
                            OutlinedButton(onClick = { showModeDialog = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
            }
        }
        TodoTask.TYPE_GROUP -> {
            val group = groupMap[task.referenceId]
            if (group != null) {
                GroupTaskCard(
                    group = group,
                    groupExercises = groupExercisesMap[group.id] ?: emptyList(),
                    completedExerciseIds = groupExerciseCompletions[group.id] ?: emptySet(),
                    repeat = task.repeat,
                    isDragging = isDragging,
                    elevation = elevation,
                    dragHandleModifier = dragHandleModifier,
                    onNavigateToRecord = onNavigateToRecord,
                    onNavigateToWorkout = onNavigateToWorkout,
                    onLongClick = onLongClick,
                    onDelete = onDelete
                )
            }
        }
        TodoTask.TYPE_PROGRAM -> {
            val program = programMap[task.referenceId]
            if (program != null) {
                ProgramTaskCard(
                    program = program,
                    estimatedSeconds = programEstimatedSeconds[program.id],
                    repeat = task.repeat,
                    isDragging = isDragging,
                    elevation = elevation,
                    dragHandleModifier = dragHandleModifier,
                    onNavigate = { onNavigateToProgramPreview(program.id) },
                    onLongClick = onLongClick,
                    onDelete = onDelete
                )
            }
        }
        TodoTask.TYPE_INTERVAL -> {
            val intervalProgram = intervalProgramMap[task.referenceId]
            if (intervalProgram != null) {
                IntervalTaskCard(
                    intervalProgram = intervalProgram,
                    exerciseCount = intervalExerciseCounts[intervalProgram.id] ?: 0,
                    repeat = task.repeat,
                    isDragging = isDragging,
                    elevation = elevation,
                    dragHandleModifier = dragHandleModifier,
                    onNavigate = { onNavigateToIntervalPreview(intervalProgram.id) },
                    onLongClick = onLongClick,
                    onDelete = onDelete
                )
            }
        }
    }
}

/** One entry that holds several items: its name (or the first item and a count) and each item with its own start. */
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
private fun MultiItemTask(
    task: TodoTask,
    rows: List<Triple<TodoItem, String, Boolean>>,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onStart: (TodoItem) -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val title = task.name ?: rows.firstOrNull()?.second?.let { first ->
        pluralStringResource(R.plurals.todo_first_and_more, rows.size - 1, first, rows.size - 1)
    } ?: stringResource(R.string.todo_missing_item)
    val doneCount = rows.count { it.third }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Column(Modifier.padding(Spacing.m)) {
            InfoActionRow(
                infoModifier = Modifier.combinedClickable(onClick = {}, onLongClick = onLongClick),
                leading = {
                    Icon(
                        AppIcons.DragHandle,
                        contentDescription = stringResource(R.string.todo_drag_to_reorder),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp).then(dragHandleModifier)
                    )
                },
                info = {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        pluralStringResource(R.plurals.todo_items_done, rows.size, doneCount, rows.size),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RepeatDaysLabel(repeat = task.repeat)
                },
                actions = { TaskMenu(onRepeat = onLongClick, onDelete = onDelete) },
            )
            rows.forEach { (item, name, done) ->
                InfoActionRow(
                    modifier = Modifier.padding(top = Spacing.s),
                    info = {
                        Text(
                            name, style = MaterialTheme.typography.bodyMedium,
                            color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (done) TextDecoration.LineThrough else null,
                        )
                    },
                    actions = { if (!done) StartButton(onClick = { onStart(item) }) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InactiveTaskContent(
    task: TodoTask,
    exerciseMap: Map<Long, Exercise>,
    groupMap: Map<Long, ExerciseGroup>,
    groupExercisesMap: Map<Long, List<Exercise>>,
    groupExerciseCompletions: Map<Long, Set<Long>>,
    programMap: Map<Long, Program>,
    programEstimatedSeconds: Map<Long, Int>,
    intervalProgramMap: Map<Long, IntervalProgram>,
    intervalExerciseCounts: Map<Long, Int>,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
) {
    if (task.hasTarget(exerciseMap.keys, groupMap.keys, programMap.keys, intervalProgramMap.keys) != true) {
        UnavailableTaskCard(isDragging = false, elevation = 0.dp)
        return
    }
    when (task.type) {
            TodoTask.TYPE_EXERCISE -> {
                val exercise = exerciseMap[task.referenceId]
                if (exercise != null) {
                    ExerciseTaskCard(
                        exercise = exercise,
                        task = task,
                        isDragging = false,
                        elevation = 0.dp,
                        dragHandleModifier = Modifier,
                        onStart = {},
                        onLongClick = onLongClick,
                        onDelete = onDelete,
                        showStartButton = false
                    )
                }
            }
            TodoTask.TYPE_GROUP -> {
                val group = groupMap[task.referenceId]
                if (group != null) {
                    GroupTaskCard(
                        group = group,
                        groupExercises = groupExercisesMap[group.id] ?: emptyList(),
                        completedExerciseIds = groupExerciseCompletions[group.id] ?: emptySet(),
                        repeat = task.repeat,
                        isDragging = false,
                        elevation = 0.dp,
                        dragHandleModifier = Modifier,
                        onNavigateToRecord = {},
                        onNavigateToWorkout = {},
                        onLongClick = onLongClick,
                        onDelete = onDelete,
                        showStartButton = false
                    )
                }
            }
            TodoTask.TYPE_PROGRAM -> {
                val program = programMap[task.referenceId]
                if (program != null) {
                    ProgramTaskCard(
                        program = program,
                        estimatedSeconds = programEstimatedSeconds[program.id],
                        repeat = task.repeat,
                        isDragging = false,
                        elevation = 0.dp,
                        dragHandleModifier = Modifier,
                        onNavigate = {},
                        onLongClick = onLongClick,
                        onDelete = onDelete,
                        showStartButton = false
                    )
                }
            }
            TodoTask.TYPE_INTERVAL -> {
                val intervalProgram = intervalProgramMap[task.referenceId]
                if (intervalProgram != null) {
                    IntervalTaskCard(
                        intervalProgram = intervalProgram,
                        exerciseCount = intervalExerciseCounts[intervalProgram.id] ?: 0,
                        repeat = task.repeat,
                        isDragging = false,
                        elevation = 0.dp,
                        dragHandleModifier = Modifier,
                        onNavigate = {},
                        onLongClick = onLongClick,
                        onDelete = onDelete,
                        showStartButton = false
                    )
                }
            }
        }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
private fun GroupTaskCard(
    group: ExerciseGroup,
    groupExercises: List<Exercise>,
    completedExerciseIds: Set<Long>,
    repeat: TodoRepeat,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onNavigateToRecord: (Long) -> Unit,
    onNavigateToWorkout: (Long) -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    showStartButton: Boolean = true
) {
    var isExpanded by remember { mutableStateOf(true) }
    val completedCount = completedExerciseIds.size
    val totalCount = groupExercises.size

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Column(modifier = Modifier.alpha(if (showStartButton) 1f else 0.4f)) {
            // グループヘッダー（既存カードと同じレイアウト）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // ドラッグハンドル
                Icon(
                    AppIcons.DragHandle,
                    contentDescription = stringResource(R.string.todo_drag_to_reorder),
                    tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(24.dp)
                        .then(dragHandleModifier)
                )

                // グループ情報
                Column(modifier = Modifier.weight(1f).combinedClickable(onClick = { isExpanded = !isExpanded }, onLongClick = onLongClick)) {
                    Text(
                        text = group.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.todo_tab_groups),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "$completedCount/$totalCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (completedCount == totalCount && totalCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val groupTotalSeconds = remember(groupExercises, completedExerciseIds) {
                            groupExercises
                                .filter { it.id !in completedExerciseIds }
                                .sumOf { ProgramTimeEstimator.estimateExerciseSeconds(it) ?: 0 }
                        }
                        val hasAnyEstimable = remember(groupExercises, completedExerciseIds) {
                            groupExercises.any {
                                it.id !in completedExerciseIds &&
                                    ProgramTimeEstimator.estimateExerciseSeconds(it) != null
                            }
                        }
                        if (hasAnyEstimable) {
                            Text(
                                text = stringResource(R.string.program_estimated_time, ProgramTimeEstimator.formatMinutes(groupTotalSeconds)),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    RepeatDaysLabel(repeat = repeat)
                }

                // 展開ボタン
                IconButton(onClick = { isExpanded = !isExpanded }) {
                    Icon(
                        imageVector = if (isExpanded) AppIcons.ExpandLess
                            else AppIcons.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
            }

            // 展開時: 所属種目リスト
            if (isExpanded && groupExercises.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Column(
                    modifier = Modifier.padding(start = 48.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)
                ) {
                    groupExercises.forEach { exercise ->
                        val isCompleted = exercise.id in completedExerciseIds
                        var showModeDialog by remember { mutableStateOf(false) }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .let { mod ->
                                    if (showStartButton && !isCompleted) {
                                        mod.clickable { showModeDialog = true }
                                    } else mod
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .alpha(if (isCompleted) 0.4f else 1f)
                            )
                            val memberEstSeconds = ProgramTimeEstimator.estimateExerciseSeconds(exercise)
                            if (memberEstSeconds != null) {
                                Text(
                                    text = stringResource(R.string.program_estimated_time, ProgramTimeEstimator.formatMinutes(memberEstSeconds)),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .alpha(if (isCompleted) 0.4f else 1f)
                                )
                            }
                            if (isCompleted) {
                                Icon(
                                    AppIcons.Check,
                                    contentDescription = stringResource(R.string.status_complete),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                )
                            } else if (showStartButton) {
                                StartButton(onClick = { showModeDialog = true })
                            }
                        }

                        if (showModeDialog) {
                            AlertDialog(
                                onDismissRequest = { showModeDialog = false },
                                title = {
                                    Text(
                                        text = exercise.name,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                text = {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = {
                                                showModeDialog = false
                                                onNavigateToRecord(exercise.id)
                                            },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.todo_mode_record),
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                showModeDialog = false
                                                onNavigateToWorkout(exercise.id)
                                            },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.todo_mode_workout),
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                    }
                                },
                                confirmButton = {},
                                dismissButton = {
                                    OutlinedButton(onClick = { showModeDialog = false }) {
                                        Text(stringResource(R.string.cancel))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
private fun ExerciseTaskCard(
    exercise: Exercise,
    task: TodoTask,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onStart: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    showStartButton: Boolean = true
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        InfoActionRow(
            modifier = Modifier.padding(12.dp),
            infoModifier = Modifier.combinedClickable(onClick = {}, onLongClick = onLongClick),
            leading = {
            // Drag handle
            Icon(
                AppIcons.DragHandle,
                contentDescription = stringResource(R.string.todo_drag_to_reorder),
                tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .then(dragHandleModifier)
            )

            // Exercise info
            },
            info = {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // Badges row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    ExerciseBadges(exercise)
                    val estSeconds = ProgramTimeEstimator.estimateExerciseSeconds(exercise)
                    if (estSeconds != null) {
                        Text(
                            text = stringResource(R.string.program_estimated_time, ProgramTimeEstimator.formatMinutes(estSeconds)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (exercise.targetSets != null && exercise.targetValue != null) {
                    Text(
                        text = targetText(
                            exercise.targetSets!!,
                            exercise.targetValue!!,
                            dynamic = exercise.type == "Dynamic",
                            unilateral = exercise.laterality == "Unilateral",
                        ),
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                RepeatDaysLabel(repeat = task.repeat)
            },
            actions = {

            // Start button
            TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
            if (showStartButton) {
                StartButton(onClick = onStart)
            }
        }
        )
    }
}

/**
 * A task whose exercise, group, or program no longer exists, or whose type this app
 * does not know. Shown so the user can still swipe it away; the row itself is kept.
 */
@Composable
private fun UnavailableTaskCard(
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandle: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            dragHandle?.invoke()
            Text(
                text = stringResource(R.string.todo_missing_item),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
private fun ProgramTaskCard(
    program: Program,
    estimatedSeconds: Int?,
    repeat: TodoRepeat,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onNavigate: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    showStartButton: Boolean = true
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        InfoActionRow(
            modifier = Modifier.padding(12.dp),
            infoModifier = Modifier.combinedClickable(onClick = {}, onLongClick = onLongClick),
            leading = {
            // Drag handle
            Icon(
                AppIcons.DragHandle,
                contentDescription = stringResource(R.string.todo_drag_to_reorder),
                tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .then(dragHandleModifier)
            )

            // Program info
            },
            info = {
                Text(
                    text = program.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.todo_tab_programs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    if (estimatedSeconds != null && estimatedSeconds > 0) {
                        Text(
                            text = stringResource(R.string.program_estimated_time, ProgramTimeEstimator.formatMinutes(estimatedSeconds)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                RepeatDaysLabel(repeat = repeat)
            },
            actions = {

            // Start button
            TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
            if (showStartButton) {
                StartButton(onClick = onNavigate)
            }
        }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
// dragHandleModifier styles the drag handle, not the root layout, so it is not "modifier".
@SuppressLint("ModifierParameter")
private fun IntervalTaskCard(
    intervalProgram: IntervalProgram,
    exerciseCount: Int,
    repeat: TodoRepeat,
    isDragging: Boolean,
    elevation: androidx.compose.ui.unit.Dp,
    dragHandleModifier: Modifier,
    onNavigate: () -> Unit,
    onLongClick: () -> Unit,
    onDelete: () -> Unit,
    showStartButton: Boolean = true
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        InfoActionRow(
            modifier = Modifier.padding(12.dp),
            infoModifier = Modifier.combinedClickable(onClick = {}, onLongClick = onLongClick),
            leading = {
            // Drag handle
            Icon(
                AppIcons.DragHandle,
                contentDescription = stringResource(R.string.todo_drag_to_reorder),
                tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(24.dp)
                    .then(dragHandleModifier)
            )

            // Interval program info
            },
            info = {
                Text(
                    text = intervalProgram.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = intervalSummary(intervalProgram, exerciseCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
                // The summary above already ends with the estimate ("~14 min").
                RepeatDaysLabel(repeat = repeat)
            },
            actions = {

            // Start button
            TaskMenu(onRepeat = onLongClick, onDelete = onDelete)
            if (showStartButton) {
                StartButton(onClick = onNavigate)
            }
        }
        )
    }
}

private enum class AddKind(@StringRes val label: Int) {
    EXERCISES(R.string.todo_tab_exercises),
    GROUPS(R.string.todo_tab_groups),
    PROGRAMS(R.string.todo_tab_programs),
    INTERVALS(R.string.todo_tab_intervals),
}

/**
 * Adding to the list, in the same full-screen window as the exercise picker of the Program and Interval
 * editors: kinds to choose from (only those with something left to add), the rows, and an Add button that
 * counts everything ticked, across kinds.
 */
@Composable
private fun AddItemsDialog(
    viewModel: TrainingViewModel,
    exercises: List<Exercise>,
    groups: List<ExerciseGroup>,
    programs: List<Program>,
    intervalPrograms: List<IntervalProgram>,
    intervalExerciseCounts: Map<Long, Int>,
    onDismiss: () -> Unit
) {
    // Every kind stays on offer, and an item may be listed more than once, for example on different days.
    val kinds = AddKind.entries

    var selectedExercises by remember { mutableStateOf(setOf<Long>()) }
    var selectedGroups by remember { mutableStateOf(setOf<Long>()) }
    var selectedPrograms by remember { mutableStateOf(setOf<Long>()) }
    var selectedIntervals by remember { mutableStateOf(setOf<Long>()) }
    val count = selectedExercises.size + selectedGroups.size + selectedPrograms.size + selectedIntervals.size
    var chosen by remember { mutableStateOf(AddKind.EXERCISES) }
    val kind = chosen

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        DialogSystemBars()
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                CalmTopBar(
                    title = stringResource(R.string.todo_add_items),
                    onBack = onDismiss,
                    scrollBehavior = null,
                    backIcon = AppIcons.Close,
                    backDescription = stringResource(R.string.cancel),
                )
                ConnectedChoices(
                    options = kinds,
                    selected = kind,
                    onSelect = { it?.let { next -> chosen = next } },
                    label = { stringResource(it.label) },
                    modifier = Modifier.padding(horizontal = Spacing.l).padding(bottom = Spacing.m),
                )
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    val emptyNote = when (kind) {
                        AddKind.EXERCISES -> if (exercises.isEmpty()) R.string.no_exercises_available else null
                        AddKind.GROUPS -> if (groups.isEmpty()) R.string.todo_no_groups else null
                        AddKind.PROGRAMS -> if (programs.isEmpty()) R.string.share_no_programs else null
                        AddKind.INTERVALS -> if (intervalPrograms.isEmpty()) R.string.share_no_intervals else null
                    }
                    if (emptyNote != null) Notice(stringResource(emptyNote), modifier = Modifier.padding(Spacing.l))
                    else when (kind) {
                        AddKind.EXERCISES -> ExercisesList(
                            viewModel = viewModel,
                            available = exercises,
                            selectedIds = selectedExercises,
                            onToggle = { id -> selectedExercises = if (id in selectedExercises) selectedExercises - id else selectedExercises + id },
                        )
                        AddKind.GROUPS -> CheckList(
                            rows = groups.map { group ->
                                val n = exercises.count { it.group == group.name }
                                Triple(group.id, group.name, pluralStringResource(R.plurals.exercise_count, n, n))
                            },
                            selectedIds = selectedGroups,
                            onToggle = { id -> selectedGroups = if (id in selectedGroups) selectedGroups - id else selectedGroups + id },
                        )
                        AddKind.PROGRAMS -> CheckList(
                            rows = programs.map { Triple(it.id, it.name, null) },
                            selectedIds = selectedPrograms,
                            onToggle = { id -> selectedPrograms = if (id in selectedPrograms) selectedPrograms - id else selectedPrograms + id },
                        )
                        AddKind.INTERVALS -> CheckList(
                            rows = intervalPrograms.map { Triple(it.id, it.name, intervalSummary(it, intervalExerciseCounts[it.id] ?: 0)) },
                            selectedIds = selectedIntervals,
                            onToggle = { id -> selectedIntervals = if (id in selectedIntervals) selectedIntervals - id else selectedIntervals + id },
                        )
                    }
                }
                Button(
                    onClick = {
                        if (selectedExercises.isNotEmpty()) viewModel.addTodoTasks(selectedExercises.toList())
                        if (selectedGroups.isNotEmpty()) viewModel.addTodoTaskGroups(selectedGroups.toList())
                        if (selectedPrograms.isNotEmpty()) viewModel.addTodoTaskPrograms(selectedPrograms.toList())
                        if (selectedIntervals.isNotEmpty()) viewModel.addTodoTaskIntervals(selectedIntervals.toList())
                        onDismiss()
                    },
                    enabled = count > 0,
                    modifier = Modifier.fillMaxWidth().padding(Spacing.l),
                ) {
                    Text(if (count == 0) stringResource(R.string.add) else pluralStringResource(R.plurals.todo_add_count, count, count))
                }
                if (count > 1) {
                    OutlinedButton(
                        onClick = {
                            val items = selectedExercises.map { TodoTask.TYPE_EXERCISE to it } + selectedGroups.map { TodoTask.TYPE_GROUP to it } +
                                selectedPrograms.map { TodoTask.TYPE_PROGRAM to it } + selectedIntervals.map { TodoTask.TYPE_INTERVAL to it }
                            viewModel.addTodoTogether(items, null)
                            onDismiss()
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l).padding(bottom = Spacing.l),
                    ) { Text(stringResource(R.string.todo_add_together)) }
                }
            }
        }
    }
}

/** Exercises under their groups, each group closable and tickable as a whole; a search lists matches with their group. */
@Composable
private fun ExercisesList(
    viewModel: TrainingViewModel,
    available: List<Exercise>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
) {
    val hierarchicalData by viewModel.hierarchicalExercises.collectAsState()
    val collapsedGroups by viewModel.collapsedPickerGroups.collectAsState()
    var query by remember { mutableStateOf("") }
    val results = remember(available, query) { SearchUtils.searchExercises(available, query) }
    val listState = rememberLazyListState()
    LaunchedEffect(query, results) {
        if (query.isNotBlank() && results.isNotEmpty()) listState.scrollToItem(0)
    }
    val availableIds = remember(available) { available.map { it.id }.toSet() }
    Column(Modifier.fillMaxSize()) {
        CalmSearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = stringResource(R.string.search_placeholder),
            modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = Spacing.l, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            if (query.isNotBlank()) {
                if (results.isEmpty()) {
                    item { Text(stringResource(R.string.no_results), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(Spacing.l)) }
                } else {
                    items(results, key = { it.id }) { exercise ->
                        ExerciseCheckRow(exercise, isSelected = exercise.id in selectedIds, onToggle = onToggle, showGroup = true)
                    }
                }
            } else {
                hierarchicalData.forEach { group ->
                    val inGroup = group.exercises.filter { it.id in availableIds }
                    if (inGroup.isEmpty()) return@forEach
                    val key = group.groupName ?: "ungrouped"
                    val open = key !in collapsedGroups
                    val ids = inGroup.map { it.id }
                    val all = ids.all { it in selectedIds }
                    // One card per group with its exercises inside, as on Exercises and groups.
                    item(key = "group-$key") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large,
                        ) {
                            ListRow(
                                title = group.groupName ?: stringResource(R.string.no_group),
                                supporting = pluralStringResource(R.plurals.exercise_count, ids.size, ids.size),
                                leading = { Icon(if (open) AppIcons.ExpandMore else AppIcons.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) },
                                onClick = { viewModel.togglePickerGroup(key) },
                                trailing = {
                                    Checkbox(
                                        checked = all,
                                        onCheckedChange = { ids.forEach { id -> if (all || id !in selectedIds) onToggle(id) } },
                                        modifier = Modifier.semantics { contentDescription = group.groupName ?: "" },
                                    )
                                },
                            )
                            if (open) {
                                Column(Modifier.padding(start = Spacing.m, end = Spacing.m, bottom = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                                    inGroup.forEach { exercise ->
                                        ExerciseCheckRow(exercise, isSelected = exercise.id in selectedIds, onToggle = onToggle)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One card per item, each ticked by a tap anywhere on it: a checkbox, a name and what it holds. */
@Composable
private fun CheckList(rows: List<Triple<Long, String, String?>>, selectedIds: Set<Long>, onToggle: (Long) -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        rows.forEach { (id, name, supporting) ->
            val on = id in selectedIds
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large,
            ) {
                ListRow(
                    title = name,
                    supporting = supporting,
                    modifier = Modifier.toggleable(value = on, role = Role.Checkbox, onValueChange = { onToggle(id) }),
                    leading = { Checkbox(checked = on, onCheckedChange = null) },
                    leadingSize = Sizes.touch,
                )
            }
        }
    }
}

@Composable
private fun RepeatDaysLabel(repeat: TodoRepeat) {
    if (repeat.days.isEmpty()) return
    val entry = TodoTask(referenceId = 0, sortOrder = 0, repeatDays = repeat.days, cycleLength = repeat.cycleLength, cycleStart = repeat.cycleStart)
    val dayNumbers = entry.getRepeatDayNumbers()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    Text(
        text = if (entry.isCycle()) {
            pluralStringResource(R.plurals.todo_cycle_days, dayNumbers.size, dayNumbers.joinToString(", "), entry.cycleLength!!)
        } else {
            dayNumbers.joinToString(" ") { java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.SHORT, locale) }
        },
        fontSize = 10.sp,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 2.dp)
    )
}

/** Seven equal circles that shrink to fit narrow screens instead of clipping the last day. */
@Composable
private fun RepeatDayPicker(selectedDays: Set<Int>, onChange: (Set<Int>) -> Unit) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // In display order from the chosen first day; stored numbers stay ISO (Monday = 1).
        weekDaysFrom(firstDayOfWeek()).map { it.value }.forEach { dayNum ->
            val dayName = java.time.DayOfWeek.of(dayNum).getDisplayName(java.time.format.TextStyle.NARROW, locale)
            val isSelected = dayNum in selectedDays
            Surface(
                modifier = Modifier.weight(1f).aspectRatio(1f),
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                onClick = { onChange(if (isSelected) selectedDays - dayNum else selectedDays + dayNum) }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * What the repeat sheets edit: the weekdays, or days of a cycle of [length] days. Saving a cycle sets its start so
 * that today is day [todayDay]; the start is kept when neither the length nor that day was touched.
 */
@Stable
internal class RepeatDraft(initial: TodoRepeat, private val today: java.time.LocalDate) {
    private val probe = TodoTask(referenceId = 0, sortOrder = 0, repeatDays = initial.days, cycleLength = initial.cycleLength, cycleStart = initial.cycleStart)
    private val startDay = probe.cycleDayOn(today)
    var cycle by mutableStateOf(probe.isCycle())
    var length by mutableIntStateOf(if (probe.isCycle()) probe.cycleLength!! else 7)
    var todayDay by mutableIntStateOf(startDay ?: 1)
    var weekDays by mutableStateOf(if (probe.isCycle()) emptySet() else TodoTask.parseRepeatDays(initial.days).toSet())
    var cycleDays by mutableStateOf(if (probe.isCycle()) probe.getRepeatDayNumbers().toSet() else emptySet())

    fun toRepeat(): TodoRepeat {
        if (!cycle) return TodoRepeat(weekDays.sorted().joinToString(","))
        val days = cycleDays.filter { it <= length }.sorted().joinToString(",")
        if (days.isEmpty()) return TodoRepeat()
        val keep = probe.isCycle() && length == probe.cycleLength && todayDay == startDay
        return TodoRepeat(days, length, if (keep) probe.cycleStart else today.minusDays((todayDay - 1).toLong()).toString())
    }
}

/** Weekdays or a day cycle, with the controls for the one chosen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RepeatEditor(draft: RepeatDraft) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        Row(Modifier.padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            FilterChip(selected = !draft.cycle, onClick = { draft.cycle = false }, label = { Text(stringResource(R.string.todo_repeat_weekly)) })
            FilterChip(selected = draft.cycle, onClick = { draft.cycle = true }, label = { Text(stringResource(R.string.todo_repeat_cycle)) })
        }
        if (!draft.cycle) {
            RepeatDayPicker(draft.weekDays) { draft.weekDays = it }
        } else {
            LabelledNumberStepper(
                label = stringResource(R.string.todo_repeat_cycle_length),
                value = draft.length.toString(),
                onValueChange = { typed ->
                    typed.toIntOrNull()?.let {
                        draft.length = it
                        draft.todayDay = draft.todayDay.coerceAtMost(it)
                        draft.cycleDays = draft.cycleDays.filter { d -> d <= it }.toSet()
                    }
                },
                range = TodoTask.MIN_CYCLE_LENGTH..TodoTask.MAX_CYCLE_LENGTH,
                unit = stringResource(R.string.unit_days),
                modifier = Modifier.padding(horizontal = Spacing.l),
            )
            Text(
                stringResource(R.string.todo_repeat_cycle_days),
                Modifier.padding(horizontal = Spacing.l),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                Modifier.padding(horizontal = Spacing.l),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                (1..draft.length).forEach { day ->
                    FilterChip(
                        selected = day in draft.cycleDays,
                        onClick = { draft.cycleDays = if (day in draft.cycleDays) draft.cycleDays - day else draft.cycleDays + day },
                        label = { Text(day.toString()) },
                    )
                }
            }
            LabelledNumberStepper(
                label = stringResource(R.string.todo_repeat_today_is),
                value = draft.todayDay.toString(),
                onValueChange = { typed -> typed.toIntOrNull()?.let { draft.todayDay = it.coerceIn(1, draft.length) } },
                range = 1..draft.length,
                unit = stringResource(R.string.todo_repeat_today_of, draft.length),
                modifier = Modifier.padding(horizontal = Spacing.l),
            )
        }
    }
}

/** The days several To Dos repeat on at once; none selected makes them one-off. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RepeatSheet(onSave: (TodoRepeat) -> Unit, onDismiss: () -> Unit, initial: TodoRepeat = TodoRepeat()) {
    val draft = remember { RepeatDraft(initial, AppClock.today()) }
    AppSheet(onDismissRequest = onDismiss, title = stringResource(R.string.todo_repeat_title)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.l)) {
            RepeatEditor(draft)
            Button(
                onClick = { onSave(draft.toRepeat()) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l).padding(top = Spacing.l),
            ) { Text(stringResource(R.string.todo_repeat_save)) }
        }
    }
}

/** Pick several To Dos, each on its own card, to set their days or delete them together. */
@Composable
private fun SelectTodos(
    tasks: List<TodoTask>,
    nameOf: (TodoTask) -> String?,
    picked: Set<Long>,
    onToggle: (Long) -> Unit,
    onDone: () -> Unit,
    onRepeat: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        FilledTonalButton(onClick = onDone, modifier = Modifier.align(Alignment.End).padding(horizontal = Spacing.l)) {
            Text(stringResource(R.string.todo_select_done))
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.s),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            tasks.forEach { task ->
                val on = task.id in picked
                val kind = when (task.type) {
                    TodoTask.TYPE_GROUP -> R.string.todo_tab_groups
                    TodoTask.TYPE_PROGRAM -> R.string.todo_tab_programs
                    TodoTask.TYPE_INTERVAL -> R.string.todo_tab_intervals
                    else -> R.string.todo_tab_exercises
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    shape = MaterialTheme.shapes.large,
                ) {
                    ListRow(
                        title = nameOf(task) ?: stringResource(kind),
                        supporting = if (nameOf(task) != null) stringResource(kind) else null,
                        modifier = Modifier.toggleable(value = on, role = Role.Checkbox, onValueChange = { onToggle(task.id) }),
                        leading = { Checkbox(checked = on, onCheckedChange = null) },
                        leadingSize = Sizes.touch,
                    )
                }
            }
        }
        if (picked.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                FilledTonalButton(onClick = onRepeat, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.todo_repeat_title))
                }
                DestructiveButton(
                    text = stringResource(R.string.delete),
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    icon = AppIcons.Delete,
                )
            }
        }
    }
}

/** Edit a To Do: change the item it points at and the days it repeats. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTaskSheet(
    kindLabel: String,
    currentName: String?,
    currentRepeat: TodoRepeat,
    currentId: Long,
    choices: List<Pair<Long, String>>,
    onSave: (Long, TodoRepeat) -> Unit,
    onDismiss: () -> Unit
) {
    val draft = remember(currentRepeat) { RepeatDraft(currentRepeat, AppClock.today()) }
    var itemId by remember(currentId) { mutableLongStateOf(currentId) }
    var changing by remember { mutableStateOf(false) }
    val itemName = choices.firstOrNull { it.first == itemId }?.second ?: currentName.takeIf { itemId == currentId }

    AppSheet(onDismissRequest = onDismiss, title = stringResource(R.string.edit)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.l)) {
            ListRow(
                title = itemName ?: kindLabel,
                supporting = if (itemName != null) kindLabel else null,
                onClick = if (choices.isNotEmpty()) { { changing = !changing } } else null,
                trailing = if (choices.isNotEmpty()) {
                    { Icon(if (changing) AppIcons.ExpandMore else AppIcons.Forward, contentDescription = stringResource(R.string.todo_change_item)) }
                } else null,
            )
            if (changing) {
                choices.forEach { (id, name) ->
                    ListRow(
                        title = name,
                        modifier = Modifier.selectable(selected = id == itemId, role = Role.RadioButton, onClick = { itemId = id; changing = false }),
                        trailing = { RadioButton(selected = id == itemId, onClick = null) },
                    )
                }
            }
            Text(
                stringResource(R.string.todo_repeat_title),
                Modifier.padding(horizontal = Spacing.l).padding(top = Spacing.m, bottom = Spacing.s),
                style = MaterialTheme.typography.titleMedium,
            )
            RepeatEditor(draft)
            Button(
                onClick = { onSave(itemId, draft.toRepeat()) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.l).padding(top = Spacing.l),
            ) { Text(stringResource(R.string.todo_repeat_save)) }
        }
    }
}

/** A task's actions, visible on every card (long-press and swipe stay as shortcuts). */
@Composable
private fun TaskMenu(onRepeat: () -> Unit, onDelete: () -> Unit) {
    RowMenu(
        listOf(
            RowAction(stringResource(R.string.edit), AppIcons.Edit, onRepeat),
            RowAction(stringResource(R.string.delete), AppIcons.Delete, onDelete, destructive = true),
        )
    )
}
