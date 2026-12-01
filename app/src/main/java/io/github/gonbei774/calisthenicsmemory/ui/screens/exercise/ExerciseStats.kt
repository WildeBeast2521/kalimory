package io.github.gonbei774.calisthenicsmemory.ui.screens.exercise

import io.github.gonbei774.calisthenicsmemory.data.progression.BestEntry
import io.github.gonbei774.calisthenicsmemory.data.progression.PersonalBestHistory
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork

/** One day of one exercise: its sets in order, a one-sided set as its weaker side (what a step standard counts). */
data class ExerciseDay(val date: String, val values: List<Int>)

/** What the Exercise page shows, from the stored sets only: nothing is guessed or filled in. */
data class ExerciseStats(
    /** The highest value of any set that counts as work, or null with none. */
    val best: Int?,
    val totalSets: Int,
    /** Days with sets, newest first. */
    val days: List<ExerciseDay>,
    /** Every personal best, newest first. */
    val bests: List<BestEntry> = emptyList(),
) {
    companion object {
        fun of(sets: List<HistorySet>): ExerciseStats {
            val work = sets.filter { it.countsAsWork }
            val days = work.groupBy { it.date }
                .map { (date, onDay) ->
                    ExerciseDay(date, onDay.sortedWith(compareBy({ it.time }, { it.setNumber })).map { set -> minOf(set.valueRight, set.valueLeft ?: set.valueRight) })
                }
                .sortedByDescending { it.date }
            return ExerciseStats(
                best = work.maxOfOrNull { maxOf(it.valueRight, it.valueLeft ?: 0) },
                totalSets = work.size,
                days = days,
                bests = PersonalBestHistory.of(sets).reversed(),
            )
        }
    }
}
