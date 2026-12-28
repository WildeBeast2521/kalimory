package io.github.gonbei774.calisthenicsmemory.data.sync

import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import java.io.IOException
import java.security.MessageDigest
import kotlinx.serialization.json.Json

internal fun BackupData.syncHash(): String {
    val bytes = Json.encodeToString(copy(exportDate = "")).toByteArray(Charsets.UTF_8)
    return MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}

/** A regular backup, with revision metadata on the first line for cheap folder scans. */
internal object SyncFileFormat {
    private const val HEADER_PREFIX = "{\"folderSync\":"
    const val MAX_HEADER = 16_384
    private val uuid = Regex("[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}")
    val revisionFile = Regex("kalimory_sync_(${uuid.pattern})\\.json")

    fun encode(revision: SyncRevision, data: BackupData): String {
        val header = HEADER_PREFIX + Json.encodeToString(revision) + ","
        require(header.length < MAX_HEADER) { "Sync revision header is too large" }
        return header + "\n" + Json.encodeToString(data).removePrefix("{")
    }

    fun decodeHeader(header: String): SyncRevision {
        require(header.length < MAX_HEADER && header.startsWith(HEADER_PREFIX) && header.endsWith(","))
        return Json.decodeFromString<SyncRevision>(header.removePrefix(HEADER_PREFIX).dropLast(1)).also {
            require(uuid.matches(it.id) && it.parents.distinct() == it.parents && it.parents.all(uuid::matches))
        }
    }

    fun decode(content: String, revision: SyncRevision, service: BackupService): BackupData {
        require(decodeHeader(content.substringBefore('\n')) == revision) { "Sync revision changed" }
        val backup = service.parse(content) as? BackupResult.Success
            ?: throw IOException("Invalid or unsupported sync backup")
        return backup.value.data.also {
            require(it.syncHash() == revision.contentHash) { "Incomplete or modified sync backup" }
        }
    }
}
