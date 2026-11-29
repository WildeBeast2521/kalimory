package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppSheet
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * What the workout's menu button opens: a paused workout with its choices. Keeping on training comes
 * first and is the filled button, since leaving is never the main action; restarting the set (when
 * there is a set to restart) and saving what was done are the quiet ones.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutPausedSheet(
    onKeepTraining: () -> Unit,
    onSave: () -> Unit,
    onRestartSet: (() -> Unit)? = null,
) {
    AppSheet(onDismissRequest = onKeepTraining, title = stringResource(R.string.workout_paused)) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Button(onClick = onKeepTraining, modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.touch)) {
                Text(stringResource(R.string.keep_training), style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
            }
            if (onRestartSet != null) {
                OutlinedButton(onClick = onRestartSet, modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.touch)) {
                    Text(stringResource(R.string.retry_set_button), style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
                }
            }
            OutlinedButton(onClick = onSave, modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.touch)) {
                Text(stringResource(R.string.save_and_exit_button), style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = Spacing.xl))
    }
}
