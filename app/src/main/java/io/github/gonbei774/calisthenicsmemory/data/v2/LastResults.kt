package io.github.gonbei774.calisthenicsmemory.data.v2

/** The counts of [sets] as one line: "5, 4", or "5/4" per set for a one-sided exercise. */
fun resultsText(sets: List<HistorySet>): String =
    sets.joinToString(", ") { set -> set.valueLeft?.let { "${set.valueRight}/$it" } ?: "${set.valueRight}" }

/** For each exercise in [history], the counts of the last workout that had it. */
fun lastResults(history: List<HistorySet>): Map<Long, String> =
    history.groupBy { it.exerciseId }.mapValues { (_, all) ->
        val latest = all.maxWith(compareBy({ it.date }, { it.time }))
        val last = all.filter {
            it.workoutSessionId == latest.workoutSessionId && (latest.workoutSessionId != null || (it.date == latest.date && it.time == latest.time))
        }
        resultsText(last.sortedBy { it.setNumber })
    }
