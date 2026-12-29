package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

internal class FolderSyncApplyGuard {
    private val blockers = mutableStateListOf<() -> Boolean>()

    val isBlocked: Boolean get() = blockers.any { it() }

    fun register(blocked: () -> Boolean): () -> Unit {
        blockers.add(blocked)
        return { blockers.remove(blocked) }
    }
}

internal val LocalFolderSyncApplyGuard = staticCompositionLocalOf<FolderSyncApplyGuard?> { null }

@Composable
internal fun BlockFolderSyncWhile(blocked: () -> Boolean = { true }) {
    val guard = LocalFolderSyncApplyGuard.current ?: return
    val current = rememberUpdatedState(blocked)
    DisposableEffect(guard) {
        val unregister = guard.register { current.value() }
        onDispose(unregister)
    }
}

@Composable
internal fun SyncAwareAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    BlockFolderSyncWhile()
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = text,
        properties = properties,
    )
}

@Composable
internal fun SyncAwareDialog(
    onDismissRequest: () -> Unit,
    properties: DialogProperties = DialogProperties(),
    content: @Composable () -> Unit,
) {
    BlockFolderSyncWhile()
    Dialog(onDismissRequest = onDismissRequest, properties = properties, content = content)
}
