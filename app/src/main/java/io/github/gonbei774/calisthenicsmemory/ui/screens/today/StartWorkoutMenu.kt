package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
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
    KalSheet(onDismiss = onDismiss, title = stringResource(R.string.today_start_workout), scrolls = true) {
        val choices = listOf(
            Triple(R.string.exercise, AppIcons.Exercise, onExercise),
            Triple(R.string.today_kind_program, AppIcons.Program, onProgram),
            Triple(R.string.interval_kind, AppIcons.Interval, onInterval),
            Triple(R.string.home_record, AppIcons.RecordManually, onLogPast),
        )
        KalListGroup(choices.size) { index, shapes ->
            val (label, icon, start) = choices[index]
            KalListRow(stringResource(label), shapes, { onDismiss(); start() }, leading = { Icon(icon, null) })
        }
    }
}
