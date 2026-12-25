package io.github.gonbei774.calisthenicsmemory.ui.screens.review

import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.data.v2.setsPerDate
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import androidx.compose.foundation.clickable
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.VolumeMap
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import io.github.gonbei774.calisthenicsmemory.data.review.VolumeTier
import io.github.gonbei774.calisthenicsmemory.data.review.MuscleVolume
import io.github.gonbei774.calisthenicsmemory.data.progression.Progressions
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainProgress
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.review.MovementFamily
import io.github.gonbei774.calisthenicsmemory.data.review.WeekBest
import io.github.gonbei774.calisthenicsmemory.data.review.WeekReview
import io.github.gonbei774.calisthenicsmemory.data.review.WeekStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.review.WeeklyReview
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.weekOf
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalCairn
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSettingLink
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStatTile
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStepDivider
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneKind
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec

/**
 * The weekly review: one week's days and sets by movement, from history only. Opens
 * on the current week; previous and next move a week at a time, back to the first trained week.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyReviewScreen(viewModel: TrainingViewModel, onNavigateBack: () -> Unit, onOpenChain: (String) -> Unit = {}, onOpenBodyMap: (() -> Unit)? = null) {
    val history by viewModel.history.collectAsState()
    val intervalHistory by viewModel.intervalHistory.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val goal by viewModel.weeklyGoal.collectAsState()
    val today = rememberToday()
    val firstDay = firstDayOfWeek()
    val locale = LocalConfiguration.current.locales[0]

    // A day inside the shown week, kept across rotation; null follows today.
    var anchor by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = anchor?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
    val currentStart = weekOf(today, firstDay).first()
    val weekStart = weekOf(shown, firstDay).first().coerceAtMost(currentStart)

    val review = remember(weekStart, history, intervalHistory, exercises) {
        WeeklyReview.build(weekStart, history, intervalHistory, exercises)
    }
    val previous = remember(weekStart, history, intervalHistory, exercises) {
        WeeklyReview.build(weekStart.minusWeeks(1), history, intervalHistory, exercises)
    }
    // Sets of work per day of the shown week, for the row of cairns.
    val daySets = remember(weekStart, history, intervalHistory) {
        val byDay = setsPerDate(history, intervalHistory)
        List(7) { byDay[weekStart.plusDays(it.toLong()).toString()] ?: 0 }
    }
    val firstTrained = remember(history, intervalHistory) { WeeklyReview.firstTrainedDay(history, intervalHistory) }
    val dates = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale) }
    // Ready climbs are how things stand now, so only the current week lists them.
    val unfollowed by viewModel.unfollowedChains.collectAsState()
    val ready = remember(weekStart, history, exercises, unfollowed) {
        if (weekStart != currentStart) emptyList()
        else Progressions.chains(exercises, history, unfollowed).filter { it.mastered && it.next != null }
    }
    val tiers = remember(weekStart, history, intervalHistory, exercises) {
        MuscleVolume.tiers(MuscleVolume.build(weekStart, weekStart.plusDays(6), history, intervalHistory, exercises), 1.0)
    }
    val heading = when (weekStart) {
        currentStart -> stringResource(R.string.weekly_review_this_week)
        currentStart.minusWeeks(1) -> stringResource(R.string.weekly_review_last_week)
        else -> null
    }

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(stringResource(R.string.weekly_review_title), topBarScroll, onBack = onNavigateBack, backDescription = stringResource(R.string.back)) },
    ) { padding ->
        WeeklyReviewContent(
            review = review,
            heading = heading,
            range = stringResource(R.string.weekly_review_range, weekStart.format(dates), weekStart.plusDays(6).format(dates)),
            goal = goal,
            canGoBack = WeeklyReview.canGoBack(weekStart, firstTrained),
            canGoForward = WeeklyReview.canGoForward(weekStart, currentStart),
            onPrevious = { anchor = weekStart.minusWeeks(1).toString() },
            onNext = { anchor = weekStart.plusWeeks(1).toString() },
            onOpenChain = onOpenChain,
            previous = previous,
            daySets = daySets,
            weekStart = weekStart,
            onOpenBodyMap = onOpenBodyMap,
            modifier = Modifier.padding(padding),
            ready = ready,
            tiers = tiers,
        )
    }
}

/** The review of one week, without state: shown by the screen and by its tests. */
@Composable
internal fun WeeklyReviewContent(
    review: WeekReview,
    /** "This week", "Last week", or null to show only the range. */
    heading: String?,
    /** The localized first and last day. */
    range: String,
    goal: Int?,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenChain: (String) -> Unit,
    modifier: Modifier = Modifier,
    previous: WeekReview? = null,
    daySets: List<Int> = emptyList(),
    weekStart: LocalDate? = null,
    onOpenBodyMap: (() -> Unit)? = null,
    ready: List<ChainProgress> = emptyList(),
    tiers: Map<Muscle, VolumeTier> = emptyMap(),
) {
    // A surface, not a plain background, so the buttons get the matching content colour.
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            WeekHeader(heading, range, canGoBack, canGoForward, onPrevious, onNext)
            if (review.isEmpty) {
                Text(
                    stringResource(R.string.weekly_review_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Totals(review, goal, previous)
                if (daySets.size == 7 && weekStart != null) WeekCairns(daySets, weekStart)
                SetsByMovement(review)
                if (review.bests.isNotEmpty()) NewBests(review.bests)
                if (review.stepsMet.isNotEmpty()) StepsMet(review.stepsMet, onOpenChain)
                if (ready.isNotEmpty()) ReadyClimbs(ready, onOpenChain)
                if (tiers.values.any { it != VolumeTier.NONE }) {
                    // Decorative: the row under it opens the full map, and the sets by movement say it in words.
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        VolumeMap(tiers, Modifier.fillMaxWidth(0.6f).clickable(enabled = onOpenBodyMap != null) { onOpenBodyMap?.invoke() }.clearAndSetSemantics {})
                    }
                }
                onOpenBodyMap?.let { open ->
                    KalListGroup(count = 1) { _, shapes -> KalSettingLink(stringResource(R.string.body_map_open), shapes, open) }
                }
            }
        }
    }
}

@Composable
private fun WeekHeader(
    heading: String?,
    range: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().semantics { isTraversalGroup = true }, verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious, enabled = canGoBack) {
            Icon(AppIcons.Previous, contentDescription = stringResource(R.string.weekly_review_previous))
        }
        // The week is read before the buttons around it.
        Column(Modifier.weight(1f).semantics { traversalIndex = -1f }, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                heading ?: range,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (heading != null) {
                Text(range, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
        IconButton(onClick = onNext, enabled = canGoForward) {
            Icon(AppIcons.Forward, contentDescription = stringResource(R.string.weekly_review_next))
        }
    }
}

@Composable
private fun Totals(review: WeekReview, goal: Int?, previous: WeekReview?) {
    // Three headline numbers, each with its change from the week before in words, never in red or green.
    @Composable fun change(now: Int, before: Int?): String? = before?.let {
        when {
            now > it -> stringResource(R.string.weekly_review_more, now - it)
            now < it -> stringResource(R.string.weekly_review_fewer, it - now)
            else -> stringResource(R.string.weekly_review_same)
        }
    }
    val setsLabel = pluralStringResource(R.plurals.weekly_review_sets, review.totalSets)
    val daysSpoken = if (goal == null) pluralStringResource(R.plurals.weekly_review_days, review.daysTrained, review.daysTrained)
        else pluralStringResource(R.plurals.weekly_review_days_goal, goal, review.daysTrained, goal)
    KalStepDivider()
    Text(daysSpoken, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val tiles: @Composable (Modifier) -> Unit = { tile ->
        KalStatTile(
            stringResource(R.string.weekly_review_days_label), if (goal == null) "${review.daysTrained}" else "${review.daysTrained}/$goal",
            daysSpoken, tile, delta = change(review.daysTrained, previous?.daysTrained),
        )
        KalStatTile(
            setsLabel.replaceFirstChar { it.uppercase() }, "${review.totalSets}", "${review.totalSets} $setsLabel",
            tile, delta = change(review.totalSets, previous?.totalSets),
        )
    }
    // At large text half the width is too narrow, so the tiles stack.
    if (isLargeFontScale()) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) { tiles(Modifier.fillMaxWidth()) }
    } else {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) { tiles(Modifier.weight(1f).fillMaxHeight()) }
    }
}

/** The seven days of the week, each with a small cairn of that day's sets. */
@Composable
private fun WeekCairns(daySets: List<Int>, weekStart: LocalDate) {
    val locale = LocalConfiguration.current.locales[0]
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        daySets.forEachIndexed { i, sets ->
            val day = weekStart.plusDays(i.toLong())
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(day.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, locale), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(Modifier.height(28.dp), contentAlignment = Alignment.BottomCenter) {
                    if (sets > 0) KalCairn(
                        List(sets.coerceAtMost(3)) { StoneSpec(it + 1L, StoneKind.Work) },
                        description = day.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, locale) + ": " + pluralStringResource(R.plurals.weekly_review_sets, sets, sets).let { "$sets $it" },
                        cairnSize = CairnSize.Mini,
                    )
                }
            }
        }
    }
}

@Composable
private fun SetsByMovement(review: WeekReview) {
    // One scale for every row, so bars compare; the mark at 10 sits halfway on a quiet week.
    val scale = maxOf(BAR_MIN_SCALE, review.families.maxOfOrNull { it.sets } ?: 0, review.otherSets, review.intervalSets)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionHeading(stringResource(R.string.weekly_review_by_movement))
        RowGroup {
            review.families.forEach { (family, sets) ->
                SetsRow(stringResource(family.label()), detail = null, sets, showMark = family.hasReference, scale)
            }
            if (review.otherSets > 0) {
                SetsRow(stringResource(R.string.weekly_review_other), stringResource(R.string.weekly_review_other_detail), review.otherSets, showMark = false, scale)
            }
            if (review.intervalSets > 0) {
                SetsRow(stringResource(R.string.weekly_review_intervals), stringResource(R.string.weekly_review_intervals_detail), review.intervalSets, showMark = false, scale)
            }
        }
        if (review.families.any { it.family.hasReference }) {
            Text(
                stringResource(R.string.weekly_review_reference),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One group: its name and count, read as one item, over a bar that is only a picture of the count. */
@Composable
private fun SetsRow(name: String, detail: String?, sets: Int, showMark: Boolean, scale: Int) {
    ReviewRow(name, pluralStringResource(R.plurals.set_count, sets, sets), detail) { SetsBar(sets, scale, showMark) }
}

/** Exercises that beat every earlier set this week: the best now and before, and the day it came. */
@Composable
private fun NewBests(bests: List<WeekBest>) {
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionHeading(stringResource(R.string.weekly_review_bests))
        RowGroup {
            bests.forEach { best ->
                val unit = stringResource(if (best.dynamic) R.string.unit_reps else R.string.unit_seconds)
                ReviewRow(
                    name = best.name,
                    value = best.date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                    detail = stringResource(
                        R.string.weekly_review_best,
                        stringResource(R.string.value_with_unit, best.value, unitFor(best.value, unit)),
                        stringResource(R.string.value_with_unit, best.previousBest, unitFor(best.previousBest, unit)),
                    ),
                )
            }
        }
    }
}

/**
 * The count as a bar filling from the start edge, with the 10-set mark on [showMark] groups.
 * Both are laid out by weight, never by an x offset, so they mirror in right-to-left languages.
 */
@Composable
private fun SetsBar(sets: Int, scale: Int, showMark: Boolean) {
    Box(Modifier.fillMaxWidth().height(MARK_HEIGHT).clearAndSetSemantics {}, contentAlignment = Alignment.CenterStart) {
        Box(Modifier.fillMaxWidth().height(BAR_HEIGHT).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
            val fraction = (sets.toFloat() / scale).coerceIn(0f, 1f)
            if (fraction > 0f) {
                Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
        }
        if (showMark) {
            Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                Spacer(Modifier.weight(WeeklyReview.REFERENCE_SETS.toFloat()))
                Box(Modifier.width(2.dp).fillMaxHeight().background(MaterialTheme.colorScheme.outline))
                Spacer(Modifier.weight((scale - WeeklyReview.REFERENCE_SETS).toFloat()))
            }
        }
    }
}

/** Steps whose move-on standard was first met this week; each opens its progression. */
@Composable
private fun StepsMet(steps: List<WeekStep>, onOpenChain: (String) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionHeading(stringResource(R.string.weekly_review_steps))
        RowGroup {
            steps.forEach { met ->
                ReviewRow(
                    name = stringResource(met.step.name),
                    value = met.date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                    detail = Catalogue.chain(met.chainId)?.let { stringResource(it.name) },
                    onClick = { onOpenChain(met.chainId) },
                )
            }
        }
    }
}

@Composable
private fun ReadyClimbs(ready: List<ChainProgress>, onOpenChain: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionHeading(stringResource(R.string.progressions_ready))
        RowGroup {
            ready.forEach { progress ->
                ReviewRow(
                    name = stringResource(progress.next!!.name),
                    value = "",
                    detail = stringResource(progress.chain.name),
                    onClick = { onOpenChain(progress.chain.id) },
                )
            }
        }
    }
}

@StringRes
internal fun MovementFamily.label(): Int = when (this) {
    MovementFamily.PUSH -> R.string.weekly_review_push
    MovementFamily.PULL -> R.string.weekly_review_pull
    MovementFamily.LEGS -> R.string.weekly_review_legs
    MovementFamily.CORE -> R.string.weekly_review_core
    MovementFamily.CONDITIONING -> R.string.weekly_review_conditioning
    MovementFamily.MOBILITY -> R.string.weekly_review_mobility
    MovementFamily.BALANCE -> R.string.weekly_review_balance
}

// Twice the reference, so the mark sits halfway until a group passes 20 sets.
private const val BAR_MIN_SCALE = 2 * WeeklyReview.REFERENCE_SETS
private val BAR_HEIGHT = 6.dp
private val MARK_HEIGHT = 14.dp
