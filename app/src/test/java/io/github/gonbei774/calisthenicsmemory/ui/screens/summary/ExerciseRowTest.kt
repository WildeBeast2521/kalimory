package io.github.gonbei774.calisthenicsmemory.ui.screens.summary

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseResult
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** An exercise whose sets were all skipped says so, instead of showing a unit with no number. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ExerciseRowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `an exercise with every set skipped says skipped`() {
        compose.setContent {
            CalisthenicsMemoryTheme {
                ExerciseRow(ExerciseResult("Scapular pull-up", ExerciseKind.DYNAMIC, emptyList(), plannedSets = 3, lastTimeTotal = null), interval = false, delayMillis = 0)
            }
        }
        compose.onNodeWithText("Skipped").assertExists()
    }
}
