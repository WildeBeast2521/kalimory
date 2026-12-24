package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** TalkBack adjusts a stepper by swiping: each swipe is one step, whatever its size. */
@RunWith(RobolectricTestRunner::class)
class KalStepperSwipeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aSwipeStepsOnce() {
        var rest by mutableIntStateOf(30)
        compose.setContent {
            CalisthenicsMemoryTheme { KalStepper(rest, { rest = it }, 0..600, "$rest", "s", "Less", "More", step = 15) }
        }
        val stepper = compose.onNode(hasContentDescription("30 s"))
        stepper.performSemanticsAction(SemanticsActions.SetProgress) { it(31f) }
        assertEquals(45, rest)
        compose.onNode(hasContentDescription("45 s")).performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        assertEquals(30, rest)
    }
}
