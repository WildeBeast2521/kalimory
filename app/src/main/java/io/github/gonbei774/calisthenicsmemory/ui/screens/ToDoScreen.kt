@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.design.component.BlockFolderSyncWhile
import io.github.gonbei774.calisthenicsmemory.ui.design.component.LocalFolderSyncApplyGuard
import kotlinx.coroutines.delay
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSnackbarHost
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalEmptyState
import androidx.compose.material3.Icon
import androidx.compose.material3.Checkbox
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import io.github.gonbei774.calisthenicsmemory.ui.components.common.showUndo
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.SnackbarHostState
import android.annotation.SuppressLint
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwipeToDeleteBackground
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppFab
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.ProgramTimeEstimator
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import sh.calvin.reorderable.ReorderableColumn
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

@Composable
fun ToDoScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToRecord: (Long) -> Unit,
    onNavigateToWorkout: (Long) -> Unit,
    onNavigateToProgramPreview: (Long) -> Unit,
    onNavigateToIntervalPreview: (Long) -> Unit
) {
    val reorder = remember { TodoReorderState() }
    val applyGuard = LocalFolderSyncApplyGuard.current
    BlockFolderSyncWhile { reorder.blocksApply }
    LaunchedEffect(reorder.droppedTask) {
        if (reorder.droppedTask != null) {
            delay(5_000)
            reorder.cancel()
        }
    }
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
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var repeatDialogTask by remember { mutableStateOf<TodoTask?>(null) }
    // Selecting several To Dos to set their days or delete them together.
    var selecting by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(setOf<Long>()) }
    var repeatForPicked by remember { mutableStateOf(false) }

    // Back ends the selection first; it used to leave the screen as well.
    BackHandler(enabled = selecting) { selecting = false; picked = emptySet() }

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

    val groupExercisesMap = remember(groups, exercises) {
        groups.associate { group ->
            group.id to exercises.filter { it.group == group.name }.sortedBy { it.displayOrder }
        }
    }

    // Which of the group's exercises have a record today.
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
    LaunchedEffect(programs, exerciseMap) {
        val preferences = WorkoutPreferences(estimateContext)
        val countdown = ProgramTimeEstimator.startCountdownSeconds(preferences)
        programs.forEach { program ->
            val pes = viewModel.getProgramExercisesSync(program.id)
            val loops = viewModel.getProgramLoopsSync(program.id)
            // The same sets the program's start screen opens with.
            programEstimatedSeconds[program.id] = ProgramTimeEstimator.estimateSeconds(pes, loops, exerciseMap, countdown)
        }
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = {
            KalLargeTopBar(title = stringResource(R.string.todo_title), onBack = onNavigateBack, scrollBehavior = topBarScroll)
        },
        snackbarHost = { KalSnackbarHost(snackbar) },
        floatingActionButton = {
            if (!selecting && todoTasks.isNotEmpty()) AppFab(onClick = { showAddDialog = true }, contentDescription = stringResource(R.string.add), label = stringResource(R.string.todo_add_items))
        }
    ) { paddingValues ->
        // Split tasks into active and inactive
        val today = rememberToday()

        val activeTasks = remember(todoTasks, today) { todoTasks.filter { it.isDueOn(today) } }
        val inactiveTasks = remember(todoTasks, today) { todoTasks.filterNot { it.isDueOn(today) } }
        val latestActiveTasks by rememberUpdatedState(activeTasks)
        val latestInactiveTasks by rememberUpdatedState(inactiveTasks)
        LaunchedEffect(activeTasks) { reorder.cancel() }

        if (todoTasks.isEmpty()) {
            // Empty state
            KalEmptyState(
                title = stringResource(R.string.empty_todo_title),
                body = stringResource(R.string.empty_todo_body),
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
                    .verticalScroll(scrollState)
                    .padding(bottom = Sizes.fabClearance),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Active tasks with drag-and-drop reordering
                if (activeTasks.isNotEmpty()) key(reorder.generation) {
                    val generation = reorder.generation
                    ReorderableColumn(
                        list = activeTasks,
                        onSettle = settle@{ fromIndex, toIndex ->
                            val taskId = activeTasks.getOrNull(fromIndex)?.id ?: return@settle
                            reorder.settle(generation, taskId, applyGuard) write@{
                                if (activeTasks != latestActiveTasks || toIndex !in activeTasks.indices) return@write null
                                val reorderedActive = activeTasks.toMutableList()
                                val item = reorderedActive.removeAt(fromIndex)
                                reorderedActive.add(toIndex, item)
                                val allIds = reorderedActive.map { it.id } + latestInactiveTasks.map { it.id }
                                viewModel.reorderTodoTasks(allIds)
                            }
                        },
                        verticalArrangement = Arrangement.spacedBy(SegmentGap)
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
                                val dragHandleModifier = Modifier.longPressDraggableHandle(
                                    enabled = reorder.droppedTask == null,
                                    onDragStarted = { reorder.start(task.id) },
                                    onDragStopped = { reorder.drop(task.id) },
                                )
                                SegmentRow(index, activeTasks.size) {
                                SwipeToDismissBox(
                                    state = dismissState,
                                    backgroundContent = { SwipeToDeleteBackground(dismissState, rowShape()) },
                                    enableDismissFromStartToEnd = false,
                                    enableDismissFromEndToStart = true
                                ) {
                                    TodoEntry(task, today, onSelect = { selecting = true; picked = setOf(task.id) }, onDone = { done -> if (task.isRepeating()) viewModel.setTodoDone(task.id, done) else deleteTask(task) }) {
                                    TaskContent(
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
                    }
                }

                // Not due today: no start button
                if (inactiveTasks.isNotEmpty()) {
                    if (activeTasks.isNotEmpty()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
                    inactiveTasks.forEachIndexed { index, task ->
                        key(task.id) {
                            SegmentRow(index, inactiveTasks.size) {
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
                                backgroundContent = { SwipeToDeleteBackground(dismissState, rowShape()) },
                                enableDismissFromStartToEnd = false,
                                enableDismissFromEndToStart = true
                            ) {
                                TodoEntry(task, today, onSelect = { selecting = true; picked = setOf(task.id) }, onDone = { done -> viewModel.setTodoDone(task.id, done) }, box = task.lastCompletedDate == today.toString()) {
                                TaskContent(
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
                                    isDragging = false,
                                    elevation = 0.dp,
                                    dragHandleModifier = Modifier,
                                    onNavigateToRecord = {},
                                    onNavigateToWorkout = {},
                                    onNavigateToProgramPreview = {},
                                    onNavigateToIntervalPreview = {},
                                    onLongClick = { repeatDialogTask = task },
                                    onDelete = { deleteTask(task) },
                                    canStart = false,
                                )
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
        // An entry of several items keeps them: only its days can be changed here.
        val several = todoItems[task.id].orEmpty().size > 1
        EditTaskSheet(
            kindLabel = stringResource(kind),
            currentName = current?.first,
            currentRepeat = task.repeat,
            currentId = task.referenceId,
            choices = if (several) emptyList() else choices,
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

/** Long press on an entry starts select mode with it picked (docs/ux.md). */
internal val LocalTodoSelect = androidx.compose.runtime.compositionLocalOf<() -> Unit> { {} }

/** An entry with its "done today" box in front. */
@Composable
private fun TodoEntry(
    task: TodoTask,
    today: java.time.LocalDate,
    onSelect: () -> Unit,
    onDone: (Boolean) -> Unit,
    box: Boolean = true,
    card: @Composable () -> Unit,
) {
    val tick: @Composable () -> Unit = {
        if (box) {
            val label = stringResource(R.string.todo_done_today)
            Checkbox(
                checked = task.lastCompletedDate == today.toString(),
                onCheckedChange = onDone,
                modifier = Modifier.semantics { contentDescription = label },
            )
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalTodoSelect provides onSelect, LocalTodoTick provides tick, content = card)
}

/** The "done today" box of the entry being drawn; each card shows it beside its drag handle. */
internal val LocalTodoTick = androidx.compose.runtime.compositionLocalOf<@Composable () -> Unit> { {} }

@Composable
// dragHandleModifier styles the drag handle, not the row, so it is not "modifier".
@SuppressLint("ModifierParameter")
internal fun DragHandleAndTick(isDragging: Boolean, dragHandleModifier: Modifier) {
    val both: @Composable () -> Unit = {
        Icon(
            AppIcons.DragHandle,
            contentDescription = stringResource(R.string.todo_drag_to_reorder),
            tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp).then(dragHandleModifier),
        )
        LocalTodoTick.current()
    }
    // With large text the two stand in one column: side by side they would squeeze the card's words out.
    if (isLargeFontScale()) Column(horizontalAlignment = Alignment.CenterHorizontally) { both() } else both()
}
