package io.github.gonbei774.calisthenicsmemory

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ResolvedStarter
import io.github.gonbei774.calisthenicsmemory.data.StarterPrograms
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainProgress
import io.github.gonbei774.calisthenicsmemory.data.progression.Progressions
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import io.github.gonbei774.calisthenicsmemory.ui.screens.StarterPreview
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The preview says which steps moved to the user's own, and adds exactly what it shows. */
@RunWith(AndroidJUnit4::class)
class StarterAtYourStepTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private var added: List<ResolvedStarter> = emptyList()

    private fun forgetProfile() =
        context.getSharedPreferences("equipment_preferences", Context.MODE_PRIVATE).edit().clear().commit()

    @Before fun before() { forgetProfile() }
    @After fun after() { forgetProfile() }

    private fun name(step: String) = context.getString(Catalogue.step(step)!!.name)
    private val label = context.getString(R.string.starter_at_your_steps)
    private val archer = Exercise(id = 1, name = "Archer", type = "Dynamic", catalogId = "push.archer")
    private val archerSet = HistorySet(HistorySource.V2, null, emptyList(), 1, "2026-09-01", "08:00", 1, 5, null, "", null, null, null)

    private fun show(progress: List<ChainProgress>) = rule.setContent {
        CalisthenicsMemoryTheme {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                StarterPreview(StarterPrograms.all.first { it.id == "full_body" }, progress, onAdd = { _, days, _ -> added = days })
            }
        }
    }

    private fun add(): List<String> {
        rule.onNodeWithText(context.getString(R.string.starter_add)).performScrollTo().performClick()
        rule.waitForIdle()
        return added.single().items.map { it.single().first.id }
    }

    @Test
    fun anAdjustedStepIsNamedAndAdded() {
        show(Progressions.chains(listOf(archer), listOf(archerSet)))
        rule.onNodeWithText(context.getString(R.string.starter_instead_of, name("push.knee")), substring = true).performScrollTo().assertExists()
        rule.onNodeWithText(name("push.archer")).performScrollTo().assertExists()
        assertEquals("push.archer", add()[1])
    }

    @Test
    fun theStartersOwnStepsCanBeKept() {
        show(Progressions.chains(listOf(archer), listOf(archerSet)))
        rule.onNodeWithText(label).performScrollTo().performClick()
        rule.onNodeWithText(name("push.knee")).performScrollTo().assertExists()
        rule.onAllNodesWithText(name("push.archer")).assertCountEquals(0)
        // The choice stays, so it can be turned back on.
        rule.onNodeWithText(label).performScrollTo().assertExists()
        assertEquals("push.knee", add()[1])
    }

    @Test
    fun withNoHistoryThereIsNothingToChoose() {
        show(Progressions.chains(listOf(archer), emptyList()))
        rule.onAllNodesWithText(label).assertCountEquals(0)
        assertEquals("push.knee", add()[1])
    }
}
