package io.github.gonbei774.calisthenicsmemory.ui.design

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.ui.design.color.BrandSchemes
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.KalTheme
import kotlin.coroutines.EmptyCoroutineContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What the theme promises beyond its colour tables (docs/ux.md). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h731dp-xhdpi")
class KalThemeTest {
    @get:Rule val compose = createComposeRule()

    private object NoNodes : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun onClear() = Unit
    }

    @Test fun `a missing theme fails instead of drawing the wrong colours`() {
        // A bare composition, so the error arrives as it was thrown and not through the test rule.
        val composition = Composition(NoNodes, Recomposer(EmptyCoroutineContext))
        assertThrows(IllegalStateException::class.java) { composition.setContent { LocalKalColors.current } }
    }

    @Test fun `the focused button has a ring and the other has none`() {
        // A button takes focus only while the last input was a key, not a touch.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        val focus = FocusRequester()
        lateinit var input: InputModeManager
        compose.setContent {
            input = LocalInputModeManager.current
            KalTheme(darkTheme = false) {
                Column {
                    KalButton("Cancel", {}, Modifier.testTag("other"))
                    KalButton("Save", {}, Modifier.testTag("focused").focusRequester(focus))
                }
            }
        }
        compose.runOnIdle { input.requestInputMode(InputMode.Keyboard); focus.requestFocus() }
        compose.onNodeWithTag("focused").assertIsFocused()
        val ring = pixels("focused", BrandSchemes.light.secondary)
        assertTrue("$ring pixels of ring", ring > 500)
        assertEquals(0, pixels("other", BrandSchemes.light.secondary))
    }

    private fun pixels(tag: String, color: Color): Int {
        val map = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        return (0 until map.height).sumOf { y -> (0 until map.width).count { x -> map[x, y] == color } }
    }

    @Test fun `a new theme fades in over 300 ms`() {
        var dark by mutableStateOf(false)
        var page = Color.Unspecified
        compose.setContent { KalTheme(darkTheme = dark) { page = MaterialTheme.colorScheme.background } }
        compose.waitForIdle()
        assertEquals(BrandSchemes.light.background, page)
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { dark = true; Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(150)
        assertNotEquals(BrandSchemes.light.background, page)
        assertNotEquals(BrandSchemes.dark.background, page)
        compose.mainClock.advanceTimeBy(300)
        assertEquals(BrandSchemes.dark.background, page)
    }
}
