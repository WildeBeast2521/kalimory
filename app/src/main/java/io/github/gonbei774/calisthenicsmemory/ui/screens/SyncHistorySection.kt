package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.sync.SyncEngine
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SettingLinkRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.SegmentGroup
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What sync did that may need a look: items both devices changed, and the data from before. */
@Composable
internal fun SyncHistorySection(engine: SyncEngine, onRestore: (Uri) -> Unit) {
    val clashes by engine.clashes.collectAsState()
    val applied by engine.applied.collectAsState()
    val waiting by engine.waitingForSavedWorkout.collectAsState()
    val copies by produceState(emptyList<File>(), engine, applied) {
        value = withContext(Dispatchers.IO) { engine.safetyCopies.list() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (waiting) Text(stringResource(R.string.sync_saved_workout), color = MaterialTheme.colorScheme.error)
        if (clashes.isNotEmpty()) {
            Title(R.string.sync_clashes_title, R.string.sync_clashes_message)
            clashes.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
            KalOutlinedButton(stringResource(R.string.ok), engine::clearClashes)
        }
        if (copies.isNotEmpty()) {
            Title(R.string.sync_safety_title, R.string.sync_safety_description)
            SegmentGroup {
                copies.forEach { file ->
                    val date = formatBackupTime(file.lastModified())
                    SettingLinkRow(
                        title = when {
                            file.name.endsWith("_this-device.json") -> stringResource(R.string.sync_safety_here, date)
                            file.name.endsWith("_folder.json") -> stringResource(R.string.sync_safety_folder, date)
                            else -> date
                        },
                        icon = AppIcons.Download,
                        onClick = { onRestore(Uri.fromFile(file)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Title(title: Int, description: Int) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    Text(
        stringResource(description),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
