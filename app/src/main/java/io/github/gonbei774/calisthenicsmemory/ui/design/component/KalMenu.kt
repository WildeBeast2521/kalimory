package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** One entry of a [KalDropdownMenu]: always a label and an icon. A [destructive] one is drawn in the error colour. */
data class KalMenuEntry(val label: String, val icon: ImageVector, val onClick: () -> Unit, val destructive: Boolean = false)

/** The one menu: softly rounded like the buttons, never a hard box; every entry has an icon. */
@Composable
fun KalDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    entries: List<KalMenuEntry>,
    modifier: Modifier = Modifier,
) = DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    shape = RoundedCornerShape(24.dp),
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
) {
    entries.forEach { entry ->
        val color = if (entry.destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        DropdownMenuItem(
            text = { Text(entry.label, color = color) },
            onClick = { onDismissRequest(); entry.onClick() },
            modifier = Modifier.padding(horizontal = 8.dp).clip(RoundedCornerShape(16.dp)),
            leadingIcon = { Icon(entry.icon, contentDescription = null, tint = if (entry.destructive) color else MaterialTheme.colorScheme.onSurfaceVariant) },
        )
    }
}
