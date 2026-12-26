package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConfirmDeleteDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestructiveButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSwitchRow
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer

/**
 * "Leave workout?" and the toolbar's more menu in one sheet (docs/ux.md). Keeping on
 * training is first and filled, nearest the thumb; the set actions, the sound switch and saving follow, and
 * discarding is last and destructive. Back opens it too, so the workout is never left silently.
 */
@Composable
fun WorkoutPausedSheet(
    onKeepTraining: () -> Unit,
    onSave: () -> Unit,
    onRestartSet: (() -> Unit)? = null,
    onSkipSet: (() -> Unit)? = null,
    onSkipExercise: (() -> Unit)? = null,
    onDiscard: (() -> Unit)? = null,
    soundPlayer: SoundPlayer? = null,
    // The top bar's menu opens it as the options; Back opens it as the question about leaving.
    asOptions: Boolean = false,
) {
    KalSheet(onDismiss = onKeepTraining, scrolls = true) {
        Text(stringResource(if (asOptions) R.string.workout_options else R.string.workout_leave_title), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(KalSpace.xs)) {
            KalButton(stringResource(R.string.keep_training), onKeepTraining, Modifier.fillMaxWidth())
            if (onRestartSet != null) KalOutlinedButton(stringResource(R.string.retry_set_button), onRestartSet, Modifier.fillMaxWidth())
            if (onSkipSet != null) KalOutlinedButton(stringResource(R.string.skip_set_button), onSkipSet, Modifier.fillMaxWidth())
            if (onSkipExercise != null) KalOutlinedButton(stringResource(R.string.skip_exercise_button), onSkipExercise, Modifier.fillMaxWidth())
            if (soundPlayer != null) {
                var sound by remember { mutableStateOf(!soundPlayer.muted) }
                KalSwitchRow(stringResource(R.string.workout_sound), null, sound, { sound = it; soundPlayer.muted = !it })
            }
            KalOutlinedButton(stringResource(R.string.save_and_leave_button), onSave, Modifier.fillMaxWidth())
            if (onDiscard != null) KalDestructiveButton(stringResource(R.string.workout_discard), onDiscard, Modifier.fillMaxWidth())
        }
    }
}

/** The question before a workout's sets are thrown away; the same for every kind of workout. */
@Composable
fun DiscardWorkoutDialog(onDiscard: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDeleteDialog(
        title = stringResource(R.string.exit_workout_title),
        message = stringResource(R.string.exit_workout_message),
        onConfirm = { onDiscard() },
        onDismiss = onDismiss,
        confirmLabel = stringResource(R.string.workout_discard),
    )
}
