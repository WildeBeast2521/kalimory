package io.github.gonbei774.calisthenicsmemory.data.sync

import io.github.gonbei774.calisthenicsmemory.data.BackupDao
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import io.github.gonbei774.calisthenicsmemory.viewmodel.ExportGroup
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.kotlin.mock

class SyncFileFormatTest {
    private val service = BackupService(mock<BackupDao>())
    private val data = BackupData(
        BackupService.CURRENT_VERSION,
        "2026-12-28T15:00:00",
        BackupService.APP_NAME,
        groups = listOf(ExportGroup(1, "Group")),
        exercises = emptyList(),
        records = emptyList(),
    )
    private val revision = SyncRevision("68b4f5dc-1c8b-481b-a607-f7dfadc6c89c", emptyList(), data.syncHash())

    @Test fun `a saved version can be restored by normal backup import`() {
        val content = SyncFileFormat.encode(revision, data)
        val parsed = service.parse(content) as BackupResult.Success
        assertEquals(data, parsed.value.data)
        assertEquals(revision, SyncFileFormat.decodeHeader(content.lineSequence().first()))
        assertEquals(data, SyncFileFormat.decode(content, revision, service))
    }

    @Test fun `export time alone does not count as a profile edit`() {
        assertEquals(data.syncHash(), data.copy(exportDate = "2026-12-29T15:00:00").syncHash())
    }

    @Test(expected = IOException::class)
    fun `a revision still being transferred cannot be applied`() {
        val partial = SyncFileFormat.encode(revision, data).dropLast(1)
        SyncFileFormat.decode(partial, revision, service)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a changed payload is rejected even when it is a valid backup`() {
        val modified = SyncFileFormat.encode(revision, data.copy(groups = listOf(ExportGroup(1, "Other"))))
        SyncFileFormat.decode(modified, revision, service)
    }
}
