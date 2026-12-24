package io.github.gonbei774.calisthenicsmemory.ui.navigation

import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StartActionsTest {
    @get:Rule val compose = createComposeRule()

    /** The first action is the one nearest the thumb. */
    @Test fun `the Start menu offers exercise, program, interval, then a past workout`() {
        var labels = emptyList<String>()
        compose.setContent { labels = startActions({}, {}, {}, {}).map { it.label } }
        compose.waitForIdle()
        assertEquals(listOf("Exercise", "Program", "Interval", "Log a past workout"), labels)
    }
}
