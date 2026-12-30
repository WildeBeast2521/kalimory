package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf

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
