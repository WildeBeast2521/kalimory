package io.github.gonbei774.calisthenicsmemory.data.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.edit
import io.github.gonbei774.calisthenicsmemory.data.BackupPreferences
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

internal class FolderSyncController(
    private val context: Context,
    private val engine: FolderSync,
) {
    private val resolver = context.contentResolver
    private val prefs = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val selectedFolder = MutableStateFlow(prefs.getString(FOLDER, null)?.let(Uri::parse))
    val folder = selectedFolder.asStateFlow()
    val isOn = engine.isOn
    val turnedOffByRestore = engine.turnedOffByRestore

    private val currentOutcome = MutableStateFlow<SyncOutcome>(SyncOutcome.Off)
    val outcome = currentOutcome.asStateFlow()
    private val notices = MutableStateFlow<List<SyncOutcome>>(emptyList())
    private val noticeMutex = Mutex()
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private var accepted: SyncOutcome.AskToCombine? = null

    /** A cancelled presentation leaves the notice queued for the next foreground UI. */
    suspend fun presentNotices(present: suspend (SyncOutcome) -> Unit) {
        noticeMutex.withLock {
            while (true) {
                val notice = notices.first { it.isNotEmpty() }.first()
                present(notice)
                notices.update { it.drop(1) }
            }
        }
    }

    fun requestCheck() {
        requests.trySend(Unit)
    }

    suspend fun observeTriggers(resumed: Flow<Boolean>): Unit = coroutineScope {
        launch {
            engine.changes.collectLatest {
                delay(CHECK_DELAY_MS)
                requestCheck()
            }
        }
        resumed.collect { if (it) requestCheck() }
    }

    suspend fun consumeChecks(
        resumed: () -> Boolean,
        eligible: Flow<Boolean>,
        mayApply: () -> Boolean,
    ) {
        requests.receiveAsFlow().collect {
            if (!resumed()) return@collect
            check(mayApply)
            var backoff = CHECK_DELAY_MS
            while (isOn.value && outcome.value == SyncOutcome.TryLater) {
                val retry = combine(eligible, isOn, outcome) { safe, on, result ->
                    when {
                        !on || result != SyncOutcome.TryLater -> false
                        safe -> true
                        else -> null
                    }
                }.first { it != null }
                if (retry != true) break
                delay(backoff)
                if (mayApply() && outcome.value == SyncOutcome.TryLater) check(mayApply)
                backoff = (backoff * 2).coerceAtMost(MAX_RETRY_DELAY_MS)
            }
        }
    }

    suspend fun select(uri: Uri) = mutex.withLock {
        // Once the engine starts changing sessions, finish committing or unwinding the grant
        // and location even if the screen or activity that requested the change goes away.
        withContext(NonCancellable) {
            reportErrors {
                val previousFolder = selectedFolder.value
                if (isOn.value && previousFolder == uri) {
                    resolver.takePersistableUriPermission(uri, GRANT_FLAGS)
                    requestCheck()
                    return@reportErrors
                }
                resolver.takePersistableUriPermission(uri, GRANT_FLAGS)
                try {
                    if (isOn.value) engine.turnOff()
                    accepted = null
                    setFolder(uri)
                    engine.turnOn()
                } finally {
                    if (selectedFolder.value == uri && isOn.value) {
                        previousFolder?.takeIf { it != uri }?.let(::releaseUnlessUsedForBackup)
                    } else {
                        setFolder(previousFolder)
                        if (previousFolder != uri) releaseUnlessUsedForBackup(uri)
                    }
                }
                publish(SyncOutcome.UpToDate)
                requestCheck()
            }
        }
    }

    suspend fun turnOff() = mutex.withLock {
        withContext(NonCancellable) {
            reportErrors {
                engine.turnOff()
                val previousFolder = selectedFolder.value
                setFolder(null)
                previousFolder?.let(::releaseUnlessUsedForBackup)
                accepted = null
                publish(SyncOutcome.Off)
            }
        }
    }

    private fun setFolder(uri: Uri?) {
        prefs.edit { putString(FOLDER, uri?.toString()) }
        selectedFolder.value = uri
    }

    suspend fun accept(question: SyncOutcome.AskToCombine) = mutex.withLock {
        if (isOn.value && currentOutcome.value == question) {
            accepted = question
            publish(SyncOutcome.TryLater)
            requestCheck()
        }
    }

    suspend fun check(mayApply: () -> Boolean) = mutex.withLock {
        if (!isOn.value) {
            accepted = null
            return@withLock
        }
        if (currentOutcome.value is SyncOutcome.AskToCombine) return@withLock
        val uri = selectedFolder.value
        if (uri == null) {
            publish(SyncOutcome.FolderLost)
            return@withLock
        }
        reportErrors {
            val folder = DocumentSyncFolder(resolver, uri)
            val question = accepted
            if (question != null && !mayApply()) return@reportErrors
            val result = if (question == null) engine.run(folder, mayApply) else engine.join(folder, question, mayApply)
            when (result) {
                SyncOutcome.Off, SyncOutcome.UpToDate, is SyncOutcome.Applied,
                is SyncOutcome.AskToCombine -> accepted = null
                else -> Unit
            }
            publish(result)
        }
    }

    private inline fun reportErrors(block: () -> Unit) {
        try {
            block()
        } catch (_: SyncFolderLostException) {
            publish(SyncOutcome.FolderLost)
        } catch (_: IOException) {
            publish(SyncOutcome.Failed)
        } catch (_: SecurityException) {
            publish(SyncOutcome.FolderLost)
        }
    }

    private fun publish(result: SyncOutcome) {
        val previous = currentOutcome.value
        currentOutcome.value = result
        when (result) {
            SyncOutcome.Off, SyncOutcome.UpToDate, SyncOutcome.TryLater, is SyncOutcome.AskToCombine -> Unit
            is SyncOutcome.Applied -> notices.update { it + result }
            else -> if (previous != result) notices.update { it + result } else Unit
        }
    }

    private fun releaseUnlessUsedForBackup(uri: Uri) {
        if (BackupPreferences(context).getAutoFolder()?.let(Uri::parse) != uri) {
            runCatching { resolver.releasePersistableUriPermission(uri, GRANT_FLAGS) }
        }
    }

    companion object {
        fun usesFolder(context: Context, uri: Uri): Boolean =
            context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)
                .getString(FOLDER, null)?.let(Uri::parse) == uri

        private const val CHECK_DELAY_MS = 500L
        private const val MAX_RETRY_DELAY_MS = 4_000L
        const val PREFERENCES = "folder_sync_location"
        const val FOLDER = "tree"
        const val GRANT_FLAGS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    }
}
