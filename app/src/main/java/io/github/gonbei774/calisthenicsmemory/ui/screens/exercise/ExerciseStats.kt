package io.github.gonbei774.calisthenicsmemory.ui.screens.exercise

import io.github.gonbei774.calisthenicsmemory.data.progression.BestEntry
import io.github.gonbei774.calisthenicsmemory.data.progression.PersonalBestHistory
import io.github.gonbei774.calisthenicsmemory.data.v2.leftAssistanceG
import io.github.gonbei774.calisthenicsmemory.data.v2.leftWeightG
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork

/** One workout of one exercise: its sets in order, a one-sided set as its weaker side (what a step standard counts). */
data class ExerciseDay(val date: String, val values: List<Int>)

/** What the Exercise page shows, from the stored sets only: nothing is guessed or filled in. */
data class ExerciseStats(
    /** The highest value of any set that counts as work, or null with none. */
    val best: Int?,
    val totalSets: Int,
    /** Workouts with sets, newest first. */
    val days: List<ExerciseDay>,
    /** Every personal best, newest first. */
    val bests: List<BestEntry> = emptyList(),
    /** The load [best] was done with, when the exercise was never done without one. */
    val bestWeightG: Int? = null,
    val bestAssistanceG: Int? = null,
) {
    companion object {
        fun of(sets: List<HistorySet>): ExerciseStats {
            val work = sets.filter { it.countsAsWork }
            // A saved workout is one row; older records have no workout, so those logged at the same time are.
            val days = work.groupBy { Triple(it.date, it.workoutSessionId, if (it.workoutSessionId == null) it.time else "") }
                .values.map { sets -> sets.sortedWith(compareBy({ it.time }, { it.setNumber })) }
                .sortedWith(compareByDescending<List<HistorySet>> { it.first().date }.thenByDescending { it.first().time })
                .map { sets -> ExerciseDay(sets.first().date, sets.map { minOf(it.valueRight, it.valueLeft ?: it.valueRight) }) }
            val bests = PersonalBestHistory.of(sets)
            // Never done plain: the highest set of any kind, the heaviest (or least assisted) of equals, with its load.
            fun value(set: HistorySet) = maxOf(set.valueRight, set.valueLeft ?: 0)
            fun leftWon(set: HistorySet) = (set.valueLeft ?: 0) > set.valueRight
            fun weight(set: HistorySet) = if (leftWon(set)) set.leftWeightG else set.weightG
            fun assistance(set: HistorySet) = if (leftWon(set)) set.leftAssistanceG else set.assistanceG
            val loaded = if (bests.isNotEmpty()) null else work.maxWithOrNull(compareBy({ value(it) }, { (weight(it) ?: 0) - (assistance(it) ?: 0) }))
            return ExerciseStats(
                // The same rule as the list of bests; only an exercise never done plain falls back to any set.
                best = bests.lastOrNull()?.value ?: loaded?.let(::value),
                bestWeightG = loaded?.let(::weight),
                bestAssistanceG = loaded?.let(::assistance),
                totalSets = work.size,
                days = days,
                bests = bests.reversed(),
            )
        }
    }
}
