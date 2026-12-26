package io.github.gonbei774.calisthenicsmemory.ui.navigation

import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.CompositionLocalProvider
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FitText
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalWindowInfo
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestination
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalFabAction
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalNavigationRail
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalRailStartFab
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R

/** The four primary destinations, in bottom-bar order; the filled icon marks the selected one. */
enum class PrimaryDestination(@StringRes val label: Int, @DrawableRes val icon: Int, @DrawableRes val selectedIcon: Int) {
    TODAY(R.string.nav_today, R.drawable.ms_today, R.drawable.ms_today_fill),
    CLIMB(R.string.nav_climb, R.drawable.ms_stairs, R.drawable.ms_stairs_fill),
    PROGRESS(R.string.nav_progress, R.drawable.ms_insights, R.drawable.ms_insights_fill),
    LIBRARY(R.string.nav_library, R.drawable.ms_book_2, R.drawable.ms_book_2_fill),
}

@Composable
fun PrimaryNavigationBar(
    selected: PrimaryDestination,
    onSelect: (PrimaryDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    ShortNavigationBar(modifier = modifier.testTag(PRIMARY_NAVIGATION_BAR_TAG)) {
        PrimaryDestination.entries.forEach { destination ->
            ShortNavigationBarItem(
                selected = destination == selected,
                onClick = { onSelect(destination) },
                // The label names the item, so the icon needs no separate description.
                icon = {
                    Icon(
                        ImageVector.vectorResource(if (destination == selected) destination.selectedIcon else destination.icon),
                        contentDescription = null,
                    )
                },
                label = { FitText(stringResource(destination.label)) },
                // The default selected label uses the secondary color, green here, which clashes with the blue
                // indicator and is low-contrast on the dark bar. The label sits on the bar, not on the indicator,
                // so it takes the text color: the indicator's content color vanishes there at raised contrast.
                colors = ShortNavigationBarItemDefaults.colors(
                    selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}

const val PRIMARY_NAVIGATION_BAR_TAG = "primary_navigation_bar"

/** The short navigation bar's height above the system bar, for placing snackbars over it. */
val PrimaryNavigationBarHeight = 64.dp

/** Material width classes (docs/ux.md), from the window itself so no extra library is needed. */
enum class WidthClass { Compact, Medium, Expanded, Large }

@Composable
fun rememberWidthClass(): WidthClass {
    val width = LocalWindowInfo.current.containerDpSize.width
    return when {
        width < 600.dp -> WidthClass.Compact
        width < 840.dp -> WidthClass.Medium
        width < 1200.dp -> WidthClass.Expanded
        else -> WidthClass.Large
    }
}

/** What the Start menu offers, in the order of the design: exercise, program, interval, a past workout. */
@Composable
fun startActions(onExercise: () -> Unit, onProgram: () -> Unit, onInterval: () -> Unit, onLogPast: () -> Unit): List<KalFabAction> = listOf(
    KalFabAction(stringResource(R.string.exercise), AppIcons.Exercise, onExercise),
    KalFabAction(stringResource(R.string.today_kind_program), AppIcons.Program, onProgram),
    KalFabAction(stringResource(R.string.interval_kind), AppIcons.Interval, onInterval),
    KalFabAction(stringResource(R.string.home_record), AppIcons.RecordManually, onLogPast),
)

/** Set while a screen's Start menu is open: the navigation bar dims with the page, and a tap on it closes the menu. */
val LocalMenuScrim = staticCompositionLocalOf<MutableState<(() -> Unit)?>> { mutableStateOf(null) }

/**
 * The rail at the start edge of wider windows, with the Start button in its header. [content] stays at
 * one place in the composition whether or not the rail shows, so turning the phone or leaving a screen
 * keeps what the content remembers.
 */
@Composable
fun PrimaryRail(
    show: Boolean,
    selected: PrimaryDestination,
    onSelect: (PrimaryDestination) -> Unit,
    startActions: List<KalFabAction>,
    content: @Composable () -> Unit,
) {
    val widthClass = rememberWidthClass()
    Row(Modifier.fillMaxSize()) {
        if (show && widthClass != WidthClass.Compact) {
            val destinations = PrimaryDestination.entries.map {
                KalDestination(stringResource(it.label), ImageVector.vectorResource(it.icon), ImageVector.vectorResource(it.selectedIcon))
            }
            KalNavigationRail(
                destinations, selected.ordinal, { onSelect(PrimaryDestination.entries[it]) },
                Modifier.testTag(PRIMARY_NAVIGATION_BAR_TAG),
                header = { KalRailStartFab(startActions, stringResource(R.string.today_start)) },
                expanded = widthClass == WidthClass.Large,
            )
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

/**
 * The frame of the four home screens: the bar at the bottom on phones, the rail on wider windows.
 * [showNavigation] is false while the keyboard is open, or when an outer [PrimaryRail] already shows.
 */
@Composable
fun PrimaryShell(
    selected: PrimaryDestination,
    onSelect: (PrimaryDestination) -> Unit,
    showNavigation: Boolean,
    startActions: List<KalFabAction>,
    content: @Composable () -> Unit,
) {
    val compact = rememberWidthClass() == WidthClass.Compact
    val scrim = remember { mutableStateOf<(() -> Unit)?>(null) }
    PrimaryRail(showNavigation, selected, onSelect, startActions) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) { CompositionLocalProvider(LocalMenuScrim provides scrim, content = content) }
            if (compact && showNavigation) {
                Box {
                    PrimaryNavigationBar(selected, onSelect)
                    scrim.value?.let { close -> MenuScrim(close, Modifier.matchParentSize()) }
                }
            }
        }
    }
}

/** The dimmed layer under an open Start menu; a tap closes the menu. */
@Composable
fun MenuScrim(onClose: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)
            .clearAndSetSemantics {},
    )
}
