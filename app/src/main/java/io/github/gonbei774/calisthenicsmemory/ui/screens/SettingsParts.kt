package io.github.gonbei774.calisthenicsmemory.ui.screens

import androidx.core.net.toUri
import androidx.compose.foundation.layout.Row
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStatTile
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatDate
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTonalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentSurface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import io.github.gonbei774.calisthenicsmemory.data.BackupPreferences
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

/** This app's own repository: source code and issue reports. */
internal const val REPOSITORY_URL = "https://github.com/WildeBeast2521/kalimory"

/** The upstream project this app is based on. */
internal const val UPSTREAM_URL = "https://codeberg.org/Gonbei774/CalisthenicsMemory"

/** What is kept and when it was last backed up, so the data group opens with the answer people look for. */
@Composable
internal fun DataStatus(viewModel: TrainingViewModel, onBackUp: () -> Unit) {
    val context = LocalContext.current
    val history by viewModel.history.collectAsState()
    val lastBackup = remember { BackupPreferences(context).getLastBackupAtMillis() }
    val locale = LocalConfiguration.current.locales[0]
    val last = lastBackup?.let { formatDate(java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate(), locale) }
    SegmentSurface { Column(Modifier.padding(vertical = Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        val inset = Modifier.padding(horizontal = Spacing.l)
        // "Never" is a sentence, not a figure, so it does not take the large number style.
        if (last == null) Text(stringResource(R.string.data_never_backed_up), inset, style = MaterialTheme.typography.bodyLarge)
        // Two tiles side by side, one under the other at a large font (docs/ux.md).
        val tile: @Composable (String, String, Modifier) -> Unit = { label, value, modifier -> KalStatTile(label, value, "$label: $value", modifier) }
        val tiles: @Composable (Modifier) -> Unit = { m ->
            if (last != null) tile(stringResource(R.string.data_last_backup), last, m)
            tile(stringResource(R.string.total_sets), history.size.toString(), m)
        }
        if (isLargeFontScale()) Column(Modifier.fillMaxWidth()) { tiles(Modifier) } else Row(Modifier.fillMaxWidth()) { tiles(Modifier.weight(1f)) }
        KalTonalButton(stringResource(R.string.data_back_up_now), onBackUp, modifier = inset.fillMaxWidth())
    } }
}

/** Opens [link] in the browser; on a phone without one it is copied instead. */
internal fun openLink(context: android.content.Context, link: String) {
    try {
        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, link.toUri()))
    } catch (_: android.content.ActivityNotFoundException) {
        copyLink(context, link)
    }
}

private fun copyLink(context: android.content.Context, link: String) {
    context.getSystemService(android.content.ClipboardManager::class.java)
        .setPrimaryClip(android.content.ClipData.newPlainText(link, link))
    android.widget.Toast.makeText(context, R.string.copied_to_clipboard, android.widget.Toast.LENGTH_SHORT).show()
}
