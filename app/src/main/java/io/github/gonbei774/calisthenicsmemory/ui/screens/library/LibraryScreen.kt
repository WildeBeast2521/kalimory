package io.github.gonbei774.calisthenicsmemory.ui.screens.library

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatDate
import io.github.gonbei774.calisthenicsmemory.ui.theme.Numerals
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.BackupPreferences
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

/**
 * User-owned definitions: exercises and groups, programs, intervals, the built-in
 * catalogue to add from, and settings. "Your data" is here as well as in Settings, because backups
 * matter for an app that keeps everything on the phone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: TrainingViewModel,
    onOpenExercises: () -> Unit,
    onOpenPrograms: () -> Unit,
    onOpenIntervals: () -> Unit,
    onOpenToDo: () -> Unit,
    onOpenCatalogue: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBackup: () -> Unit = {},
) {
    val exercises by viewModel.exercises.collectAsState()
    val programs by viewModel.programs.collectAsState()
    val intervalPrograms by viewModel.intervalPrograms.collectAsState()
    val todoTasks by viewModel.todoTasks.collectAsState()
    val context = LocalContext.current
    val lastBackup = BackupPreferences(context).getLastBackupAtMillis()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val backupSummary = stringResource(R.string.data_last_backup) + ": " +
        (lastBackup?.let { formatDate(java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate(), locale) } ?: stringResource(R.string.data_never_backed_up))

    val topBar = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).nestedScroll(topBar.nestedScrollConnection)) {
        KalLargeTopBar(
            title = stringResource(PrimaryDestination.LIBRARY.label),
            scrollBehavior = topBar,
            actions = { KalIconButton(AppIcons.Settings, stringResource(R.string.settings), onOpenSettings) },
        )
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            val rows = listOf(
                Triple(AppIcons.Exercise, stringResource(R.string.library_exercises), exercises.size) to onOpenExercises,
                Triple(AppIcons.Program, stringResource(R.string.program_list_title), programs.size) to onOpenPrograms,
                Triple(AppIcons.Interval, stringResource(R.string.interval_list_title), intervalPrograms.size) to onOpenIntervals,
                // To Do is managed here like the other lists, not only reachable from Today.
                Triple(AppIcons.Today, stringResource(R.string.todo_title), todoTasks.size) to onOpenToDo,
            )
            KalListGroup(count = rows.size, header = stringResource(R.string.library_group_training)) { i, shapes ->
                val (row, open) = rows[i]
                LibraryRow(row.first, row.second, row.third, shapes, open)
            }
            KalListGroup(count = 1, header = stringResource(R.string.library_group_discover)) { _, shapes ->
                LibraryRow(AppIcons.List, stringResource(R.string.library_catalogue), Catalogue.steps.size, shapes, onOpenCatalogue)
            }
            KalListGroup(count = 2, header = stringResource(R.string.library_group_app)) { i, shapes ->
                if (i == 0) LibraryRow(AppIcons.Settings, stringResource(R.string.settings), null, shapes, onOpenSettings)
                else LibraryRow(AppIcons.Save, stringResource(R.string.data_management), null, shapes, onOpenBackup, supporting = backupSummary)
            }
        }
    }
}

/** A library section with how many items it holds on the trailing side. */
@Composable
private fun LibraryRow(icon: ImageVector, title: String, count: Int?, shapes: ListItemShapes, onClick: () -> Unit, supporting: String? = null) {
    KalListRow(
        headline = title,
        shapes = shapes,
        onClick = onClick,
        supporting = supporting,
        leading = { Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer) },
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                if (count != null) {
                    val spoken = countText(R.plurals.count_items, count)
                    Text(count.toString(), Modifier.semantics { contentDescription = spoken }, style = Numerals.stepper, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(AppIcons.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
