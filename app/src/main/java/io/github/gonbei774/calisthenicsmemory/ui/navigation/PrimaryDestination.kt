package io.github.gonbei774.calisthenicsmemory.ui.navigation

import io.github.gonbei774.calisthenicsmemory.ui.components.common.FitText
import androidx.compose.ui.unit.dp
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R

/** The four primary destinations (ADR 0001, changed by ADR 0017), in bottom-bar order; the filled icon marks the selected one. */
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
                // indicator and is low-contrast on the dark bar. Match the indicator's content color instead.
                colors = ShortNavigationBarItemDefaults.colors(
                    selectedTextColorTopIconPosition = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            )
        }
    }
}

const val PRIMARY_NAVIGATION_BAR_TAG = "primary_navigation_bar"

/** The short navigation bar's height above the system bar, for placing snackbars over it. */
val PrimaryNavigationBarHeight = 64.dp
