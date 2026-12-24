package io.github.gonbei774.calisthenicsmemory.ui.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalSetEntry
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.SetEntryState
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.SimpleSetHero
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** While a value is being entered it stands in the hero zone, so the set label must leave. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SimpleSetHeroTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `the set label gives way to the value being saved`() {
        val entry = SetEntryState().apply { open = true }
        compose.setContent {
            CalisthenicsMemoryTheme {
                CompositionLocalProvider(LocalSetEntry provides entry) { SimpleSetHero(1, 3, null, 5, null) }
            }
        }
        compose.onNodeWithText("Set 1/3").assertDoesNotExist()
    }
}
