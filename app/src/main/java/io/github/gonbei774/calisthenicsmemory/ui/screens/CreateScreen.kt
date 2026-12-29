package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareAlertDialog
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.gonbei774.calisthenicsmemory.ui.components.common.jsonSaver
import io.github.gonbei774.calisthenicsmemory.ui.components.common.expandedState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalEmptyState
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseListRow
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGap
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalMenuEntry
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.data.v2.lastResults
import androidx.compose.material3.Icon
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDropdownMenu
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestructiveButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppFab
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import sh.calvin.reorderable.ReorderableColumn
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onOpenExercise: (Long) -> Unit = {},
    editExerciseId: Long? = null,
    onEditShown: () -> Unit = {},
) {
    val hierarchicalData by viewModel.hierarchicalExercises.collectAsState()
    val expandedGroups by viewModel.expandedGroups.collectAsState()

    // The open form is kept with what was typed into it, also when Android recreates the screen.
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingExercise by rememberSaveable(stateSaver = jsonSaver()) { mutableStateOf<Exercise?>(null) }
    var addToGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf<Exercise?>(null) }
    var showGroupMenu by remember { mutableStateOf<String?>(null) }
    // Arriving from an exercise's Edit opens its editor straight away.
    androidx.compose.runtime.LaunchedEffect(editExerciseId, hierarchicalData) {
        val target = editExerciseId ?: return@LaunchedEffect
        val found = hierarchicalData.flatMap { it.exercises }.firstOrNull { it.id == target } ?: return@LaunchedEffect
        editingExercise = found
        showAddDialog = true
        onEditShown()
    }
    var showGroupEditDialog by remember { mutableStateOf<String?>(null) }
    var showGroupDeleteDialog by remember { mutableStateOf<String?>(null) }

    // Search state
    var searchQuery by remember { mutableStateOf("") }
    // Groups are found by the names shown on their cards, "Favorite" and "No group" included (#278).
    val favoriteLabel = stringResource(R.string.favorite)
    val noGroupLabel = stringResource(R.string.no_group)
    val searchResults = remember(hierarchicalData, searchQuery, favoriteLabel, noGroupLabel) {
        SearchUtils.searchHierarchicalExercises(hierarchicalData, searchQuery) { name ->
            when (name) {
                TrainingViewModel.FAVORITE_GROUP_KEY -> favoriteLabel
                null -> noGroupLabel
                else -> name
            }
        }
    }

    // A group's menu, shown beside its own button (ExpandableGroupCard), not at the screen's corner.
    val groupMenuEntries: @Composable (String) -> List<KalMenuEntry> = { groupName ->
        listOfNotNull(
            if (groupName != TrainingViewModel.FAVORITE_GROUP_KEY) KalMenuEntry(stringResource(R.string.add_exercise_to_group), AppIcons.Add, { addToGroup = groupName; showAddDialog = true; showGroupMenu = null }) else null,
            KalMenuEntry(stringResource(R.string.rename_group), AppIcons.Edit, { showGroupEditDialog = groupName; showGroupMenu = null }),
            KalMenuEntry(stringResource(R.string.delete_group), AppIcons.Delete, { showGroupDeleteDialog = groupName; showGroupMenu = null }, destructive = true),
        )
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.library_exercises), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
        floatingActionButton = {
            AppFab(onClick = { showAddDialog = true }, contentDescription = stringResource(R.string.add), label = stringResource(R.string.new_exercise))
        }
    ) { paddingValues ->
        if (hierarchicalData.isEmpty()) {
            KalEmptyState(
                title = stringResource(R.string.no_exercises_yet_workout),
                body = stringResource(R.string.empty_exercise_body),
                actionLabel = stringResource(R.string.guide_add_exercise),
                onAction = { showAddDialog = true },
                modifier = Modifier.padding(paddingValues),
            )
        } else {
            // The hierarchy in three parts:
            val favoriteGroup = hierarchicalData.firstOrNull {
                it.groupName == TrainingViewModel.FAVORITE_GROUP_KEY
            }
            val regularGroups = hierarchicalData.filter {
                it.groupName != null && it.groupName != TrainingViewModel.FAVORITE_GROUP_KEY
            }
            val ungroupedGroup = hierarchicalData.firstOrNull { it.groupName == null }

            val lazyListState = rememberLazyListState()
            val isSearching = searchQuery.isNotBlank()
            val headerCount = if (!isSearching && favoriteGroup != null) 1 else 0

            val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
                val fromIndex = from.index - headerCount
                val toIndex = to.index - headerCount
                if (fromIndex >= 0 && toIndex >= 0 &&
                    fromIndex < regularGroups.size && toIndex < regularGroups.size) {
                    viewModel.reorderGroups(fromIndex, toIndex)
                }
            }

            // Scroll to top when search results change
            LaunchedEffect(searchQuery, searchResults) {
                if (searchQuery.isNotBlank() && searchResults.isNotEmpty()) {
                    lazyListState.scrollToItem(0)
                }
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
                    modifier = Modifier.padding(bottom = 16.dp),
                )

                LazyColumn(
                    state = lazyListState,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = Sizes.fabClearance),
                    verticalArrangement = Arrangement.spacedBy(SegmentGap)
                ) {
                    val groupTotal = (if (favoriteGroup != null) 1 else 0) + regularGroups.size + (if (ungroupedGroup != null) 1 else 0)
                    if (isSearching) {
                        // Search results (hierarchical)
                        if (searchResults.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(R.string.no_results),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        } else {
                            searchResults.forEach { group ->
                                val groupKey = group.groupName ?: TrainingViewModel.NO_GROUP_KEY
                                item(key = "search_$groupKey") {
                                    ExpandableGroupCard(
                                        group = group,
                                        isExpanded = true,
                                        onExpandToggle = { },
                                        onGroupMenuClick = { },
                                        reorderable = false,
                                        showGroupMenu = false,
                                        onExerciseOpen = { onOpenExercise(it.id) },
                                        onExerciseEdit = { exercise ->
                                            editingExercise = exercise
                                            showAddDialog = true
                                        },
                                        onExerciseDelete = { exercise ->
                                            showDeleteDialog = exercise
                                        },
                                        viewModel = viewModel
                                    )
                                }
                            }
                        }
                    } else {
                        // the favourites group (fixed place),
                        if (favoriteGroup != null) {
                            item(key = "favorite") {
                                ExpandableGroupCard(
                                    position = 0, total = groupTotal,
                                    group = favoriteGroup,
                                    isExpanded = TrainingViewModel.FAVORITE_GROUP_KEY in expandedGroups,
                                    onExpandToggle = {
                                        viewModel.toggleGroupExpansion(TrainingViewModel.FAVORITE_GROUP_KEY)
                                    },
                                    menuExpanded = showGroupMenu != null && showGroupMenu == favoriteGroup.groupName,
                                    onMenuDismiss = { showGroupMenu = null },
                                    menuEntries = { favoriteGroup.groupName?.let { groupMenuEntries(it) } ?: emptyList() },
                                    onGroupMenuClick = {
                                        showGroupMenu = favoriteGroup.groupName
                                    },
                                    onExerciseOpen = { onOpenExercise(it.id) },
                                    onExerciseEdit = { exercise ->
                                        editingExercise = exercise
                                        showAddDialog = true
                                    },
                                    onExerciseDelete = { exercise ->
                                        showDeleteDialog = exercise
                                    },
                                    viewModel = viewModel
                                )
                            }
                        }

                        // ordinary groups (reorderable),
                        items(
                            count = regularGroups.size,
                            key = { index -> "group_${regularGroups[index].groupName}" }
                        ) { index ->
                            val group = regularGroups[index]
                            ReorderableItem(reorderableLazyListState, key = "group_${group.groupName}") {
                                ExpandableGroupCard(
                                    position = index + (if (favoriteGroup != null) 1 else 0), total = groupTotal,
                                    group = group,
                                    isExpanded = group.groupName!! in expandedGroups,
                                    onExpandToggle = {
                                        viewModel.toggleGroupExpansion(group.groupName!!)
                                    },
                                    menuExpanded = showGroupMenu != null && showGroupMenu == group.groupName,
                                    onMenuDismiss = { showGroupMenu = null },
                                    menuEntries = { group.groupName?.let { groupMenuEntries(it) } ?: emptyList() },
                                    onGroupMenuClick = {
                                        showGroupMenu = group.groupName
                                    },
                                    onExerciseOpen = { onOpenExercise(it.id) },
                                    onExerciseEdit = { exercise ->
                                        editingExercise = exercise
                                        showAddDialog = true
                                    },
                                    onExerciseDelete = { exercise ->
                                        showDeleteDialog = exercise
                                    },
                                    viewModel = viewModel,
                                    dragHandle = { Modifier.longPressDraggableHandle().moveActions(index, regularGroups.size, viewModel::reorderGroups) }
                                )
                            }
                        }

                        // and no group (fixed place).
                        if (ungroupedGroup != null) {
                            item(key = "ungrouped") {
                                ExpandableGroupCard(
                                    position = groupTotal - 1, total = groupTotal,
                                    group = ungroupedGroup,
                                    isExpanded = TrainingViewModel.NO_GROUP_KEY in expandedGroups,
                                    onExpandToggle = {
                                        viewModel.toggleGroupExpansion(TrainingViewModel.NO_GROUP_KEY)
                                    },
                                    menuExpanded = showGroupMenu != null && showGroupMenu == ungroupedGroup.groupName,
                                    onMenuDismiss = { showGroupMenu = null },
                                    menuEntries = { ungroupedGroup.groupName?.let { groupMenuEntries(it) } ?: emptyList() },
                                    onGroupMenuClick = {
                                        showGroupMenu = ungroupedGroup.groupName
                                    },
                                    onExerciseOpen = { onOpenExercise(it.id) },
                                    onExerciseEdit = { exercise ->
                                        editingExercise = exercise
                                        showAddDialog = true
                                    },
                                    onExerciseDelete = { exercise ->
                                        showDeleteDialog = exercise
                                    },
                                    viewModel = viewModel
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        UnifiedAddDialog(
            exercise = editingExercise,
            presetGroup = addToGroup,
            viewModel = viewModel,
            onDismiss = {
                showAddDialog = false
                editingExercise = null
                addToGroup = null
            }
        )
    }



    showGroupEditDialog?.let { oldName ->
        GroupEditDialog(
            oldName = oldName,
            onDismiss = { showGroupEditDialog = null },
            onConfirm = { newName ->
                viewModel.renameGroup(oldName, newName)
                showGroupEditDialog = null
            }
        )
    }

    showGroupDeleteDialog?.let { groupName ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_group_title),
            message = stringResource(R.string.delete_group_confirm_message, groupName),
            onConfirm = {
                viewModel.deleteGroup(groupName)
                showGroupDeleteDialog = null
            },
            onDismiss = { showGroupDeleteDialog = null },
        )
    }

    showDeleteDialog?.let { exercise ->
        ExerciseDeleteDialog(viewModel, exercise, onDismiss = { showDeleteDialog = null })
    }
}

/** The one confirmation for deleting an exercise: what goes with it, then delete. Used by the list and the exercise's page. */
@Composable
internal fun ExerciseDeleteDialog(viewModel: TrainingViewModel, exercise: Exercise, onDismiss: () -> Unit, onDeleted: () -> Unit = {}) {
    val loadedImpact by viewModel.deleteImpact.collectAsState()
    LaunchedEffect(exercise.id) { viewModel.loadDeleteImpact(exercise) }
    // Deleting removes the exercise's records for good: confirm only once its own counts are read.
    val deleteImpact = loadedImpact?.takeIf { it.exerciseId == exercise.id }

    val dismiss = {
        onDismiss()
        viewModel.clearDeleteImpact()
    }
    SyncAwareAlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.delete_exercise_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.delete_exercise_confirm_title, exercise.name))
                if (deleteImpact != null) {
                    Spacer(Modifier.height(12.dp))
                    if (deleteImpact.keptSets > 0) Text(stringResource(R.string.delete_exercise_kept_sets, deleteImpact.keptSets))
                    if (deleteImpact.recordCount > 0 || deleteImpact.keptSets == 0) {
                        Text(stringResource(R.string.delete_exercise_record_count, deleteImpact.recordCount))
                    }
                }

                val programNames = deleteImpact?.programNames ?: emptyList()
                val intervalNames = deleteImpact?.intervalNames ?: emptyList()
                if (programNames.isNotEmpty() || intervalNames.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.delete_exercise_in_use))
                    if (programNames.isNotEmpty()) {
                        Text(
                            stringResource(
                                R.string.delete_exercise_used_in_programs,
                                programNames.joinToString(", ")
                            )
                        )
                    }
                    if (intervalNames.isNotEmpty()) {
                        Text(
                            stringResource(
                                R.string.delete_exercise_used_in_intervals,
                                intervalNames.joinToString(", ")
                            )
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.delete_exercise_removed_note))
                }
            }
        },
        confirmButton = {
            KalDestructiveButton(stringResource(R.string.delete), {
                    viewModel.deleteExercise(exercise)
                    dismiss()
                    onDeleted()
                }, enabled = deleteImpact != null)
        },
        dismissButton = {
            KalOutlinedButton(stringResource(R.string.cancel), dismiss)
        }
    )
}

@Composable
fun ExpandableGroupCard(
    group: TrainingViewModel.GroupWithExercises,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    onGroupMenuClick: () -> Unit,
    menuExpanded: Boolean = false,
    onMenuDismiss: () -> Unit = {},
    menuEntries: @Composable () -> List<KalMenuEntry> = { emptyList() },
    onExerciseEdit: (Exercise) -> Unit,
    onExerciseOpen: (Exercise) -> Unit = onExerciseEdit,
    onExerciseDelete: (Exercise) -> Unit,
    viewModel: TrainingViewModel,
    dragHandle: (@Composable () -> Modifier)? = null,
    // Search results show only some of a group's exercises: reordering them, or the group's menu,
    // would act on the whole group by positions in the filtered list.
    reorderable: Boolean = true,
    showGroupMenu: Boolean = true,
    // Place in the list of groups: collapsed groups form one segmented list.
    position: Int = 0,
    total: Int = 1,
) {
    val results = viewModel.history.collectAsState().value
    val last = remember(results) { lastResults(results) }
    val title = when (group.groupName) {
        TrainingViewModel.FAVORITE_GROUP_KEY -> stringResource(R.string.favorite)
        null -> stringResource(R.string.no_group)
        else -> group.groupName
    }
    Column(verticalArrangement = Arrangement.spacedBy(SegmentGap)) {
        KalListRow(
            headline = title,
            supporting = pluralStringResource(R.plurals.exercise_count, group.exercises.size, group.exercises.size),
            shapes = ListItemDefaults.segmentedShapes(if (isExpanded) 0 else position, if (isExpanded) group.exercises.size + 1 else total),
            onClick = onExpandToggle,
            // A long press drags the group to a new place.
            modifier = (if (dragHandle != null) dragHandle() else Modifier).expandedState(isExpanded),
            leading = { Icon(if (isExpanded) AppIcons.ExpandMore else AppIcons.Forward, contentDescription = null) },
            // Favourites are a view of other groups: renaming or deleting them did nothing but report success.
            trailing = if (group.groupName != null && group.groupName != TrainingViewModel.FAVORITE_GROUP_KEY && showGroupMenu) {
                {
                    Box {
                        KalIconButton(AppIcons.More, stringResource(R.string.menu), onGroupMenuClick)
                        KalDropdownMenu(expanded = menuExpanded, onDismissRequest = onMenuDismiss, entries = menuEntries())
                    }
                }
            } else null,
        )

        AnimatedVisibility(visible = isExpanded, enter = expandVertically(), exit = shrinkVertically()) {
            // The favourites group cannot be reordered.
            val canReorder = reorderable && group.groupName != TrainingViewModel.FAVORITE_GROUP_KEY && group.exercises.size > 1
            fun move(from: Int, to: Int) = viewModel.reorderExercises(groupName = group.groupName, fromIndex = from, toIndex = to)

            ReorderableColumn(
                list = group.exercises,
                onSettle = { from, to -> if (canReorder) move(from, to) },
                verticalArrangement = Arrangement.spacedBy(SegmentGap),
            ) { index, exercise, _ ->
                key(exercise.id) {
                    ReorderableItem {
                        val rowModifier = if (!canReorder) Modifier else Modifier
                            .longPressDraggableHandle()
                            .moveActions(index, group.exercises.size, ::move)
                        ExerciseListRow(
                            exercise = exercise,
                            last = last[exercise.id],
                            shapes = ListItemDefaults.segmentedShapes(index + 1, group.exercises.size + 1),
                            modifier = rowModifier,
                            onOpen = { onExerciseOpen(exercise) },
                            onEdit = { onExerciseEdit(exercise) },
                            onDelete = { onExerciseDelete(exercise) },
                        )
                    }
                }
            }
        }
    }
}

/** Move up and Move down for a screen reader, which cannot drag the row to a new place. */
@Composable
private fun Modifier.moveActions(index: Int, count: Int, move: (from: Int, to: Int) -> Unit): Modifier {
    val up = stringResource(R.string.move_up)
    val down = stringResource(R.string.move_down)
    return semantics {
        customActions = listOfNotNull(
            if (index > 0) CustomAccessibilityAction(up) { move(index, index - 1); true } else null,
            if (index < count - 1) CustomAccessibilityAction(down) { move(index, index + 1); true } else null,
        )
    }
}
