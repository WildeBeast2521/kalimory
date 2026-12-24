package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** After Undo the set it goes back to waits, paused; the set after it runs as usual. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UndoPausesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun onlyTheSetUndoneToStartsPaused() {
        val host = PauseHost()
        var set by mutableIntStateOf(1)
        lateinit var paused: MutableState<Boolean>
        compose.setContent { CompositionLocalProvider(LocalPauseHost provides host) { paused = rememberPaused(set) } }
        compose.runOnIdle { assertFalse(paused.value); host.startPausedKey = 0; set = 0 }
        compose.runOnIdle { assertTrue(paused.value); set = 1 }
        compose.runOnIdle { assertFalse(paused.value) }
    }

    /** Undo into a set counted by hand, which has no clock: the rest after it must still run. */
    @Test
    fun aRestAfterAHandCountedSetIsNotFrozen() {
        val host = PauseHost().apply { startPausedKey = 0 }
        lateinit var paused: MutableState<Boolean>
        compose.setContent { CompositionLocalProvider(LocalPauseHost provides host) { paused = rememberPaused() } }
        compose.runOnIdle { assertFalse(paused.value) }
    }
}
