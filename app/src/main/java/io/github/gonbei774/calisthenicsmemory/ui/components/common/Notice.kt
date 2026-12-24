package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/** What a [Notice] tells: something to know, something that needs care, or something that went wrong. */
enum class NoticeKind { Info, Warning, Error }

/**
 * A message that stays on its screen: what a long job did, what a restore will replace, why a file
 * could not be read. The icon says the kind so words are never the only signal. Say what happened and
 * what it means, in the person's words; an optional [action] is the way forward.
 */
@Composable
fun Notice(
    text: String,
    modifier: Modifier = Modifier,
    kind: NoticeKind = NoticeKind.Info,
    action: Pair<String, () -> Unit>? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val (container, content, icon) = when (kind) {
        NoticeKind.Info -> Triple(scheme.secondaryContainer, scheme.onSecondaryContainer, AppIcons.Info)
        // Neutral, not blue: blue means rest. The icon says it is a warning.
        NoticeKind.Warning -> Triple(scheme.surfaceContainerHighest, scheme.onSurface, AppIcons.Warning)
        NoticeKind.Error -> Triple(scheme.errorContainer, scheme.onErrorContainer, AppIcons.Warning)
    }
    Surface(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, shape = MaterialTheme.shapes.large, color = container, contentColor = content) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalAlignment = Alignment.Top) {
                Icon(icon, contentDescription = null)
                Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
            if (action != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    KalTonalButton(action.first, action.second)
                }
            }
        }
    }
}
