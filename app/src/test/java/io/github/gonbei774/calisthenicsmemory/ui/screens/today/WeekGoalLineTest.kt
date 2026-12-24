package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WeekGoalLineTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aReachedGoalShowsTheTextAndACheck() {
        compose.setContent {
            CalisthenicsMemoryTheme { WeekGoalLine(weekSummaryText(trained = 4, goal = 4), reached = true) }
        }
        compose.onNodeWithText("Goal reached", substring = true).assertExists()
        compose.onNodeWithTag("goalReached", useUnmergedTree = true).assertExists()
    }
}
