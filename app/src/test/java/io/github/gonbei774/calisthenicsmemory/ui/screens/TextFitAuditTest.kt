package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The audit must be able to fail: a label cut to one line without an ellipsis is reported, a fitting one is not. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class TextFitAuditTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `a line dropped by maxLines is reported`() {
        compose.setContent {
            Text("Not worked yet this week", Modifier.width(60.dp), maxLines = 1, overflow = TextOverflow.Clip)
        }
        assertTrue(textFitProblems(compose).isNotEmpty())
    }

    @Test fun `text that fits is not reported`() {
        compose.setContent { Text("Not worked", Modifier.width(200.dp), maxLines = 1) }
        assertEquals(emptyList<String>(), textFitProblems(compose))
    }
}
