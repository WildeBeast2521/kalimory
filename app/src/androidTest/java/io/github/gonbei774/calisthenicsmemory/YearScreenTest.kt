package io.github.gonbei774.calisthenicsmemory

import android.app.Application
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import io.github.gonbei774.calisthenicsmemory.ui.screens.year.YearScreen
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.util.Locale
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.format.TextStyle

/** The year view lists each trained month; a month opens to its trained days, and a day opens the calendar. */
@RunWith(AndroidJUnit4::class)
class YearScreenTest {
    @get:Rule
    val rule = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val database = AppDatabase.getDatabase(context)
    private var exerciseId = 0L

    @Before
    fun seed(): Unit = runBlocking {
        exerciseId = database.exerciseDao().insertExercise(Exercise(name = "Year test ${System.nanoTime()}", type = "Dynamic"))
        database.trainingRecordDao().insertRecord(
            TrainingRecord(exerciseId = exerciseId, valueRight = 10, setNumber = 1, date = AppClock.today().toString(), time = "07:00"),
        )
    }

    @After
    fun cleanUp(): Unit = runBlocking {
        database.exerciseDao().deleteExerciseAndTodoTasks(database.exerciseDao().getExerciseById(exerciseId)!!)
    }

    @Test
    fun aMonthOpensToItsDaysAndADayOpensTheCalendar() {
        lateinit var viewModel: TrainingViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            viewModel = TrainingViewModel(context.applicationContext as Application)
        }
        var opened: LocalDate? = null
        rule.setContent {
            CalisthenicsMemoryTheme { YearScreen(viewModel, onNavigateBack = {}, onOpenDay = { opened = it }) }
        }
        val today = AppClock.today()
        val label = today.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()) + " " + today.year
        val day = context.resources.getQuantityString(R.plurals.set_count, 1, 1)
        rule.waitUntil(10_000) { rule.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty() }
        // The newest month starts open: its day row is there, and tapping it opens that day.
        // The legend says "1 set" too; the day row is the one that can be tapped.
        val dayRow = hasText(day) and hasClickAction()
        rule.onAllNodes(dayRow).onFirst().performScrollTo().performClick()
        assertEquals(today, opened)
        // The month header closes it again.
        rule.onNodeWithText(label).performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(dayRow).fetchSemanticsNodes().isEmpty() }
    }
}
