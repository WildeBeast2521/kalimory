package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.navigation.startsWorkout
import androidx.compose.foundation.lazy.itemsIndexed
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalEmptyState


import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowMenu
import androidx.compose.foundation.clickable
import io.github.gonbei774.calisthenicsmemory.ui.components.common.InfoActionRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwipeToDeleteBackground
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppFab
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.intervalSummary
import io.github.gonbei774.calisthenicsmemory.ui.screens.train.lastDoneText
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

@Composable
fun IntervalListScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: (Long?) -> Unit,  // null = new program
    onNavigateToExecute: (Long) -> Unit
) {
    val programs by viewModel.intervalPrograms.collectAsState()
    val lastDone by viewModel.lastDone.collectAsState()

    // Load each program's exercises: their count for the row, their names for search (#278).
    val allExercises by viewModel.exercises.collectAsState()
    val exerciseCounts = remember { mutableStateMapOf<Long, Int>() }
    val exerciseNames = remember { mutableStateMapOf<Long, List<String>>() }
    LaunchedEffect(programs, allExercises) {
        val byId = allExercises.associateBy { it.id }
        programs.forEach { program ->
            val exercises = viewModel.getIntervalProgramExercisesSync(program.id)
            exerciseCounts[program.id] = exercises.size
            exerciseNames[program.id] = exercises.mapNotNull { byId[it.exerciseId]?.name }
        }
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.interval_list_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
        floatingActionButton = {
            if (programs.isNotEmpty()) AppFab(onClick = { onNavigateToEdit(null) }, contentDescription = stringResource(R.string.new_interval_program), label = stringResource(R.string.new_interval_program))
        }
    ) { paddingValues ->
        if (programs.isEmpty()) {
            KalEmptyState(
                title = stringResource(R.string.interval_empty),
                body = stringResource(R.string.empty_interval_body),
                actionLabel = stringResource(R.string.new_interval_program),
                onAction = { onNavigateToEdit(null) },
                modifier = Modifier.padding(paddingValues),
            )
        } else {
            val copySuffix = stringResource(R.string.program_copy_suffix)
            var searchQuery by remember { mutableStateOf("") }
            val names = exerciseNames.toMap()
            val filteredPrograms = remember(programs, searchQuery, names) {
                SearchUtils.searchIntervalPrograms(programs, searchQuery) { names[it].orEmpty() }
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
                        // Room for the add button, so it never covers the last row's Play.
                        contentPadding = PaddingValues(bottom = Sizes.fabClearance),
                        verticalArrangement = Arrangement.spacedBy(SegmentGap)
                    ) {
                        itemsIndexed(
                            items = filteredPrograms,
                            key = { _, it -> it.item.id }
                        ) { index, found ->
                            Column(Modifier.animateItem().enterStagger()) {
                                val program = found.item
                                SegmentRow(index, filteredPrograms.size) {
                                IntervalProgramListItem(
                                    program = program,
                                    includes = found.includes,
                                    exerciseCount = exerciseCounts[program.id] ?: 0,
                                    lastDone = lastDoneText(lastDone.intervals[program.id]),
                                    onEdit = { onNavigateToEdit(program.id) },
                                    onExecute = { onNavigateToExecute(program.id) },
                                    onDelete = { viewModel.deleteIntervalProgram(program.id) },
                                    onDuplicate = { viewModel.duplicateIntervalProgram(program.id, copySuffix) }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IntervalProgramListItem(
    program: IntervalProgram,
    includes: List<String>,
    exerciseCount: Int,
    lastDone: String?,
    onEdit: () -> Unit,
    onExecute: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                showDeleteConfirmDialog = true
                false
            } else {
                false
            }
        }
    )

    // Delete confirmation dialog
    if (showDeleteConfirmDialog) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.interval_delete_program),
            message = stringResource(R.string.interval_delete_program_warning, program.name),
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
                        Text(
                            text = program.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = intervalSummary(program, exerciseCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        // Why a search found it, when its own name did not (#278).
                        if (includes.isNotEmpty()) {
                            Text(
                                stringResource(R.string.search_includes, includes.joinToString(", ")),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        // The shape of the interval, to scale: ember work, glacier rest.
                        if (program.workSeconds > 0 && exerciseCount > 0) androidx.compose.foundation.layout.Box(Modifier.padding(vertical = Spacing.xs).clearAndSetSemantics {}) {
                            IntervalTimeline(program.workSeconds, program.restSeconds, program.rounds, program.roundRestSeconds, exerciseCount)
                        }
                        if (lastDone != null) {
                            Text(lastDone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    },
                    actions = {

                    RowMenu(
                        listOf(
                            RowAction(stringResource(R.string.edit_interval_program), AppIcons.Edit, onEdit),
                            RowAction(stringResource(R.string.interval_duplicate), AppIcons.Add, onDuplicate),
                            RowAction(stringResource(R.string.interval_delete_program), AppIcons.Delete, { showDeleteConfirmDialog = true }, destructive = true),
                        )
                    )

                    KalIconButton(AppIcons.Play, stringResource(R.string.start_workout), onExecute, Modifier.startsWorkout())
                }
                )
            }

        }
    }
}
