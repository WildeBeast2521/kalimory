package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.sync.FolderSyncController
import io.github.gonbei774.calisthenicsmemory.data.sync.SyncOutcome
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingLinkRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalAlertDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun ProfileSyncSection(controller: FolderSyncController, scope: CoroutineScope) {
    val on by controller.isOn.collectAsState()
    val restored by controller.turnedOffByRestore.collectAsState()
    val folder by controller.folder.collectAsState()
    val outcome by controller.outcome.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch { controller.select(uri) }
    }
    SegmentGroup {
        SettingSwitchRow(
            title = stringResource(R.string.profile_sync_title),
            description = stringResource(
                if (restored && !on) R.string.profile_sync_restored else R.string.profile_sync_description
            ),
            icon = AppIcons.Folder,
            checked = on,
            onCheckedChange = { enabled ->
                if (enabled) picker.launch(null) else scope.launch { controller.turnOff() }
            },
        )
        if (on) {
            SettingLinkRow(
                title = stringResource(R.string.profile_sync_choose_folder),
                description = folder?.lastPathSegment?.substringAfterLast(':'),
                icon = AppIcons.Folder,
                onClick = { picker.launch(folder) },
            )
            SettingLinkRow(
                title = stringResource(R.string.profile_sync_check_now),
                description = outcome.takeUnless { it is SyncOutcome.Applied }?.message()?.let { stringResource(it) },
                icon = AppIcons.Save,
                onClick = controller::requestCheck,
            )
        } else if (!restored && (outcome == SyncOutcome.Failed || outcome == SyncOutcome.FolderLost)) {
            Text(stringResource(checkNotNull(outcome.message())), color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
internal fun CombineSyncDialog(
    question: SyncOutcome.AskToCombine,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    KalAlertDialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(dismissOnClickOutside = false),
        blocksFolderSync = false,
        title = { Text(stringResource(R.string.profile_sync_combine_title)) },
        text = {
            Text(stringResource(R.string.profile_sync_combine_message, question.workoutsHere, question.workoutsInFolder))
        },
        confirmButton = {
            KalButton(stringResource(R.string.profile_sync_combine), onAccept)
        },
        dismissButton = {
            KalOutlinedButton(stringResource(R.string.cancel), onDecline)
        },
    )
}

@StringRes
internal fun SyncOutcome.message(): Int? = when (this) {
    is SyncOutcome.Applied -> R.string.profile_sync_applied
    SyncOutcome.WaitingForFiles -> R.string.profile_sync_waiting
    SyncOutcome.UpdateThisDevice -> R.string.profile_sync_update_this
    SyncOutcome.UpdateOtherDevice -> R.string.profile_sync_update_other
    SyncOutcome.FolderLost -> R.string.profile_sync_lost
    SyncOutcome.Failed -> R.string.profile_sync_failed
    SyncOutcome.Off, SyncOutcome.UpToDate, SyncOutcome.TryLater, is SyncOutcome.AskToCombine -> null
}
