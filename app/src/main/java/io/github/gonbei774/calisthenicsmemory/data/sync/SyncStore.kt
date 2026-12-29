package io.github.gonbei774.calisthenicsmemory.data.sync

import android.content.Context
import androidx.core.content.edit
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * What a device remembers about sync, in private storage that Android's own backup leaves out:
 * its id and file counter, the data it last synced ([head]), a version being applied ([pending]) and
 * copies of files it wrote or read, which are where a common earlier version comes from.
 */
internal class SyncStore(context: Context, private val directory: File, preferences: String) {
    private val prefs = context.getSharedPreferences(preferences, Context.MODE_PRIVATE)
    private val copies get() = File(directory, "copies")
    private val former = File(directory.parentFile, "${directory.name}_former.json")

    var isOn: Boolean
        get() = prefs.getBoolean("on", false)
        set(value) = prefs.edit(commit = true) { putBoolean("on", value) }
    val turnedOffByRestore get() = prefs.getBoolean("restored", false)
    val device get() = prefs.getString("device", null)
    val number get() = prefs.getLong("number", 0)
    var published: Long
        get() = prefs.getLong("published", 0)
        set(value) = prefs.edit(commit = true) { putLong("published", value) }
    var backupVersion: Int
        get() = prefs.getInt("backupVersion", 0)
        set(value) = prefs.edit { putInt("backupVersion", value) }

    /** Taken before the file is written, so a number is never used twice. */
    fun nextNumber(): Long = (number + 1).also { prefs.edit(commit = true) { putLong("number", it) } }

    /** The database's id counters after the last run; a lower one means another database. */
    var sequences: Map<String, Long>
        get() = read("sequences")
        set(value) = write("sequences", value)

    /** Other devices, each with the time it was last heard from. */
    var peers: Map<String, Long>
        get() = read("peers")
        set(value) = write("peers", value)

    private val map = MapSerializer(String.serializer(), Long.serializer())
    private fun read(key: String): Map<String, Long> =
        prefs.getString(key, null)?.let { Json.decodeFromString(map, it) }.orEmpty()
    private fun write(key: String, value: Map<String, Long>) =
        prefs.edit(commit = true) { putString(key, Json.encodeToString(map, value)) }

    /** Items changed on both devices since the person last looked, as "list\tname". */
    var clashes: List<String>
        get() = prefs.getString("clashes", null)?.split('\n')?.filter { it.isNotEmpty() }.orEmpty()
        set(value) = prefs.edit { putString("clashes", value.joinToString("\n")) }

    fun start(device: String) {
        forget(restored = false)
        prefs.edit(commit = true) {
            putString("device", device)
            putBoolean("on", true)
        }
    }

    fun forget(restored: Boolean) {
        prefs.edit(commit = true) {
            clear()
            putBoolean("restored", restored)
        }
        // Kept past turning off: after rejoining, its ids are known to name the same items as before.
        val head = File(directory, HEAD)
        if (head.isFile) Files.move(head.toPath(), former.toPath(), ATOMIC_MOVE)
        directory.deleteRecursively()
    }

    fun head(backups: BackupService): Revision? = load(File(directory, HEAD), backups)
    fun former(backups: BackupService): Revision? = load(former, backups)
    fun pending(backups: BackupService): Revision? = load(File(directory, PENDING), backups)
    fun saveHead(bytes: ByteArray) = writeAtomically(File(directory, HEAD), bytes)
    fun savePending(bytes: ByteArray) = writeAtomically(File(directory, PENDING), bytes)
    fun promotePending() {
        Files.move(File(directory, PENDING).toPath(), File(directory, HEAD).toPath(), ATOMIC_MOVE)
    }

    fun dropPending() {
        File(directory, PENDING).delete()
    }

    fun saveCopy(device: String, number: Long, bytes: ByteArray) =
        writeAtomically(File(copies, SyncCodec.name(device, number)), bytes)

    fun copies(backups: BackupService): List<Revision> =
        copies.listFiles().orEmpty().mapNotNull { load(it, backups, it.name) }

    fun deleteCopy(revision: Revision) {
        File(copies, SyncCodec.name(revision.header.device, revision.header.number)).delete()
    }

    private fun load(file: File, backups: BackupService, name: String? = null): Revision? {
        if (!file.isFile) return null
        val bytes = file.readBytes()
        // The head carries its own device and number, which the name check needs.
        val given = name ?: run {
            val line = String(bytes, Charsets.UTF_8).substringBefore('\n')
            val device = Regex("\"device\":\"([0-9a-f]{32})\"").find(line)?.groupValues?.get(1) ?: return null
            val number = Regex("\"number\":([0-9]+)").find(line)?.groupValues?.get(1) ?: return null
            SyncCodec.name(device, number.toLong())
        }
        return (SyncCodec.decode(given, bytes, backups) as? Decoded.Ok)?.revision
    }

    private companion object {
        const val HEAD = "head.json"
        const val PENDING = "pending.json"
    }
}

/** Replaces [target] in one step, so a crash leaves the old file or the new one. */
internal fun writeAtomically(target: File, bytes: ByteArray) {
    val parent = checkNotNull(target.parentFile)
    if (!parent.isDirectory && !parent.mkdirs()) throw IOException("Cannot create $parent")
    val temporary = File(parent, target.name + ".tmp")
    FileOutputStream(temporary).use {
        it.write(bytes)
        it.fd.sync()
    }
    Files.move(temporary.toPath(), target.toPath(), ATOMIC_MOVE)
}
