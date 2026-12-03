package io.github.gonbei774.calisthenicsmemory.data.progression

import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import io.github.gonbei774.calisthenicsmemory.data.v2.isPlain

/** One set that beat every plain set before it: [value] is reps, or seconds held. */
data class BestEntry(val date: String, val setNumber: Int, val value: Int)

/**
 * Every personal best of one exercise, oldest first, from stored sets only. The rule is the
 * workout summary's: a best is the highest single-side value in one plain set (no added weight,
 * assistance or distance), warm-ups are left out, and a tie does not count, so the first set to
 * reach a value keeps it. The first plain set is where the history starts.
 */
object PersonalBestHistory {
    fun of(sets: List<HistorySet>): List<BestEntry> {
        var best = -1
        return sets.filter { it.countsAsWork && it.isPlain }
            .sortedWith(compareBy({ it.date }, { it.time }, { it.setNumber }))
            .mapNotNull { set ->
                val value = maxOf(set.valueRight, set.valueLeft ?: 0)
                if (value > best) { best = value; BestEntry(set.date, set.setNumber, value) } else null
            }
    }
}
