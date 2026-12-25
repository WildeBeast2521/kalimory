package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.onLast
import android.app.Application
import android.os.Looper
import org.robolectric.Shadows.shadowOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.AppTheme
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Add button of the new-exercise form is never greyed out: with no name it says what is missing. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h740dp-xhdpi")
class AddExerciseFormTest {
    private val compose = createComposeRule()

    @get:Rule
    val rules: TestRule = RuleChain.outerRule(MainScreenFixture.state(AppTheme.LIGHT)).around(compose)

    private var dismissed = 0

    private fun open(exercise: Exercise? = null) {
        val vm = TrainingViewModel(ApplicationProvider.getApplicationContext<Application>())
        compose.setContent {
            CalisthenicsMemoryTheme { UnifiedAddDialog(exercise = exercise, viewModel = vm, onDismiss = { dismissed++ }) }
        }
    }

    @Test fun `Add is enabled with an empty name and the message waits for a tap`() {
        open()
        compose.onAllNodesWithText("Add").onLast().assertIsEnabled()
        compose.onNodeWithText("Enter a name").assertDoesNotExist()
    }

    @Test fun `tapping Add with no name marks the field and saves nothing`() {
        open()
        compose.onAllNodesWithText("Add").onLast().performClick()
        compose.onNodeWithText("Enter a name").assertExists()
        assertEquals(0, dismissed)
    }

    @Test fun `difficulty starts as not set, with a dash and no invented number`() {
        open()
        compose.onNodeWithText("Difficulty").assertExists()
        // Difficulty, seconds per rep, rest and the share of body weight all start blank.
        compose.onAllNodesWithText("–").assertCountEquals(4)
    }

    @Test fun `an exercise from the catalogue says so and names its muscles`() {
        val step = Catalogue.chains.first().steps.first()
        open(Exercise(id = 5, name = "Wall push-up", type = "Dynamic", catalogId = step.id))
        compose.onNode(hasText("From the catalogue:", substring = true)).assertExists()
    }

    @Test fun `an exercise of your own does not mention the catalogue`() {
        open(Exercise(id = 6, name = "My move", type = "Dynamic"))
        compose.onNode(hasText("From the catalogue:", substring = true)).assertDoesNotExist()
    }

    @Test fun `the rest field steps from blank to zero, then by five, and back to blank`() {
        open()
        // The only stepper of the form that steps by more than one.
        fun restMore() = compose.onNodeWithContentDescription("Increase")
        fun restFewer() = compose.onNodeWithContentDescription("Decrease")
        restMore().performScrollTo().performClick()
        compose.onNodeWithText("0").assertExists()
        restMore().performClick()
        compose.onNodeWithText("5").assertExists()
        restFewer().performClick()
        restFewer().performClick()
        compose.onNodeWithText("0").assertDoesNotExist()
    }

    // Muscles for an exercise of your own.
    private val own = Exercise(id = 6, name = "My move", type = "Dynamic")

    /** Each row lists only its chosen muscles until its "Add" opens the whole list. */
    private fun openAllMuscles() = repeat(2) {
        compose.onAllNodes(hasText("Add") and hasClickAction())[0].performScrollTo().performClick()
    }

    @Test fun `an exercise of your own offers the muscles in two rows`() {
        open(own)
        compose.onAllNodesWithText("Biceps").assertCountEquals(0)
        openAllMuscles()
        compose.onNodeWithText("Muscles (optional)").performScrollTo().assertExists()
        compose.onNodeWithText("Works").assertExists()
        compose.onNodeWithText("Also").assertExists()
        compose.onAllNodesWithText("Biceps").assertCountEquals(2)
    }

    @Test fun `a new exercise offers the muscles too`() {
        open()
        compose.onNodeWithText("Muscles (optional)").assertExists()
    }

    @Test fun `an exercise from the catalogue offers no muscle choice, its step's are fixed`() {
        val step = Catalogue.chains.first().steps.first()
        open(own.copy(id = 7, catalogId = step.id))
        compose.onNodeWithText("Muscles (optional)").assertDoesNotExist()
    }

    @Test fun `a muscle is in one row at a time, and a second tap clears it`() {
        open(own)
        openAllMuscles()
        fun chip(row: Int) = compose.onAllNodesWithText("Biceps")[row]
        chip(0).performScrollTo().performClick()
        chip(0).assertIsSelected(); chip(1).assertIsNotSelected()
        chip(1).performScrollTo().performClick()
        chip(1).assertIsSelected(); chip(0).assertIsNotSelected()
        chip(1).performClick()
        chip(0).assertIsNotSelected(); chip(1).assertIsNotSelected()
    }

    @Test fun `the muscles chosen are saved with the exercise`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val id = runBlocking { db.exerciseDao().insertExercise(own.copy(id = 0, name = "Chosen curl")) }
        open(db.let { runBlocking { it.exerciseDao().getExerciseById(id)!! } })
        openAllMuscles()
        compose.onAllNodesWithText("Biceps")[0].performScrollTo().performClick()
        compose.onAllNodesWithText("Forearms")[1].performScrollTo().performClick()
        compose.onAllNodes(hasText("Save") and hasClickAction()).onLast().performClick()
        val deadline = System.currentTimeMillis() + 5_000
        var saved = runBlocking { db.exerciseDao().getExerciseById(id)!! }
        while (saved.primaryMuscles.isEmpty() && System.currentTimeMillis() < deadline) {
            compose.waitForIdle(); Thread.sleep(100)
            saved = runBlocking { db.exerciseDao().getExerciseById(id)!! }
        }
        assertEquals(setOf(Muscle.BICEPS), saved.primaryMuscles)
        assertEquals(setOf(Muscle.FOREARMS), saved.secondaryMuscles)
    }

    @Test fun `the form with the muscle chips meets the touch rules`() {
        open(own)
        compose.onNodeWithText("Muscles (optional)").performScrollTo()
        val problems = tapTargetProblems(compose, compose.density)
        assertEquals(problems.joinToString("\n"), emptyList<String>(), problems)
    }

    @Test fun `the group dropdown is named for screen readers and reads its value`() {
        open(own)
        compose.onNode(hasContentDescription("Group (optional)") and hasClickAction())
            .performScrollTo().assertExists()
        compose.onNode(hasStateDescription("No group")).assertExists()
    }

    // The share of body weight.
    @Test fun `a rep exercise offers a share of body weight that starts blank, a hold does not`() {
        open(own)
        compose.onNodeWithText("Share of body weight").performScrollTo().assertExists()
        compose.onNodeWithText("Each rep counts this share of your body weight", substring = true).assertExists()
    }

    @Test fun `a hold has no share of body weight`() {
        open(own.copy(id = 8, type = "Isometric"))
        compose.onNodeWithText("Share of body weight").assertDoesNotExist()
    }

    @Test fun `the share is saved with a new exercise`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val vm = TrainingViewModel(app)
        vm.addExercise("Shared push-up", "Dynamic", bodyWeightPercent = 65)
        val deadline = System.currentTimeMillis() + 5_000
        var saved = runBlocking { db.exerciseDao().getExerciseByNameAndType("Shared push-up", "Dynamic") }
        while (saved == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(100)
            // The save resumes on the main thread between its reads and its write.
            shadowOf(Looper.getMainLooper()).idle()
            saved = runBlocking { db.exerciseDao().getExerciseByNameAndType("Shared push-up", "Dynamic") }
        }
        assertEquals(65, saved?.bodyWeightPercent)
    }
}
