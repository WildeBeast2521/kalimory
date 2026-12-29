package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.design.component.LocalFolderSyncApplyGuard
import io.github.gonbei774.calisthenicsmemory.ui.design.component.FolderSyncApplyGuard
import io.github.gonbei774.calisthenicsmemory.ui.design.component.BlockFolderSyncWhile
import android.content.Context
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalAlertDialog
import io.github.gonbei774.calisthenicsmemory.data.sync.FolderSync
import io.github.gonbei774.calisthenicsmemory.data.sync.FolderSyncController
import io.github.gonbei774.calisthenicsmemory.data.sync.SyncFolder
import io.github.gonbei774.calisthenicsmemory.data.sync.SyncOutcome
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class FolderSyncEffectsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun modalAndLiveEditorStateBlockApplyIndependentlyOfWindowFocus() {
        val guard = FolderSyncApplyGuard()
        val editor = mutableStateOf(false)
        val dialog = mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalFolderSyncApplyGuard provides guard) {
                BlockFolderSyncWhile { editor.value }
                if (dialog.value) {
                    KalAlertDialog(onDismissRequest = {}, title = { Text("Confirm") }, confirmButton = {})
                }
            }
        }
        compose.runOnIdle {
            assertFalse(guard.isBlocked)
            editor.value = true
            assertTrue(guard.isBlocked)
            dialog.value = true
        }
        compose.onNodeWithText("Confirm").assertExists()
        compose.runOnIdle {
            editor.value = false
            assertTrue(guard.isBlocked)
            dialog.value = false
        }
        compose.runOnIdle { assertFalse(guard.isBlocked) }
    }

    @Test fun backgroundFailureWaitsForForegroundAndSurvivesAnInterruptedSnackbar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = object : FolderSync {
            override val isOn = MutableStateFlow(false)
            override val turnedOffByRestore = MutableStateFlow(false)
            override val changes = emptyFlow<Unit>()
            override suspend fun turnOn() = Unit
            override suspend fun turnOff() = Unit
            override suspend fun run(folder: SyncFolder, mayApply: () -> Boolean) = SyncOutcome.UpToDate
            override suspend fun join(folder: SyncFolder, question: SyncOutcome.AskToCombine, mayApply: () -> Boolean) =
                SyncOutcome.UpToDate
        }
        val controller = FolderSyncController(context, engine)
        val host = SnackbarHostState()
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry.createUnsafe(this)
        }
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        compose.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                FolderSyncEffects(controller, host) { true }
                SnackbarHost(host)
            }
        }

        compose.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        engine.isOn.value = true
        runBlocking { controller.check { true } }
        val message = context.getString(R.string.profile_sync_lost)
        compose.onNodeWithText(message).assertDoesNotExist()

        compose.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        compose.onNodeWithText(message).assertExists()
        compose.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        compose.waitForIdle()
        compose.runOnIdle { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        compose.onNodeWithText(message).assertExists()
    }
}
