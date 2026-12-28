package io.github.gonbei774.calisthenicsmemory

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PRIMARY_NAVIGATION_BAR_TAG
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The body weight list from Progress: add, change and delete an entry. */
@RunWith(AndroidJUnit4::class)
class BodyWeightTest {
    @get:Rule(order = 0) val emulatorOnly = EmulatorOnlyRule()
    @get:Rule(order = 1) val welcomeSeen = WelcomeSeenRule()
    @get:Rule(order = 2) val rule = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = AppDatabase.getDatabase(context)
    private var scenario: ActivityScenario<MainActivity>? = null

    @Before fun clear(): Unit = runBlocking { database.backupDao().deleteBodyWeights() }

    @After fun close(): Unit = runBlocking { scenario?.close(); database.backupDao().deleteBodyWeights() }

    private fun text(id: Int) = context.getString(id)

    private fun openBodyWeight() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        val progress = hasText(text(PrimaryDestination.PROGRESS.label)) and hasAnyAncestor(hasTestTag(PRIMARY_NAVIGATION_BAR_TAG))
        rule.waitUntil(10_000) { rule.onAllNodes(progress).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(progress).performClick()
        // On a narrow screen this sits past the edge of a scrolling row.
        rule.onNode(hasContentDescription(text(R.string.body_weight_title))).performScrollTo().performClick()
    }

    @Test fun aDeletedEntryIsGoneAtOnceAndCanBeTakenBack() {
        runBlocking { database.bodyWeightDao().insert(BodyWeight(date = "2020-01-01", weightG = 70_000)) }
        openBodyWeight()
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("70 kg")).fetchSemanticsNodes().isNotEmpty() }
        // The whole row is the swipe target, not just its text.
        rule.onNode(hasClickAction() and hasText("70 kg")).performTouchInput { swipeLeft() }
        rule.waitUntil(10_000) { rule.onAllNodes(hasText(text(R.string.undo))).fetchSemanticsNodes().isNotEmpty() }
        // Gone from the database at once, not after the snackbar: leaving the screen meanwhile used to keep it.
        rule.waitUntil(10_000) { runBlocking { database.backupDao().bodyWeights() }.isEmpty() }
        rule.onNodeWithText(text(R.string.undo)).performClick()
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("70 kg")).fetchSemanticsNodes().isNotEmpty() }
        check(runBlocking { database.backupDao().bodyWeights() }.size == 1) { "Undo must keep the entry" }
    }

    @Test fun anEntryIsAddedChangedAndDeleted() {
        openBodyWeight()
        rule.onNodeWithText(text(R.string.body_weight_empty)).assertExists()

        // Add today's weight; a decimal comma is read.
        // While the list is empty the empty state carries the Add button; the floating button appears with the first entry.
        rule.onNode(hasText(text(R.string.body_weight_add)) and hasClickAction()).performClick()
        rule.onNodeWithText(text(R.string.body_weight_kg_label)).performTextInput("62,5")
        rule.onNodeWithText(text(R.string.save)).performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("62.5 kg")).fetchSemanticsNodes().isNotEmpty() }

        // Change it: tapping the row opens the same dialog, and saving on the same date changes that entry.
        rule.onNodeWithText("62.5 kg").performClick()
        rule.onNodeWithText(text(R.string.body_weight_edit)).assertExists()
        rule.onNodeWithText("62.5").performTextReplacement("62.51")
        rule.onNodeWithText(text(R.string.save)).performScrollTo().performClick()
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("62.51 kg")).fetchSemanticsNodes().isNotEmpty() }
        check(runBlocking { database.backupDao().bodyWeights() }.size == 1) { "editing must not add a second entry" }

        // The list is the user's: it is in a backup, and a deleted entry can be taken back.
        runBlocking { database.bodyWeightDao().insert(BodyWeight(date = "2020-01-01", weightG = 70_000)) }
        rule.waitUntil(10_000) { rule.onAllNodes(hasText("70 kg")).fetchSemanticsNodes().isNotEmpty() }
        check(runBlocking { database.backupDao().snapshot() }.bodyWeights.size == 2)
        rule.onNode(hasClickAction() and hasText("70 kg")).performTouchInput { swipeLeft() }
        rule.waitUntil(10_000) { runBlocking { database.backupDao().bodyWeights() }.map { it.weightG } == listOf(62_510) }
    }
}
