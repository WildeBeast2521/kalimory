package io.github.gonbei774.calisthenicsmemory.data.sync

import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

@Serializable
internal data class SyncHeader(
    val format: Int,
    val device: String,
    val number: Long,
    val savedAt: Long,
    /** Device to the newest file number whose changes are included, this file too. */
    val seen: Map<String, Long>,
    val bodySha256: String = "",
    val deleted: Map<String, String> = emptyMap(),
    val replaced: Map<String, Long> = emptyMap(),
)

/** A sync file or a private copy of one: who wrote it, and the data. */
internal data class Revision(val header: SyncHeader, val rows: Rows) {
    fun covers(device: String, number: Long) = header.seen.getOrDefault(device, -1) >= number
    fun covers(other: Revision) = covers(other.header.device, other.header.number)
    fun includes(other: Revision) = other.header.seen.all { (device, number) -> covers(device, number) }
    fun version() = Version(rows, header.savedAt, header.device, header.deleted, header.replaced)
}

internal sealed interface Decoded {
    data class Ok(val revision: Revision, val data: BackupData) : Decoded
    /** Damaged or half copied: try an older file. */
    data object Skip : Decoded
    /** Written by another version: change nothing. */
    data class Pause(val newer: Boolean) : Decoded
}

/**
 * The file format: a normal backup with a `sync` field first, on a line of its own, so Restore backup
 * opens it too and the header can be read before the body is trusted.
 */
internal object SyncCodec {
    const val FORMAT = 1
    const val MAX_BYTES = 50 * 1024 * 1024
    private const val MAX_DEVICES = 64
    private const val MAX_ENTRIES = 200_000
    private val NAME = Regex("^kalimory_sync_([0-9a-f]{32})_([1-9][0-9]{0,14})\\.json$")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun name(device: String, number: Long) = "kalimory_sync_${device}_$number.json"

    /** Device and number, or null for a file that is not a sync file. */
    fun parseName(name: String): Pair<String, Long>? =
        NAME.matchEntire(name)?.let { it.groupValues[1] to it.groupValues[2].toLong() }

    fun encode(header: SyncHeader, data: BackupData): ByteArray {
        val body = Json.encodeToString(BackupData.serializer(), data).substring(1).toByteArray()
        val first = """{"sync":${json.encodeToString(SyncHeader.serializer(), header.copy(bodySha256 = sha256(body)))},""" + "\n"
        return first.toByteArray() + body
    }

    fun decode(name: String, bytes: ByteArray, backups: BackupService): Decoded {
        val (device, number) = parseName(name) ?: return Decoded.Skip
        if (bytes.size > MAX_BYTES) return Decoded.Skip
        val newline = bytes.indexOf('\n'.code.toByte())
        if (newline < 2) return Decoded.Skip
        val header: SyncHeader
        try {
            val line = String(bytes, 0, newline, Charsets.UTF_8).removeSuffix(",") + "}"
            val sync = json.parseToJsonElement(line).jsonObject.getValue("sync").jsonObject
            val format = sync.getValue("format").jsonPrimitive.int
            if (format != FORMAT) return Decoded.Pause(newer = format > FORMAT)
            header = json.decodeFromJsonElement(sync)
        } catch (_: IllegalArgumentException) {
            return Decoded.Skip
        } catch (_: NoSuchElementException) {
            return Decoded.Skip
        }
        if (header.device != device || header.number != number || header.seen.size > MAX_DEVICES ||
            header.deleted.size > MAX_ENTRIES || header.replaced.size > MAX_ENTRIES ||
            header.deleted.keys.any { !validKey(it) } || header.replaced.keys.any { !validKey(it) }
        ) return Decoded.Skip
        if (sha256(bytes.copyOfRange(newline + 1, bytes.size)) != header.bodySha256) return Decoded.Skip
        val text = String(bytes, Charsets.UTF_8)
        return when (val parsed = backups.parse(text)) {
            is BackupResult.Failure -> {
                val version = runCatching {
                    json.parseToJsonElement(text).jsonObject.getValue("version").jsonPrimitive.int
                }.getOrNull()
                if (version != null && version != BackupService.CURRENT_VERSION) {
                    Decoded.Pause(newer = version > BackupService.CURRENT_VERSION)
                } else Decoded.Skip
            }
            is BackupResult.Success -> {
                val data = parsed.value.data
                if (data.version != BackupService.CURRENT_VERSION) {
                    Decoded.Pause(newer = data.version > BackupService.CURRENT_VERSION)
                } else try {
                    Decoded.Ok(Revision(header, data.toRows()), data)
                } catch (_: IllegalStateException) {
                    Decoded.Skip
                }
            }
        }
    }

    private fun validKey(key: String) =
        TABLES.any { key.startsWith(it.name + "/") } && key.substringAfter('/').toLongOrNull() != null
}
