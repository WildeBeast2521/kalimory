package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.gonbei774.calisthenicsmemory.ui.design.component.FolderSyncApplyGuard
import kotlinx.coroutines.Job

/** A drop can animate before onSettle, and a drop in place never calls it. */
internal class TodoReorderState {
    var generation by mutableIntStateOf(0)
        private set
    var droppedTask by mutableStateOf<Long?>(null)
        private set
    private var activeTask by mutableStateOf<Long?>(null)
    val blocksApply: Boolean get() = activeTask != null

    fun start(taskId: Long) {
        activeTask = taskId
        droppedTask = null
    }

    fun drop(taskId: Long) {
        if (activeTask == taskId) droppedTask = taskId
    }

    fun settle(generation: Int, taskId: Long, guard: FolderSyncApplyGuard?, write: () -> Job?) {
        if (generation != this.generation || activeTask != taskId) return
        try {
            val job = write()
            if (job != null && !job.isCompleted) {
                val release = guard?.register { true }
                job.invokeOnCompletion { release?.invoke() }
            }
        } finally {
            clear()
        }
    }

    fun cancel() {
        if (!blocksApply) return
        // Discard the old column so a late callback cannot apply its positional indices.
        generation++
        clear()
    }

    private fun clear() {
        activeTask = null
        droppedTask = null
    }
}
