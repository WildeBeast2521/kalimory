package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import java.time.LocalDate

/** What Today works out from stored data, kept out of the composable so it can be tested. */
internal object TodayModel {
    /** Work sets done in [week], counting each work interval of an interval workout as one set. [intervalSets] is (date, sets) per interval workout. */
    fun setsInWeek(history: List<HistorySet>, intervalSets: List<Pair<String, Int>>, week: List<LocalDate>): Int {
        val dates = week.map { it.toString() }.toSet()
        return history.count { it.countsAsWork && it.date in dates } + intervalSets.filter { it.first in dates }.sumOf { it.second }
    }

    /** The days of [week] on which a repeating To Do is planned. */
    fun plannedDays(week: List<LocalDate>, tasks: List<TodoTask>): Set<LocalDate> =
        week.filter { day -> tasks.any { it.isRepeating() && day.dayOfWeek.value in it.getRepeatDayNumbers() } }.toSet()

    /** Today's sets grouped by exercise, in the order each exercise was first done and each set in order. */
    fun doneOn(history: List<HistorySet>, day: LocalDate): List<Pair<Long, List<HistorySet>>> =
        history.filter { it.date == day.toString() }
            .groupBy { it.exerciseId }
            .map { (exerciseId, sets) -> exerciseId to sets.sortedWith(compareBy({ it.time }, { it.setNumber })) }
            .sortedBy { (_, sets) -> sets.first().time }
}
