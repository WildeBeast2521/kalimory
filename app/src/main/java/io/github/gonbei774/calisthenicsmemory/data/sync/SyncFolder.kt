package io.github.gonbei774.calisthenicsmemory.data.sync

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import io.github.gonbei774.calisthenicsmemory.ui.screens.BackupFileIo
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import java.io.IOException

internal class SyncFolderUnsupportedException : IOException("Folder does not support publishing revisions")

internal class SyncFolder(
    private val resolver: ContentResolver,
    private val tree: Uri,
    private val backupService: BackupService,
    private val headers: MutableMap<Uri, SyncRevision>,
) {
    private val rootId = DocumentsContract.getTreeDocumentId(tree)
    private val parent = DocumentsContract.buildDocumentUriUsingTree(tree, rootId)

    fun checkCanCreate() {
        checkFlag(parent, DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE)
    }

    private fun checkFlag(document: Uri, flag: Int) {
        val supported = resolver.query(
            document, arrayOf(DocumentsContract.Document.COLUMN_FLAGS), null, null, null,
        )?.use { cursor -> cursor.moveToFirst() && (cursor.getInt(0) and flag) != 0 }
        if (supported != true) throw SyncFolderUnsupportedException()
    }

    fun list(): Map<SyncRevision, Uri>? {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId)
        val files = mutableMapOf<SyncRevision, Uri>()
        val ids = mutableSetOf<String>()
        val present = mutableSetOf<Uri>()
        resolver.query(
            children,
            arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null, null, null,
        )?.use { cursor ->
            if (cursor.extras.getBoolean(DocumentsContract.EXTRA_LOADING)) return null
            while (cursor.moveToNext()) {
                val match = SyncFileFormat.revisionFile.matchEntire(cursor.getString(1)) ?: continue
                val id = match.groupValues[1]
                val uri = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))
                present.add(uri)
                val header = headers.getOrPut(uri) { readHeader(uri) }
                require(header.id == id && ids.add(id)) { "Unexpected sync revision in folder" }
                files[header] = uri
            }
        } ?: throw IOException("Unable to list sync folder")
        headers.keys.retainAll(present)
        return files
    }

    private fun readHeader(uri: Uri): SyncRevision {
        val stream = resolver.openInputStream(uri) ?: throw IOException("Unable to read sync file")
        return stream.bufferedReader(Charsets.UTF_8).use { reader ->
            val header = buildString {
                repeat(SyncFileFormat.MAX_HEADER) {
                    val char = reader.read()
                    if (char == -1 || char == '\n'.code) return@buildString
                    append(char.toChar())
                }
            }
            SyncFileFormat.decodeHeader(header)
        }
    }

    fun load(revision: SyncRevision, uri: Uri): BackupData {
        val content = BackupFileIo.readUtf8({ resolver.openInputStream(uri) })
        return SyncFileFormat.decode(content, revision, backupService)
    }

    fun stage(revision: SyncRevision, data: BackupData): Uri {
        checkCanCreate()
        val content = SyncFileFormat.encode(revision, data)
        // The folder synchronizer may see this file, but readers ignore it until the final rename.
        val temporary = DocumentsContract.createDocument(
            resolver, parent, "application/json", pendingName(revision.id),
        ) ?: throw IOException("Unable to create sync file")
        var verified = false
        try {
            checkFlag(temporary, DocumentsContract.Document.FLAG_SUPPORTS_RENAME)
            BackupFileIo.writeUtf8({ resolver.openOutputStream(temporary, "wt") }, content)
            load(revision, temporary)
            verified = true
            return temporary
        } finally {
            if (!verified) runCatching { DocumentsContract.deleteDocument(resolver, temporary) }
        }
    }

    /** If the staged URI has disappeared, the rename may already have succeeded. Wait for the listing. */
    fun resumePublication(id: String, document: Uri) {
        val name = try {
            displayName(document)
        } catch (_: java.io.FileNotFoundException) {
            null
        }
        if (name != pendingName(id)) return
        val revision = readHeader(document)
        require(revision.id == id) { "Unexpected pending sync revision" }
        load(revision, document)
        publish(id, document)
    }

    fun publish(id: String, document: Uri) {
        checkFlag(document, DocumentsContract.Document.FLAG_SUPPORTS_RENAME)
        val filename = "kalimory_sync_${id}.json"
        val finalUri = try {
            DocumentsContract.renameDocument(resolver, document, filename)
        } catch (_: UnsupportedOperationException) {
            throw SyncFolderUnsupportedException()
        } ?: throw IOException("Unable to publish sync file")
        require(displayName(finalUri) == filename) { "Unexpected sync filename" }
    }

    private fun pendingName(id: String): String = "kalimory_pending_${id}.json"

    private fun displayName(document: Uri): String? =
        resolver.query(document, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
}
