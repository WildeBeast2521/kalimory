package io.github.gonbei774.calisthenicsmemory.data.sync

import android.app.Application
import android.content.Context
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@OptIn(ExperimentalCoroutinesApi::class)
class FolderSyncControllerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val tree = DocumentsContract.buildTreeDocumentUri("sync-controller-test", "root")
    private val engine = FakeEngine()
    private val controller = FolderSyncController(context, engine)

    @Test fun acceptedJoinWaitsUntilItCanApplyAndPassesOriginalQuestion() = runBlocking {
        controller.select(tree)
        val question = SyncOutcome.AskToCombine(2, 4, "opaque")
        engine.result = question
        controller.check { true }
        assertEquals(question, controller.outcome.value)

        controller.accept(question)
        controller.check { false }
        assertNull(engine.joined)
        assertEquals(SyncOutcome.TryLater, controller.outcome.value)

        controller.check { true }
        assertEquals(question, engine.joined)
        assertEquals(SyncOutcome.Applied(4, 0, 0, 0), nextNotice())
    }

    @Test fun decliningTurnsOffSyncAndClearsFolder() = runBlocking {
        controller.select(tree)
        engine.result = SyncOutcome.AskToCombine(2, 4, "opaque")
        controller.check { true }
        controller.turnOff()
        assertFalse(engine.isOn.value)
        assertNull(controller.folder.value)
        assertNull(engine.joined)
    }

    @Test fun storageErrorsReachTheAppWideFeedbackStream() = runBlocking {
        controller.select(tree)
        engine.failure = SyncFolderLostException()
        controller.check { true }
        assertEquals(SyncOutcome.FolderLost, nextNotice())

        engine.failure = IOException("provider write failed")
        controller.check { true }
        assertEquals(SyncOutcome.Failed, nextNotice())
    }

    @Test fun resumeAndSavedChangesScheduleSerializedChecks() = runTest {
        val resumed = MutableStateFlow(false)
        val firstCheck = CompletableDeferred<Unit>()
        engine.onRun = { if (engine.runs == 1) firstCheck.await() }
        controller.select(tree)
        backgroundScope.launch { controller.observeTriggers(resumed) }
        backgroundScope.launch { controller.consumeChecks({ resumed.value }, resumed) { resumed.value } }
        runCurrent()
        assertEquals(0, engine.runs)

        resumed.value = true
        runCurrent()
        assertEquals(1, engine.runs)

        engine.changes.emit(Unit)
        advanceTimeBy(300)
        engine.changes.emit(Unit)
        advanceTimeBy(499)
        runCurrent()
        assertEquals(1, engine.runs)

        advanceTimeBy(1)
        runCurrent()
        controller.requestCheck()
        firstCheck.complete(Unit)
        runCurrent()
        assertEquals(2, engine.runs)
    }

    @Test fun deferredSyncWaitsForEligibilityAndRetriesRepeatedDeferrals() = runTest {
        val eligible = MutableStateFlow(false)
        engine.onRun = {
            engine.result = if (engine.runs < 4) SyncOutcome.TryLater else SyncOutcome.UpToDate
        }
        controller.select(tree)
        backgroundScope.launch { controller.consumeChecks({ true }, eligible) { eligible.value } }
        runCurrent()
        advanceTimeBy(10_000)
        assertEquals(1, engine.runs)

        eligible.value = true
        runCurrent()
        advanceTimeBy(3_501)
        assertEquals(4, engine.runs)
        assertEquals(SyncOutcome.UpToDate, controller.outcome.value)
    }

    @Test fun failedFolderChangeKeepsOldLocationAndReleasesNewGrant() = runBlocking {
        val replacement = DocumentsContract.buildTreeDocumentUri("sync-controller-test", "replacement")
        controller.select(tree)
        engine.onTurnOn = { throw IOException("Could not start the new session") }

        controller.select(replacement)

        assertEquals(tree, controller.folder.value)
        assertFalse(engine.isOn.value)
        assertEquals(listOf(tree), context.contentResolver.persistedUriPermissions.map { it.uri })
        assertEquals(SyncOutcome.Failed, controller.outcome.value)
    }

    @Test fun cancellingCallerDuringFolderChangeFinishesTheTransition() = runTest {
        val replacement = DocumentsContract.buildTreeDocumentUri("sync-controller-test", "replacement")
        val finishTurningOff = CompletableDeferred<Unit>()
        controller.select(tree)
        engine.onTurnOff = { finishTurningOff.await() }
        val selection = launch { controller.select(replacement) }
        runCurrent()

        selection.cancel()
        finishTurningOff.complete(Unit)
        selection.join()

        assertEquals(replacement, controller.folder.value)
        assertTrue(engine.isOn.value)
        assertEquals(listOf(replacement), context.contentResolver.persistedUriPermissions.map { it.uri })
    }

    @Test fun recreatedUiUsesSameControllerDuringSuspendedFolderSwitch() = runTest {
        val store = ViewModelStore()
        val factory = ViewModelProvider.AndroidViewModelFactory(context.applicationContext as Application)
        fun controllerFromUi(): FolderSyncController =
            ViewModelProvider.create(store, factory)[FolderSyncViewModel::class].controllerFor(engine)

        try {
            val first = controllerFromUi()
            first.select(tree)
            val replacement = DocumentsContract.buildTreeDocumentUri("sync-controller-test", "replacement")
            val finishTurningOff = CompletableDeferred<Unit>()
            engine.onTurnOff = { finishTurningOff.await() }
            val selection = launch { first.select(replacement) }
            runCurrent()

            val recreated = controllerFromUi()
            assertSame(first, recreated)
            val check = launch { recreated.check { true } }
            runCurrent()
            assertEquals(0, engine.runs)
            selection.cancel()
            finishTurningOff.complete(Unit)
            selection.join()
            check.join()

            assertEquals(replacement, recreated.folder.value)
            assertEquals(1, engine.runs)
        } finally {
            store.clear()
        }
    }

    private suspend fun nextNotice(): SyncOutcome = coroutineScope {
        val received = CompletableDeferred<SyncOutcome>()
        val observer = launch { controller.presentNotices { received.complete(it) } }
        try {
            withTimeout(1_000) { received.await() }
        } finally {
            observer.cancelAndJoin()
        }
    }

    private class FakeEngine : FolderSync {
        override val isOn = MutableStateFlow(false)
        override val turnedOffByRestore = MutableStateFlow(false)
        override val changes = MutableSharedFlow<Unit>()
        var result: SyncOutcome = SyncOutcome.UpToDate
        var failure: IOException? = null
        var joined: SyncOutcome.AskToCombine? = null

        var runs = 0
        var onRun: suspend () -> Unit = {}
        var onTurnOn: suspend () -> Unit = {}
        var onTurnOff: suspend () -> Unit = {}

        override suspend fun turnOn() {
            onTurnOn()
            isOn.value = true
        }

        override suspend fun turnOff() {
            onTurnOff()
            isOn.value = false
        }

        override suspend fun run(folder: SyncFolder, mayApply: () -> Boolean): SyncOutcome {
            runs++
            onRun()
            failure?.let { throw it }
            return result
        }

        override suspend fun join(
            folder: SyncFolder,
            question: SyncOutcome.AskToCombine,
            mayApply: () -> Boolean,
        ): SyncOutcome {
            if (!mayApply()) return SyncOutcome.TryLater
            joined = question
            return SyncOutcome.Applied(4, 0, 0, 0)
        }
    }
}
