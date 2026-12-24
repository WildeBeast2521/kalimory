package io.github.gonbei774.calisthenicsmemory.ui.screens.review

import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.muscleRegions
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.BodyFigure
import io.github.gonbei774.calisthenicsmemory.ui.design.color.RecencyRamp
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import androidx.compose.ui.graphics.Color
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RowGroup
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import java.time.LocalDate
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import io.github.gonbei774.calisthenicsmemory.data.review.TrendSpan
import io.github.gonbei774.calisthenicsmemory.data.review.TrendBucket
import io.github.gonbei774.calisthenicsmemory.data.catalogue.MuscleGroup
import androidx.compose.runtime.produceState
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import io.github.gonbei774.calisthenicsmemory.data.review.MuscleRecent
import io.github.gonbei774.calisthenicsmemory.data.review.MuscleVolume
import io.github.gonbei774.calisthenicsmemory.data.review.RecentTier
import io.github.gonbei774.calisthenicsmemory.data.review.MuscleVolumeSummary
import io.github.gonbei774.calisthenicsmemory.data.review.VolumeTier
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.VolumeMap
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.muscleLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.muscles.tierColor
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.Period
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.startDate
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

/**
 * The body map: sets per muscle for a period, shaded on a front and back figure and
 * listed by muscle, from history and each exercise's catalogue step. Nothing is stored.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyMapScreen(viewModel: TrainingViewModel, onNavigateBack: () -> Unit) {
    val history by viewModel.history.collectAsState()
    val intervalHistory by viewModel.intervalHistory.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val today = rememberToday()
    val firstDay = firstDayOfWeek()
    var periodName by rememberSaveable { mutableStateOf(Period.OneWeek.name) }
    var viewName by rememberSaveable { mutableStateOf(BodyMapView.SETS.name) }
    val period = Period.valueOf(periodName)
    val start = period.startDate(today, firstDay)
    val summary = remember(start, today, history, intervalHistory, exercises) {
        MuscleVolume.build(start, today, history, intervalHistory, exercises)
    }
    val recent = remember(today, history, exercises) { MuscleVolume.recent(today, history, exercises) }

    // Over time: computed in one pass off the main thread, only while that view is open.
    var spanName by rememberSaveable { mutableStateOf(TrendSpan.THREE_MONTHS.name) }
    var groupName by rememberSaveable { mutableStateOf("") }
    var muscleName by rememberSaveable { mutableStateOf("") }
    val span = TrendSpan.valueOf(spanName)
    val overTime = viewName == BodyMapView.TREND.name
    val trendResult by produceState<TrendResult?>(null, span, today, firstDay, history, exercises, overTime) {
        value = if (!overTime) null else withContext(Dispatchers.Default) {
            val starts = MuscleVolume.trendStarts(span, today, firstDay, if (span == TrendSpan.ALL) MuscleVolume.earliest(history) else null)
            TrendResult(starts.first(), MuscleVolume.trend(starts, today, history, exercises))
        }
    }
    val trendSummary = remember(trendResult?.start, today, history, intervalHistory, exercises) {
        trendResult?.let { MuscleVolume.build(it.start, today, history, intervalHistory, exercises) }
    }
    val trend = TrendUi(
        span = span, onSpan = { spanName = it.name },
        buckets = trendResult?.buckets,
        group = groupName.takeIf { it.isNotEmpty() }?.let(MuscleGroup::valueOf), onGroup = { groupName = it.name; muscleName = "" },
        muscle = muscleName.takeIf { it.isNotEmpty() }?.let(Muscle::valueOf), onMuscle = { muscleName = it?.name.orEmpty() },
    )

    val topBarScroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(topBarScroll.nestedScrollConnection),
        topBar = { KalLargeTopBar(title = stringResource(R.string.body_map_title), onBack = onNavigateBack, scrollBehavior = topBarScroll) },
    ) { padding ->
        BodyMapContent(
            summary = summary,
            weeks = period.days / 7.0,
            period = period,
            onPeriod = { periodName = it.name },
            view = BodyMapView.valueOf(viewName),
            onView = { viewName = it.name },
            recent = recent,
            trend = trend,
            trendSummary = trendSummary,
            modifier = Modifier.padding(padding),
        )
    }
}

/** What the body map shows: sets per muscle, or the trainable muscles that got none. */
internal enum class BodyMapView(@StringRes val label: Int) {
    SETS(R.string.body_map_view_sets),
    RECENT(R.string.body_map_view_recent),
    NOT_WORKED(R.string.body_map_view_untrained),
    TREND(R.string.body_map_view_trend),
}

/** The weekly or monthly buckets of the over-time view and the day the first one starts. */
internal class TrendResult(val start: LocalDate, val buckets: List<TrendBucket>)

/** The body map without state: shown by the screen and by its tests. */
@Composable
internal fun BodyMapContent(
    summary: MuscleVolumeSummary,
    /** The period's length in weeks; shades compare sets a week. */
    weeks: Double,
    period: Period,
    onPeriod: (Period) -> Unit,
    modifier: Modifier = Modifier,
    view: BodyMapView = BodyMapView.SETS,
    onView: (BodyMapView) -> Unit = {},
    /** Muscles worked in the last days, for the Recent view; it has no period. */
    recent: List<MuscleRecent> = emptyList(),
    /** The over-time view's state; without it that view shows nothing. */
    trend: TrendUi? = null,
    /** What is not on the muscles over the over-time span, for the rows under its chart. */
    trendSummary: MuscleVolumeSummary? = null,
) {
    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                ViewChips(view, onView)
                when {
                    view == BodyMapView.TREND -> trend?.let { TrendSpanChips(it.span, it.onSpan) }
                    view != BodyMapView.RECENT -> PeriodChips(period, onPeriod)
                }
            }
            if (view == BodyMapView.TREND) {
                if (trend != null) TrendBody(trend, trendSummary ?: summary)
                return@Column
            }
            if (view == BodyMapView.RECENT) {
                Recent(recent)
                return@Column
            }
            if (summary.isEmpty) {
                Text(stringResource(R.string.body_map_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Column
            }
            val tiers = remember(summary, weeks) { MuscleVolume.tiers(summary, weeks) }
            val notWorked = remember(summary) { MuscleVolume.notWorked(summary) }
            // Decorative: the list below says the same in words.
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                VolumeMap(
                    tiers,
                    Modifier.widthIn(max = 320.dp).fillMaxWidth(0.85f).clearAndSetSemantics {},
                    notWorked = if (view == BodyMapView.NOT_WORKED) notWorked.toSet() else emptySet(),
                )
            }
            if (view == BodyMapView.NOT_WORKED) {
                NotWorked(notWorked)
                return@Column
            }
            Legend()
            if (summary.muscles.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    SectionHeading(stringResource(R.string.body_map_by_muscle))
                    RowGroup {
                        summary.muscles.forEach { sets ->
                            ReviewRow(
                                name = muscleLabel(sets.muscle),
                                value = pluralStringResource(R.plurals.set_count, sets.direct, sets.direct),
                                detail = sets.helping.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.body_map_helping, it, it) },
                                leading = { Swatch(tierColor(tiers[sets.muscle] ?: VolumeTier.NONE)) },
                            )
                        }
                    }
                }
            }
            NotOnMap(summary)
        }
    }
}

@Composable
private fun ViewChips(selected: BodyMapView, onView: (BodyMapView) -> Unit) {
    KalConnectedChoice(
        options = BodyMapView.entries,
        selected = selected,
        onSelect = { it?.let(onView) },
        label = { stringResource(it.label) },
    )
}

/**
 * Muscles worked in the last days: the figure shades each by the days since,
 * the lists say which are recovering and which were worked recently. Facts only: it never says to rest, wait or train.
 */
@Composable
private fun Recent(recent: List<MuscleRecent>) {
    if (recent.isEmpty()) {
        Text(stringResource(R.string.body_map_recent_empty), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    // A region two muscles share takes the fresher one.
    val regions = remember(recent) {
        recent.flatMap { m -> muscleRegions(m.muscle).map { it to m.daysAgo } }.groupBy({ it.first }, { it.second }).mapValues { it.value.min() }
    }
    fun shade(daysAgo: Int) = RecencyRamp[daysAgo.coerceIn(RecencyRamp.indices)]
    val untrained = tierColor(VolumeTier.NONE)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        // Decorative: the lists below say the same in words.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            BodyFigure({ region -> regions[region]?.let(::shade) ?: untrained }, Modifier.widthIn(max = 320.dp).fillMaxWidth(0.85f).clearAndSetSemantics {})
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            listOf(R.string.body_map_day_today, R.string.body_map_day_yesterday, R.string.body_map_day_two_days_ago).forEachIndexed { daysAgo, label ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.padding(end = Spacing.m)) { Swatch(shade(daysAgo)) }
                    Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Text(stringResource(R.string.body_map_recent_legend), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        listOf(RecentTier.RECOVERING to R.string.body_map_recovering, RecentTier.WORKED to R.string.body_map_worked_recently).forEach { (tier, heading) ->
            val muscles = recent.filter { it.tier == tier }
            if (muscles.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    SectionHeading(stringResource(heading))
                    RowGroup {
                        muscles.forEach { muscle ->
                            ReviewRow(
                                name = muscleLabel(muscle.muscle),
                                value = stringResource(
                                    when (muscle.daysAgo) {
                                        0 -> R.string.body_map_day_today
                                        1 -> R.string.body_map_day_yesterday
                                        else -> R.string.body_map_day_two_days_ago
                                    }
                                ),
                                detail = null,
                                leading = { Swatch(shade(muscle.daysAgo)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Trainable muscles with no set in the period, hatched on the figure and listed by name. */
@Composable
private fun NotWorked(muscles: List<Muscle>) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionHeading(stringResource(R.string.body_map_untrained_heading))
        if (muscles.isEmpty()) {
            Text(stringResource(R.string.body_map_untrained_none), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            RowGroup { muscles.forEach { ReviewRow(name = muscleLabel(it), value = "", detail = null) } }
        }
    }
}

@Composable
private fun PeriodChips(selected: Period, onPeriod: (Period) -> Unit) {
    // The body map looks at recent weeks; a year is for the graph.
    KalConnectedChoice(
        options = Period.entries.filter { it != Period.OneYear },
        selected = selected,
        onSelect = { it?.let(onPeriod) },
        label = { stringResource(it.displayNameResId) },
    )
}

/** What the three shades mean, and how a set is counted. */
@Composable
private fun Legend() {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        listOf(
            VolumeTier.LOW to R.string.body_map_tier_low,
            VolumeTier.MID to R.string.body_map_tier_mid,
            VolumeTier.HIGH to R.string.body_map_tier_high,
        ).forEach { (tier, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.padding(end = Spacing.m)) { Swatch(tierColor(tier)) }
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        Text(stringResource(R.string.body_map_counting), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A shade's colour as a small disc, outlined so the lightest one still shows on any background. */
@Composable
private fun Swatch(color: Color) {
    Box(
        Modifier
            .size(16.dp)
            .clearAndSetSemantics {}
            .background(color, CircleShape)
            .border(1.dp, LocalKalColors.current.border, CircleShape)
    )
}

/** Sets that are not on the figure, listed so none goes missing. */
@Composable
internal fun NotOnMap(summary: MuscleVolumeSummary) {
    if (summary.mobilitySets + summary.otherSets + summary.intervalSets == 0) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionHeading(stringResource(R.string.body_map_not_on_map))
        RowGroup {
            if (summary.mobilitySets > 0) {
                ReviewRow(
                    stringResource(R.string.weekly_review_mobility),
                    pluralStringResource(R.plurals.set_count, summary.mobilitySets, summary.mobilitySets),
                    stringResource(R.string.body_map_mobility_detail),
                )
            }
            if (summary.otherSets > 0) {
                ReviewRow(
                    stringResource(R.string.weekly_review_other),
                    pluralStringResource(R.plurals.set_count, summary.otherSets, summary.otherSets),
                    stringResource(R.string.body_map_other_detail),
                )
            }
            if (summary.intervalSets > 0) {
                ReviewRow(
                    stringResource(R.string.weekly_review_intervals),
                    pluralStringResource(R.plurals.set_count, summary.intervalSets, summary.intervalSets),
                    stringResource(R.string.weekly_review_intervals_detail),
                )
            }
        }
    }
}
