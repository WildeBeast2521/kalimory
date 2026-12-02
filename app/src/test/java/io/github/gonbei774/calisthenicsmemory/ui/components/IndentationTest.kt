package io.github.gonbei774.calisthenicsmemory.ui.components

import androidx.compose.material3.Icon
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingsGroup
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The indentation rules of docs/ux.md, checked on the shared parts every screen is built from. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class IndentationTest {
    @get:Rule
    val compose = createComposeRule()

    private fun left(text: String): Dp = compose.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot().left

    @Test fun `a heading sits on the card's edge and a text-only row is one inset in`() {
        compose.setContent {
            CalisthenicsMemoryTheme {
                SettingsGroup("Heading") {
                    ListRow(title = "Plain row")
                    SettingSwitchRow(title = "Switch row", checked = false, onCheckedChange = {})
                }
            }
        }
        val edge = left("Heading")
        assertEquals("A heading starts on the card's left edge", 0.dp, edge)
        assertEquals("A row without an icon starts one inset in", Spacing.l, left("Plain row") - edge)
        assertEquals("A switch row without an icon starts one inset in", Spacing.l, left("Switch row") - edge)
    }

    @Test fun `a row with an icon puts its text after the icon, and leadingSize lines up a mixed card`() {
        compose.setContent {
            CalisthenicsMemoryTheme {
                SettingsGroup("Heading") {
                    ListRow(title = "With icon", leading = { Icon(AppIcons.Settings, contentDescription = null) })
                    ListRow(title = "Without icon", leadingSize = 24.dp)
                }
            }
        }
        assertTrue("The text moves right of the inset when there is an icon", left("With icon") > Spacing.l)
        assertEquals("A mixed card keeps its titles on one line", left("With icon"), left("Without icon"))
    }
}
