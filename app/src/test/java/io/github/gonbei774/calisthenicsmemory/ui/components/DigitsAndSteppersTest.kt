package io.github.gonbei774.calisthenicsmemory.ui.components

import android.app.Application
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.ui.components.common.NumberStepButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalRollingNumber
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepper
import io.github.gonbei774.calisthenicsmemory.ui.design.component.NumeralRole
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import org.junit.Assert.assertEquals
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
@Config(sdk = [35], qualifiers = "w411dp-h731dp-xhdpi")
class DigitsAndSteppersTest {
    @get:Rule
    val compose = createComposeRule()

    private fun picture(direction: LayoutDirection, set: (LayoutDirection) -> Unit): Bitmap {
        set(direction)
        compose.waitForIdle()
        return compose.onNodeWithTag("number").captureToImage().asAndroidBitmap()
    }

    // A number reads left to right in Arabic too: 18 must never come out as 81. With motion on, where the
    // digits are laid out one by one to roll.
    @Test fun digitsKeepTheirOrderRightToLeft() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<Application>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        var motion = false
        var number by mutableStateOf(18)
        var direction by mutableStateOf(LayoutDirection.Ltr)
        compose.setContent {
            CalisthenicsMemoryTheme {
                motion = motionEnabled()
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    Box(Modifier.width(200.dp).height(100.dp).testTag("number"), contentAlignment = Alignment.Center) {
                        KalRollingNumber(number, NumeralRole.Medium, "$number")
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue("Motion is off", motion)
        val ltr = picture(LayoutDirection.Ltr) { direction = it }
        val rtl = picture(LayoutDirection.Rtl) { direction = it }
        assertTrue("KalRollingNumber is reversed", ltr.sameAs(rtl))
        // Reversed digits do look different, so the comparison above can fail.
        number = 81
        assertFalse("18 and 81 look the same", rtl.sameAs(picture(LayoutDirection.Rtl) { direction = it }))
    }

    // A scroll that starts on a plus or minus button scrolls, and changes nothing; a tap still steps once.
    @Test fun scrollingFromAStepperButtonChangesNothing() {
        var small = 5
        var big by mutableStateOf(5)
        compose.setContent {
            CalisthenicsMemoryTheme {
                Column(Modifier.height(300.dp).verticalScroll(rememberScrollState())) {
                    NumberStepButton(increment = true, contentDescription = "small") { small++; true }
                    KalStepper(big, { big = it }, 0..100, "$big", "reps", "more", "fewer", Modifier.testTag("stepper"))
                    Box(Modifier.height(1000.dp))
                }
            }
        }
        compose.onNodeWithContentDescription("small").performTouchInput { swipeUp(endY = -200f) }
        compose.onNodeWithTag("stepper").performTouchInput { swipe(Offset(right - 40f, centerY), Offset(right - 40f, centerY - 400f), 200) }
        compose.waitForIdle()
        assertEquals("small button", 5, small)
        assertEquals("stepper", 5, big)
    }

    @Test fun aTapStepsOnce() {
        var small = 5
        compose.setContent { CalisthenicsMemoryTheme { NumberStepButton(increment = true, contentDescription = "small") { small++; true } } }
        compose.onNodeWithContentDescription("small").performTouchInput { down(center); up() }
        compose.waitForIdle()
        assertEquals(6, small)
    }
}
