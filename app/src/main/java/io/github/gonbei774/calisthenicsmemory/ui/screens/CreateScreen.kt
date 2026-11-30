package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.material3.ExperimentalMaterial3Api
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.keyboardInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.LabelledNumberStepper
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.muscleLabel
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import androidx.compose.ui.semantics.heading
import androidx.compose.material3.FilterChip
import io.github.gonbei774.calisthenicsmemory.ui.components.common.NumberStepper
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseBadges
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EmptyState
import io.github.gonbei774.calisthenicsmemory.util.TextLimits
import androidx.compose.runtime.mutableIntStateOf
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppFab
import io.github.gonbei774.calisthenicsmemory.ui.components.targetText
import androidx.compose.foundation.layout.ColumnScope
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmSearchField
import io.github.gonbei774.calisthenicsmemory.ui.components.common.TopBarAction
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
import io.github.gonbei774.calisthenicsmemory.ui.components.common.screenBottomInsets
import io.github.gonbei774.calisthenicsmemory.ui.components.common.DialogSystemBars
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConnectedChoices
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import sh.calvin.reorderable.ReorderableColumn
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(
    viewModel: TrainingViewModel,
    onNavigateBack: () -> Unit,
    onOpenExercise: (Long) -> Unit = {},
) {
    val hierarchicalData by viewModel.hierarchicalExercises.collectAsState()
    val expandedGroups by viewModel.expandedGroups.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<Exercise?>(null) }
    var addToGroup by remember { mutableStateOf<String?>(null) }
    var showDeleteDialog by remember { mutableStateOf<Exercise?>(null) }
    var showGroupMenu by remember { mutableStateOf<String?>(null) }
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
    val groupMenuItems: @Composable ColumnScope.(String) -> Unit = { groupName ->
        if (groupName != TrainingViewModel.FAVORITE_GROUP_KEY) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.add_exercise_to_group)) },
                onClick = {
                    addToGroup = groupName
                    showAddDialog = true
                    showGroupMenu = null
                }
            )
        }
        DropdownMenuItem(
            text = { Text(stringResource(R.string.rename_group)) },
            onClick = {
                showGroupEditDialog = groupName
                showGroupMenu = null
            }
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.delete_group), color = MaterialTheme.colorScheme.error) },
            onClick = {
                showGroupDeleteDialog = groupName
                showGroupMenu = null
            }
        )
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { CalmTopBar(title = stringResource(R.string.library_exercises), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
        floatingActionButton = {
            AppFab(onClick = { showAddDialog = true }, contentDescription = stringResource(R.string.add))
        }
    ) { paddingValues ->
        if (hierarchicalData.isEmpty()) {
            EmptyState(
                text = stringResource(R.string.no_exercises_yet_workout),
                actionLabel = stringResource(R.string.guide_add_exercise),
                onAction = { showAddDialog = true },
                modifier = Modifier.padding(paddingValues),
            )
        } else {
            // 階層データを3つに分離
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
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
                                val groupKey = group.groupName ?: "ungrouped"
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
                        // お気に入りグループ（固定位置）
                        if (favoriteGroup != null) {
                            item(key = "favorite") {
                                ExpandableGroupCard(
                                    group = favoriteGroup,
                                    isExpanded = TrainingViewModel.FAVORITE_GROUP_KEY in expandedGroups,
                                    onExpandToggle = {
                                        viewModel.toggleGroupExpansion(TrainingViewModel.FAVORITE_GROUP_KEY)
                                    },
                                    menuExpanded = showGroupMenu != null && showGroupMenu == favoriteGroup.groupName,
                                    onMenuDismiss = { showGroupMenu = null },
                                    menuContent = { favoriteGroup.groupName?.let { groupMenuItems(it) } },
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

                        // 通常グループ（並び替え可能）
                        items(
                            count = regularGroups.size,
                            key = { index -> "group_${regularGroups[index].groupName}" }
                        ) { index ->
                            val group = regularGroups[index]
                            ReorderableItem(reorderableLazyListState, key = "group_${group.groupName}") { isDragging ->
                                val elevation by animateDpAsState(
                                    targetValue = if (isDragging) 4.dp else 0.dp,
                                    label = "elevation"
                                )
                                ExpandableGroupCard(
                                    group = group,
                                    isExpanded = group.groupName!! in expandedGroups,
                                    onExpandToggle = {
                                        viewModel.toggleGroupExpansion(group.groupName!!)
                                    },
                                    menuExpanded = showGroupMenu != null && showGroupMenu == group.groupName,
                                    onMenuDismiss = { showGroupMenu = null },
                                    menuContent = { group.groupName?.let { groupMenuItems(it) } },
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
                                    isDragging = isDragging,
                                    elevation = elevation,
                                    dragHandle = { Modifier.longPressDraggableHandle() }
                                )
                            }
                        }

                        // グループなし（固定位置）
                        if (ungroupedGroup != null) {
                            item(key = "ungrouped") {
                                ExpandableGroupCard(
                                    group = ungroupedGroup,
                                    isExpanded = "ungrouped" in expandedGroups,
                                    onExpandToggle = {
                                        viewModel.toggleGroupExpansion("ungrouped")
                                    },
                                    menuExpanded = showGroupMenu != null && showGroupMenu == ungroupedGroup.groupName,
                                    onMenuDismiss = { showGroupMenu = null },
                                    menuContent = { ungroupedGroup.groupName?.let { groupMenuItems(it) } },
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

    // 追加/編集ダイアログ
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



    // グループ編集ダイアログ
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

    // グループ削除確認ダイアログ
    showGroupDeleteDialog?.let { groupName ->
        AlertDialog(
            onDismissRequest = { showGroupDeleteDialog = null },
            title = { Text(stringResource(R.string.delete_group_title)) },
            text = { Text(stringResource(R.string.delete_group_confirm_message, groupName)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteGroup(groupName)
                        showGroupDeleteDialog = null
                    }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showGroupDeleteDialog = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // 種目削除確認ダイアログ
    showDeleteDialog?.let { exercise ->
        val loadedImpact by viewModel.deleteImpact.collectAsState()
        LaunchedEffect(exercise.id) { viewModel.loadDeleteImpact(exercise) }
        // Deleting removes the exercise's records for good: confirm only once its own counts are read.
        val deleteImpact = loadedImpact?.takeIf { it.exerciseId == exercise.id }

        val dismiss = {
            showDeleteDialog = null
            viewModel.clearDeleteImpact()
        }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.delete_exercise_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.delete_exercise_confirm_title, exercise.name))
                    if (deleteImpact != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(stringResource(R.string.delete_exercise_record_count, deleteImpact.recordCount))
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
                Button(
                    onClick = {
                        viewModel.deleteExercise(exercise)
                        dismiss()
                    },
                    enabled = deleteImpact != null, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = dismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

// 階層表示カード
@Composable
fun ExpandableGroupCard(
    group: TrainingViewModel.GroupWithExercises,
    isExpanded: Boolean,
    onExpandToggle: () -> Unit,
    onGroupMenuClick: () -> Unit,
    menuExpanded: Boolean = false,
    onMenuDismiss: () -> Unit = {},
    menuContent: @Composable ColumnScope.() -> Unit = {},
    onExerciseEdit: (Exercise) -> Unit,
    onExerciseOpen: (Exercise) -> Unit = onExerciseEdit,
    onExerciseDelete: (Exercise) -> Unit,
    viewModel: TrainingViewModel,
    isDragging: Boolean = false,
    elevation: Dp = 0.dp,
    dragHandle: (@Composable () -> Modifier)? = null,
    // Search results show only some of a group's exercises: reordering them, or the group's menu,
    // would act on the whole group by positions in the filtered list.
    reorderable: Boolean = true,
    showGroupMenu: Boolean = true,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = elevation)
    ) {
        Column {
            // グループヘッダー
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent,
                onClick = onExpandToggle
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        // ドラッグハンドル（通常グループのみ）
                        if (dragHandle != null) {
                            Icon(
                                imageVector = AppIcons.DragHandle,
                                contentDescription = stringResource(R.string.todo_drag_to_reorder),
                                tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(24.dp)
                                    .then(dragHandle())
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) AppIcons.ExpandMore else AppIcons.Forward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (group.groupName) {
                                TrainingViewModel.FAVORITE_GROUP_KEY -> stringResource(R.string.favorite)
                                null -> stringResource(R.string.no_group)
                                else -> group.groupName
                            },
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = pluralStringResource(R.plurals.exercise_count, group.exercises.size, group.exercises.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Favourites are a view of other groups: renaming or deleting them did nothing but report success.
                    if (group.groupName != null && group.groupName != TrainingViewModel.FAVORITE_GROUP_KEY && showGroupMenu) {
                        Box {
                            IconButton(
                                onClick = onGroupMenuClick,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    AppIcons.More,
                                    contentDescription = stringResource(R.string.menu),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            DropdownMenu(expanded = menuExpanded, onDismissRequest = onMenuDismiss) {
                                menuContent()
                            }
                        }
                    }
                }
            }

            // 種目リスト
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                // お気に入りグループでは並び替え不可
                val isFavoriteGroup = group.groupName == TrainingViewModel.FAVORITE_GROUP_KEY
                val canReorder = reorderable && !isFavoriteGroup

                ReorderableColumn(
                    list = group.exercises,
                    onSettle = { fromIndex, toIndex ->
                        if (canReorder) {
                            viewModel.reorderExercises(
                                groupName = group.groupName,
                                fromIndex = fromIndex,
                                toIndex = toIndex
                            )
                        }
                    },
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) { index, exercise, isDragging ->
                    key(exercise.id) {
                        ReorderableItem {
                            val elevation by animateDpAsState(
                                targetValue = if (isDragging) 4.dp else 0.dp,
                                label = "elevation"
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // ドラッグハンドル（お気に入りグループ以外で表示）
                                if (canReorder) {
                                    Icon(
                                        imageVector = AppIcons.DragHandle,
                                        contentDescription = stringResource(R.string.todo_drag_to_reorder),
                                        tint = if (isDragging) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .longPressDraggableHandle()
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                // 種目アイテム（カードのタップで編集）
                                Card(
                                    onClick = { onExerciseOpen(exercise) },
                                    modifier = Modifier.weight(1f),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerHigh
                                    ),
                                    shape = MaterialTheme.shapes.extraSmall,
                                    elevation = CardDefaults.cardElevation(defaultElevation = elevation)
                                ) {
                                    ExerciseItemCompactContent(
                                        exercise = exercise,
                                        onEdit = { onExerciseEdit(exercise) },
                                        onDelete = { onExerciseDelete(exercise) }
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

// 種目アイテムの内容部分（Card内で使用）
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseItemCompactContent(
    exercise: Exercise,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                ExerciseBadges(exercise)

                // 有効化している記録オプション（荷重/距離/アシスト）
                if (exercise.weightTrackingEnabled) {
                    Text(
                        text = stringResource(R.string.legend_weight),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (exercise.distanceTrackingEnabled) {
                    Text(
                        text = stringResource(R.string.legend_distance),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (exercise.assistanceTrackingEnabled) {
                    Text(
                        text = stringResource(R.string.legend_assistance),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = Pink600
                    )
                }
            }

            // 課題バッジ
            if (exercise.targetSets != null && exercise.targetValue != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = targetText(
                            exercise.targetSets!!,
                            exercise.targetValue!!,
                            dynamic = exercise.type == "Dynamic",
                            unilateral = exercise.laterality == "Unilateral",
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Box {
            var menuExpanded by remember { mutableStateOf(false) }
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    AppIcons.More,
                    contentDescription = stringResource(R.string.menu),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.edit)) },
                    onClick = {
                        menuExpanded = false
                        onEdit()
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

// 統一追加ダイアログ（種目とグループの両方に対応）- フルスクリーン版
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedAddDialog(
    exercise: Exercise?,
    presetGroup: String? = null,
    viewModel: TrainingViewModel,
    onDismiss: () -> Unit
) {
    val groups by viewModel.groups.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val existingGroupNames = remember(groups) { groups.map { it.name }.sorted() }

    // 作成種類（新規作成時のみ使用）
    var creationType by remember { mutableStateOf(if (exercise != null) "exercise" else "exercise") }

    // 種目用の状態
    var exerciseName by remember { mutableStateOf(exercise?.name ?: "") }
    var selectedType by remember { mutableStateOf(exercise?.type ?: "Dynamic") }
    var selectedLaterality by remember { mutableStateOf(exercise?.laterality ?: "Bilateral") }
    var selectedGroup by remember { mutableStateOf(exercise?.group ?: presetGroup) }
    // The stored level (0 = not set) is kept unless the slider is moved: turning the target off used to
    // wipe it, and a stored 0 came back as 1, a value nobody chose.
    val storedLevel = exercise?.sortOrder ?: 0
    // 0 is "not set"; a level nobody chose is never saved.
    var selectedLevel by remember { mutableIntStateOf(storedLevel.coerceIn(0, 10)) }
    var levelChanged by remember { mutableStateOf(false) }
    var showGroupDropdown by remember { mutableStateOf(false) }
    var newGroupName by remember { mutableStateOf("") }
    var isCreatingNewGroup by remember { mutableStateOf(false) }

    // お気に入り状態（ローカル管理でリアルタイム反映）
    var isFavorite by remember { mutableStateOf(exercise?.isFavorite ?: false) }

    // 課題設定用の状態
    var hasTarget by remember { mutableStateOf(exercise?.targetSets != null && exercise.targetValue != null) }
    var targetSets by remember { mutableStateOf(exercise?.targetSets?.toString() ?: "") }
    var targetValue by remember { mutableStateOf(exercise?.targetValue?.toString() ?: "") }

    // タイマー設定用の状態
    var repDuration by remember { mutableStateOf(exercise?.repDuration?.toString() ?: "") }
    var restInterval by remember { mutableStateOf(exercise?.restInterval?.toString() ?: "") }

    // 説明文の状態
    var description by remember { mutableStateOf(exercise?.description ?: "") }

    // The muscles chosen for an own exercise; a catalogue exercise keeps its step's, fixed (ADR 0014).
    var primaryMuscles by remember { mutableStateOf(exercise?.primaryMuscles ?: emptySet()) }
    var secondaryMuscles by remember { mutableStateOf(exercise?.secondaryMuscles ?: emptySet()) }
    val choosesMuscles = exercise?.catalogId?.let { Catalogue.step(it) } == null

    // トラッキング設定用の状態
    var distanceTrackingEnabled by remember { mutableStateOf(exercise?.distanceTrackingEnabled ?: false) }
    var weightTrackingEnabled by remember { mutableStateOf(exercise?.weightTrackingEnabled ?: false) }
    var assistanceTrackingEnabled by remember { mutableStateOf(exercise?.assistanceTrackingEnabled ?: false) }
    // The share of body weight a rep lifts (ADR 0016): blank until chosen, kept if the type changes, used for reps only.
    var bodyWeightPercent by remember { mutableStateOf(exercise?.bodyWeightPercent?.toString() ?: "") }

    // グループ用の状態
    var groupName by remember { mutableStateOf("") }
    // Add stays enabled; tapping it with something missing marks the fields instead of doing nothing.
    var triedToSave by remember { mutableStateOf(false) }

    val isDuplicate = remember(exerciseName, selectedType, exercises, exercise) {
        if (exerciseName.isBlank()) {
            false
        } else {
            exercises.any { ex ->
                ex.id != exercise?.id &&
                        ex.name.equals(exerciseName, ignoreCase = true) &&
                        ex.type == selectedType
            }
        }
    }

    val isGroupDuplicate = remember(groupName, groups) {
        if (groupName.isBlank()) {
            false
        } else {
            groups.any { it.name.equals(groupName, ignoreCase = true) }
        }
    }

    // Stored text is never blocked: a name longer than the limit can still be edited and saved (TextLimits).
    val nameLimit = TextLimits.allowed(TextLimits.EXERCISE_NAME, exercise?.name)
    val descriptionLimit = TextLimits.allowed(TextLimits.DESCRIPTION, exercise?.description)
    val isExerciseNameValid = exerciseName.isNotBlank() && exerciseName.length <= nameLimit && !isDuplicate
    val isGroupNameValid = groupName.isNotBlank() && groupName.length <= TextLimits.GROUP_NAME && !isGroupDuplicate

    // A target needs both sets and reps (or seconds); half of one used to be saved silently.
    val targetHalfFilled = isTargetHalfFilled(hasTarget, targetSets, targetValue)
    val isFormValid = when {
        creationType == "group" && exercise == null -> isGroupNameValid
        else -> isExerciseNameValid && (!isCreatingNewGroup || newGroupName.isNotBlank()) && !targetHalfFilled
    }

    // 保存処理
    val onSave: () -> Unit = {
        when {
            // グループ作成
            creationType == "group" && exercise == null && isGroupNameValid -> {
                viewModel.createGroup(groupName)
                onDismiss()
            }
            // 種目編集
            exercise != null && isExerciseNameValid -> {
                val finalGroup = if (isCreatingNewGroup && newGroupName.isNotBlank()) {
                    viewModel.createGroup(newGroupName)
                    newGroupName
                } else {
                    selectedGroup
                }

                val finalTargetSets = if (hasTarget) targetSets.toIntOrNull() else null
                val finalTargetValue = if (hasTarget) targetValue.toIntOrNull() else null
                val finalSortOrder = levelToSave(levelChanged, selectedLevel, storedLevel)
                val finalRepDuration = repDuration.toIntOrNull()
                val finalRestInterval = restInterval.toIntOrNull()

                viewModel.updateExercise(
                    exercise.copy(
                        name = exerciseName,
                        type = selectedType,
                        laterality = selectedLaterality,
                        group = finalGroup,
                        sortOrder = finalSortOrder,
                        targetSets = finalTargetSets,
                        targetValue = finalTargetValue,
                        isFavorite = isFavorite,
                        repDuration = finalRepDuration,
                        restInterval = finalRestInterval,
                        distanceTrackingEnabled = distanceTrackingEnabled,
                        weightTrackingEnabled = weightTrackingEnabled,
                        assistanceTrackingEnabled = assistanceTrackingEnabled,
                        description = description.ifBlank { null },
                        primaryMuscles = if (choosesMuscles) primaryMuscles else exercise.primaryMuscles,
                        secondaryMuscles = if (choosesMuscles) secondaryMuscles else exercise.secondaryMuscles,
                        bodyWeightPercent = bodyWeightPercent.toIntOrNull()?.takeIf { it in 1..100 }
                    )
                )
                onDismiss()
            }
            // 種目追加
            creationType == "exercise" && exercise == null && isExerciseNameValid -> {
                val finalGroup = if (isCreatingNewGroup && newGroupName.isNotBlank()) {
                    viewModel.createGroup(newGroupName)
                    newGroupName
                } else {
                    selectedGroup
                }

                val finalTargetSets = if (hasTarget) targetSets.toIntOrNull() else null
                val finalTargetValue = if (hasTarget) targetValue.toIntOrNull() else null
                val finalSortOrder = levelToSave(levelChanged, selectedLevel, 0)
                val finalRepDuration = repDuration.toIntOrNull()
                val finalRestInterval = restInterval.toIntOrNull()

                viewModel.addExercise(
                    exerciseName,
                    selectedType,
                    finalGroup,
                    finalSortOrder,
                    selectedLaterality,
                    finalTargetSets,
                    finalTargetValue,
                    isFavorite,
                    finalRestInterval,
                    finalRepDuration,
                    distanceTrackingEnabled,
                    weightTrackingEnabled,
                    assistanceTrackingEnabled,
                    description.ifBlank { null },
                    primaryMuscles,
                    secondaryMuscles,
                    bodyWeightPercent.toIntOrNull()?.takeIf { it in 1..100 }
                )
                onDismiss()
            }
        }
    }

    // Drawn edge to edge like the main window, so the keyboard reaches it as an inset and is applied
    // once, by screenBottomInsets (#280), instead of the window sliding up under it.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        DialogSystemBars()
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
            Scaffold(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .screenBottomInsets()
                    .nestedScroll(topBarScroll.nestedScrollConnection),
                topBar = {
                    CalmTopBar(
                        title = stringResource(
                            when {
                                exercise != null -> R.string.edit_exercise_title
                                creationType == "group" -> R.string.create_group_title
                                else -> R.string.add_exercise_title
                            }
                        ),
                        onBack = onDismiss,
                        scrollBehavior = topBarScroll,
                        backIcon = AppIcons.Close,
                        backDescription = stringResource(R.string.cancel),
                    ) {
                        // Favourite star, for exercises.
                        if (creationType == "exercise") {
                            IconToggleButton(checked = isFavorite, onCheckedChange = { isFavorite = it }) {
                                Icon(
                                    imageVector = if (isFavorite) AppIcons.FavoriteFilled else AppIcons.Favorite,
                                    contentDescription = stringResource(if (isFavorite) R.string.remove_from_favorites else R.string.add_to_favorites),
                                )
                            }
                        }
                        TopBarAction(
                            stringResource(
                                when {
                                    exercise != null -> R.string.save_button
                                    creationType == "group" -> R.string.create_button
                                    else -> R.string.add_button
                                }
                            ),
                            enabled = true,
                            onClick = { if (isFormValid) onSave() else triedToSave = true },
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.background
            ) { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 作成種類選択（新規作成時のみ）
                    if (exercise == null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(R.string.create_type),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                ConnectedChoices(
                                    options = listOf("exercise", "group"),
                                    selected = creationType,
                                    onSelect = { it?.let { type -> creationType = type } },
                                    label = { stringResource(if (it == "group") R.string.group else R.string.exercise) },
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }

                    // グループ作成フォーム
                    if (creationType == "group" && exercise == null) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                OutlinedTextField(
                                    value = groupName,
                                    onValueChange = { if (it.length <= TextLimits.GROUP_NAME) groupName = it },
                                    label = { Text(stringResource(R.string.group_name)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    isError = isGroupDuplicate || (triedToSave && groupName.isBlank()),
                                    supportingText = {
                                        when {
                                            triedToSave && groupName.isBlank() -> Text(stringResource(R.string.name_required), color = MaterialTheme.colorScheme.error)
                                            isGroupDuplicate -> Text(stringResource(R.string.duplicate_group_name), color = MaterialTheme.colorScheme.error)
                                            else -> Text(stringResource(R.string.character_count, groupName.length, TextLimits.GROUP_NAME), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // 種目作成/編集フォーム
                    if (creationType == "exercise" || exercise != null) {
                        // 基本情報カード
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                OutlinedTextField(
                                    value = exerciseName,
                                    onValueChange = { if (it.length <= nameLimit) exerciseName = it },
                                    label = { Text(stringResource(R.string.exercise_name)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    isError = isDuplicate || (triedToSave && exerciseName.isBlank()),
                                    supportingText = {
                                        when {
                                            triedToSave && exerciseName.isBlank() -> Text(stringResource(R.string.name_required), color = MaterialTheme.colorScheme.error)
                                            isDuplicate -> Text(stringResource(R.string.duplicate_exercise_name), color = MaterialTheme.colorScheme.error)
                                            else -> Text(stringResource(R.string.character_count, exerciseName.length, nameLimit), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                )

                                // Where the exercise came from, and which muscles it works, when it was added from the catalogue.
                                exercise?.catalogId?.let { id -> Catalogue.step(id) }?.let { step ->
                                    Column {
                                        Text(
                                            text = stringResource(R.string.editor_from_catalogue, stringResource(step.name)),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        val muscleNames = step.primaryMuscles.map { muscleLabel(it) }
                                        Text(
                                            text = muscleNames.joinToString(", "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                // タイプ選択
                                Column {
                                    Text(
                                        text = stringResource(R.string.type),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    ConnectedChoices(
                                        options = listOf("Dynamic", "Isometric"),
                                        selected = selectedType,
                                        onSelect = { it?.let { type -> selectedType = type } },
                                        label = { stringResource(if (it == "Isometric") R.string.exercise_type_isometric else R.string.exercise_type_dynamic) },
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    Text(
                                        text = if (selectedType == "Isometric")
                                            stringResource(R.string.exercise_type_isometric_description)
                                        else
                                            stringResource(R.string.exercise_type_dynamic_description),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                // 左右種別選択
                                Column {
                                    Text(
                                        text = stringResource(R.string.laterality),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    ConnectedChoices(
                                        options = listOf("Bilateral", "Unilateral"),
                                        selected = selectedLaterality,
                                        onSelect = { it?.let { laterality -> selectedLaterality = laterality } },
                                        label = { stringResource(if (it == "Unilateral") R.string.unilateral_with_parenthesis else R.string.bilateral_with_parenthesis) },
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    Text(
                                        text = stringResource(
                                            if (selectedLaterality == "Bilateral") R.string.example_bilateral else R.string.example_unilateral
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }

                        if (choosesMuscles) {
                            MusclesCard(
                                primary = primaryMuscles,
                                helping = secondaryMuscles,
                                onToggle = { muscle, works ->
                                    // A muscle is in one list at a time: choosing it in one takes it out of the other.
                                    val (own, other) = if (works) primaryMuscles to secondaryMuscles else secondaryMuscles to primaryMuscles
                                    val newOwn = if (muscle in own) own - muscle else own + muscle
                                    val newOther = other - muscle
                                    if (works) { primaryMuscles = newOwn; secondaryMuscles = newOther } else { secondaryMuscles = newOwn; primaryMuscles = newOther }
                                },
                            )
                        }

                        // グループ設定カード
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.group_optional),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )

                                if (isCreatingNewGroup) {
                                    OutlinedTextField(
                                        value = newGroupName,
                                        onValueChange = { if (it.length <= TextLimits.GROUP_NAME) newGroupName = it },
                                        label = { Text(stringResource(R.string.new_group_name)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        isError = triedToSave && newGroupName.isBlank(),
                                        supportingText = {
                                            if (triedToSave && newGroupName.isBlank()) {
                                                Text(stringResource(R.string.name_required), color = MaterialTheme.colorScheme.error)
                                            } else {
                                                Text(stringResource(R.string.character_count, newGroupName.length, TextLimits.GROUP_NAME), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        },
                                        trailingIcon = {
                                            IconButton(onClick = {
                                                isCreatingNewGroup = false
                                                newGroupName = ""
                                            }) {
                                                Icon(AppIcons.Close, contentDescription = stringResource(R.string.cancel))
                                            }
                                        }
                                    )
                                } else {
                                    ExposedDropdownMenuBox(
                                        expanded = showGroupDropdown,
                                        onExpandedChange = { showGroupDropdown = it }
                                    ) {
                                        val groupTitle = stringResource(R.string.group_optional)
                                        val groupValue = selectedGroup ?: stringResource(R.string.no_group_display)
                                        OutlinedTextField(
                                            value = groupValue,
                                            onValueChange = {},
                                            readOnly = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                                // The title above the field is a separate text: name the dropdown itself and read its value.
                                                .semantics { contentDescription = groupTitle; stateDescription = groupValue },
                                            trailingIcon = { Icon(AppIcons.DropDown, null) }
                                        )

                                        ExposedDropdownMenu(
                                            expanded = showGroupDropdown,
                                            onDismissRequest = { showGroupDropdown = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.no_group_display)) },
                                                onClick = {
                                                    selectedGroup = null
                                                    showGroupDropdown = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.new_group_plus), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary) },
                                                onClick = {
                                                    isCreatingNewGroup = true
                                                    showGroupDropdown = false
                                                }
                                            )
                                            existingGroupNames.forEach { group ->
                                                DropdownMenuItem(
                                                    text = { Text(group) },
                                                    onClick = {
                                                        selectedGroup = group
                                                        showGroupDropdown = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Difficulty: its own row, not part of the target, and "not set" until chosen.
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            val notSet = stringResource(R.string.difficulty_not_set)
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.difficulty_label),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                NumberStepper(
                                    value = if (selectedLevel == 0) "" else selectedLevel.toString(),
                                    onValueChange = { typed ->
                                        selectedLevel = typed.toIntOrNull()?.coerceIn(0, 10) ?: 0
                                        levelChanged = true
                                    },
                                    unit = "",
                                    min = 0,
                                    max = 10,
                                    placeholder = "–",
                                    modifier = Modifier.semantics { if (selectedLevel == 0) stateDescription = notSet },
                                )
                                Text(
                                    text = stringResource(R.string.difficulty_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 課題設定カード
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SwitchRow(
                                    title = stringResource(R.string.set_challenge),
                                    checked = hasTarget,
                                    onCheckedChange = { hasTarget = it },
                                )

                                if (hasTarget) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        LabelledNumberStepper(
                                            label = stringResource(R.string.sets_count),
                                            value = targetSets,
                                            onValueChange = { targetSets = it },
                                            range = 1..20,
                                            unit = "",
                                            modifier = Modifier.weight(1f),
                                        )

                                        LabelledNumberStepper(
                                            label = stringResource(if (selectedType == "Dynamic") R.string.reps_label else R.string.time_label),
                                            value = targetValue,
                                            onValueChange = { targetValue = it },
                                            range = 1..999,
                                            unit = "",
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    if (targetHalfFilled) {
                                        Text(
                                            text = stringResource(R.string.enter_a_number),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }

                                    if (selectedLaterality == "Unilateral") {
                                        Text(
                                            text = stringResource(R.string.per_side_parenthesis),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                }
                            }
                        }

                        // タイマー設定カード
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.timer_settings_optional),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = stringResource(R.string.timer_settings_description),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }

                                // 1レップ時間（Dynamic種目のみ）
                                if (selectedType == "Dynamic") {
                                    LabelledNumberStepper(
                                        label = stringResource(R.string.rep_duration_seconds),
                                        value = repDuration,
                                        onValueChange = { repDuration = it },
                                        range = 1..60,
                                        unit = stringResource(R.string.unit_seconds),
                                    )
                                }

                                // セット間インターバル
                                LabelledNumberStepper(
                                    label = stringResource(R.string.rest_interval_seconds),
                                    value = restInterval,
                                    onValueChange = { restInterval = it },
                                    range = 0..600,
                                    unit = stringResource(R.string.unit_seconds),
                                    step = 5,
                                )
                            }
                        }

                        // トラッキング設定カード
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.tracking_settings_optional),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )

                                // 距離トラッキング
                                SwitchRow(
                                    title = stringResource(R.string.track_distance),
                                    description = stringResource(R.string.track_distance_description),
                                    checked = distanceTrackingEnabled,
                                    onCheckedChange = { distanceTrackingEnabled = it },
                                )

                                // 荷重トラッキング
                                SwitchRow(
                                    title = stringResource(R.string.track_weight),
                                    description = stringResource(R.string.track_weight_description),
                                    checked = weightTrackingEnabled,
                                    onCheckedChange = { weightTrackingEnabled = it },
                                )

                                // アシストトラッキング
                                SwitchRow(
                                    title = stringResource(R.string.track_assistance),
                                    description = stringResource(R.string.track_assistance_description),
                                    checked = assistanceTrackingEnabled,
                                    onCheckedChange = { assistanceTrackingEnabled = it },
                                )

                                // Share of body weight: for reps only, and never with a number suggested.
                                if (selectedType == "Dynamic") {
                                    LabelledNumberStepper(
                                        label = stringResource(R.string.body_weight_share),
                                        value = bodyWeightPercent,
                                        onValueChange = { bodyWeightPercent = it },
                                        range = 1..100,
                                        unit = "%",
                                    )
                                    Text(
                                        text = stringResource(R.string.body_weight_share_description),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        // 説明文カード
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            shape = MaterialTheme.shapes.large
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.description_optional),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                OutlinedTextField(
                                    value = description,
                                    onValueChange = { if (it.length <= descriptionLimit) description = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    maxLines = 5,
                                    supportingText = {
                                        Text(
                                            stringResource(R.string.character_count, description.length, descriptionLimit),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // 下部のスペース（スクロール時の余白）
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/** Renaming a group collects input, so it is a sheet, not a dialog. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupEditDialog(
    oldName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var newName by remember { mutableStateOf(oldName) }
    // A group from the catalogue or a shared file may be longer than the limit; it stays renamable.
    val limit = TextLimits.allowed(TextLimits.GROUP_NAME, oldName)

    AppSheet(onDismissRequest = onDismiss, title = stringResource(R.string.rename_group)) {
        Column(Modifier.padding(horizontal = Spacing.l).keyboardInsets(), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            OutlinedTextField(
                value = newName,
                onValueChange = { if (it.length <= limit) newName = it },
                label = { Text(stringResource(R.string.group_name)) },
                singleLine = true,
                supportingText = { Text(stringResource(R.string.character_count, newName.length, limit)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth().padding(bottom = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
                OutlinedButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Button(onClick = { onConfirm(newName) }, enabled = newName.isNotBlank() && newName != oldName) { Text(stringResource(R.string.save)) }
            }
        }
    }
}

/** An edited exercise keeps its stored level (0 = not set) unless the user moved the slider. */
internal fun levelToSave(changed: Boolean, selected: Int, stored: Int): Int = if (changed) selected else stored

/** A target with only one of its two numbers, which can't be saved. Both empty means no target. */
internal fun isTargetHalfFilled(hasTarget: Boolean, sets: String, value: String): Boolean = hasTarget && sets.isEmpty() != value.isEmpty()

/**
 * The muscles an own exercise works and the ones that help: the same list as the catalogue's filter.
 * The body map counts a set in full for the first and as half for the second.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MusclesCard(primary: Set<Muscle>, helping: Set<Muscle>, onToggle: (muscle: Muscle, works: Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.exercise_muscles),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = stringResource(R.string.exercise_muscles_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            listOf(true to primary, false to helping).forEach { (works, chosen) ->
                Text(
                    text = stringResource(if (works) R.string.catalogue_works else R.string.catalogue_also),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 4.dp).semantics { heading() }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Muscle.entries.forEach { muscle ->
                        FilterChip(selected = muscle in chosen, onClick = { onToggle(muscle, works) }, label = { Text(muscleLabel(muscle)) })
                    }
                }
            }
        }
    }
}
