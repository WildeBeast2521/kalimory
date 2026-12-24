package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The Save & Exit slot keeps which exercises its sets belong to. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SavedWorkoutStateTest {
    private val state = SavedWorkoutState(ApplicationProvider.getApplicationContext<Context>())

    @Test fun `the exercises are kept, and a save without them holds none`() {
        state.save(programId = 1, currentSetIndex = 0, sets = emptyList(), comment = "", exerciseIds = listOf(7L, 9L))
        assertEquals(listOf(7L, 9L), state.getExerciseIds())
        state.save(programId = 1, currentSetIndex = 0, sets = emptyList(), comment = "")
        assertNull(state.getExerciseIds())
    }
}
