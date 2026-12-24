package io.github.gonbei774.calisthenicsmemory.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhase
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhaseEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhaseHost
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutPhaseTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `the screen keeps its colour when one of two parts asking for it leaves`() {
        var dial by mutableStateOf(true)
        var plain = Color.Unspecified
        var screen = Color.Unspecified
        compose.setContent {
            CalisthenicsMemoryTheme {
                plain = MaterialTheme.colorScheme.background
                WorkoutPhaseHost {
                    WorkoutPhaseEffect(WorkoutPhase.Work)
                    if (dial) WorkoutPhaseEffect(WorkoutPhase.Work)
                    screen = MaterialTheme.colorScheme.background
                }
            }
        }
        compose.waitForIdle()
        val warm = screen
        assertNotEquals(plain, warm)
        dial = false
        compose.waitForIdle()
        assertEquals(warm, screen)
    }
}
