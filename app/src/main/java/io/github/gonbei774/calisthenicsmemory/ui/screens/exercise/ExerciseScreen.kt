package io.github.gonbei774.calisthenicsmemory.ui.screens.exercise

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import io.github.gonbei774.calisthenicsmemory.ui.screens.ExerciseDeleteDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.navigation.startsWorkout
import io.github.gonbei774.calisthenicsmemory.util.kgText
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import androidx.compose.material3.Icon
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDropdownMenu
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import io.github.gonbei774.calisthenicsmemory.data.review.family
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.glyph
import io.github.gonbei774.calisthenicsmemory.ui.screens.review.label
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.icon
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ExerciseBadges
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.formatStoredDate
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalMenuEntry
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStatTile
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepline
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTextButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.PatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec
import io.github.gonbei774.calisthenicsmemory.util.AppClock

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
    onEdit: () -> Unit = {},
    // The program to add this exercise to; null for a new one.
    onAddToProgram: (Long?) -> Unit = {},
) {
    val exercises by viewModel.exercises.collectAsState()
    val history by viewModel.history.collectAsState()
    val exercise = exercises.firstOrNull { it.id == exerciseId }
    val stats = remember(history, exerciseId) { ExerciseStats.of(history.filter { it.exerciseId == exerciseId }) }
    val locale = LocalConfiguration.current.locales[0]
    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var choosingProgram by remember { mutableStateOf(false) }
    val programs by viewModel.programs.collectAsState()
    val step = exercise?.catalogId?.let { Catalogue.step(it) }
    val chain = step?.let { Catalogue.chain(it.chainId) }
    val family = chain?.pattern?.family()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KalLargeTopBar(
                title = exercise?.name ?: "",
                scrollBehavior = topBarScroll,
                onBack = onNavigateBack,
                backDescription = stringResource(R.string.back),
                // "Push · Step 5 of 9": the pattern and the place on the ladder.
                subtitle = listOfNotNull(
                    family?.let { stringResource(it.label()) },
                    if (chain != null && chain.progression) stringResource(R.string.progressions_step_of, chain.steps.indexOf(step) + 1, chain.steps.size) else null,
                ).joinToString(" · ").ifEmpty { null },
                leading = { KalPatternGlyph(family?.glyph() ?: PatternGlyph.Own, family?.icon() ?: AppIcons.Exercise) },
                actions = {
                    Box {
                        KalIconButton(AppIcons.More, stringResource(R.string.menu), { menuOpen = true })
                        KalDropdownMenu(menuOpen, { menuOpen = false }, listOf(
                            KalMenuEntry(stringResource(R.string.edit), AppIcons.Edit, { onEdit() }),
                            KalMenuEntry(stringResource(R.string.exercise_add_to_program), AppIcons.Program, { if (programs.isEmpty()) onAddToProgram(null) else choosingProgram = true }),
                            KalMenuEntry(stringResource(R.string.delete), AppIcons.Delete, { confirmDelete = true }, destructive = true),
                        ))
                    }
                },
            )
        },
    ) { padding ->
        if (exercise == null) return@Scaffold
        if (choosingProgram) {
            KalSheet(onDismiss = { choosingProgram = false }, title = stringResource(R.string.exercise_add_to_program)) {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                KalListGroup(count = programs.size + 1) { i, shapes ->
                    val program = programs.getOrNull(i)
                    KalListRow(
                        headline = program?.name ?: stringResource(R.string.new_program),
                        shapes = shapes,
                        onClick = { choosingProgram = false; onAddToProgram(program?.id) },
                    )
                }
                }
            }
        }
        if (confirmDelete) {
            ExerciseDeleteDialog(viewModel, exercise, onDismiss = { confirmDelete = false }, onDeleted = onNavigateBack)
        }
        val unit = stringResource(if (exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds)
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            item {
                @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
                androidx.compose.foundation.layout.FlowRow(itemVerticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    ExerciseBadges(exercise)
                }
            }
            item {
                // At large text a third of the width cannot hold "Yesterday", so the tiles stack.
                val tiles: @Composable (Modifier) -> Unit = { tile ->
                    val best = stats.best
                    val kg = stringResource(R.string.unit_kg)
                    val load = listOfNotNull(
                        stats.bestWeightG?.takeIf { it > 0 }?.let { "+${kgText(it)} $kg" },
                        stats.bestAssistanceG?.takeIf { it > 0 }?.let { "−${kgText(it)} $kg" },
                    ).joinToString(" ")
                    KalStatTile(stringResource(R.string.best_record), best?.let { if (load.isEmpty()) "$it" else "$it ($load)" } ?: "–", best?.let { "$it $unit $load".trim() } ?: "–", tile)
                    KalStatTile(stringResource(R.string.total_sets), stats.totalSets.toString(), stats.totalSets.toString(), tile)
                    stats.days.firstOrNull()?.let {
                        // "2 d" (docs/ux.md); a screen reader hears the full date.
                        val last = runCatching { java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.parse(it.date), AppClock.today()).toInt() }
                            .getOrNull()?.let { days -> if (days == 0) stringResource(R.string.nav_today) else stringResource(R.string.days_ago_short, days.toString()) } ?: formatStoredDate(it.date, locale)
                        KalStatTile(stringResource(R.string.previous_value_label), last, formatStoredDate(it.date, locale), tile)
                    }
                }
                if (isLargeFontScale()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) { tiles(Modifier.fillMaxWidth()) }
                } else {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        tiles(Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
            // An exercise that is a catalogue step shows where it sits on its ladder and opens it.
            if (chain != null && step != null) item {
                val at = chain.steps.indexOf(step)
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    // A group (a warm-up, a stretching routine) is a list, not a ladder.
                    if (chain.progression) KalStepline(
                        steps = chain.steps.size, reached = at, current = at,
                        description = stringResource(R.string.progressions_step_of, at + 1, chain.steps.size),
                    )
                    KalListGroup(count = 1) { _, shapes ->
                        KalListRow(
                            headline = stringResource(chain.name),
                            supporting = if (chain.progression) stringResource(R.string.progressions_step_of, at + 1, chain.steps.size) else null,
                            shapes = shapes,
                            onClick = { onOpenChain(chain.id) },
                            trailing = { androidx.compose.material3.Icon(AppIcons.Forward, contentDescription = null) },
                        )
                    }
                }
            }
            item {
                KalButton(stringResource(R.string.start_workout), { onStart(exerciseId) }, Modifier.startsWorkout().fillMaxWidth(), icon = AppIcons.Play)
            }
            if (stats.days.isNotEmpty()) {
                item { SectionHeading(stringResource(R.string.exercise_recent_days), Modifier.semantics { heading() }) }
                item {
                    val days = stats.days.take(RECENT_DAYS)
                    KalListGroup(count = days.size) { i, shapes ->
                        val day = days[i]
                        KalListRow(
                            headline = formatStoredDate(day.date, locale),
                            supporting = day.values.joinToString(" · ") + " " + unit,
                            shapes = shapes,
                            onClick = { onOpenGraph(exerciseId) },
                            leading = {
                                KalCairn(
                                    List(day.values.size.coerceAtMost(6)) { StoneSpec(it + 1L, StoneKind.Work) },
                                    description = "",
                                    cairnSize = CairnSize.Small,
                                    maxHeight = androidx.compose.ui.unit.Dp(48f),
                                )
                            },
                        )
                    }
                }
                item {
                    KalTextButton(stringResource(R.string.tab_graph), { onOpenGraph(exerciseId) }, icon = AppIcons.Forward)
                }
            }
            if (stats.bests.isNotEmpty()) {
                item { SectionHeading(stringResource(R.string.exercise_personal_bests), Modifier.semantics { heading() }) }
                item {
                    KalListGroup(count = stats.bests.size) { i, shapes ->
                        val best = stats.bests[i]
                        KalListRow(
                            headline = best.value.toString() + " " + unit,
                            supporting = formatStoredDate(best.date, locale) + " · " + stringResource(R.string.set_number_format, best.setNumber),
                            shapes = shapes,
                            onClick = { onOpenGraph(exerciseId) },
                        )
                    }
                }
            }
            exercise.description?.takeIf { it.isNotBlank() }?.let { notes ->
                item { SectionHeading(stringResource(R.string.exercise_notes), Modifier.semantics { heading() }) }
                item {
                    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                        Text(notes, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(Spacing.l))
                    }
                }
            }
        }
    }
}

private const val RECENT_DAYS = 8
