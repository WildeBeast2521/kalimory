package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Turning the phone moves the workout's zones; what was typed or chosen in them stays. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1000dp-h1000dp-mdpi")
class StageTurnTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun whatEachZoneHoldsSurvivesATurn() {
        var turned by mutableStateOf(false)
        compose.setContent {
            CalisthenicsMemoryTheme {
                @Composable
                fun Counter(zone: String) {
                    var n by remember { mutableIntStateOf(0) }
                    Text("$zone $n", Modifier.clickableText { n++ })
                }
                WorkoutStage(
                    Modifier.requiredSize(if (turned) 731.dp else 411.dp, if (turned) 390.dp else 700.dp),
                    context = { Counter("context") },
                    hero = { Counter("hero") },
                    actions = { Counter("actions") },
                )
            }
        }
        val zones = listOf("context", "hero", "actions")
        zones.forEach { compose.onNodeWithText("$it 0").performClick() }
        turned = true
        zones.forEach { compose.onNodeWithText("$it 1").assertExists() }
        turned = false
        zones.forEach { compose.onNodeWithText("$it 1").assertExists() }
    }

    private fun Modifier.clickableText(onClick: () -> Unit) = clickable(onClick = onClick)
}
