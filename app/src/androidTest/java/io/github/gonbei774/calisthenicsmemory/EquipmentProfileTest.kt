package io.github.gonbei774.calisthenicsmemory

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.CatalogueScreen
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The "what I own" profile narrows catalogue search, says how much it hid, and Show every step undoes it. */
@RunWith(AndroidJUnit4::class)
class EquipmentProfileTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun forgetProfile() =
        context.getSharedPreferences("equipment_preferences", Context.MODE_PRIVATE).edit().clear().commit()

    @Before fun before() { forgetProfile() }
    @After fun after() { forgetProfile() }

    @Test
    fun searchHidesStepsNeedingEquipmentNotOwnedUntilShowEverythingIsOn() {
        lateinit var viewModel: TrainingViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            viewModel = TrainingViewModel(context.applicationContext as Application)
            viewModel.setOwnedEquipment(emptySet())
        }
        rule.setContent { CalisthenicsMemoryTheme { CatalogueScreen(viewModel, onNavigateBack = {}, onOpenChain = {}) } }
        rule.onNode(hasSetTextAction()).performTextInput("pull-up")
        val hiddenNote = hasText("equipment you did not choose", substring = true)
        rule.waitUntil(10_000) { rule.onAllNodes(hiddenNote).fetchSemanticsNodes().isNotEmpty() }

        // Show every step: the note goes and nothing is held back.
        rule.onNodeWithText(context.getString(R.string.equipment_profile_title)).performClick()
        rule.onNodeWithText(context.getString(R.string.equipment_profile_everything)).performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodes(hiddenNote).fetchSemanticsNodes().isEmpty() }
        rule.onAllNodes(hiddenNote).assertCountEquals(0)
        // The chosen equipment is still remembered.
        assert(viewModel.ownedEquipment.value == emptySet<Equipment>())
    }
}
