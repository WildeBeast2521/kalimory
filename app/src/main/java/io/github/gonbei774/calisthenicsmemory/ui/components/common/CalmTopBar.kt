package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import androidx.compose.ui.Alignment
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

/**
 * The app's screen header: an Expressive medium flexible top app bar. The title starts large and
 * shrinks into the bar as the content scrolls (pass an exit-until-collapsed [scrollBehavior] and
 * connect it to the screen's nestedScroll). The window insets are already handled by the
 * activity's Scaffold, so the bar adds none.
 */
@Composable
fun CalmTopBar(
    title: String,
    onBack: (() -> Unit)?,
    scrollBehavior: TopAppBarScrollBehavior?,
    modifier: Modifier = Modifier,
    // Full-screen editors close rather than go back.
    backIcon: ImageVector = AppIcons.Back,
    backDescription: String = stringResource(R.string.back),
    // A slim, non-collapsing bar for editors and the workout flows: the title wraps (never cut) and
    // stays beside its actions, which the collapsed large title could not do at a large font.
    compact: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    if (compact) {
        CompactBar(title, onBack, modifier, backIcon, backDescription, actions)
        return
    }
    MediumFlexibleTopAppBar(
        title = {
            Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
        },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(backIcon, contentDescription = backDescription)
                }
            }
        },
        actions = actions,
        windowInsets = WindowInsets(0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
        scrollBehavior = scrollBehavior,
    )
}

/** A top bar's confirming action, such as Save, as an Expressive tonal button that squeezes when pressed. */
@Composable
fun TopBarAction(text: String, enabled: Boolean, onClick: () -> Unit) {
    androidx.compose.material3.FilledTonalButton(
        onClick = onClick,
        enabled = enabled,
        shapes = androidx.compose.material3.ButtonDefaults.shapes(),
        modifier = Modifier.padding(end = 8.dp),
    ) {
        Text(text)
    }
}

@Composable
private fun CompactBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier,
    backIcon: ImageVector,
    backDescription: String,
    actions: @Composable RowScope.() -> Unit,
) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.background) {
        Row(
            Modifier.fillMaxWidth().defaultMinSize(minHeight = Sizes.row + Spacing.s).padding(horizontal = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(backIcon, contentDescription = backDescription) }
            } else {
                Spacer(Modifier.width(Spacing.l))
            }
            Text(
                title,
                Modifier.weight(1f).padding(horizontal = Spacing.s).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
    }
}
