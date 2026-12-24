package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import io.github.gonbei774.calisthenicsmemory.ui.screens.layoutProblems
import io.github.gonbei774.calisthenicsmemory.ui.screens.tapTargetProblems
import io.github.gonbei774.calisthenicsmemory.ui.screens.textFitProblems
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ConfirmAndNoticeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `delete confirms with Delete and cancels with Cancel`() {
        var deleted = 0
        var dismissed = 0
        compose.setContent {
            CalisthenicsMemoryTheme {
                ConfirmDeleteDialog("Delete program?", "Upper body and its sets are removed.", onConfirm = { deleted++ }, onDismiss = { dismissed++ })
            }
        }
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(1, deleted)
        assertEquals(1, dismissed)
    }

    @Test fun `discard names its way back`() {
        var kept = 0
        compose.setContent { CalisthenicsMemoryTheme { DiscardDialog(onDiscard = {}, onKeepEditing = { kept++ }) } }
        compose.onNodeWithText("Keep editing").performClick()
        assertEquals(1, kept)
    }

    @Test fun `a notice shows its text and its action for every kind`() {
        var acted = 0
        compose.setContent {
            CalisthenicsMemoryTheme {
                Column {
                    NoticeKind.entries.forEach { Notice("This is the ${it.name} text", kind = it, action = "Do ${it.name}" to { acted++ }) }
                }
            }
        }
        NoticeKind.entries.forEach { compose.onNodeWithText("This is the ${it.name} text").assertExists() }
        compose.onNodeWithText("Do Warning").performClick()
        assertEquals(1, acted)
    }

    @Test fun `a notice fits at 200 percent text`() {
        RuntimeEnvironment.setFontScale(2f)
        try {
            compose.setContent {
                CalisthenicsMemoryTheme { Notice("Restoring replaces all current data, including your history.", kind = NoticeKind.Error, action = "Back up first" to {}) }
            }
            val problems = textFitProblems(compose) + layoutProblems(compose, RuntimeEnvironment.getApplication().resources.displayMetrics.widthPixels) +
                tapTargetProblems(compose, Density(2f))
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    @Test fun `undo returns false when the snackbar is dismissed`() = runBlocking {
        val host = SnackbarHostState()
        val result = async { host.showUndo("Weight deleted", "Undo") }
        while (host.currentSnackbarData == null) yield()
        host.currentSnackbarData?.dismiss()
        assertEquals(false, result.await())
    }
}
