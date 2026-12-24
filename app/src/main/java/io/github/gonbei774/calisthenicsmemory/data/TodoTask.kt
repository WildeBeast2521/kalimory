package io.github.gonbei774.calisthenicsmemory.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "todo_tasks")
data class TodoTask(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String = TYPE_EXERCISE,
    val referenceId: Long,
    val sortOrder: Int,
    val repeatDays: String = "",
    val lastCompletedDate: String? = null,
    /** An optional name; an entry that holds several items shows it as its title. */
    val name: String? = null,
    /** A repeat of [cycleLength] days instead of the week: [repeatDays] then holds days of the cycle, counted from [cycleStart]. */
    val cycleLength: Int? = null,
    /** The ISO date that is day 1 of the cycle; set together with [cycleLength]. */
    val cycleStart: String? = null,
) {
    companion object {
        const val TYPE_EXERCISE = "EXERCISE"
        const val TYPE_GROUP = "GROUP"
        const val TYPE_PROGRAM = "PROGRAM"
        const val TYPE_INTERVAL = "INTERVAL"

        const val MIN_CYCLE_LENGTH = 2
        const val MAX_CYCLE_LENGTH = 14

        // Day numbers 1 (Monday) to 7 (Sunday), or 1..[max] for a cycle. Malformed tokens, which older
        // imports could store, are skipped rather than thrown on; the stored value is left unchanged.
        fun parseRepeatDays(value: String, max: Int = 7): List<Int> =
            if (value.isEmpty()) emptyList()
            else value.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..max }.distinct()

        // True for the format the app writes: empty, or distinct day numbers 1..[max] separated by commas.
        fun isValidRepeatDays(value: String, max: Int = 7): Boolean {
            if (value.isEmpty()) return true
            val days = value.split(",").map { it.trim().toIntOrNull() }
            return days.all { it != null && it in 1..max } && days.distinct().size == days.size
        }

        /** A cycle is valid when its length is in range, its start is a date, and either both or neither are set. */
        fun isValidCycle(length: Int?, start: String?): Boolean = when {
            length == null && start == null -> true
            length == null || start == null -> false
            else -> length in MIN_CYCLE_LENGTH..MAX_CYCLE_LENGTH && runCatching { LocalDate.parse(start) }.isSuccess
        }
    }

    /** True when the entry counts days of a cycle rather than weekdays. */
    fun isCycle(): Boolean = cycleLength != null && cycleStart != null && isValidCycle(cycleLength, cycleStart)

    fun isRepeating(): Boolean = repeatDays.isNotEmpty()

    fun getRepeatDayNumbers(): List<Int> = parseRepeatDays(repeatDays, if (isCycle()) cycleLength!! else 7)

    /** The day of the cycle [date] falls on (1..length), or null for a weekly entry. Epoch days, so time zones and DST do not shift it. */
    fun cycleDayOn(date: LocalDate): Int? =
        if (isCycle()) Math.floorMod(date.toEpochDay() - LocalDate.parse(cycleStart).toEpochDay(), cycleLength!!.toLong()).toInt() + 1 else null

    /** Whether a repeating entry is planned on [date]: its weekday, or its day of the cycle. */
    fun repeatsOn(date: LocalDate): Boolean =
        isRepeating() && (cycleDayOn(date) ?: date.dayOfWeek.value) in getRepeatDayNumbers()

    /** The repeat as one value, for the screens and the DAO. */
    val repeat: TodoRepeat get() = TodoRepeat(repeatDays, cycleLength, cycleStart)

    /** One-off tasks are always due; a repeating task is due on its days until it is completed that day. */
    fun isDueOn(date: LocalDate): Boolean =
        !isRepeating() || (repeatsOn(date) && lastCompletedDate != date.toString())

    /** Whether the referenced item exists, or null when [type] is not a known task type. */
    fun hasTarget(
        exerciseIds: Set<Long>,
        groupIds: Set<Long>,
        programIds: Set<Long>,
        intervalProgramIds: Set<Long>,
    ): Boolean? = when (type) {
        TYPE_EXERCISE -> referenceId in exerciseIds
        TYPE_GROUP -> referenceId in groupIds
        TYPE_PROGRAM -> referenceId in programIds
        TYPE_INTERVAL -> referenceId in intervalProgramIds
        else -> null
    }
}

/** How a To Do repeats: [days] are weekdays 1..7, or days of a cycle of [cycleLength] starting on [cycleStart]. Empty [days] is a one-off. */
data class TodoRepeat(val days: String = "", val cycleLength: Int? = null, val cycleStart: String? = null)

/** Whether a due item can be started: a program with no exercises cannot, so Today and the widget leave it out. */
fun canStart(type: String, referenceId: Long, exerciseCount: (Long) -> Int): Boolean =
    type != TodoTask.TYPE_PROGRAM || exerciseCount(referenceId) > 0
