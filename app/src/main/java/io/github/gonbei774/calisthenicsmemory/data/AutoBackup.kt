package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.net.toUri
import android.provider.DocumentsContract
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.gonbei774.calisthenicsmemory.ui.screens.BackupFileIo
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupSettings
import java.io.IOException
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/** How the last automatic backup ended, kept as a code so the screen words it in the person's language. */
enum class AutoBackupResult { OK, FOLDER_LOST, FAILED }

/** File names and how many to keep, kept apart from the Worker so they are unit-tested. */
object AutoBackupFiles {
    const val KEEP = 7
    private const val PREFIX = "kalimory_auto_"
    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)

    // UTC, so the name order is the time order across time zones and daylight saving changes.
    fun nameAt(at: Instant): String = PREFIX + stamp.format(at) + ".json"

    // A provider may add " (1)" when two files land in the same second.
    private val ours = Regex("^${PREFIX}\\d{8}T\\d{6}Z(?: \\(\\d+\\))?\\.json$")

    /** The names to delete so the newest [keep] automatic backups stay. Other files, manual backups included, are never listed. */
    fun surplus(names: Collection<String>, keep: Int = KEEP): List<String> =
        names.filter { ours.matches(it) }.sortedDescending().drop(keep)
}

/** Schedules the daily job. It does nothing until the person turns the setting on. */
object AutoBackup {
    private const val WORK = "auto_backup"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }
}

/** Writes a full backup into the folder the person chose, reads it back, and keeps only the newest few. */
class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val prefs = BackupPreferences(applicationContext)
        val tree = prefs.getAutoFolder()?.toUri()
        if (!prefs.isAutoEnabled() || tree == null) return Result.success()
        val resolver = applicationContext.contentResolver
        // The grant is gone when the person revoked it, or after a restore onto a new phone.
        if (resolver.persistedUriPermissions.none { it.uri == tree && it.isWritePermission }) {
            prefs.setAutoResult(AutoBackupResult.FOLDER_LOST)
            return Result.success()
        }
        val outcome = try {
            val service = BackupService(
                AppDatabase.getDatabase(applicationContext).backupDao(),
                settings = BackupSettings(applicationContext),
            )
            val json = (service.export() as? BackupResult.Success)?.value?.json
            if (json == null) AutoBackupResult.FAILED else write(tree, json, service)
        } catch (e: IOException) {
            AutoBackupResult.FAILED
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            AutoBackupResult.FOLDER_LOST
        } catch (e: IllegalArgumentException) {
            AutoBackupResult.FOLDER_LOST
        } catch (e: Exception) {
            // Anything else, such as a database that does not open, is still a day without a backup.
            Log.e("AutoBackup", "Automatic backup failed", e)
            AutoBackupResult.FAILED
        }
        prefs.setAutoResult(outcome)
        if (outcome == AutoBackupResult.OK) prefs.setLastBackupAtMillis(System.currentTimeMillis())
        // A failed day is tried again at the next period; the screen shows the failure meanwhile.
        return Result.success()
    }

    private fun write(tree: Uri, json: String, service: BackupService): AutoBackupResult {
        val resolver = applicationContext.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val file = DocumentsContract.createDocument(resolver, parent, "application/json", AutoBackupFiles.nameAt(Instant.now()))
            ?: return AutoBackupResult.FAILED
        val readable = try {
            BackupFileIo.writeAndVerify(
                openOutput = { resolver.openOutputStream(file, "wt") },
                openInput = { resolver.openInputStream(file) },
                value = json,
                isRestorable = { service.parse(it) is BackupResult.Success },
            )
        } catch (e: IOException) {
            false
        }
        if (!readable) {
            // A file that cannot be read back is not a backup; do not leave it among the real ones.
            runCatching { DocumentsContract.deleteDocument(resolver, file) }
            return AutoBackupResult.FAILED
        }
        // The new backup is good whatever happens to the old ones.
        runCatching { prune(tree, parent) }.onFailure { Log.w("AutoBackup", "Could not remove old backups", it) }
        return AutoBackupResult.OK
    }

    private fun prune(tree: Uri, parent: Uri) {
        val resolver = applicationContext.contentResolver
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(parent))
        val idsByName = mutableMapOf<String, String>()
        resolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { while (it.moveToNext()) idsByName[it.getString(1)] = it.getString(0) }
        AutoBackupFiles.surplus(idsByName.keys).forEach { name ->
            runCatching { DocumentsContract.deleteDocument(resolver, DocumentsContract.buildDocumentUriUsingTree(tree, idsByName.getValue(name))) }
        }
    }
}
