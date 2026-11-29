package io.github.gonbei774.calisthenicsmemory.data

import java.util.concurrent.TimeUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupReminderTest {
    private val now = TimeUnit.DAYS.toMillis(1000)
    private fun daysAgo(days: Long) = now - TimeUnit.DAYS.toMillis(days)

    @Test fun `a new app with nothing to lose never reminds`() {
        assertFalse(backupReminderDue(null, now, hasHistory = false))
    }

    @Test fun `training with no backup reminds`() {
        assertTrue(backupReminderDue(null, now, hasHistory = true))
    }

    @Test fun `a backup within 30 days does not remind and one older does`() {
        assertFalse(backupReminderDue(daysAgo(29), now, hasHistory = true))
        assertTrue(backupReminderDue(daysAgo(30), now, hasHistory = true))
        assertTrue(backupReminderDue(daysAgo(200), now, hasHistory = true))
    }
}
