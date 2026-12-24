package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace

/** A label, a big value and an optional change in words ("+3 vs last week"); no red or green, the words carry it. */
@Composable
fun KalStatTile(
    label: String,
    value: String,
    spokenAs: String,
    modifier: Modifier = Modifier,
    delta: String? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = spokenAs },
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.padding(KalSpace.m)) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // A value with a unit ("1234.5 kg") may be wider than the tile, so the unit wraps under the number.
            if (value.any { it.isLetter() }) Text(value, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
            else KalNumeral(value, NumeralRole.Medium, spokenAs, color = MaterialTheme.colorScheme.onSurface)
            if (delta != null) Text(delta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
