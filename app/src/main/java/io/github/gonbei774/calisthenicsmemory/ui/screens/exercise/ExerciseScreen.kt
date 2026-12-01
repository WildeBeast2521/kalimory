package io.github.gonbei774.calisthenicsmemory.ui.screens.exercise

import io.github.gonbei774.calisthenicsmemory.ui.components.common.rungStates
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Rungs
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.common.CalmTopBar
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseBadges
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ListRow
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import io.github.gonbei774.calisthenicsmemory.ui.components.common.StatTile
import io.github.gonbei774.calisthenicsmemory.ui.components.common.StatTiles
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatStoredDate
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

/**
 * One page for one exercise, reached from wherever its name is: how it is going (best, sets done) and
 * its recent days, with a button to start it. Built only from stored sets; nothing here is a gate.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseScreen(
    viewModel: TrainingViewModel,
    exerciseId: Long,
    onNavigateBack: () -> Unit,
    onStart: (Long) -> Unit,
    onOpenGraph: (Long) -> Unit,
    onOpenChain: (String) -> Unit = {},
) {
    val exercises by viewModel.exercises.collectAsState()
    val history by viewModel.history.collectAsState()
    val exercise = exercises.firstOrNull { it.id == exerciseId }
    val stats = remember(history, exerciseId) { ExerciseStats.of(history.filter { it.exerciseId == exerciseId }) }
    val locale = LocalConfiguration.current.locales[0]
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { CalmTopBar(title = exercise?.name ?: "", onBack = onNavigateBack, scrollBehavior = topBarScroll) },
    ) { padding ->
        if (exercise == null) return@Scaffold
        val unit = stringResource(if (exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds)
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            item { ExerciseBadges(exercise) }
            item {
                StatTiles(Modifier.fillMaxWidth()) {
                    StatTile(stats.best?.toString() ?: "–", stringResource(R.string.best_record), unit = if (stats.best != null) unit else null)
                    StatTile(stats.totalSets.toString(), stringResource(R.string.total_sets))
                    stats.days.firstOrNull()?.let { StatTile(formatStoredDate(it.date, locale), stringResource(R.string.previous_value_label)) }
                }
            }
            // An exercise that is a catalogue step shows where it sits on its ladder and opens it.
            exercise.catalogId?.let { Catalogue.step(it) }?.let { step ->
                val chain = Catalogue.chain(step.chainId)
                if (chain != null) item {
                    val at = chain.steps.indexOf(step)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        Rungs(
                            rungStates(chain.steps.size, done = at, now = true),
                            description = stringResource(R.string.progressions_step_of, at + 1, chain.steps.size),
                        )
                        OutlinedButton(onClick = { onOpenChain(chain.id) }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(chain.name))
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Button(onClick = { onStart(exerciseId) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.start_workout)) }
                    OutlinedButton(onClick = { onOpenGraph(exerciseId) }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.tab_graph)) }
                }
            }
            if (stats.days.isNotEmpty()) {
                item { SectionHeading(stringResource(R.string.exercise_recent_days), Modifier.semantics { heading() }) }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(vertical = Spacing.s)) {
                            stats.days.take(RECENT_DAYS).forEach { day ->
                                ListRow(
                                    title = formatStoredDate(day.date, locale),
                                    supporting = day.values.joinToString(" · ") + " " + unit,
                                    leadingSize = Spacing.xs,
                                )
                            }
                        }
                    }
                }
            }
            if (stats.bests.isNotEmpty()) {
                item { SectionHeading(stringResource(R.string.exercise_personal_bests), Modifier.semantics { heading() }) }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                        Column(Modifier.padding(vertical = Spacing.s)) {
                            stats.bests.forEach { best ->
                                ListRow(
                                    title = best.value.toString() + " " + unit,
                                    supporting = formatStoredDate(best.date, locale) + " · " + stringResource(R.string.set_number_format, best.setNumber),
                                    leadingSize = Spacing.xs,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val RECENT_DAYS = 8
