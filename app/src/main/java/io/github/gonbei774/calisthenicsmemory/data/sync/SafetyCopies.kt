package io.github.gonbei774.calisthenicsmemory.data.sync

import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Full backups kept in private storage from before synced changes were applied: one for each day,
 * the newest [KEEP] of them, and the two sides of the first combination, which stay.
 */
internal class SafetyCopies(private val directory: File, private val zone: () -> ZoneId = ZoneId::systemDefault) {

    /** Newest first. */
    fun list(): List<File> = directory.listFiles { file -> file.name.endsWith(".json") }.orEmpty()
        .sortedByDescending { it.lastModified() }

    fun daily(at: Long, json: String, backups: BackupService) {
        val day = DateTimeFormatter.ISO_LOCAL_DATE.format(Instant.ofEpochMilli(at).atZone(zone()))
        val file = File(directory, "$DAILY$day.json")
        if (file.isFile) return
        write(file, at, json, backups)
        directory.listFiles { f -> f.name.startsWith(DAILY) }.orEmpty().sortedByDescending { it.name }
            .drop(KEEP).forEach { it.delete() }
    }

    fun beforeCombining(at: Long, side: String, json: String, backups: BackupService) {
        val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").format(Instant.ofEpochMilli(at).atZone(zone()))
        write(File(directory, "combined_${stamp}_$side.json"), at, json, backups)
    }

    /** Throws unless the copy reads back as a backup: nothing is applied without one. */
    private fun write(file: File, at: Long, json: String, backups: BackupService) {
        writeAtomically(file, json.toByteArray())
        if (file.readText() != json || backups.parse(json) !is BackupResult.Success) {
            file.delete()
            throw IOException("The safety copy does not read back")
        }
        file.setLastModified(at)
    }

    companion object {
        const val KEEP = 7
        private const val DAILY = "before_"
    }
}
