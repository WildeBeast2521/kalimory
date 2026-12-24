package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "Tap the number to count": a tap on the number adds one, a long press takes one off. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CountStepperTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theNumberCountsWhenTheSettingIsOn() {
        WorkoutPreferences(ApplicationProvider.getApplicationContext()).setTapNumberToCountEnabled(true)
        var reps by mutableIntStateOf(5)
        compose.setContent { CalisthenicsMemoryTheme { CountNumber(rememberCounter(reps, 10, key = 0) { reps = it }) } }
        val number = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))
        number.performClick()
        compose.runOnIdle { assertEquals(6, reps) }
        number.performTouchInput { longClick() }
        compose.runOnIdle { assertEquals(5, reps) }
    }
}
