package io.github.gonbei774.calisthenicsmemory.ui.components.program

import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhaseEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhase
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStage
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

/**
 * Between two exercises of a program (docs/ux.md): what was done so far as a row of cairns, what
 * comes next with its plan, and one button to start it. Nothing runs until the button is pressed.
 */
@Composable
fun ProgramChangeStep(session: ProgramExecutionSession, nextExerciseIndex: Int, onStart: () -> Unit) {
    WorkoutPhaseEffect(WorkoutPhase.Work)
    val kal = LocalKalColors.current
    val (_, exercise) = session.exercises[nextExerciseIndex]
    val sets = session.sets.filter { it.exerciseIndex == nextExerciseIndex }
    val setCount = sets.map { it.setNumber }.distinct().size
    val target = sets.firstOrNull()?.targetValue ?: 0
    val unit = stringResource(if (exercise.type == "Isometric") R.string.unit_seconds_short else R.string.unit_reps)
    val plan = if (target > 0) "$setCount × $target ${unitFor(target, unit)}" else pluralStringResource(R.plurals.set_count, setCount, setCount)
    WorkoutStage(
        context = {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(top = KalSpace.s),
                horizontalArrangement = Arrangement.spacedBy(KalSpace.m),
                verticalAlignment = Alignment.Bottom,
            ) {
                session.exercises.forEachIndexed { index, (_, done) ->
                    val mine = session.sets.filter { it.exerciseIndex == index }
                    if (mine.none { it.isCompleted || it.isSkipped }) return@forEachIndexed
                    val stones = programStones(mine.filter { it.isCompleted || it.isSkipped }).mapIndexed { i, stone -> stone.copy(seed = done.id * 31 + i) }
                    KalCairn(stones, "${done.name}: ${pluralStringResource(R.plurals.sets_recorded, stones.size, stones.size)}", cairnSize = CairnSize.Small)
                }
            }
        },
        hero = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KalSpace.xs)) {
                Text(stringResource(R.string.workout_change_next), style = MaterialTheme.typography.titleMedium, color = kal.workContent)
                Text(
                    exercise.name,
                    style = MaterialTheme.typography.displaySmall,
                    color = kal.workContent,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 360.dp),
                )
                Text(plan, style = MaterialTheme.typography.headlineMedium, color = kal.workNumeral)
                if (!exercise.description.isNullOrBlank()) {
                    Text(exercise.description, style = MaterialTheme.typography.bodyMedium, color = kal.workContent, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 360.dp))
                }
            }
        },
        actions = {
            WorkoutPrimaryButton(text = stringResource(R.string.workout_start_named, exercise.name), onClick = onStart, icon = AppIcons.Play)
        },
    )
}
