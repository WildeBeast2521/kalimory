package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.ui.components.common.Rungs
import io.github.gonbei774.calisthenicsmemory.ui.components.common.rungStates
import androidx.compose.foundation.layout.Box
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainProgress
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.standardText
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * The top of the Progressions tab (ADR 0005, decision 7): each followed chain with its current
 * step, how close the latest session came to the move-on standard, and the step after it.
 * The exercise targets that the Challenge tab showed follow below.
 */
internal fun LazyListScope.progressionsSection(
    progressions: List<ChainProgress>,
    onOpenChain: (String) -> Unit,
    onOpenCatalogue: () -> Unit,
    // Steps are in the library, but the user stopped following all their chains.
    allUnfollowed: Boolean = false,
) {
    item { ProgressionsHeading(stringResource(R.string.progressions_yours)) }
    if (progressions.isEmpty()) {
        item { EmptyProgressions(allUnfollowed, onOpenCatalogue) }
    } else {
        items(progressions, key = { it.chain.id }) { progress ->
            ChainCard(progress) { onOpenChain(progress.chain.id) }
        }
    }
    item { ProgressionsHeading(stringResource(R.string.progressions_targets)) }
}

@Composable
private fun ProgressionsHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = Spacing.s).semantics { heading() },
    )
}

@Composable
private fun EmptyProgressions(allUnfollowed: Boolean, onOpenCatalogue: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(
                stringResource(if (allUnfollowed) R.string.progressions_none_followed else R.string.progressions_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            FilledTonalButton(onClick = onOpenCatalogue) {
                Text(stringResource(R.string.progressions_browse))
            }
        }
    }
}

@Composable
private fun ChainCard(progress: ChainProgress, onClick: () -> Unit) {
    val steps = progress.chain.steps
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    // The chain's name is only news when it is not the exercise's own, as "Push-up" under "Push-up" was.
                    val chainName = stringResource(progress.chain.name)
                    if (chainName != progress.exercise.name) {
                        Text(chainName, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    stringResource(R.string.progressions_step_of, steps.indexOf(progress.step) + 1, steps.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(AppIcons.Forward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(progress.exercise.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            // The chain itself: a rung per step, spruce for the steps behind you, brass for the one you are on
            // (or, once its standard is met, the next one to try). Every rung can be started; none is a gate.
            val stepIndex = steps.indexOf(progress.step)
            Rungs(rungStates(steps.size, done = stepIndex + if (progress.mastered) 1 else 0, now = true), description = null)
            Row {
                Text(
                    progress.lastSession?.let { session ->
                        val unit = if (progress.step.kind == ExerciseKind.ISOMETRIC) " " + stringResource(R.string.unit_seconds_short) else ""
                        stringResource(R.string.progressions_last, session.values.joinToString(", ") + unit)
                    }
                        ?: stringResource(R.string.progressions_not_trained),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    // How close the last session came, when the standard is not met yet.
                    stringResource(R.string.catalogue_move_on_at, standardText(progress.moveOn, progress.step.kind)) +
                        if (!progress.mastered && progress.lastSession != null) " · ${progress.percent}%" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (progress.mastered && progress.next != null) {
                Text(
                    stringResource(R.string.progressions_ready),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                progress.next?.let { stringResource(R.string.progressions_next, stringResource(it.name)) }
                    ?: stringResource(R.string.progressions_top),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
