package io.github.gonbei774.calisthenicsmemory.ui.screens.summary

import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.navigation.sharedAcross
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import io.github.gonbei774.calisthenicsmemory.data.review.family
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.icon
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.glyph
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStatTile
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.data.review.MovementFamily
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import androidx.compose.ui.text.style.TextAlign
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseResult
import io.github.gonbei774.calisthenicsmemory.ui.components.common.warmUpLabel
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSourceType
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSummary
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.PrChip
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTextButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec
import io.github.gonbei774.calisthenicsmemory.ui.design.component.stoneFill
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.WeekStrip
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.weekOf
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDate
import kotlin.math.roundToInt
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.weekSummaryText

private val Decelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val Overshoot = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

/**
 * The one celebration in the app (M2): after a live workout, each exercise's ring closes in
 * turn, the totals count up, today fills in on the week, and a new personal best lands in
 * brass. Every step is a timed animation, so "Remove animations" shows it complete at once.
 */
@Composable
fun WorkoutSummaryScreen(viewModel: TrainingViewModel, sessionId: Long, onDone: () -> Unit) {
    var summary by remember(sessionId) { mutableStateOf<WorkoutSummary?>(null) }
    LaunchedEffect(sessionId) { summary = viewModel.loadWorkoutSummary(sessionId) }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = Spacing.l, vertical = Spacing.l),
    ) {
        KalIconButton(AppIcons.Close, stringResource(R.string.summary_done), onDone, Modifier.align(Alignment.End))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            summary?.let { SummaryContent(viewModel, it) }
        }
        Spacer(Modifier.height(Spacing.l))
        val context = androidx.compose.ui.platform.LocalContext.current
        val shareTitle = stringResource(R.string.summary_share)
        WorkoutPrimaryButton(stringResource(R.string.summary_done), onDone)
        summary?.let { done ->
            val unitReps = stringResource(R.string.unit_reps)
            val unitSeconds = stringResource(R.string.unit_seconds)
            val lines = done.exercises.map { ex -> "${ex.name}: ${ex.total} ${unitFor(ex.total, if (ex.kind == ExerciseKind.DYNAMIC) unitReps else unitSeconds)}" }
            KalTextButton(shareTitle, {
                val text = lines.joinToString("\n")
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, text)
                }
                context.startActivity(android.content.Intent.createChooser(send, shareTitle))
            }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun SummaryContent(viewModel: TrainingViewModel, summary: WorkoutSummary) {
    val title = remember { Animatable(0f) }
    val counts = remember { Animatable(0f) }
    val todayFill = remember { Animatable(0f) }
    val best = remember { Animatable(0f) }
    LaunchedEffect(Unit) { title.animateTo(1f, tween(400, easing = Decelerate)) }
    LaunchedEffect(Unit) { counts.animateTo(1f, tween(900, delayMillis = 150, easing = Decelerate)) }
    LaunchedEffect(Unit) { todayFill.animateTo(1f, tween(420, delayMillis = 250 + summary.exercises.size * 140 + 400, easing = Overshoot)) }
    LaunchedEffect(Unit) { best.animateTo(1f, tween(520, delayMillis = 350 + summary.exercises.size * 140 + 600, easing = Overshoot)) }

    // Heading: the one line that matters, then what was done and for how long.
    Column(
        Modifier.fillMaxWidth().graphicsLayer { alpha = title.value; translationY = (1f - title.value) * 24.dp.toPx() },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(if (summary.stoppedEarly) R.string.interval_record_partial else R.string.workout_summary_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        val source = summary.title ?: summary.exercises.singleOrNull()?.name
        val minutes = summary.durationMinutes?.let { stringResource(R.string.stats_total_minutes_format, it) }
        val line = listOfNotNull(source, minutes).joinToString(" · ")
        if (line.isNotEmpty()) Text(line, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }

    if (summary.exercises.isNotEmpty()) CairnsRow(summary)

    Totals(summary, counts.value)

    summary.personalBests.forEach { pb ->
        val unit = stringResource(if (pb.kind == ExerciseKind.DYNAMIC) R.string.unit_reps else R.string.unit_seconds)
        Box(Modifier.graphicsLayer { alpha = best.value.coerceIn(0f, 1f); translationY = (1f - best.value) * 12.dp.toPx() }) {
            PrChip("${pb.exerciseName} · ${stringResource(R.string.value_with_unit, pb.value, unitFor(pb.value, unit))}", "${pb.previousBest}")
        }
    }

    if (summary.exercises.isNotEmpty()) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.padding(vertical = Spacing.s)) {
                val library by viewModel.exercises.collectAsState()
                summary.exercises.forEachIndexed { index, exercise ->
                    val family = library.firstOrNull { it.id == exercise.exerciseId }?.catalogId?.let { Catalogue.step(it) }
                        ?.let { Catalogue.chain(it.chainId) }?.pattern?.family()
                    ExerciseRow(exercise, interval = summary.sourceType == WorkoutSourceType.INTERVAL_TEMPLATE, family = family)
                }
            }
        }
    }

    // The week, with today filling in as the last beat.
    val history by viewModel.history.collectAsState()
    val intervalHistory by viewModel.intervalHistory.collectAsState()
    val today = rememberToday()
    val week = weekOf(today, firstDayOfWeek())
    val trained = remember(history, intervalHistory) {
        (history.map { it.date } + intervalHistory.map { it.record.date })
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet() + today
    }
    val weekSummary = weekSummaryText(week.count { it in trained }, viewModel.weeklyGoal.collectAsState().value)
    Column {
        WeekStrip(week, trained, today, LocalConfiguration.current.locales[0], weekSummary, todayFill = todayFill.value)
        Spacer(Modifier.height(Spacing.s))
        Text(weekSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Totals(summary: WorkoutSummary, progress: Float) {
    val secondsUnit = stringResource(R.string.unit_seconds)
    val withUnit = stringResource(R.string.value_with_unit)
    data class Tile(val label: String, val value: Int, val format: (Int) -> String)
    val tiles = buildList {
        add(Tile(stringResource(R.string.summary_sets), summary.completedSets) { "$it" })
        if (summary.totalRepetitions > 0) add(Tile(stringResource(R.string.summary_reps), summary.totalRepetitions) { "$it" })
        if (summary.totalHoldSeconds > 0) add(Tile(stringResource(R.string.summary_hold), summary.totalHoldSeconds) { String.format(withUnit, it, secondsUnit) })
    }
    @Composable fun tile(tile: Tile, modifier: Modifier) = KalStatTile(
        label = tile.label,
        value = tile.format((tile.value * progress).roundToInt()),
        spokenAs = "${tile.label}: ${tile.format(tile.value)}",
        modifier = modifier,
    )
    // At large text a third of the width is too narrow, so the tiles stack.
    if (isLargeFontScale()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) { tiles.forEach { tile(it, Modifier.fillMaxWidth()) } }
    } else {
        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            tiles.forEach { tile(it, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

@Composable
internal fun ExerciseRow(exercise: ExerciseResult, interval: Boolean, family: MovementFamily? = null) {
    val unit = stringResource(if (exercise.kind == ExerciseKind.DYNAMIC) R.string.unit_reps else R.string.unit_seconds)
    // A warm-up is listed with its label, in words; the totals above leave it out.
    val warmUp = warmUpLabel()
    val setsLine = when {
        exercise.sets.isEmpty() -> stringResource(R.string.skipped_label)
        interval -> pluralStringResource(R.plurals.set_count, exercise.sets.size, exercise.sets.size)
        exercise.sets.size > 1 && exercise.sets.none { it.warmUp } && exercise.sets.all { it.right == exercise.sets.first().right && it.left == null } ->
            "${exercise.sets.size} × ${stringResource(R.string.value_with_unit, exercise.sets.first().right, unitFor(exercise.sets.first().right, unit))}"
        else -> exercise.sets.joinToString(", ") { set ->
            val value = set.left?.let { "${set.right}/$it" } ?: "${set.right}"
            if (set.warmUp) "$value ($warmUp)" else value
        } + " " + (exercise.sets.singleOrNull()?.takeIf { it.left == null }?.let { unitFor(it.right, unit) } ?: unit)
    }
    val lastTimeLine = exercise.lastTimeTotal?.takeIf { !interval }?.let { total ->
        stringResource(R.string.summary_last_time, stringResource(R.string.value_with_unit, total, unitFor(total, unit)))
    }

    Row(
        Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        if (family != null) KalPatternGlyph(family.glyph(), family.icon(), size = 32.dp)
        Column(Modifier.weight(1f)) {
            Text(exercise.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(setsLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (lastTimeLine != null) {
                Text(lastTimeLine, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One cairn per exercise: the stones rise in turn, 40 ms apart, with the exercise's name below. */
@Composable
private fun CairnsRow(summary: WorkoutSummary) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(600, easing = Decelerate)) }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xl),
        verticalAlignment = Alignment.Bottom,
    ) {
        summary.exercises.forEachIndexed { index, ex ->
            val best = summary.personalBests.any { it.exerciseName == ex.name && it.kind == ex.kind }
            val lastWork = ex.sets.indexOfLast { !it.warmUp }
            // The same shapes as during the workout, which are drawn from the exercise's id.
            val seed = ex.exerciseId ?: ex.name.hashCode().toLong()
            val stones = ex.sets.mapIndexed { i, set ->
                val kind = when {
                    set.warmUp -> StoneKind.WarmUp
                    best && i == lastWork -> StoneKind.PersonalBest
                    else -> StoneKind.Work
                }
                // The side that fell shorter of the target decides.
                StoneSpec(seed * 31 + i, kind, stoneFill(minOf(set.right, set.left ?: set.right), set.target))
            } + List((ex.plannedSets - ex.sets.size).coerceAtLeast(0)) { StoneSpec(seed * 31 + ex.sets.size + it, StoneKind.Skipped) }
            // Each exercise starts 40 ms per stone after the one before it.
            val delay = (index * 40f) / 600f
            val progress = ((rise.value - delay) / (1f - delay).coerceAtLeast(0.2f)).coerceIn(0f, 1f)
            Column(
                Modifier.graphicsLayer { alpha = progress; translationY = (1f - progress) * 32.dp.toPx() },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                KalCairn(stones, "${ex.name}: ${pluralStringResource(R.plurals.set_count, ex.sets.size, ex.sets.size)}", cairnSize = CairnSize.Large, modifier = Modifier.sharedAcross("cairn-$seed-${summary.exercises.take(index).count { it.exerciseId == ex.exerciseId }}"))
                Text(pluralStringResource(R.plurals.set_count, ex.sets.size, ex.sets.size), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Spacing.xs))
                Text(ex.name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Spacing.xs).widthIn(max = 96.dp))
            }
        }
    }
}
