package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.util.kgRoundedText
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Chart
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartBar
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartHeight
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartInk
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartLabel
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ChartSlot
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

/** One week's volume, and the week the same number of weeks earlier. */
data class VolumeWeek(val start: LocalDate, val right: Float, val left: Float?, val previous: Float?)

/**
 * Every week from the one holding [from] to the one holding [to]. With [compare], each also carries the
 * total of the week one whole span earlier.
 */
fun volumeWeeks(data: List<VolumeDataPoint>, firstDay: DayOfWeek, from: LocalDate, to: LocalDate, compare: Boolean): List<VolumeWeek> {
    fun weekOf(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(firstDay))
    val byWeek = data.groupBy { weekOf(LocalDate.parse(it.date)) }
    val weeks = generateSequence(weekOf(from)) { it.plusWeeks(1) }.takeWhile { it <= to }.toList()
    return weeks.map { start ->
        val days = byWeek[start].orEmpty()
        val before = byWeek[start.minusWeeks(weeks.size.toLong())].orEmpty()
        VolumeWeek(
            start = start,
            right = days.sumOf { it.volumeRight.toDouble() }.toFloat(),
            left = if (days.any { it.volumeLeft != null }) days.sumOf { (it.volumeLeft ?: 0f).toDouble() }.toFloat() else null,
            previous = if (compare) before.sumOf { (it.volumeRight + (it.volumeLeft ?: 0f)).toDouble() }.toFloat() else null,
        )
    }
}

/** The most volume in one whole week before the one holding [from]; 0 when there is none. */
internal fun bestWeekBefore(data: List<VolumeDataPoint>, firstDay: DayOfWeek, from: LocalDate): Float {
    val start = from.with(TemporalAdjusters.previousOrSame(firstDay))
    val first = data.minOfOrNull { it.date }?.let(LocalDate::parse)?.takeIf { it < start } ?: return 0f
    return volumeWeeks(data, firstDay, first, start.minusDays(1), compare = false).maxOf { it.right }
}

/** Weekly volume as bars: ember for the chosen period, hatched for the one before (docs/ux.md). */
@Composable
internal fun VolumeBars(weeks: List<VolumeWeek>, bestBefore: Float = 0f) {
    val cs = MaterialTheme.colorScheme
    val numberLocale = LocalConfiguration.current.locales[0]
    val rightShort = stringResource(R.string.right_short)
    val leftShort = stringResource(R.string.left_short)
    val kg = stringResource(R.string.unit_kg)
    val tonnes = stringResource(R.string.unit_tonnes)
    val summary = stringResource(R.string.chart_title_volume) + ": " +
        weeks.filter { it.right > 0f }.joinToString("; ") { "${formatDate(it.start, numberLocale)} ${it.right.roundToInt()} $kg" }
    val compare = weeks.any { (it.previous ?: 0f) > 0f }
    val labels = calculateVolumeYAxisLabels(0f, maxOf(weeks.maxOfOrNull { maxOf(it.right, it.left ?: 0f, it.previous ?: 0f) } ?: 0f, 1f))
    val top = labels.last()
    var best = bestBefore
    val slots = weeks.map { week ->
        val isBest = best > 0f && week.right > best
        best = maxOf(best, week.right)
        val value = week.left?.let { "$rightShort ${week.right.roundToInt()} / $leftShort ${it.roundToInt()}" } ?: "${week.right.roundToInt()}"
        ChartSlot(
            bars = listOfNotNull(
                week.previous?.takeIf { compare }?.let { ChartBar(it / top, cs.outline, ChartInk.Hatched) },
                ChartBar(week.right / top, cs.primary, best = isBest),
                week.left?.let { ChartBar(it / top, cs.primary, ChartInk.Outlined) },
            ),
            label = "$value · ${axisDate(week.start)}".takeIf { week.right > 0f },
        )
    }
    Chart(
        Modifier.fillMaxWidth().height(ChartHeight).clearAndSetSemantics { contentDescription = summary },
        slots = slots,
        xLabels = weeks.mapIndexed { i, week -> ChartLabel((i + 0.5f) / weeks.size, axisDate(week.start)) },
        yLabels = labels.map { ChartLabel(it / top, if (it >= 1000) "${kgRoundedText(it / 1000f, numberLocale)} $tonnes" else "${kgRoundedText(it, numberLocale)} $kg") },
    )
}
