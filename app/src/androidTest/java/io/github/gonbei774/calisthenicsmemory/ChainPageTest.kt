package io.github.gonbei774.calisthenicsmemory

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PRIMARY_NAVIGATION_BAR_TAG
import io.github.gonbei774.calisthenicsmemory.ui.navigation.PrimaryDestination
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A progression's page opens at the step the user is on, however far down a long ladder it is. */
@RunWith(AndroidJUnit4::class)
class ChainPageTest {
    @get:Rule(order = 0)
    val welcomeSeen = WelcomeSeenRule()

    @get:Rule(order = 1)
    val rule = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = AppDatabase.getDatabase(context)
    private val name = "Chain page test ${System.nanoTime()}"
    private var exerciseId = 0L
    private lateinit var scenario: ActivityScenario<MainActivity>

    private fun text(id: Int) = context.getString(id)

    @Before
    fun seed(): Unit = runBlocking {
        // A late step of the longest chain, so the row starts below the first screenful.
        val step = Catalogue.chain("pull")!!.steps.last { !it.retired }
        exerciseId = database.exerciseDao().insertExercise(Exercise(name = name, type = "Dynamic", catalogId = step.id))
        database.trainingRecordDao().insertRecord(
            TrainingRecord(exerciseId = exerciseId, valueRight = 3, setNumber = 1, date = AppClock.today().toString(), time = "07:00"),
        )
    }

    @After
    fun cleanUp(): Unit = runBlocking {
        if (::scenario.isInitialized) scenario.close()
        database.exerciseDao().deleteExerciseAndTodoTasks(database.exerciseDao().getExerciseById(exerciseId)!!)
    }

    @Test
    fun theMarkedStepIsReachableFromThePageTop() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodesWithText(text(PrimaryDestination.CLIMB.label)).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(hasText(text(PrimaryDestination.CLIMB.label)) and hasAnyAncestor(hasTestTag(PRIMARY_NAVIGATION_BAR_TAG))).performClick()
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodesWithText(name).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(name).performClick()
        // The page opens at its header; the marked step is further down the ladder.
        rule.waitUntil(TIMEOUT_MS) { rule.onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text(R.string.catalogue_you_are_here)))
        rule.onNodeWithText(text(R.string.catalogue_you_are_here)).assertIsDisplayed()
    }

    private companion object {
        const val TIMEOUT_MS = 10_000L
    }
}
