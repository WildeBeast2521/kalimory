package io.github.gonbei774.calisthenicsmemory

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.SceneStrategyScope
import io.github.gonbei774.calisthenicsmemory.ui.navigation.LeaveGuard
import io.github.gonbei774.calisthenicsmemory.ui.navigation.ListDetailSceneStrategy
import io.github.gonbei774.calisthenicsmemory.ui.navigation.paneMetadata
import io.github.gonbei774.calisthenicsmemory.ui.navigation.showsRail
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rail on sub-pages and the list beside its detail page (docs/ux.md). */
class AdaptiveLayoutTest {
    private fun entry(screen: Screen) = NavEntry(screen, contentKey = screen, metadata = screen.paneMetadata()) {}

    private fun scene(vararg screens: Screen, wide: Boolean = true) =
        with(ListDetailSceneStrategy<Screen>(wide)) { SceneStrategyScope<Screen>().calculateScene(screens.map(::entry)) }

    @Test fun `the rail stays on sub-pages and editors but not on workouts`() {
        listOf(
            Screen.Home, Screen.Settings, Screen.ExerciseDetail(1), Screen.CatalogueChain("push"), Screen.ProgramList,
            Screen.Record(), Screen.ProgramEdit(null), Screen.IntervalEdit(null),
        )
            .forEach { assertTrue("$it", it.showsRail()) }
        listOf(
            Screen.Workout(), Screen.ProgramExecution(1), Screen.IntervalExecution(1), Screen.RestTimer, Screen.WorkoutSummary(1),
        ).forEach { assertFalse("$it", it.showsRail()) }
    }

    @Test fun `an editor's question holds a rail tap until it goes on`() {
        val guard = LeaveGuard()
        var went = 0
        guard.leave { went++ }
        assertEquals(1, went)
        var held: (() -> Unit)? = null
        val release = guard.register { held = it }
        guard.leave { went++ }
        assertEquals(1, went)
        held!!()
        assertEquals(2, went)
        release()
        guard.leave { went++ }
        assertEquals(3, went)
    }

    @Test fun `a list and its own detail page stand side by side`() {
        val exercises = scene(Screen.Home, Screen.Create, Screen.ExerciseDetail(1, fromLibrary = true))!!
        assertEquals(listOf(Screen.Create, Screen.ExerciseDetail(1, fromLibrary = true)), exercises.entries.map { it.contentKey })
        assertEquals(listOf(Screen.Home, Screen.Create), exercises.previousEntries.map { it.contentKey })
        assertEquals(2, scene(Screen.Home, Screen.Catalogue, Screen.CatalogueChain("push"))!!.entries.size)
    }

    @Test fun `the detail page names the row to mark in its list`() {
        assertEquals(7L, Screen.ExerciseDetail(7, fromLibrary = true).paneMetadata()["selected_in_list"])
        assertEquals("push", Screen.CatalogueChain("push").paneMetadata()["selected_in_list"])
        assertNull(Screen.ExerciseDetail(7).paneMetadata()["selected_in_list"])
    }

    @Test fun `everything else is one page`() {
        assertNull(scene(Screen.Home, Screen.Create))
        assertNull(scene(Screen.Home, Screen.ProgramList, Screen.ProgramEdit(1)))
        assertNull(scene(Screen.Home, Screen.CatalogueChain("push", fromHome = true)))
        assertNull(scene(Screen.Home, Screen.Create, Screen.ExerciseDetail(1, fromLibrary = true), wide = false))
    }
}
