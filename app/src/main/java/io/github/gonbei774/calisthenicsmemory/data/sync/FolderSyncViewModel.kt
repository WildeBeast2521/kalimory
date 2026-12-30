package io.github.gonbei774.calisthenicsmemory.data.sync

import android.app.Application
import androidx.lifecycle.AndroidViewModel

/** Keeps the folder, consent and operation lock with the engine across activity recreation. */
internal class FolderSyncViewModel(application: Application) : AndroidViewModel(application) {
    private var session: Pair<FolderSync, FolderSyncController>? = null

    fun controllerFor(engine: FolderSync): FolderSyncController {
        session?.takeIf { it.first === engine }?.let { return it.second }
        return FolderSyncController(getApplication<Application>(), engine).also { session = engine to it }
    }
}
