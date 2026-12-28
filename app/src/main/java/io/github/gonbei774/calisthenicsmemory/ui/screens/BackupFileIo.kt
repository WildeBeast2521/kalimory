package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.content.Context
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupFailureKind
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets

class BackupSizeLimitException(val limitBytes: Int) :
    IOException("Backup exceeds the $limitBytes byte limit")

object BackupFileIo {
    const val MAX_BACKUP_BYTES: Int = 50 * 1024 * 1024

    @Throws(IOException::class)
    fun readUtf8(
        openStream: () -> InputStream?,
        maxBytes: Int = MAX_BACKUP_BYTES
    ): String {
        require(maxBytes >= 0) { "maxBytes must not be negative" }
        val input = openStream() ?: throw IOException("Unable to open backup for reading")
        return input.use {
            val bytes = ByteArrayOutputStream(minOf(maxBytes, DEFAULT_BUFFER_SIZE))
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0
            while (true) {
                val read = it.read(buffer)
                if (read == -1) break
                if (read == 0) continue
                if (total > maxBytes - read) throw BackupSizeLimitException(maxBytes)
                bytes.write(buffer, 0, read)
                total += read
            }
            // Some editors put a byte order mark in front of a file they save again.
            bytes.toString(StandardCharsets.UTF_8.name()).removePrefix("\uFEFF")
        }
    }

    @Throws(IOException::class)
    fun writeUtf8(openStream: () -> OutputStream?, value: String) {
        val output = openStream() ?: throw IOException("Unable to open backup for writing")
        output.use {
            it.write(value.toByteArray(StandardCharsets.UTF_8))
            it.flush()
        }
    }

    /**
     * Writes [value], then reads the file back: true only when it holds exactly [value] and
     * [isRestorable] accepts it, so a backup taken before a restore is known to be readable.
     */
    @Throws(IOException::class)
    fun writeAndVerify(
        openOutput: () -> OutputStream?,
        openInput: () -> InputStream?,
        value: String,
        isRestorable: (String) -> Boolean,
    ): Boolean {
        writeUtf8(openOutput, value)
        val readBack = readUtf8(openInput)
        return readBack == value && isRestorable(readBack)
    }
}

/**
 * What to tell the person about a backup that could not be read or restored: a sentence in their language
 * for a file that is invalid or from a newer version, and a general one for a database error.
 */
fun BackupResult.Failure.userText(context: Context): String = when {
    newerVersion -> context.getString(R.string.backup_failure_newer)
    kind == BackupFailureKind.DATABASE -> context.getString(R.string.error_occurred)
    else -> context.getString(R.string.backup_failure_invalid)
}
