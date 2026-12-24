package io.github.gonbei774.calisthenicsmemory.ui.components

import android.app.Application
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutFocusTest {
    @get:Rule val compose = createComposeRule()

    /** With a screen reader on, each new phase starts on its main button. */
    @Test fun `the main button takes focus again when the phase changes`() {
        val manager = ApplicationProvider.getApplicationContext<Application>().getSystemService(AccessibilityManager::class.java)
        shadowOf(manager).setTouchExplorationEnabled(true)
        var label by mutableStateOf("Start")
        compose.setContent { CalisthenicsMemoryTheme { WorkoutPrimaryButton(label, {}) } }
        compose.onNodeWithText("Start").assertIsFocused()
        label = "Skip rest"
        compose.onNodeWithText("Skip rest").assertIsFocused()
    }
}
