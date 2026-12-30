package io.github.gonbei774.calisthenicsmemory.data.sync

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

internal class DocumentSyncFolder(
    private val resolver: ContentResolver,
    private val tree: Uri,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SyncFolder {
    private val rootId = DocumentsContract.getTreeDocumentId(tree)
    private val root = documentUri(rootId)

    override suspend fun list(): List<SyncFile> {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId)
        repeat(LIST_ATTEMPTS) { attempt ->
            val files = access {
                query(children).use { cursor ->
                    if (cursor.extras.getBoolean(DocumentsContract.EXTRA_LOADING)) null
                    else buildList<SyncFile> {
                        while (cursor.moveToNext()) {
                            if (cursor.getString(3) != Document.MIME_TYPE_DIR) add(cursor.syncFile())
                        }
                    }
                }
            }
            if (files != null) return files
            if (attempt < LIST_ATTEMPTS - 1) delay(LIST_RETRY_DELAY_MS)
        }
        throw IOException("The provider is still loading the folder")
    }

    override suspend fun read(file: SyncFile, maxBytes: Int): ByteArray {
        require(maxBytes >= 0)
        return access { readBytes(file, maxBytes) }
    }

    private fun readBytes(file: SyncFile, maxBytes: Int): ByteArray {
        if (file.size != null && file.size > maxBytes) throw IOException("Sync file exceeds size limit")
        val input = resolver.openInputStream(documentUri(file.documentId))
            ?: throw IOException("Cannot open sync file")
        return input.use {
            val result = ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val remaining = maxBytes - result.size()
                val count = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining.toLong() + 1).toInt())
                if (count < 0) break
                if (count > remaining) throw IOException("Sync file exceeds size limit")
                result.write(buffer, 0, count)
            }
            result.toByteArray()
        }
    }

    override suspend fun create(name: String, bytes: ByteArray): SyncFile = access {
        val uri = DocumentsContract.createDocument(resolver, root, "application/json", name)
            ?: throw IOException("Could not create sync file")
        var written = false
        try {
            val file = query(uri).use { cursor ->
                if (!cursor.moveToFirst()) throw IOException("Created sync file is missing")
                cursor.syncFile()
            }
            if (file.name != name) throw IOException("Provider changed the sync file name")
            val output = resolver.openOutputStream(uri, "w") ?: throw IOException("Cannot write sync file")
            output.use { it.write(bytes) }
            written = true
            file.copy(size = bytes.size.toLong())
        } finally {
            if (!written) runCatching { DocumentsContract.deleteDocument(resolver, uri) }
        }
    }

    override suspend fun delete(file: SyncFile) = access {
        if (!DocumentsContract.deleteDocument(resolver, documentUri(file.documentId))) {
            throw IOException("Could not delete sync file")
        }
    }

    private fun documentUri(id: String) = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    private fun query(uri: Uri): Cursor =
        resolver.query(uri, columns, null, null, null) ?: throw IOException("Cannot query sync folder")

    private fun Cursor.syncFile() = SyncFile(getString(1), getString(0), if (isNull(2)) null else getLong(2))

    private fun checkRoot() {
        val grant = resolver.persistedUriPermissions.any { it.uri == tree && it.isReadPermission && it.isWritePermission }
        if (!grant) throw SyncFolderLostException()
        try {
            val cursor = resolver.query(root, arrayOf(Document.COLUMN_DOCUMENT_ID), null, null, null)
                ?: throw SyncFolderLostException()
            cursor.use { if (!it.moveToFirst()) throw SyncFolderLostException() }
        } catch (error: java.io.FileNotFoundException) {
            throw SyncFolderLostException(error)
        } catch (error: SecurityException) {
            throw SyncFolderLostException(error)
        }
    }

    private suspend fun <T> access(operation: () -> T): T = withContext(ioDispatcher) {
        try {
            checkRoot()
            try {
                operation()
            } catch (error: SecurityException) {
                checkRoot()
                throw IOException("Access to the sync file was denied", error)
            } catch (error: IOException) {
                checkRoot()
                throw error
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: RuntimeException) {
            throw IOException("The sync folder provider failed", error)
        }
    }

    private companion object {
        const val LIST_ATTEMPTS = 7
        const val LIST_RETRY_DELAY_MS = 500L
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_SIZE, Document.COLUMN_MIME_TYPE)
    }
}
