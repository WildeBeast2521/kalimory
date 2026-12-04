package io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import android.app.Application
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.ReleaseTour
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReleaseTourScreenTest {
    @get:Rule val rule = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Application>()
    private fun text(id: Int) = context.getString(id)

    @Test fun `the first page shows its words and Skip, and Next moves on`() {
        rule.setContent { CalisthenicsMemoryTheme { ReleaseTourScreen(ReleaseTour.entries, {}, {}, animate = false) } }
        rule.onNodeWithText(text(ReleaseTour.entries[0].title)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.guide_skip)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.guide_next)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText(text(ReleaseTour.entries[1].title)).assertIsDisplayed()
    }

    @Test fun `Skip closes the tour`() {
        var closed = 0
        rule.setContent { CalisthenicsMemoryTheme { ReleaseTourScreen(ReleaseTour.entries, { closed++ }, {}, animate = false) } }
        rule.onNodeWithText(text(R.string.guide_skip)).performClick()
        assertEquals(1, closed)
    }

    @Test fun `the last page offers Done and All changes`() {
        var all = 0
        val last = listOf(ReleaseTour.entries.last())
        rule.setContent { CalisthenicsMemoryTheme { ReleaseTourScreen(last, {}, { all++ }, animate = false) } }
        rule.onNodeWithText(text(R.string.tour_done)).assertIsDisplayed()
        rule.onNodeWithText(text(R.string.tour_all_changes)).performClick()
        assertEquals(1, all)
    }
}
