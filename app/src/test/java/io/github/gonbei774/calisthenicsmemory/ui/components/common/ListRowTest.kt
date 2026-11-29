package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.platform.LocalDensity
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.layoutProblems
import io.github.gonbei774.calisthenicsmemory.ui.screens.tapTargetProblems
import io.github.gonbei774.calisthenicsmemory.ui.screens.textFitProblems
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class ListRowTest {
    @get:Rule
    val compose = createComposeRule()

    private val longTitle = "Weighted pull-up with a very long name that has to wrap"

    @Test fun `a row with onClick is one button`() {
        var taps by mutableIntStateOf(0)
        compose.setContent { CalisthenicsMemoryTheme { ListRow(title = "Theme", supporting = "Light", onClick = { taps++ }) } }
        compose.onNodeWithText("Theme").performClick()
        assertEquals(1, taps)
    }

    @Test fun `a disabled row does not click`() {
        var taps by mutableIntStateOf(0)
        compose.setContent { CalisthenicsMemoryTheme { ListRow(title = "Theme", onClick = { taps++ }, enabled = false) } }
        compose.onNodeWithText("Theme").performClick()
        assertEquals(0, taps)
    }

    private fun audit(scale: Float, locale: String = "en") {
        RuntimeEnvironment.setQualifiers("$locale-w360dp-h740dp-xhdpi")
        RuntimeEnvironment.setFontScale(scale)
        try {
            var density = 0f
            compose.setContent {
                CalisthenicsMemoryTheme {
                    density = LocalDensity.current.density
                    androidx.compose.foundation.layout.Column {
                        ListRow(title = longTitle, supporting = "3 sets of 12 reps, rest 60 s", leading = { Icon(AppIcons.Forward, null) }, onClick = {})
                        ListRow(
                            title = longTitle,
                            stackTrailing = true,
                            trailing = { Button(onClick = {}) { Text("Start") } },
                        )
                    }
                }
            }
            compose.waitForIdle()
            val problems = textFitProblems(compose) + layoutProblems(compose, RuntimeEnvironment.getApplication().resources.displayMetrics.widthPixels) +
                tapTargetProblems(compose, androidx.compose.ui.unit.Density(density))
            assertTrue(problems.joinToString("\n"), problems.isEmpty())
        } finally {
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    @Test fun `a long name wraps and the button moves under it at 200 percent`() = audit(2f)

    @Test fun `the row fits at 100 percent`() = audit(1f)

    @Test fun `the row fits right to left in Arabic at 200 percent`() = audit(2f, "ar")
}
