package io.github.gonbei774.calisthenicsmemory.data.sync

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException

/** Access to the selected folder's direct children. */
interface SyncFolder {
    suspend fun list(): List<SyncFile>
    /** Throws IOException above [maxBytes], without reading the rest. */
    suspend fun read(file: SyncFile, maxBytes: Int): ByteArray
    /** Creates an application/json file with exactly this name. Never overwrites or renames. */
    suspend fun create(name: String, bytes: ByteArray): SyncFile
    suspend fun delete(file: SyncFile)
}

data class SyncFile(val name: String, val documentId: String, val size: Long?)

class SyncFolderLostException(cause: Throwable? = null) : IOException(cause)

/** Implemented by the sync engine. */
interface FolderSync {
    val isOn: StateFlow<Boolean>
    /** True after a restore disabled sync, until [turnOn]. */
    val turnedOffByRestore: StateFlow<Boolean>
    /** Changes from outside run and join. */
    val changes: Flow<Unit>
    /** Creates a device ID after a folder has been selected. */
    suspend fun turnOn()
    /** The engine checks [mayApply] again immediately before replacing data. */
    suspend fun run(folder: SyncFolder, mayApply: () -> Boolean): SyncOutcome
    /** Joins after consent, using the original question and its opaque token. */
    suspend fun join(folder: SyncFolder, question: SyncOutcome.AskToCombine, mayApply: () -> Boolean): SyncOutcome
    /** Forgets the device ID and sync state, leaving the files in the folder. */
    suspend fun turnOff()
}

sealed interface SyncOutcome {
    data object Off : SyncOutcome
    data object UpToDate : SyncOutcome
    data class Applied(val workouts: Int, val programs: Int, val other: Int, val clashes: Int) : SyncOutcome
    data class AskToCombine(val workoutsHere: Int, val workoutsInFolder: Int, val token: String) : SyncOutcome
    data object TryLater : SyncOutcome
    data object WaitingForFiles : SyncOutcome
    data object UpdateThisDevice : SyncOutcome
    data object UpdateOtherDevice : SyncOutcome
    data object FolderLost : SyncOutcome
    data object Failed : SyncOutcome
}
