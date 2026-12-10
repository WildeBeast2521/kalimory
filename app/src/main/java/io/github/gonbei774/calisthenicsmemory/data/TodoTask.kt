package io.github.gonbei774.calisthenicsmemory.data

import androidx.room.Entity
import androidx.room.PrimaryKey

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
) {
    companion object {
        const val TYPE_EXERCISE = "EXERCISE"
        const val TYPE_GROUP = "GROUP"
        const val TYPE_PROGRAM = "PROGRAM"
        const val TYPE_INTERVAL = "INTERVAL"

        // Day numbers 1 (Monday) to 7 (Sunday). Malformed tokens, which older imports could
        // store, are skipped rather than thrown on; the stored value is left unchanged.
        fun parseRepeatDays(value: String): List<Int> =
            if (value.isEmpty()) emptyList()
            else value.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..7 }.distinct()

        // True for the format the app writes: empty, or distinct day numbers 1..7 separated by commas.
        fun isValidRepeatDays(value: String): Boolean {
            if (value.isEmpty()) return true
            val days = value.split(",").map { it.trim().toIntOrNull() }
            return days.all { it != null && it in 1..7 } && days.distinct().size == days.size
        }
    }

    fun isRepeating(): Boolean = repeatDays.isNotEmpty()

    fun getRepeatDayNumbers(): List<Int> = parseRepeatDays(repeatDays)

    /** One-off tasks are always due; a repeating task is due on its days until it is completed that day. */
    fun isDueOn(date: java.time.LocalDate): Boolean =
        !isRepeating() || (date.dayOfWeek.value in getRepeatDayNumbers() && lastCompletedDate != date.toString())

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
