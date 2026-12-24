package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollToNode
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalRecord
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The rows of Progress that once did nothing when tapped, or crashed the list. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h900dp-xhdpi")
class HistoryRowsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun anIntervalRecordOfADayDoesNotPretendToBeTappable() {
        val day = LocalDate.now()
        val record = IntervalRecord(1, "Sprints", day.toString(), "07:00", 20, 10, 4, 0, 4, 0, "[\"Burpee\"]")
        compose.setContent {
            CalisthenicsMemoryTheme {
                CalendarView(listOf(RecordItem.Interval(record)), emptyList(), onExerciseClick = {}, focusDate = day)
            }
        }
        compose.onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(hasText("Sprints"))
        compose.onNodeWithText("Sprints").assertHasNoClickAction()
    }

    @Test
    fun twoWorkoutsOfOneExerciseAtTheSameTimeAreBothListed() {
        fun workout(sessionId: Long) = RecordItem.Session(
            SessionInfo(
                1, "2026-03-09", "07:00", "",
                listOf(HistorySet(HistorySource.V2, null, listOf(sessionId), 1, "2026-03-09", "07:00", 1, 8, null, "", null, null, null, workoutSessionId = sessionId)),
                HistorySource.V2,
            )
        )
        compose.setContent {
            CalisthenicsMemoryTheme {
                RecordListView(listOf(workout(1), workout(2)), listOf(Exercise(id = 1, name = "Pull-up", type = "Dynamic")), null, {}, {}, {}, {}, {})
            }
        }
        compose.onAllNodesWithText("Pull-up", substring = true).assertCountEquals(2)
    }
}
