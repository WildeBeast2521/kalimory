package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.util.kgRoundedText
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.util.rememberToday
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import java.util.Locale
import androidx.compose.ui.platform.LocalConfiguration
import kotlin.math.abs
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Chart
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartCard
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartHeight
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartInk
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartKey
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartLine
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartMark
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartPath
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartPoint
import io.github.gonbei774.calisthenicsmemory.ui.components.common.SectionHeading
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalStatTile
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** What a screen reader says for a chart: its date range, the latest value and the highest (empty for no data). */
@Composable
private fun chartSummary(dates: List<String>, values: List<Float>): String {
    if (dates.isEmpty() || values.isEmpty()) return ""
    val locale = LocalConfiguration.current.locales[0]
    return stringResource(R.string.chart_summary, formatStoredDate(dates.first(), locale), formatStoredDate(dates.last(), locale), values.last().roundToInt(), values.max().roundToInt())
}

/** Under the volume chart: that days before the first body weight are not counted, or that there is no body weight yet. */
@Composable
internal fun BodyWeightNote(missingDays: Int, hasEntries: Boolean, onOpenBodyWeight: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    when {
        !hasEntries -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.body_weight_none_yet), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            KalOutlinedButton(stringResource(R.string.body_weight_add), onOpenBodyWeight)
        }
        missingDays > 0 -> Text(stringResource(R.string.body_weight_not_counted, missingDays), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
    }
}

/** The days a chart runs over, first to last, and where each sits between its two ends. */
private class DayAxis(private val start: LocalDate, end: LocalDate, period: Period?) {
    private val days = ChronoUnit.DAYS.between(start, end).coerceAtLeast(1).toFloat()
    val labels = calculateXAxisDisplayDates(start, end, period).map { ChartLabel(at(it), axisDate(it)) }

    fun at(date: LocalDate): Float = (ChronoUnit.DAYS.between(start, date) / days).coerceIn(0f, 1f)

    /** Null for a date that cannot be read; its point is left out. */
    fun at(date: String): Float? = runCatching { LocalDate.parse(date) }.getOrNull()?.let { at(it) }
}

/** What a chart card says when the exercise has nothing for it yet. */
@Composable
private fun NoChartData(hint: String) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = Spacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Text(stringResource(R.string.no_data), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * One value a day for an exercise, as the shared [Chart] draws it (docs/ux.md): an ember step line
 * from zero, a dashed one for the left side, and the distance on its own scale at the end edge.
 */
@Composable
internal fun DayChart(
    title: String,
    data: List<GraphDataPoint>,
    period: Period?,
    /** The scale from 0 up to its top, for the highest value it has to hold. */
    scale: (Float) -> List<Float>,
    /** How a value is written where it is read; [axisFormat] is how it is written on the scale. */
    format: (Float) -> String,
    emptyHint: String,
    axisFormat: (Float) -> String = format,
    /** Names the scale once, for one whose numbers carry no unit. */
    unit: String? = null,
    /** The highest value of all time, so the scale stays put whatever the period. */
    allTimeMax: Float = 0f,
    /** The same values over all time, so a day is only marked as a best when it beats the days before the period too. */
    all: List<GraphDataPoint> = data,
    /** False where less is better, so no day is marked as a best. */
    marksBests: Boolean = true,
    /** Dates of all records, to share the main chart's days. */
    allRecordsDateRange: Pair<LocalDate, LocalDate>? = null,
    isDistanceInverted: Boolean = false,
    allTimeDistanceRange: Pair<Float, Float>? = null,
) {
    val cs = MaterialTheme.colorScheme
    val firstDay = firstDayOfWeek()
    val today = rememberToday()
    val rightShort = stringResource(R.string.right_short)
    val leftShort = stringResource(R.string.left_short)
    val cm = stringResource(R.string.unit_cm)
    val oneSided = data.any { it.valueLeft != null }
    val distances = data.mapNotNull { it.distanceCm }
    val keys = buildList {
        if (distances.isNotEmpty()) {
            add(ChartKey(stringResource(R.string.legend_reps), cs.primary))
            add(ChartKey(stringResource(if (isDistanceInverted) R.string.legend_distance_inverted else R.string.legend_distance), cs.secondary, ChartInk.Outlined))
        }
        if (oneSided) {
            add(ChartKey(rightShort, cs.primary))
            add(ChartKey(leftShort, cs.primary, ChartInk.Dashed))
        }
    }
    val summary = chartSummary(data.map { it.date }, data.map { it.value ?: it.valueLeft ?: 0f })

    ChartCard(title, latestText(data.maxByOrNull { it.date }?.let { format(it.value ?: it.valueLeft ?: 0f) to it.date }), keys) {
        if (data.isEmpty()) { NoChartData(emptyHint); return@ChartCard }

        val dates = data.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
        val axis = remember(dates, period, today, firstDay, allRecordsDateRange) {
            DayAxis(period?.startDate(today, firstDay) ?: allRecordsDateRange?.first ?: dates.minOrNull() ?: today.minusDays(30), today, period)
        }
        val labels = scale(maxOf(allTimeMax, data.maxOf { maxOf(it.value ?: 0f, it.valueLeft ?: 0f) }))
        val top = labels.last().coerceAtLeast(1f)

        var best = bestBefore(data, all)
        val main = data.mapNotNull { point ->
            // A day with only the left side done has no point on the right side's line.
            val done = point.value ?: return@mapNotNull null
            val isBest = marksBests && best?.let { done > it } == true
            best = maxOf(best ?: done, done)
            val at = axis.at(point.date) ?: return@mapNotNull null
            val value = point.valueLeft?.let { "$rightShort ${format(done)} / $leftShort ${format(it)}" } ?: format(done)
            ChartPoint(at, done / top, "$value · ${axisDate(LocalDate.parse(point.date))}", if (isBest) ChartMark.Best else ChartMark.Dot)
        }
        val left = data.mapNotNull { point -> axis.at(point.date)?.let { at -> point.valueLeft?.let { ChartPoint(at, it / top) } } }

        // The distance scale covers all time with a 7 % margin, so it stays put too.
        val nearest = allTimeDistanceRange?.first ?: 0f
        val furthest = allTimeDistanceRange?.second ?: distances.maxOrNull() ?: 0f
        val margin = (furthest - nearest) * 0.07f
        val distanceStart = (nearest - margin).coerceAtLeast(0f)
        val distanceEnd = furthest + margin
        // Further from the wall is harder, so more is higher; inverted, more is lower.
        fun distanceAt(value: Float): Float =
            ((value - distanceStart) / (distanceEnd - distanceStart).coerceAtLeast(1f)).let { if (isDistanceInverted) 1f - it else it }
        val distance = data.mapNotNull { point ->
            axis.at(point.date)?.let { at -> point.distanceCm?.let { ChartPoint(at, distanceAt(it), mark = ChartMark.Hollow) } }
        }

        Chart(
            Modifier.fillMaxWidth().height(ChartHeight).clearAndSetSemantics { contentDescription = summary },
            lines = listOf(
                ChartLine(distance, cs.secondary, ChartPath.Straight),
                ChartLine(left, cs.primary, ink = ChartInk.Dashed),
                ChartLine(main, cs.primary),
            ),
            xLabels = axis.labels,
            yLabels = labels.map { ChartLabel(it / top, axisFormat(it)) },
            endLabels = if (distances.isEmpty()) emptyList() else calculateDistanceYAxisLabels(distanceStart, distanceEnd)
                .map { ChartLabel(distanceAt(it), "${it.toInt()} $cm") }.filter { it.at in 0f..1f },
            unit = unit,
        )
    }
}

/** The highest value in [all] from before the first day of [shown]; null when there is none. */
internal fun bestBefore(shown: List<GraphDataPoint>, all: List<GraphDataPoint>): Float? {
    val from = shown.minOfOrNull { it.date } ?: return null
    return all.filter { it.date < from }.mapNotNull { it.value }.maxOrNull()
}

/** "Latest: 12 reps, 28 Sep", the newest value above its chart (docs/ux.md). */
@Composable
private fun latestText(latest: Pair<String, String>?): String? = latest?.let { (value, date) ->
    stringResource(R.string.chart_latest, value, runCatching { axisDate(LocalDate.parse(date)) }.getOrDefault(date))
}

@Composable
fun VolumeChart(
    data: List<VolumeDataPoint>,
    period: Period?,
    all: List<VolumeDataPoint>
) {
    val cs = MaterialTheme.colorScheme
    val kg = stringResource(R.string.unit_kg)
    val keys = if (data.isEmpty()) emptyList() else buildList {
        if (data.any { it.volumeLeft != null }) {
            add(ChartKey(stringResource(R.string.right_short), cs.primary))
            add(ChartKey(stringResource(R.string.left_short), cs.primary, ChartInk.Outlined))
        } else {
            add(ChartKey(stringResource(R.string.legend_volume), cs.primary))
        }
        if (period != null) add(ChartKey(stringResource(R.string.chart_previous_period), cs.outline, ChartInk.Hatched))
    }
    ChartCard(stringResource(R.string.chart_title_volume), latestText(data.maxByOrNull { it.date }?.let { "${(it.volumeRight.takeIf { right -> right > 0 || it.volumeLeft == null } ?: it.volumeLeft ?: 0f).roundToInt()} $kg" to it.date }), keys) {
        if (data.isEmpty()) { NoChartData(stringResource(R.string.record_weight_for_graph)); return@ChartCard }
        val firstDay = firstDayOfWeek()
        val today = rememberToday()
        val from = period?.startDate(today, firstDay) ?: LocalDate.parse(data.minOf { it.date })
        VolumeBars(
            remember(all, from, today, firstDay) { volumeWeeks(all, firstDay, from, today, compare = period != null) },
            bestBefore = remember(all, from, firstDay) { bestWeekBefore(all, firstDay, from) },
        )
    }
}

// Assistance y labels, from 0 kg.
fun calculateAssistanceYAxisLabels(min: Float, max: Float): List<Float> {
    val range = max - min
    val interval = when {
        range < 5 -> 1f
        range < 10 -> 2f
        range < 25 -> 5f
        range < 50 -> 10f
        else -> 25f
    }

    val adjustedMax = ((max / interval).toInt() + 1) * interval

    // Evenly spaced from 0.
    return (0..4).map { i ->
        adjustedMax * i / 4f
    }
}

// Max weight y labels, from 0 kg like the others.
fun calculateWeightYAxisLabels(min: Float, max: Float): List<Float> {
    val interval = when {
        max < 5 -> 1f
        max < 10 -> 2f
        max < 25 -> 5f
        max < 50 -> 10f
        else -> 25f
    }

    val adjustedMax = ((max / interval).toInt() + 1) * interval

    // Evenly spaced from 0.
    return (0..5).map { i ->
        adjustedMax * i / 5f
    }
}

/**
 * The graph's top: [max] raised to the next label step, so the highest point sits on or under a
 * labelled line instead of above the last label (a 16 s hold drew above "15").
 */
fun yAxisTop(max: Float): Float {
    if (max <= 0f) return max
    val step = generateSequence(1) { if (it.toString().first() == '2') it / 2 * 5 else it * 2 }
        .first { max / it <= 6f }
    return kotlin.math.ceil(max / step) * step
}

fun calculateYAxisLabels(min: Float, max: Float): List<Float> {
    // Whole-number steps from a 1-2-5 ladder, so no label repeats once shown as reps or seconds,
    // and every label stays inside the plotted range (0..max).
    val top = max - min
    val step = generateSequence(1) { if (it.toString().first() == '2') it / 2 * 5 else it * 2 }
        .first { top / it <= 6f }
    return generateSequence(0f) { it + step }.takeWhile { it <= top }.toList()
}

// Distance y labels (about 6; the bottom one is skipped to stay clear of the x axis).
fun calculateDistanceYAxisLabels(min: Float, max: Float): List<Float> {
    val range = max - min
    val interval = when {
        range < 5 -> 1f
        range < 10 -> 2f
        range < 25 -> 5f
        range < 50 -> 10f
        else -> 25f
    }

    val adjustedMin = (min / interval).toInt() * interval
    val adjustedMax = ((max / interval).toInt() + 1) * interval

    // Six labels, skipping the bottom one (index 0).
    return (1..5).map { i ->
        adjustedMin + (adjustedMax - adjustedMin) * i / 5f
    }
}

fun calculateVolumeYAxisLabels(min: Float, max: Float): List<Float> {
    val range = max - min
    val interval = when {
        range < 50 -> 10f
        range < 100 -> 20f
        range < 250 -> 50f
        range < 500 -> 100f
        range < 1000 -> 200f
        else -> 500f
    }

    val adjustedMax = ((max / interval).toInt() + 1) * interval

    return (0..5).map { i ->
        (adjustedMax * i / 5).toFloat()
    }
}

fun calculateXAxisDisplayDates(startDate: LocalDate, endDate: LocalDate, period: Period?): List<LocalDate> {
    val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1

    return when {
        totalDays <= 7 -> {
            (0 until totalDays).map { startDate.plusDays(it.toLong()) }
        }
        totalDays <= 15 -> {
            listOf(
                startDate,
                startDate.plusDays(totalDays / 3L),
                startDate.plusDays(totalDays * 2L / 3),
                endDate
            )
        }
        totalDays <= 30 -> {
            listOf(
                startDate,
                startDate.plusDays(totalDays / 4L),
                startDate.plusDays(totalDays / 2L),
                startDate.plusDays(totalDays * 3L / 4),
                endDate
            )
        }
        else -> {
            listOf(
                startDate,
                startDate.plusDays(totalDays / 3L),
                startDate.plusDays(totalDays * 2L / 3),
                endDate
            )
        }
    }
}

/** The numbers of the chosen period in the shared tiles, two a row; one-sided values stand side by side. */
@Composable
fun StatisticsSummary(
    statistics: Statistics,
    exercise: Exercise
) {
    val kg = stringResource(R.string.unit_kg)
    // The app's language: numbers use its decimal mark, and the text updates if it changes.
    val numberLocale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        SectionHeading(stringResource(R.string.statistics_summary))
        if (statistics.totalSets == 0) {
            Text(stringResource(R.string.no_data), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Column
        }
        val unit = unitSuffix(stringResource(if (exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds))
        val right = stringResource(R.string.right_short)
        val left = stringResource(R.string.left_short)
        fun kilograms(label: String, value: Float) = "${kgRoundedText(value, numberLocale)} $kg".let { Stat(label, it, it) }
        // The unit is spoken, not shown: half a phone cannot hold "12 repetitions" in every language.
        fun counted(label: String, value: Int) = Stat(label, "$value", "$value$unit")

        val totalSets = Stat(stringResource(R.string.total_sets), "${statistics.totalSets}", "${statistics.totalSets}")
        val change = statistics.weeklyChange.takeIf { it != 0 }?.let {
            Stat(stringResource(R.string.weekly_change), String.format(numberLocale, "%+d", it), pluralStringResource(R.plurals.change_format, abs(it), it))
        }
        StatTileRows(listOfNotNull(totalSets, change))

        // One-sided values stand side by side, each with its side in the label.
        val average = stringResource(R.string.average)
        val best = stringResource(R.string.best_record)
        val averageLeft = statistics.averageLeft
        if (averageLeft == null) {
            StatTileRows(listOfNotNull(statistics.average?.let { counted(average, it.roundToInt()) }, statistics.max?.let { counted(best, it) }))
        } else {
            StatTileRows(
                listOfNotNull(
                    statistics.average?.let { counted("$average · $right", it.roundToInt()) }, counted("$average · $left", averageLeft.roundToInt()),
                    statistics.max?.let { counted("$best · $right", it) }, counted("$best · $left", statistics.maxLeft ?: 0),
                ),
            )
        }

        // Load statistics (only with weight tracking).
        if (exercise.weightTrackingEnabled || exercise.bodyWeightPercent != null) {
            val maxVolume = stringResource(R.string.max_daily_volume)
            val avgVolume = stringResource(R.string.avg_daily_volume)
            StatTileRows(
                if (averageLeft != null && statistics.maxDailyVolumeLeft != null) listOfNotNull(
                    statistics.maxDailyVolume?.let { kilograms("$maxVolume · $right", it) }, kilograms("$maxVolume · $left", statistics.maxDailyVolumeLeft),
                    statistics.avgDailyVolume?.let { kilograms("$avgVolume · $right", it) }, kilograms("$avgVolume · $left", statistics.avgDailyVolumeLeft ?: 0f),
                ) else listOfNotNull(
                    statistics.maxDailyVolume?.let { kilograms(maxVolume, it) },
                    statistics.avgDailyVolume?.let { kilograms(avgVolume, it) },
                ),
            )
            StatTileRows(
                listOfNotNull(
                    statistics.heaviestLoadPercent?.let { percent ->
                        String.format(numberLocale, "%d%%", percent).let { Stat(stringResource(R.string.heaviest_load_per_body_weight), it, it) }
                    },
                    // Shared by both sides.
                    statistics.maxWeight?.let { kilograms(stringResource(R.string.max_weight), it) },
                    statistics.avgWeight?.let { kilograms(stringResource(R.string.avg_weight), it) },
                ),
            )
        }
    }
}

/** One tile: [spoken] is the value as a screen reader says it, with its unit. */
private class Stat(val label: String, val value: String, val spoken: String)

/** Tiles two a row; at large text one a row, since half the width cannot hold them. */
@Composable
private fun StatTileRows(stats: List<Stat>) {
    stats.chunked(if (isLargeFontScale()) 1 else 2).forEach { line ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            line.forEach { KalStatTile(it.label, it.value, "${it.label}: ${it.spoken}", Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

/**
 * The unit as it follows a number in this language: " reps" with a space in most languages,
 * "回" with none in Japanese. Taken from value_with_unit so translators control the spacing.
 */
@Composable
internal fun unitSuffix(unit: String): String = stringResource(R.string.value_with_unit, 0, unit).substringAfter('0')

/** A short axis date in the user's locale ("28 Sep", "Sep 28", "9/28" where that is the norm). */
internal fun axisDate(date: java.time.LocalDate): String {
    val locale = Locale.getDefault()
    val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMM")
    return date.format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale))
}
