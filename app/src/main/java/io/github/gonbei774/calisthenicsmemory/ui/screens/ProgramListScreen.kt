package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowMenu
import androidx.compose.foundation.clickable
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EmptyState
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.common.InfoActionRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.StartButton
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwipeToDeleteBackground
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppFab
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.describe
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.lastDoneText
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.rememberProgramSummaries
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.Rotation
import io.github.gonbei774.calisthenicsmemory.data.SavedWorkoutState
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import io.github.gonbei774.calisthenicsmemory.util.PrintResult
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.util.printProgram
import kotlinx.coroutines.launch
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import androidx.compose.ui.platform.LocalContext

@Composable
fun ProgramListScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (Long?) -> Unit,  // null = new program
    onNavigateToExecute: (Long) -> Unit,
    onNavigateToResume: (Long) -> Unit = onNavigateToExecute  // デフォルトは通常実行と同じ
) {
    val programs by viewModel.programs.collectAsState()
    val lastDone by viewModel.lastDone.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val scope = rememberCoroutineScope()
    val rotation = remember(programs) { Rotation.members(programs) }
    var planDaysFor by remember { mutableStateOf<Long?>(null) }
    val todoTasks by viewModel.todoTasks.collectAsState()
    val todoItems by viewModel.todoItems.collectAsState()
    planDaysFor?.let { id ->
        // The days already saved are shown selected: the program's own To Do entry (one holding only this program).
        val saved = todoTasks.firstOrNull { it.type == TodoTask.TYPE_PROGRAM && it.referenceId == id && todoItems[it.id].orEmpty().size <= 1 }
            ?.repeat ?: TodoRepeat()
        RepeatSheet(onSave = { repeat -> viewModel.planProgramDays(id, repeat); planDaysFor = null }, onDismiss = { planDaysFor = null }, initial = saved)
    }
    val programSummaries = rememberProgramSummaries(viewModel, programs, exercises)
    // The names of each program's exercises, so a search finds a program by them (#278).
    val programExerciseNames = remember { mutableStateMapOf<Long, List<String>>() }
    LaunchedEffect(programs, exercises) {
        val byId = exercises.associateBy { it.id }
        programs.forEach { program ->
            programExerciseNames[program.id] = viewModel.getProgramExercisesSync(program.id).mapNotNull { byId[it.exerciseId]?.name }
        }
    }
    val context = LocalContext.current
    val savedWorkoutState = remember { SavedWorkoutState(context) }
    val savedProgramId = savedWorkoutState.getSavedProgramId()

    var showStarters by remember { mutableStateOf(false) }
    if (showStarters) StarterProgramsSheet(viewModel, onDismiss = { showStarters = false })

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { CalmTopBar(title = stringResource(R.string.program_list_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
        floatingActionButton = {
            AppFab(onClick = { onNavigateToEdit(null) }, contentDescription = stringResource(R.string.new_program))
        }
    ) { paddingValues ->
        if (programs.isEmpty()) {
            // Empty state
            EmptyState(
                text = stringResource(R.string.program_empty),
                actionLabel = stringResource(R.string.starter_programs_title),
                onAction = { showStarters = true },
                modifier = Modifier.padding(paddingValues),
            )
        } else {
            // Program list with swipe-to-delete
            val copySuffix = stringResource(R.string.program_copy_suffix)
            var searchQuery by remember { mutableStateOf("") }
            val names = programExerciseNames.toMap()
            val filteredPrograms = remember(programs, searchQuery, names) {
                SearchUtils.searchPrograms(programs, searchQuery) { names[it].orEmpty() }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                CalmSearchField(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = stringResource(R.string.search_placeholder),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                )

                if (filteredPrograms.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = Sizes.fabClearance),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = filteredPrograms,
                            key = { it.item.id }
                        ) { found ->
                            val program = found.item
                            ProgramListItem(
                                program = program,
                                includes = found.includes,
                                summary = programSummaries[program.id].describe(),
                                lastDone = lastDoneText(lastDone.programs[program.id]),
                                hasSavedState = savedProgramId == program.id,
                                onEdit = { onNavigateToEdit(program.id) },
                                onExecute = { onNavigateToExecute(program.id) },
                                onResume = { onNavigateToResume(program.id) },
                                onDelete = { viewModel.deleteProgram(program.id) },
                                onDuplicate = { viewModel.duplicateProgram(program.id, copySuffix) },
                                rotationPlace = rotation.indexOf(program.id).takeIf { it >= 0 }?.let { stringResource(R.string.program_rotation_place, it + 1, rotation.size) },
                                onToggleRotation = { if (program.id in rotation) viewModel.removeFromRotation(program.id) else viewModel.addToRotation(program.id) },
                                onPlanDays = { planDaysFor = program.id },
                                onPrint = {
                                    scope.launch {
                                        val result = printProgram(
                                            context as android.app.Activity, program,
                                            viewModel.getProgramExercisesSync(program.id),
                                            viewModel.getProgramLoopsSync(program.id),
                                            exercises.associateBy { it.id },
                                        )
                                        when (result) {
                                            PrintResult.NoPrintService -> viewModel.showSnackbar(UiMessage.PrintUnavailable)
                                            PrintResult.Failed -> viewModel.showSnackbar(UiMessage.PrintFailed)
                                            PrintResult.Started -> Unit
                                        }
                                    }
                                }
                            )
                        }
                        item(key = "starters") {
                            RowGroup {
                                ListRow(
                                    stringResource(R.string.starter_programs_title),
                                    supporting = stringResource(R.string.starter_programs_supporting),
                                    onClick = { showStarters = true },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ProgramListItem(
    program: Program,
    includes: List<String>,
    summary: String,
    lastDone: String?,
    hasSavedState: Boolean,
    onEdit: () -> Unit,
    onExecute: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onPrint: () -> Unit,
    rotationPlace: String?,
    onToggleRotation: () -> Unit,
    onPlanDays: () -> Unit,
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                showDeleteConfirmDialog = true
                false  // Don't dismiss yet, show confirmation dialog first
            } else {
                false
            }
        }
    )

    // Delete confirmation dialog
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.delete_program),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_program_warning, program.name),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDelete()
                    }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { SwipeToDeleteBackground(dismissState, MaterialTheme.shapes.large) },
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true
    ) {
        Box {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEdit),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = MaterialTheme.shapes.large
            ) {
                InfoActionRow(
                    modifier = Modifier.padding(12.dp),
                    info = {
                        Text(
                            text = program.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (summary.isNotEmpty()) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        // Why a search found it, when its own name did not (#278).
                        if (includes.isNotEmpty()) {
                            Text(
                                stringResource(R.string.search_includes, includes.joinToString(", ")),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (lastDone != null) {
                            Text(lastDone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (rotationPlace != null) {
                            Text(rotationPlace, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    actions = {

                    RowMenu(
                        listOf(
                            RowAction(stringResource(R.string.edit_program), AppIcons.Edit, onEdit),
                            RowAction(stringResource(R.string.duplicate_program), AppIcons.Add, onDuplicate),
                            RowAction(
                stringResource(if (rotationPlace != null) R.string.program_rotation_remove else R.string.program_rotation_add),
                AppIcons.Repeat,
                onToggleRotation,
            ),
            RowAction(stringResource(R.string.program_plan_days), AppIcons.Today, onPlanDays),
            RowAction(stringResource(R.string.print_program), AppIcons.Document, onPrint),
                            RowAction(stringResource(R.string.delete_program), AppIcons.Delete, { showDeleteConfirmDialog = true }, destructive = true),
                        )
                    )

                    // Resume button (保存された状態がある場合のみ表示)
                    if (hasSavedState) {
                        Button(
                            onClick = onResume,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 36.dp)
                        ) {
                            Icon(
                                AppIcons.Play,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.nav_resume),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }

                    // Execute button
                    StartButton(onClick = onExecute)
                }
                )
            }

        }
    }
}