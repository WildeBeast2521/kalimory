package io.github.gonbei774.calisthenicsmemory.data.sync

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import androidx.room.withTransaction
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.BackupPreferences
import io.github.gonbei774.calisthenicsmemory.data.BackupSnapshot
import io.github.gonbei774.calisthenicsmemory.data.ProfileSyncState
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionStatus
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.ResumeSources
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.resumableWorkouts
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import io.github.gonbei774.calisthenicsmemory.viewmodel.setCount
import io.github.gonbei774.calisthenicsmemory.viewmodel.toBackupData
import io.github.gonbei774.calisthenicsmemory.viewmodel.toSnapshot
import java.time.LocalDateTime
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal sealed interface ProfileSyncStatus {
    data object Checking : ProfileSyncStatus
    data object Current : ProfileSyncStatus
    data object WorkoutOpen : ProfileSyncStatus
    data object WaitingForFiles : ProfileSyncStatus
    data object FolderLost : ProfileSyncStatus
    data object FolderUnsupported : ProfileSyncStatus
    data object Failed : ProfileSyncStatus
    data class Conflict(val versions: List<ProfileSyncVersion>) : ProfileSyncStatus
}

internal data class ProfileSyncVersion(
    val id: String,
    val date: String,
    val sets: Int,
    val exercises: Int,
    val isLocal: Boolean,
)

internal class ProfileSync(
    private val context: Context,
    private val database: AppDatabase,
) {
    private val prefs = context.getSharedPreferences("profile_sync", Context.MODE_PRIVATE)
    private val resolver = context.contentResolver
    private val dao = database.backupDao()
    private val service = BackupService(dao)
    private val mutex = Mutex()
    private val headers = mutableMapOf<Uri, SyncRevision>()
    private val _folder = MutableStateFlow(prefs.getString(FOLDER, null)?.toUri())
    val folder = _folder.asStateFlow()
    private val _status = MutableStateFlow<ProfileSyncStatus>(ProfileSyncStatus.Checking)
    val status = _status.asStateFlow()

    suspend fun configure(tree: Uri?): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val previous = _folder.value
            try {
                tree?.let {
                    resolver.takePersistableUriPermission(it, GRANT)
                    try {
                        SyncFolder(resolver, it, service, headers).checkCanCreate()
                    } catch (e: SyncFolderUnsupportedException) {
                        if (it != previous && it.toString() != BackupPreferences(context).getAutoFolder()) {
                            runCatching { resolver.releasePersistableUriPermission(it, GRANT) }
                                .onFailure { failure -> Log.w("ProfileSync", "Could not release unsupported folder", failure) }
                        }
                        throw e
                    }
                }
                if (previous != tree) {
                    commitPreferences {
                        putString(FOLDER, tree?.toString())
                        putString(SESSION, tree?.let { UUID.randomUUID().toString() })
                        remove(LEGACY_BASELINE)
                    }
                    headers.clear()
                    _folder.value = tree
                    if (previous != null && previous.toString() != BackupPreferences(context).getAutoFolder()) {
                        runCatching { resolver.releasePersistableUriPermission(previous, GRANT) }
                            .onFailure { Log.w("ProfileSync", "Could not release previous folder access", it) }
                    }
                }
                _status.value = ProfileSyncStatus.Checking
                true
            } catch (_: SyncFolderUnsupportedException) {
                _status.value = ProfileSyncStatus.FolderUnsupported
                false
            } catch (e: SecurityException) {
                _status.value = ProfileSyncStatus.FolderLost
                false
            } catch (e: IllegalStateException) {
                _status.value = ProfileSyncStatus.Failed
                false
            }
        }
    }

    /**
     * Applies only a validated revision, and only if the database still matches the snapshot
     * used for the decision. Returns true when the active profile was replaced.
     */
    suspend fun sync(
        selected: ProfileSyncVersion? = null,
        reviewedHeads: Set<String> = emptySet(),
    ): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val tree = _folder.value ?: return@withLock false
            try {
                synchronize(tree, selected, reviewedHeads)
            } catch (e: CancellationException) {
                throw e
            } catch (_: SyncFolderUnsupportedException) {
                _status.value = ProfileSyncStatus.FolderUnsupported
                false
            } catch (e: SecurityException) {
                _status.value = ProfileSyncStatus.FolderLost
                false
            } catch (e: Exception) {
                Log.w("ProfileSync", "Folder sync failed", e)
                _status.value = ProfileSyncStatus.Failed
                false
            }
        }
    }

    private suspend fun synchronize(
        tree: Uri,
        selected: ProfileSyncVersion?,
        reviewedHeads: Set<String>,
    ): Boolean {
        if (resolver.persistedUriPermissions.none { it.uri == tree && it.isReadPermission && it.isWritePermission }) {
            _status.value = ProfileSyncStatus.FolderLost
            return false
        }
        val snapshot = dao.snapshot()
        val local = snapshot.toBackupData(LocalDateTime.now().toString())
        if (local.hasOpenWorkout() || hasResumableWorkout(snapshot)) {
            _status.value = ProfileSyncStatus.WorkoutOpen
            return false
        }
        val folder = SyncFolder(resolver, tree, service, headers)
        val files = folder.list() ?: return waitForFiles()
        val revisions = files.keys.associateBy { it.id }
        val session = prefs.getString(SESSION, null) ?: tree.toString()
        val saved = dao.profileSyncState()?.takeIf { it.session == session }
        val state = saved ?: ProfileSyncState(session, prefs.getString(LEGACY_BASELINE, null))
        val knownHeads = state.observedHeads.split(',').filter { it.isNotEmpty() }
        if ((state.baseline != null && state.baseline !in revisions) || knownHeads.any { it !in revisions } ||
            revisions.values.any { revision -> revision.parents.any { it !in revisions } }
        ) {
            return waitForFiles()
        }
        val history = SyncHistory(revisions)
        val discovered = state.withHeads(history.heads)
        // Remember readable headers even if a sync provider is still transferring their payloads.
        if (discovered != saved) dao.writeProfileSyncState(discovered)
        if (selected != null && (history.heads != reviewedHeads || selected.id !in history.heads)) {
            _status.value = ProfileSyncStatus.Checking
            return false
        }
        val localHash = local.syncHash()
        val pendingId = discovered.pendingRevision
        val pending = pendingId?.let(revisions::get)
        if (pendingId != null && pending == null) {
            discovered.pendingDocument?.let { folder.resumePublication(pendingId, it.toUri()) }
            return waitForFiles()
        }
        val recovered = if (pending == null) {
            discovered
        } else {
            val published = folder.load(pending, files.getValue(pending))
            when {
                pending.contentHash == discovered.pendingLocalHash ->
                    discovered.copy(baseline = pending.id).withoutPending()
                localHash == discovered.pendingLocalHash ->
                    return adopt(pending.id, published, snapshot, discovered)
                else -> discovered.withoutPending()
            }
        }
        val baseline = recovered.baseline
        val observed = recovered
        val action = nextSyncAction(history, baseline, localHash, local.isEmptyProfile())
        if (action == SyncAction.NothingToDo) {
            if (observed != discovered) dao.writeProfileSyncState(observed)
            _status.value = ProfileSyncStatus.Current
            return false
        }
        val heads = history.heads.associateWith { id ->
            val revision = revisions.getValue(id)
            folder.load(revision, files.getValue(revision)).also { require(!it.hasOpenWorkout()) }
        }
        if (observed != discovered) dao.writeProfileSyncState(observed)
        when (action) {
            SyncAction.Publish -> {
                val revision = publish(folder, setOfNotNull(baseline), local, localHash, observed)
                val remainingHeads = if (baseline == null) heads else heads - baseline
                val versions = remainingHeads + (revision.id to local)
                dao.writeProfileSyncState(observed.copy(baseline = revision.id).withHeads(versions.keys).withoutPending())
                _status.value = if (versions.size == 1) ProfileSyncStatus.Current else conflict(versions, localHash)
            }
            SyncAction.Conflict, SyncAction.Converge -> {
                if (selected == null && action == SyncAction.Conflict) {
                    _status.value = conflict(heads, localHash)
                } else {
                    val chosen = if (selected != null) heads.getValue(selected.id) else heads.values.first()
                    val resolution = publish(folder, history.heads, chosen.copy(exportDate = local.exportDate), localHash, observed)
                    return adopt(resolution.id, chosen, snapshot, observed.withHeads(setOf(resolution.id)))
                }
            }
            is SyncAction.Adopt -> return adopt(action.id, heads.getValue(action.id), snapshot, observed)
            SyncAction.NothingToDo -> Unit
        }
        return false
    }

    private suspend fun publish(
        folder: SyncFolder,
        parents: Set<String>,
        data: BackupData,
        localHash: String,
        state: ProfileSyncState,
    ): SyncRevision {
        val revision = SyncRevision(UUID.randomUUID().toString(), parents.sorted(), data.syncHash())
        val document = folder.stage(revision, data)
        dao.writeProfileSyncState(state.copy(
            pendingRevision = revision.id,
            pendingLocalHash = localHash,
            pendingDocument = document.toString(),
        ))
        folder.publish(revision.id, document)
        return revision
    }

    private fun waitForFiles(): Boolean {
        _status.value = ProfileSyncStatus.WaitingForFiles
        return false
    }

    private fun conflict(versions: Map<String, BackupData>, localHash: String): ProfileSyncStatus.Conflict =
        ProfileSyncStatus.Conflict(versions.map { (id, backup) ->
            ProfileSyncVersion(id, backup.exportDate, backup.setCount(), backup.exercises.size, backup.syncHash() == localHash)
        }.sortedWith(compareByDescending<ProfileSyncVersion> { it.isLocal }.thenByDescending { it.date }.thenBy { it.id }))

    private suspend fun adopt(
        id: String,
        data: BackupData,
        expected: BackupSnapshot,
        state: ProfileSyncState,
    ): Boolean {
        val replacement = data.toSnapshot()
        val applied = database.withTransaction {
            if (dao.snapshot() != expected) return@withTransaction false
            if (replacement != expected) dao.replaceAll(replacement)
            dao.writeProfileSyncState(state.copy(baseline = id).withoutPending())
            true
        }
        if (!applied) {
            _status.value = ProfileSyncStatus.Checking
            return false
        }
        _status.value = ProfileSyncStatus.Current
        return replacement != expected
    }

    // KTX edit returns Unit. Check the disk write before reporting a revision as synchronized.
    @SuppressLint("UseKtx")
    private fun commitPreferences(edit: SharedPreferences.Editor.() -> Unit) {
        check(prefs.edit().apply(edit).commit()) { "Unable to save folder sync state" }
    }

    private suspend fun hasResumableWorkout(snapshot: BackupSnapshot): Boolean = resumableWorkouts(
        sources = ResumeSources.load(context),
        exerciseIds = snapshot.exercises.mapTo(hashSetOf()) { it.id },
        programIds = snapshot.programs.mapTo(hashSetOf()) { it.id },
        intervalProgramIds = snapshot.intervalPrograms.mapTo(hashSetOf()) { it.id },
    ).isNotEmpty()

    private fun BackupData.hasOpenWorkout(): Boolean = workoutSessions.any {
        it.status == WorkoutSessionStatus.ACTIVE.code || it.status == WorkoutSessionStatus.PAUSED.code
    }

    private fun BackupData.isEmptyProfile(): Boolean =
        groups.isEmpty() && exercises.isEmpty() && records.isEmpty() && programs.isEmpty() &&
            intervalPrograms.isEmpty() && intervalRecords.isEmpty() && todoTasks.isEmpty() &&
            workoutSessions.isEmpty() && bodyWeights.isEmpty()

    companion object {
        const val FOLDER = "folder"
        private const val SESSION = "session"
        private const val LEGACY_BASELINE = "baseline"
        private const val GRANT = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
