package io.github.gonbei774.calisthenicsmemory.ui.navigation

import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import io.github.gonbei774.calisthenicsmemory.Screen

/** The widest a page of reading content gets (docs/ux.md). */
internal val PageMaxWidth = 640.dp
internal val ListPaneWidth = 360.dp
/** The widest a page that splits itself in two gets: Progress, with its month beside the day list. */
internal val SplitPageMaxWidth = 1040.dp

/** Centres a whole page, its title bar included, in one column, so the title lines up with the content. */
internal fun Modifier.pageColumn(enabled: Boolean, maxWidth: Dp = PageMaxWidth): Modifier =
    if (enabled) fillMaxSize().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = maxWidth).fillMaxSize() else this

/** Workouts, the rest timer and the summary take the whole window: no rail, no column. */
internal fun Screen.isImmersive(): Boolean = when (this) {
    is Screen.Workout, is Screen.ProgramExecution, is Screen.IntervalExecution, Screen.RestTimer, is Screen.WorkoutSummary -> true
    else -> false
}

/** The rail stays on sub-pages. */
internal fun Screen.showsRail(): Boolean = !isImmersive()

/** Lets the open editor ask about unsaved input before the rail takes the person elsewhere. */
internal class LeaveGuard {
    private var ask: ((go: () -> Unit) -> Unit)? = null

    fun leave(go: () -> Unit) {
        ask?.invoke(go) ?: go()
    }

    /** Returns what takes [question] back again. */
    fun register(question: (go: () -> Unit) -> Unit): () -> Unit {
        ask = question
        return { if (ask === question) ask = null }
    }
}

internal val LocalLeaveGuard = staticCompositionLocalOf { LeaveGuard() }

/** While shown, [ask] decides about every [LeaveGuard.leave]: it calls `go` now, later or never. */
@Composable
internal fun GuardLeaving(ask: (go: () -> Unit) -> Unit) {
    val guard = LocalLeaveGuard.current
    val latest by rememberUpdatedState(ask)
    DisposableEffect(guard) {
        val release = guard.register { latest(it) }
        onDispose { release() }
    }
}

private const val LIST_PANE = "list_pane"
private const val DETAIL_PANE = "detail_pane"
private const val SELECTED_IN_LIST = "selected_in_list"

/** In the list pane, what the detail pane beside it shows (an exercise or chain id); else null. */
internal val LocalPaneSelection = compositionLocalOf<Any?> { null }

/** Which lists and detail pages may stand side by side, for [ListDetailSceneStrategy]. */
internal fun Screen.paneMetadata(): Map<String, Any> = when {
    this == Screen.Create -> mapOf(LIST_PANE to "exercises")
    this is Screen.ExerciseDetail && fromLibrary -> mapOf(DETAIL_PANE to "exercises", SELECTED_IN_LIST to exerciseId)
    this == Screen.Catalogue -> mapOf(LIST_PANE to "catalogue")
    this is Screen.CatalogueChain && returnTo == Screen.Catalogue -> mapOf(DETAIL_PANE to "catalogue", SELECTED_IN_LIST to chainId)
    else -> emptyMap()
}

/** The list beside its detail page on [wide] windows; back closes the detail. */
internal class ListDetailSceneStrategy<T : Any>(private val wide: Boolean) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!wide || entries.size < 2) return null
        val detail = entries.last()
        val list = entries[entries.size - 2]
        val kind = detail.metadata[DETAIL_PANE] ?: return null
        if (list.metadata[LIST_PANE] != kind) return null
        return ListDetailScene(list.contentKey, list, detail, entries.dropLast(1), detail.metadata[SELECTED_IN_LIST])
    }
}

// A data class: NavDisplay compares scenes to notice that another detail was opened.
private data class ListDetailScene<T : Any>(
    override val key: Any,
    val list: NavEntry<T>,
    val detail: NavEntry<T>,
    override val previousEntries: List<NavEntry<T>>,
    val selected: Any?,
) : Scene<T> {
    override val entries: List<NavEntry<T>> = listOf(list, detail)
    override val content: @Composable () -> Unit = {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.width(ListPaneWidth).fillMaxHeight()) {
                CompositionLocalProvider(LocalPaneSelection provides selected) { list.Content() }
            }
            Box(Modifier.weight(1f).fillMaxHeight()) { key(detail.contentKey) { detail.Content() } }
        }
    }
}
