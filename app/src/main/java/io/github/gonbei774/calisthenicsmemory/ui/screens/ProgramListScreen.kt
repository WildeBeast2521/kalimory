package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.navigation.startsWorkout
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalEmptyState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics


import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowMenu
import androidx.compose.foundation.clickable
import io.github.gonbei774.calisthenicsmemory.ui.components.common.InfoActionRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwipeToDeleteBackground
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppFab
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.describe
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.rememberProgramSummaries
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.icon
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.glyph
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
import io.github.gonbei774.calisthenicsmemory.data.review.MovementFamily
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph

@Composable
fun ProgramListScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (Long?) -> Unit,  // null = new program
    onNavigateToExecute: (Long) -> Unit,
    onNavigateToResume: (Long) -> Unit = onNavigateToExecute  // By default the same as a normal run.
) {
    val programs by viewModel.programs.collectAsState()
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
        topBar = { KalLargeTopBar(title = stringResource(R.string.program_list_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
        floatingActionButton = {
            AppFab(onClick = { onNavigateToEdit(null) }, contentDescription = stringResource(R.string.new_program), label = stringResource(R.string.new_program))
        }
    ) { paddingValues ->
        if (programs.isEmpty()) {
            // Empty state
            KalEmptyState(
                title = stringResource(R.string.program_empty),
                body = stringResource(R.string.empty_program_body),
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
                        verticalArrangement = Arrangement.spacedBy(SegmentGap)
                    ) {
                        // The rotation first, in its order, then the others.
                        val (turns, others) = filteredPrograms.partition { it.item.id in rotation }
                        val headed = searchQuery.isBlank() && turns.isNotEmpty() && others.isNotEmpty()
                        val ordered = turns.sortedBy { rotation.indexOf(it.item.id) } + others
                        items(
                            items = ordered,
                            key = { it.item.id }
                        ) { found ->
                            Column(Modifier.animateItem().enterStagger()) {
                                val program = found.item
                                if (headed && (found == ordered.first() || found == others.first())) {
                                    Text(
                                        stringResource(if (program.id in rotation) R.string.program_rotation_heading else R.string.program_rotation_others),
                                        Modifier.padding(vertical = Spacing.s).semantics { heading() },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                // The days this program is planned on: its own To Do entry (one holding only this program).
                                val planned = todoTasks.firstOrNull { it.type == TodoTask.TYPE_PROGRAM && it.referenceId == program.id && todoItems[it.id].orEmpty().size <= 1 }
                                // Each headed part is a segmented group of its own.
                                val part = if (!headed) ordered else if (program.id in rotation) ordered.take(turns.size) else others
                                SegmentRow(part.indexOf(found), part.size) {
                                ProgramListItem(
                                    program = program,
                                    plannedDays = planned?.takeIf { it.isRepeating() && !it.isCycle() }?.let { task ->
                                        val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
                                        task.getRepeatDayNumbers().joinToString(", ") { java.time.DayOfWeek.of(it).getDisplayName(java.time.format.TextStyle.SHORT, locale) }
                                    },
                                    rotationMembers = rotation.size,
                                    rotationIndex = rotation.indexOf(program.id),
                                    includes = found.includes,
                                    summary = programSummaries[program.id].describe(),
                                    families = programSummaries[program.id]?.families.orEmpty(),
                                    hasSavedState = savedProgramId == program.id,
                                    onEdit = { onNavigateToEdit(program.id) },
                                    onExecute = { onNavigateToExecute(program.id) },
                                    onResume = { onNavigateToResume(program.id) },
                                    onDelete = { viewModel.deleteProgram(program.id) },
                                    onDuplicate = { viewModel.duplicateProgram(program.id, copySuffix) },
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
                            }
                        }
                        item(key = "starters") {
                            KalListGroup(1, Modifier.padding(top = Spacing.l)) { _, shapes ->
                                KalListRow(
                                    stringResource(R.string.starter_programs_title), shapes, { showStarters = true },
                                    supporting = stringResource(R.string.starter_programs_supporting),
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
    families: List<MovementFamily>,
    hasSavedState: Boolean,
    onEdit: () -> Unit,
    onExecute: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onPrint: () -> Unit,
    plannedDays: String?,
    rotationMembers: Int,
    rotationIndex: Int,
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
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_program),
            message = stringResource(R.string.delete_program_warning, program.name),
            onConfirm = {
                showDeleteConfirmDialog = false
                onDelete()
            },
            onDismiss = { showDeleteConfirmDialog = false },
        )
    }

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = { SwipeToDeleteBackground(dismissState, rowShape()) },
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true
    ) {
        Box {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onEdit),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                shape = rowShape()
            ) {
                InfoActionRow(
                    modifier = Modifier.padding(12.dp),
                    info = {
                        if (families.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                            families.forEach { KalPatternGlyph(it.glyph(), it.icon(), size = 24.dp) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
                            if (rotationIndex >= 0) RotationChip(rotationIndex, rotationMembers)
                            Text(
                                text = program.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val line = plannedDays ?: summary
                        if (line.isNotEmpty()) {
                            Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        // Why a search found it, when its own name did not (#278).
                        if (includes.isNotEmpty()) {
                            Text(
                                stringResource(R.string.search_includes, includes.joinToString(", ")),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    actions = {

                    RowMenu(
                        listOf(
                            RowAction(stringResource(R.string.edit_program), AppIcons.Edit, onEdit),
                            RowAction(stringResource(R.string.duplicate_program), AppIcons.Copy, onDuplicate),
                            RowAction(
                stringResource(if (rotationIndex >= 0) R.string.program_rotation_remove else R.string.program_rotation_add),
                AppIcons.Repeat,
                onToggleRotation,
            ),
            RowAction(stringResource(R.string.program_plan_days), AppIcons.Today, onPlanDays),
            RowAction(stringResource(R.string.print_program), AppIcons.Document, onPrint),
                            RowAction(stringResource(R.string.delete_program), AppIcons.Delete, { showDeleteConfirmDialog = true }, destructive = true),
                        )
                    )

                    // Resume button (only with a saved state).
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

                    KalIconButton(AppIcons.Play, stringResource(R.string.start_workout), onExecute, Modifier.startsWorkout())
                }
                )
            }

        }
    }
}
/** This program's turn in the rotation (docs/ux.md). */
@Composable
private fun RotationChip(index: Int, members: Int) {
    val spoken = stringResource(R.string.program_rotation_place, index + 1, members)
    androidx.compose.material3.Surface(
        modifier = Modifier.clearAndSetSemantics { contentDescription = spoken },
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) { Text("${index + 1}", Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs), style = MaterialTheme.typography.labelMedium) }
}
