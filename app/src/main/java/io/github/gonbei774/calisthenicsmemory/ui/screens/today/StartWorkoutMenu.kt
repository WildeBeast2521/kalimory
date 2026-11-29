package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.common.AppSheet
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

/**
 * The four ways to train, in a sheet opened from Today's hero card: one exercise, a program, an
 * interval, or a workout already done. It replaces the floating button, which covered the content.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StartWorkoutSheet(
    onDismiss: () -> Unit,
    onExercise: () -> Unit,
    onProgram: () -> Unit,
    onInterval: () -> Unit,
    onLogPast: () -> Unit,
) {
    AppSheet(onDismissRequest = onDismiss, title = stringResource(R.string.today_start_workout)) {
        Column {
            ListRow(stringResource(R.string.exercise), leading = { Icon(AppIcons.Exercise, null) }, onClick = { onDismiss(); onExercise() })
            ListRow(stringResource(R.string.today_kind_program), leading = { Icon(AppIcons.Program, null) }, onClick = { onDismiss(); onProgram() })
            ListRow(stringResource(R.string.interval_kind), leading = { Icon(AppIcons.Interval, null) }, onClick = { onDismiss(); onInterval() })
            ListRow(stringResource(R.string.home_record), leading = { Icon(AppIcons.RecordManually, null) }, onClick = { onDismiss(); onLogPast() })
        }
    }
}
