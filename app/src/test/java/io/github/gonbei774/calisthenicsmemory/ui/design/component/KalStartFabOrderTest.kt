package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The first action of the Start menu sits nearest the thumb: bottom to top. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KalStartFabOrderTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theFirstActionIsAtTheBottom() {
        val labels = listOf("Exercise", "Program", "Interval", "Log a past workout")
        compose.setContent {
            CalisthenicsMemoryTheme {
                KalStartFab(labels.map { KalFabAction(it, AppIcons.Play) {} }, expanded = true, onExpandedChange = {}, description = "Start")
            }
        }
        val tops = labels.map { compose.onNodeWithText(it).fetchSemanticsNode().boundsInRoot.top }
        assertTrue("$tops", tops == tops.sortedDescending() && tops.distinct().size == 4)
    }
}
