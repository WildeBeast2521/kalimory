package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

/** One of the four destinations: outlined icon when unselected, filled when selected, label always shown. */
data class KalDestination(val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

/** The rail on medium and wider screens; [header] is where the Start button goes, [expanded] puts labels beside the icons. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalNavigationRail(
    destinations: List<KalDestination>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    expanded: Boolean = false,
) {
    val value = if (expanded) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed
    val state = rememberWideNavigationRailState(value)
    // The state is saved, so a window that is resized or turned must move it.
    LaunchedEffect(expanded) { if (expanded) state.expand() else state.collapse() }
    WideNavigationRail(modifier, state = state, header = header) {
        destinations.forEachIndexed { index, d ->
            key(index) {
                WideNavigationRailItem(
                    railExpanded = expanded,
                    selected = index == selected,
                    onClick = { onSelect(index) },
                    icon = { Icon(if (index == selected) d.selectedIcon else d.icon, contentDescription = null) },
                    label = { Text(d.label, style = MaterialTheme.typography.labelMedium) },
                )
            }
        }
    }
}
