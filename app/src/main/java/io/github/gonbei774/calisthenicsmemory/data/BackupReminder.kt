package io.github.gonbei774.calisthenicsmemory.data

import java.util.concurrent.TimeUnit

/** How long without a backup before Settings says so. */
private val REMINDER_AFTER_MILLIS = TimeUnit.DAYS.toMillis(30)

/**
 * Whether Settings should remind about a backup: there is training to lose, and no completed backup
 * in the last 30 days (or never). A reminder only shows; nothing is ever done on the person's behalf.
 */
fun backupReminderDue(lastBackupAtMillis: Long?, nowMillis: Long, hasHistory: Boolean): Boolean =
    hasHistory && (lastBackupAtMillis == null || nowMillis - lastBackupAtMillis >= REMINDER_AFTER_MILLIS)
