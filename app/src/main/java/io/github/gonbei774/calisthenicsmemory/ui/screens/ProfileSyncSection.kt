package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.sync.ProfileSyncStatus
import io.github.gonbei774.calisthenicsmemory.data.sync.ProfileSyncVersion
import io.github.gonbei774.calisthenicsmemory.ui.components.countText
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingLinkRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSingleChoice
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun ProfileSyncSection(viewModel: TrainingViewModel, scope: CoroutineScope) {
    val sync = viewModel.profileSync
    val folder by sync.folder.collectAsState()
    val status by sync.status.collectAsState()
    var resolving by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) scope.launch {
            if (sync.configure(uri)) viewModel.syncProfile()
        }
    }

    SegmentGroup {
        SettingSwitchRow(
            title = stringResource(R.string.profile_sync_title),
            description = stringResource(R.string.profile_sync_description),
            icon = AppIcons.Folder,
            checked = folder != null,
            onCheckedChange = { enabled ->
                if (enabled) launcher.launch(null) else scope.launch { sync.configure(null) }
            },
        )
        if (folder != null || status == ProfileSyncStatus.FolderLost ||
            status == ProfileSyncStatus.FolderUnsupported || status == ProfileSyncStatus.Failed) {
            SettingLinkRow(
                title = stringResource(R.string.profile_sync_choose_folder),
                description = folder?.lastPathSegment?.substringAfterLast(':'),
                icon = AppIcons.Folder,
                onClick = { launcher.launch(folder) },
            )
            SettingLinkRow(
                title = stringResource(
                    if (status is ProfileSyncStatus.Conflict) R.string.profile_sync_review
                    else R.string.profile_sync_check_now
                ),
                description = stringResource(status.textResource()),
                icon = AppIcons.Save,
                onClick = {
                    if (status is ProfileSyncStatus.Conflict) resolving = true
                    else scope.launch { viewModel.syncProfile() }
                },
            )
        }
    }

    val conflict = status as? ProfileSyncStatus.Conflict
    if (resolving && conflict != null) {
        ProfileSyncConflictSheet(conflict.versions, onDismiss = { resolving = false }) { selected ->
            resolving = false
            scope.launch { viewModel.syncProfile(selected, conflict.versions.mapTo(mutableSetOf()) { it.id }) }
        }
    }
}

private fun ProfileSyncStatus.textResource(): Int = when (this) {
    ProfileSyncStatus.Checking -> R.string.profile_sync_checking
    ProfileSyncStatus.Current -> R.string.profile_sync_current
    ProfileSyncStatus.WorkoutOpen -> R.string.profile_sync_workout
    ProfileSyncStatus.WaitingForFiles -> R.string.profile_sync_waiting
    ProfileSyncStatus.FolderLost -> R.string.profile_sync_folder_lost
    ProfileSyncStatus.FolderUnsupported -> R.string.profile_sync_folder_unsupported
    ProfileSyncStatus.Failed -> R.string.profile_sync_failed
    is ProfileSyncStatus.Conflict -> R.string.profile_sync_conflict
}

@Composable
private fun ProfileSyncConflictSheet(
    versions: List<ProfileSyncVersion>,
    onDismiss: () -> Unit,
    onSelect: (ProfileSyncVersion) -> Unit,
) {
    var choice by remember(versions) { mutableStateOf<ProfileSyncVersion?>(null) }
    KalSheet(onDismiss = onDismiss, title = stringResource(R.string.profile_sync_review), scrolls = true) {
        Text(stringResource(R.string.profile_sync_conflict_explanation))
        SegmentGroup(Modifier.selectableGroup()) {
            versions.forEach { version ->
                val date = remember(version.date) {
                    runCatching {
                        LocalDateTime.parse(version.date).format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM))
                    }.getOrDefault(version.date)
                }
                val exercises = countText(R.plurals.exercise_count, version.exercises)
                val sets = countText(R.plurals.set_count, version.sets)
                KalSingleChoice(
                    title = if (version.isLocal) stringResource(R.string.profile_sync_local_version, date) else date,
                    description = "${version.id.take(8)} · $exercises · $sets",
                    checked = choice == version,
                    onClick = { choice = version },
                )
            }
        }
        KalButton(
            label = stringResource(R.string.profile_sync_use_version),
            onClick = { choice?.let(onSelect) },
            modifier = Modifier.fillMaxWidth(),
            enabled = choice != null,
        )
    }
}
