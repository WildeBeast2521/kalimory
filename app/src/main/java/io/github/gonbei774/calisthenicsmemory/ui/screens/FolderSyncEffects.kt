package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.repeatOnLifecycle
import io.github.gonbei774.calisthenicsmemory.data.sync.FolderSyncController
import io.github.gonbei774.calisthenicsmemory.data.sync.SyncOutcome
import kotlinx.coroutines.launch

@Composable
internal fun FolderSyncEffects(
    controller: FolderSyncController,
    snackbar: SnackbarHostState,
    canReplaceData: () -> Boolean,
) {
    val resources = LocalResources.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateAsState()
    val window = LocalWindowInfo.current
    val canReplace by rememberUpdatedState(canReplaceData)
    val outcome by controller.outcome.collectAsState()
    val on by controller.isOn.collectAsState()
    val question = (outcome as? SyncOutcome.AskToCombine).takeIf { on }
    var promptVisible by remember(question) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val eligible = lifecycleState == Lifecycle.State.RESUMED && window.isWindowFocused && canReplace()

    LaunchedEffect(controller, lifecycle) {
        controller.observeTriggers(snapshotFlow { lifecycleState == Lifecycle.State.RESUMED })
    }
    LaunchedEffect(controller, lifecycle, window) {
        controller.consumeChecks(
            resumed = { lifecycle.currentState == Lifecycle.State.RESUMED },
            eligible = snapshotFlow { lifecycleState == Lifecycle.State.RESUMED && window.isWindowFocused && canReplace() },
            mayApply = {
                lifecycle.currentState == Lifecycle.State.RESUMED &&
                    window.isWindowFocused && canReplace() && controller.outcome.value !is SyncOutcome.AskToCombine
            },
        )
    }
    LaunchedEffect(controller, snackbar, resources, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            controller.presentNotices { result ->
                result.message()?.let { snackbar.showSnackbar(resources.getString(it), duration = SnackbarDuration.Short) }
            }
        }
    }

    LaunchedEffect(question, eligible) {
        if (question != null && eligible) promptVisible = true
    }
    if (question != null && promptVisible && canReplace()) {
        CombineSyncDialog(
            question = question,
            onAccept = { scope.launch { controller.accept(question) } },
            onDecline = { scope.launch { controller.turnOff() } },
        )
    }
}
