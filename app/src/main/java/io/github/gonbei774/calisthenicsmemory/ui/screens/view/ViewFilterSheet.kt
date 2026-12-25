package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.util.SearchUtils
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExercisePickList

// The exercise filter sheet: "Show all", then the shared picker list (search, groups, glyph rows).
@Composable
fun FilterBottomSheetContent(
    exercises: List<Exercise>,
    hierarchicalData: List<TrainingViewModel.GroupWithExercises>,
    selectedExercise: Exercise?,
    onExerciseSelected: (Exercise?) -> Unit,
    onClearFilter: () -> Unit
) {
    var expanded by remember { mutableStateOf(setOf<String>()) }
    var searchQuery by remember { mutableStateOf("") }
    val allKeys = remember(hierarchicalData) { hierarchicalData.map { it.groupName ?: TrainingViewModel.NO_GROUP_KEY }.toSet() }
    val results = remember(exercises, searchQuery) { SearchUtils.searchExercises(exercises, searchQuery) }
    Column(Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.select_exercise), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(bottom = 12.dp))
        FilterTextItem(text = stringResource(R.string.show_all), isSelected = selectedExercise == null, onClick = onClearFilter)
        Spacer(Modifier.height(8.dp))
        ExercisePickList(
            hierarchicalData = hierarchicalData,
            searchResults = results,
            searchQuery = searchQuery,
            onQueryChange = { searchQuery = it },
            collapsedGroups = allKeys - expanded,
            onToggleGroup = { key -> expanded = if (key in expanded) expanded - key else expanded + key },
            onPick = { onExerciseSelected(it) },
            listState = androidx.compose.foundation.lazy.rememberLazyListState(),
            noGroupLabel = stringResource(R.string.no_group_display),
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp),
        )
    }
}

// Text-only version (for "Show all").
@Composable
fun FilterTextItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        onClick = onClick,
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )

            if (isSelected) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}
