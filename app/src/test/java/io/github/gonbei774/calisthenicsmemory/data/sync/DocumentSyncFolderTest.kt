package io.github.gonbei774.calisthenicsmemory.data.sync

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ProviderInfo
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DocumentSyncFolderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val resolver = context.contentResolver
    private val tree = DocumentsContract.buildTreeDocumentUri("sync-test", "root")
    private val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, "root")
    private val child = DocumentsContract.buildDocumentUriUsingTree(tree, "file")
    private val file = SyncFile("sync.json", "file", null)
    private val folder = DocumentSyncFolder(resolver, tree)
    private val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
    private val provider = TestProvider()

    @Before fun setUp() {
        provider.attachInfo(context, ProviderInfo().apply {
            authority = "sync-test"
            exported = true
        })
        ShadowContentResolver.registerProviderInternal("sync-test", provider)
        resolver.takePersistableUriPermission(tree, flags)
    }

    @Test fun revokedPermissionIsFolderLost() {
        resolver.releasePersistableUriPermission(tree, flags)
        assertThrows(SyncFolderLostException::class.java) { runBlocking { folder.list() } }
        assertThrows(SyncFolderLostException::class.java) { runBlocking { folder.read(file, 8) } }
        assertThrows(SyncFolderLostException::class.java) { runBlocking { folder.create(file.name, byteArrayOf()) } }
        assertThrows(SyncFolderLostException::class.java) { runBlocking { folder.delete(file) } }
    }

    @Test fun removedRootIsFolderLost() {
        provider.rootPresent = false
        assertThrows(SyncFolderLostException::class.java) { runBlocking { folder.list() } }
    }

    @Test fun readErrorsStayFileErrors() {
        shadowOf(resolver).registerInputStream(child, object : InputStream() {
            override fun read(): Int = throw IOException("read failed")
        })
        val error = assertThrows(IOException::class.java) { runBlocking { folder.read(file, 8) } }
        assertEquals("read failed", error.message)
    }

    @Test fun providerRuntimeExceptionDuringReadBecomesIoException() {
        val missing = IllegalArgumentException("The other device removed this file")
        shadowOf(resolver).registerInputStreamSupplier(child) { throw missing }
        val error = assertThrows(IOException::class.java) { runBlocking { folder.read(file, 8) } }
        assertTrue(generateSequence(error.cause) { it.cause }.any { it === missing })
    }

    @Test fun loadingFolderIsQueriedAgainUntilItsListingIsReady() {
        provider.loadingListings = 2
        assertEquals(listOf(file), runBlocking { folder.list() })
        assertEquals(3, provider.listQueries)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun persistentLoadingExhaustsRetryBudget() = runTest {
        val folder = DocumentSyncFolder(resolver, tree, StandardTestDispatcher(testScheduler))
        provider.loadingListings = Int.MAX_VALUE
        var failure: IOException? = null
        launch {
            try {
                folder.list()
            } catch (error: IOException) {
                failure = error
            }
        }
        advanceUntilIdle()
        assertEquals(7, provider.listQueries)
        assertEquals(3_000L, testScheduler.currentTime)
        assertEquals("The provider is still loading the folder", failure?.message)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test fun cancellingWhileLoadingStopsFurtherQueries() = runTest {
        val folder = DocumentSyncFolder(resolver, tree, StandardTestDispatcher(testScheduler))
        provider.loadingListings = Int.MAX_VALUE
        val listing = launch { folder.list() }
        runCurrent()
        listing.cancelAndJoin()
        advanceUntilIdle()
        assertTrue(listing.isCancelled)
        assertEquals(1, provider.listQueries)
    }

    @Test fun readChecksActualSizeWhenProviderDoesNotKnowIt() {
        shadowOf(resolver).registerInputStream(child, ByteArrayInputStream(byteArrayOf(1, 2, 3)))
        assertThrows(IOException::class.java) { runBlocking { folder.read(file, 2) } }
    }

    @Test fun writeFailureDeletesIncompleteDocument() {
        shadowOf(resolver).registerOutputStream(child, object : OutputStream() {
            override fun write(value: Int) = throw IOException("write failed")
        })
        val error = assertThrows(IOException::class.java) { runBlocking { folder.create(file.name, byteArrayOf(1)) } }
        if (error.message != "write failed") throw AssertionError("Expected the stream write to fail", error)
        assertNull(provider.createdName)
    }

    @Test fun autoRenamedDocumentIsRejectedAndDeleted() {
        provider.renameOnCreate = true
        val error = assertThrows(IOException::class.java) { runBlocking { folder.create(file.name, byteArrayOf(1)) } }
        assertEquals("Provider changed the sync file name", error.message)
        assertNull(provider.createdName)
    }

    private inner class TestProvider : ContentProvider() {
        var rootPresent = true
        var loadingListings = 0
        var listQueries = 0
        var renameOnCreate = false
        var createdName: String? = null

        override fun onCreate() = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): MatrixCursor {
            val columns = checkNotNull(projection)
            return MatrixCursor(columns).apply {
                if (uri == children) {
                    listQueries++
                    extras = Bundle().apply {
                        putBoolean(DocumentsContract.EXTRA_LOADING, listQueries <= loadingListings)
                    }
                    if (listQueries > loadingListings) addRow(arrayOf(file.documentId, file.name, null, "application/json"))
                    return@apply
                }
                when (DocumentsContract.getDocumentId(uri)) {
                    "root" -> if (rootPresent) addRow(arrayOf("root"))
                    "file" -> createdName?.let { name -> addRow(arrayOf("file", name, null, "application/json")) }
                }
            }
        }

        override fun call(method: String, arg: String?, extras: Bundle?): Bundle = Bundle().apply {
            when (method) {
                "android:createDocument" -> {
                    assertEquals("application/json", extras?.getString(Document.COLUMN_MIME_TYPE))
                    val name = extras?.getString(Document.COLUMN_DISPLAY_NAME)
                    createdName = if (renameOnCreate) "renamed.json" else name
                    putParcelable("uri", child)
                }
                "android:deleteDocument" -> createdName = null
                else -> error("Unexpected provider call: $method")
            }
        }

        override fun getType(uri: Uri): String? = null
        override fun insert(uri: Uri, values: ContentValues?): Uri? = unsupported()
        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?): Int = unsupported()
        override fun delete(uri: Uri, selection: String?, args: Array<out String>?): Int = unsupported()
        private fun unsupported(): Nothing = error("Expected DocumentsContract")
    }
}
