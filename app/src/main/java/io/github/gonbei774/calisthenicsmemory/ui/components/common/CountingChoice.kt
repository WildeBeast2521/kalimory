package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * How reps are counted: by hand (Tap), by the rep timer (Timer), or not at all
 * (Simple). [timer] is the caller's rep timer state, which [onTimerChange] writes.
 */
@Composable
fun CountingChoice(timer: Boolean, onTimerChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { WorkoutPreferences(context) }
    var counted by remember { mutableStateOf(prefs.isRepCountEnabled()) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(R.string.workout_counting), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        KalConnectedChoice(
            options = listOf(
                stringResource(R.string.workout_counting_tap),
                stringResource(R.string.workout_counting_timer),
                stringResource(R.string.workout_counting_simple),
            ),
            selected = if (timer) 1 else if (counted) 0 else 2,
            onSelect = {
                counted = it != 2
                prefs.setRepCountEnabled(counted)
                onTimerChange(it == 1)
            },
        )
    }
}
