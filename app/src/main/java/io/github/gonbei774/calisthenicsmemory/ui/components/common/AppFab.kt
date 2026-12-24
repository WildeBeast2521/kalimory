package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

/** Marks a floating action button for the layout audits, which check that content can scroll clear of it. */
const val FAB_TAG = "fab"

/**
 * The app's one floating action button: the size, shape and colours of Today's start-workout
 * button (primary container, icon in its on-colour), so every screen's main action looks alike.
 */
@Composable
fun AppFab(onClick: () -> Unit, contentDescription: String, modifier: Modifier = Modifier, icon: ImageVector = AppIcons.Add, label: String? = null) {
    // With a label it is the extended button (docs/ux.md); at large text it collapses to the round one, which never grows over the list.
    if (label != null && !isLargeFontScale()) {
        ExtendedFloatingActionButton(
            onClick = onClick,
            modifier = modifier.testTag(FAB_TAG).semantics { this.contentDescription = contentDescription },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            icon = { Icon(icon, contentDescription = null) },
            text = { Text(label) },
        )
        return
    }
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.testTag(FAB_TAG),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}
