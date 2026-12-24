package io.github.gonbei774.calisthenicsmemory.ui.components.common

import android.content.Context
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What "Save set" hands over: what was there, what was typed, and nothing for what is not tracked. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ValueEntrySavesTest {
    @get:Rule
    val compose = createComposeRule()

    private var saved: List<Any?>? = null

    private fun show(tracked: Boolean) {
        compose.setContent {
            CalisthenicsMemoryTheme {
                RecordAdjustPanel(
                    initialValue = 9, unit = "reps", targetValue = 12,
                    weightTrackingEnabled = tracked, distanceTrackingEnabled = tracked, assistanceTrackingEnabled = tracked,
                    initialWeightG = 12_500, initialDistanceCm = 30, initialAssistanceG = null,
                    onConfirm = { value, weight, distance, assistance, warmUp -> saved = listOf(value, weight, distance, assistance, warmUp) },
                    onCancel = {},
                )
            }
        }
    }

    private fun save() {
        val label = ApplicationProvider.getApplicationContext<Context>().getString(R.string.workout_save_set)
        compose.onNodeWithText(label).performClick()
        compose.waitForIdle()
    }

    @Test fun untouchedValuesAreSavedAsTheyWere() {
        show(tracked = true)
        save()
        assertEquals(listOf(9, 12_500, 30, null, false), saved)
    }

    @Test fun whatIsNotTrackedIsNotSaved() {
        show(tracked = false)
        save()
        assertEquals(listOf(9, null, null, null, false), saved)
    }

    @Test fun setToTargetSavesTheTarget() {
        show(tracked = false)
        val label = ApplicationProvider.getApplicationContext<Context>().getString(R.string.record_set_to_target, 12, "reps")
        compose.onNodeWithText(label).performScrollTo().performClick()
        save()
        assertEquals(listOf(12, null, null, null, false), saved)
    }

    @Test fun typedValuesAreSavedAndABlankStaysNothing() {
        show(tracked = true)
        // Distance, weight, assistance, in that order.
        compose.onAllNodes(hasSetTextAction())[0].performScrollTo().performTextReplacement("")
        compose.onAllNodes(hasSetTextAction())[1].performScrollTo().performTextReplacement("7,5")
        compose.onAllNodes(hasSetTextAction())[2].performScrollTo().performTextReplacement("0")
        save()
        assertEquals(listOf(9, 7_500, null, 0, false), saved)
    }
}
