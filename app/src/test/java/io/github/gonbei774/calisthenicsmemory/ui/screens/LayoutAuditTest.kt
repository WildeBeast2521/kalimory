package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FAB_TAG
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The overlap audit must be able to fail: a button drawn over another is reported, two apart are not. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class LayoutAuditTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `a button over another is reported`() {
        compose.setContent {
            Box {
                Button(onClick = {}, modifier = Modifier.size(120.dp, 48.dp)) { Text("See progress") }
                Button(onClick = {}, modifier = Modifier.offset(40.dp, 10.dp).size(120.dp, 48.dp)) { Text("Add") }
            }
        }
        assertTrue(layoutProblems(compose, 1080).any { it.contains("overlaps") })
    }

    @Test fun `content that cannot scroll clear of the floating button is reported`() {
        compose.setContent {
            Box(Modifier.size(300.dp, 400.dp)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    repeat(12) { Text("Row $it", Modifier.size(300.dp, 60.dp)) }
                    Button(onClick = {}, modifier = Modifier.size(300.dp, 48.dp)) { Text("See progress") }
                }
                FloatingActionButton(
                    onClick = {},
                    modifier = Modifier.align(Alignment.BottomEnd).testTag(FAB_TAG).size(96.dp),
                ) { Text("+") }
            }
        }
        assertTrue(fabClearanceProblems(compose).any { it.contains("See progress") })
    }

    @Test fun `separate buttons are not reported`() {
        compose.setContent {
            Box {
                Button(onClick = {}, modifier = Modifier.size(120.dp, 48.dp)) { Text("See progress") }
                Button(onClick = {}, modifier = Modifier.offset(0.dp, 80.dp).size(120.dp, 48.dp)) { Text("Add") }
            }
        }
        assertEquals(emptyList<String>(), layoutProblems(compose, 1080))
    }
}
