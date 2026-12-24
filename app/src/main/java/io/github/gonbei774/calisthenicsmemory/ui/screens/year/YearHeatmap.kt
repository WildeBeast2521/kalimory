package io.github.gonbei774.calisthenicsmemory.ui.screens.year

import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** One day of the year view: [level] is 0 for a rest day, else 1 to 4 by sets against the busiest day. */
data class HeatDay(val date: LocalDate, val sets: Int, val level: Int)

/** A month with training in it: its trained days, newest first, and their sets. */
data class MonthTotal(val month: YearMonth, val trainedDays: List<HeatDay>, val sets: Int) {
    val days: Int get() = trainedDays.size
}

data class YearHeat(
    /** Weeks oldest first, each seven days from the first day of the week; a day after today is null. */
    val weeks: List<List<HeatDay?>>,
    /** Months with sets, newest first. */
    val months: List<MonthTotal>,
    /** The week (column) holding the 1st of each month, with the month, oldest first: where the grid labels go. */
    val monthStarts: List<Pair<Int, YearMonth>>,
    val daysTrained: Int,
)

/** The last year of training from stored sets only: a day's sets are its work sets plus its work intervals. */
object YearHeatmap {
    fun of(today: LocalDate, firstDay: DayOfWeek, history: List<HistorySet>, intervalSets: List<Pair<String, Int>>): YearHeat {
        val counts = HashMap<LocalDate, Int>()
        fun add(date: String, sets: Int) {
            val day = runCatching { LocalDate.parse(date) }.getOrNull() ?: return
            counts.merge(day, sets, Int::plus)
        }
        history.filter { it.countsAsWork }.forEach { add(it.date, 1) }
        intervalSets.forEach { add(it.first, it.second) }

        val shift = (today.minusDays(364).dayOfWeek.value - firstDay.value + 7) % 7
        val start = today.minusDays(364).minusDays(shift.toLong())
        val weekCount = ((today.toEpochDay() - start.toEpochDay()) / 7 + 1).toInt()
        val busiest = (start..today).maxOfOrNull { counts[it] ?: 0 } ?: 0
        val weeks = (0 until weekCount).map { w ->
            (0 until 7).map { d ->
                val date = start.plusDays(w * 7L + d)
                if (date > today) null else {
                    val sets = counts[date] ?: 0
                    HeatDay(date, sets, if (sets == 0) 0 else ((sets * 4 + busiest - 1) / busiest).coerceIn(1, 4))
                }
            }
        }
        val trained = weeks.flatten().filterNotNull().filter { it.sets > 0 }
        val months = trained.groupBy { YearMonth.from(it.date) }
            .map { (month, days) -> MonthTotal(month, days.sortedByDescending { it.date }, days.sumOf { it.sets }) }
            .sortedByDescending { it.month }
        val monthStarts = weeks.mapIndexedNotNull { w, week ->
            week.filterNotNull().firstOrNull { it.date.dayOfMonth == 1 }?.let { w to YearMonth.from(it.date) }
        }
        return YearHeat(weeks, months, monthStarts, trained.size)
    }

    /** The set counts that shade a day at [level] (1 to 4) when the busiest day has [busiest] sets. */
    fun setsFor(level: Int, busiest: Int): IntRange = ((level - 1) * busiest / 4 + 1)..(level * busiest / 4)

    private operator fun LocalDate.rangeTo(end: LocalDate): Sequence<LocalDate> =
        generateSequence(this) { if (it < end) it.plusDays(1) else null }
}
