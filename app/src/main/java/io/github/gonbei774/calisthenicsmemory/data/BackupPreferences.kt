package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * When a full backup was last written, so the Backup screen can show it. Only a completed
 * export counts; a cancelled or failed one leaves the time unchanged.
 */
class BackupPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Wall-clock time of the last completed backup, or null if there has been none. */
    fun getLastBackupAtMillis(): Long? = prefs.getLong(KEY_LAST_BACKUP_AT, 0L).takeIf { it > 0L }

    fun setLastBackupAtMillis(millis: Long) {
        prefs.edit { putLong(KEY_LAST_BACKUP_AT, millis) }
    }

    /** Whether the person turned automatic backups on (off until they do). */
    fun isAutoEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_ENABLED, false)

    /** The folder (a tree URI) the person chose for automatic backups. */
    fun getAutoFolder(): String? = prefs.getString(KEY_AUTO_FOLDER, null)

    fun getAutoResult(): AutoBackupResult? = prefs.getString(KEY_AUTO_RESULT, null)?.let { runCatching { AutoBackupResult.valueOf(it) }.getOrNull() }

    fun setAutoResult(result: AutoBackupResult?) {
        prefs.edit { if (result == null) remove(KEY_AUTO_RESULT) else putString(KEY_AUTO_RESULT, result.name) }
    }

    fun setAuto(enabled: Boolean, folder: String?) {
        prefs.edit {
            putBoolean(KEY_AUTO_ENABLED, enabled)
            if (folder == null) remove(KEY_AUTO_FOLDER) else putString(KEY_AUTO_FOLDER, folder)
            remove(KEY_AUTO_RESULT)
        }
    }

    private companion object {
        const val PREFS_NAME = "backup_prefs"
        const val KEY_LAST_BACKUP_AT = "last_backup_at_millis"
        const val KEY_AUTO_ENABLED = "auto_enabled"
        const val KEY_AUTO_FOLDER = "auto_folder"
        const val KEY_AUTO_RESULT = "auto_result"
    }
}
