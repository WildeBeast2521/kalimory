package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** A prefilled load is written in the app's language; saving it untouched must keep it (a decimal comma too). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AddExtraSetWeightTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun anExtraSetKeepsTheLoadWhereTheLanguageWritesADecimalComma() {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            val exercise = Exercise(name = "Dip", type = "Dynamic", weightTrackingEnabled = true, assistanceTrackingEnabled = true)
            val session = WorkoutSession(
                exercise = exercise, totalSets = 1, targetValue = 8, repDuration = null, startInterval = 0, intervalDuration = 0,
                sets = mutableListOf(WorkoutSet(setNumber = 1, side = null, targetValue = 8, weightG = 12_500, assistanceG = 1_250)),
            )
            compose.setContent { CalisthenicsMemoryTheme { AddExtraSetDialog(session, onDismiss = {}, onConfirm = {}) } }
            val confirm = ApplicationProvider.getApplicationContext<Context>().getString(R.string.add_extra_set_confirm)
            compose.onNodeWithText(confirm).performClick()
            compose.runOnIdle {
                assertEquals(12_500, session.sets.last().weightG)
                assertEquals(1_250, session.sets.last().assistanceG)
            }
        } finally {
            Locale.setDefault(before)
        }
    }
}
