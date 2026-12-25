package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import androidx.compose.foundation.layout.Box
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.data.review.family
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.glyph
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.icon
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainProgress
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.standardText
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalProgressBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalReadyChip
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepline

/**
 * The top of the Progressions tab: each followed chain with its current
 * step, how close the latest session came to the move-on standard, and the step after it.
 * The exercise targets that the Challenge tab showed follow below.
 */
internal fun LazyListScope.progressionsSection(
    progressions: List<ChainProgress>,
    onOpenChain: (String) -> Unit,
    onOpenCatalogue: () -> Unit,
    // Steps are in the library, but the user stopped following all their chains.
    allUnfollowed: Boolean = false,
    // Start the step a ready chain has reached next.
    onStartNext: (ChainProgress) -> Unit = {},
) {
    val readyOnes = progressions.filter { it.mastered && it.next != null }
    val others = progressions - readyOnes.toSet()
    // Chains ready for their next step come first, in a section of their own; none of the rest is locked.
    if (readyOnes.isNotEmpty()) {
        item { SectionHeading(stringResource(R.string.progressions_ready_heading, readyOnes.size), Modifier.padding(top = Spacing.s)) }
        items(readyOnes, key = { it.chain.id }) { progress -> ChainCard(progress, onStart = { onStartNext(progress) }) { onOpenChain(progress.chain.id) } }
    }
    // With every chain ready there is nothing left to list under this heading.
    if (others.isNotEmpty() || progressions.isEmpty()) item { SectionHeading(stringResource(R.string.progressions_yours), Modifier.padding(top = Spacing.s)) }
    if (progressions.isEmpty()) {
        item { EmptyProgressions(allUnfollowed, onOpenCatalogue) }
    } else {
        items(others, key = { it.chain.id }) { progress -> ChainCard(progress) { onOpenChain(progress.chain.id) } }
    }
}

@Composable
private fun EmptyProgressions(allUnfollowed: Boolean, onOpenCatalogue: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            // An empty ladder: the first step still ahead.
            KalStepline(steps = 6, reached = 0, current = 0, description = "")
            Text(
                stringResource(if (allUnfollowed) R.string.progressions_none_followed else R.string.progressions_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            KalButton(stringResource(R.string.progressions_browse), onOpenCatalogue)
        }
    }
}

@Composable
private fun ChainCard(progress: ChainProgress, onStart: (() -> Unit)? = null, onClick: () -> Unit) {
    val steps = progress.chain.steps
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.fillMaxWidth().padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                KalPatternGlyph(progress.chain.pattern.family().glyph(), progress.chain.pattern.family().icon(), size = 32.dp)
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
            val ready = progress.mastered && progress.next != null
            KalStepline(
                steps = steps.size,
                reached = stepIndex + if (progress.mastered) 1 else 0,
                current = if (ready) stepIndex + 1 else stepIndex,
                description = stringResource(R.string.progressions_step_of, stepIndex + 1, steps.size) + ", " + stringResource(progress.step.name) +
                    if (ready) ". " + stringResource(R.string.progressions_ready) else "",
                sweep = ready,
            )
            // Large text gives the last session and the standard a line each, so no word is split.
            val facts: @Composable (Modifier) -> Unit = { last ->
                Text(
                    progress.lastSession?.let { session ->
                        val unit = if (progress.step.kind == ExerciseKind.ISOMETRIC) " " + stringResource(R.string.unit_seconds_short) else ""
                        stringResource(R.string.progressions_last, session.inOrder.joinToString(", ") + unit)
                    }
                        ?: stringResource(R.string.progressions_not_trained),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = last,
                )
                Text(
                    // How close the last session came, when the standard is not met yet.
                    stringResource(R.string.catalogue_move_on_at, standardText(progress.moveOn, progress.step.kind)) +
                        if (!progress.mastered && progress.lastSession != null) " · ${progress.percent}%" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isLargeFontScale()) Column { facts(Modifier) } else Row { facts(Modifier.weight(1f)) }
            if (progress.mastered && progress.next != null) {
                KalReadyChip(stringResource(R.string.progressions_ready))
                if (onStart != null) KalButton(stringResource(R.string.today_start), onStart, Modifier.fillMaxWidth(), icon = AppIcons.Play)
            } else if (progress.lastSession != null) {
                // How close the last session came to the standard that moves you on.
                KalProgressBar({ progress.percent / 100f })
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
