package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FAB_TAG
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The accessibility audits themselves: they report what they should and pass what they should. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class TapTargetAuditTest {
    @get:Rule
    val compose = createComposeRule()

    @Test fun `a tiny unlabelled target is reported for both problems`() {
        // Two neighbours with no gap, so Compose cannot widen either touch area.
        compose.setContent {
            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                Box(Modifier.size(12.dp).clickable {})
                Box(Modifier.size(12.dp).clickable {})
            }
        }
        val problems = tapTargetProblems(compose, compose.density)
        assertEquals(problems.joinToString("\n"), 2, problems.size)
        assertTrue(problems.joinToString("\n"), problems.all { "no label" in it && "under 48 dp" in it })
    }

    @Test fun `a labelled Material button passes`() {
        compose.setContent { Button(onClick = {}) { Text("Start") } }
        assertEquals(emptyList<String>(), tapTargetProblems(compose, compose.density))
    }

    @Test fun `a word too wide for its space is reported, wrapped or shortened`() {
        compose.setContent {
            Column {
                Text("Progressions", Modifier.width(40.dp))
                Text("Progressions", Modifier.width(40.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        val problems = textFitProblems(compose)
        assertEquals(problems.joinToString("\n"), 2, problems.size)
        assertTrue(problems.any { "splits a word" in it } && problems.any { "shortened" in it })
    }

    @Test fun `a word that fits passes`() {
        compose.setContent { Text("Rest", Modifier.width(200.dp)) }
        assertEquals(emptyList<String>(), textFitProblems(compose))
    }

    @Test fun `buttons that touch are reported, a gap between them passes`() {
        compose.setContent {
            Column {
                Row { Button(onClick = {}) { Text("Restart") }; Button(onClick = {}) { Text("Skip") } }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Button(onClick = {}) { Text("Left") }; Button(onClick = {}) { Text("Right") } }
            }
        }
        val problems = tapTargetProblems(compose, compose.density)
        assertTrue(problems.joinToString("\n"), problems.any { "Restart" in it && "Skip" in it && "touch" in it })
        assertTrue(problems.joinToString("\n"), problems.none { "Left" in it && "Right" in it })
    }

    private fun isCut(label: String) = tapTargetProblems(compose, compose.density).any { label in it && "cut by the window edge" in it }

    @Test fun `a button cut by the bottom or the side of the window is reported`() {
        compose.setContent {
            Box(Modifier.fillMaxSize()) {
                Button(onClick = {}, Modifier.align(Alignment.BottomStart).offset(y = 30.dp).size(120.dp, 56.dp)) { Text("Bottom") }
                Button(onClick = {}, Modifier.align(Alignment.CenterEnd).offset(x = 60.dp).size(120.dp, 56.dp)) { Text("Side") }
                Button(onClick = {}, Modifier.align(Alignment.TopStart).size(120.dp, 56.dp)) { Text("Whole") }
            }
        }
        assertTrue(isCut("Bottom"))
        assertTrue(isCut("Side"))
        assertFalse(isCut("Whole"))
    }

    @Test fun `scrolling down excuses a button cut at the bottom, not one cut at the side`() {
        compose.setContent {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Box(Modifier.fillMaxWidth()) {
                    Button(onClick = {}, Modifier.align(Alignment.CenterEnd).offset(x = 60.dp).size(120.dp, 56.dp)) { Text("Side") }
                }
                Spacer(Modifier.height(3000.dp))
                Button(onClick = {}, Modifier.size(120.dp, 56.dp)) { Text("Below") }
            }
        }
        assertTrue(isCut("Side"))
        assertFalse(isCut("Below"))
    }

    @Test fun `a floating button over a button is reported, over the end of a wide row it is not`() {
        compose.setContent {
            Box(Modifier.size(300.dp, 200.dp)) {
                Button(onClick = {}, Modifier.align(Alignment.TopEnd).size(120.dp, 56.dp)) { Text("Covered") }
                Box(Modifier.align(Alignment.BottomStart).size(300.dp, 64.dp).clickable {}) { Text("Row") }
                Button(onClick = {}, Modifier.align(Alignment.CenterEnd).size(80.dp, 140.dp).testTag(FAB_TAG)) { Text("Add") }
            }
        }
        val covered = tapTargetProblems(compose, compose.density).filter { "under the floating button" in it }
        assertEquals(covered.joinToString("\n"), 1, covered.size)
        assertTrue("Covered" in covered.single())
    }
}
