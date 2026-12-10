package io.github.gonbei774.calisthenicsmemory.viewmodel

import androidx.room.withTransaction
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.v2.CompatibilityHistory
import java.time.LocalDate
import java.time.ZoneId

/**
 * The To Do list: adding entries at its end, and completing one. A repeating entry is marked done
 * for the day; any other is removed. Finishing an exercise also completes its group's entry once
 * every exercise in the group has a set that day.
 */
class TodoActions(private val database: AppDatabase) {
    private val todoTaskDao = database.todoTaskDao()

    /** Adds one entry of [type] for each of [referenceIds], in that order, after the existing ones. */
    suspend fun add(type: String, referenceIds: List<Long>) {
        database.withTransaction {
            var sortOrder = todoTaskDao.getNextSortOrder()
            referenceIds.forEach { id ->
                todoTaskDao.insert(TodoTask(type = type, referenceId = id, sortOrder = sortOrder++))
            }
        }
    }

    /**
     * Plans [referenceId] on [days] (day numbers 1 to 7, comma separated; empty makes it one-off): the
     * item's existing entry takes them, or an entry is added when it has none.
     */
    suspend fun planDays(type: String, referenceId: Long, days: String) {
        database.withTransaction {
            val existing = todoTaskDao.getTaskByReference(type, referenceId)
            if (existing != null) todoTaskDao.updateRepeatDays(existing.id, days)
            else todoTaskDao.insert(TodoTask(type = type, referenceId = referenceId, sortOrder = todoTaskDao.getNextSortOrder(), repeatDays = days))
        }
    }

    /** Completes the entry of [type] and [referenceId] on [today]; history days are read in [zone]. */
    suspend fun complete(type: String, referenceId: Long, today: LocalDate, zone: ZoneId) {
        // The same item can be listed more than once, for example on different days: each entry is completed on its own terms.
        todoTaskDao.getTasksByReference(type, referenceId).forEach { task ->
            if (task.isRepeating()) todoTaskDao.updateLastCompletedDateById(task.id, today.toString())
            else todoTaskDao.deleteById(task.id)
        }
        if (type == TodoTask.TYPE_EXERCISE) completeGroupIfDone(referenceId, today, zone)
    }

    private suspend fun completeGroupIfDone(exerciseId: Long, today: LocalDate, zone: ZoneId) {
        val groupName = database.exerciseDao().getExerciseById(exerciseId)?.group ?: return
        val group = database.exerciseGroupDao().getGroupByName(groupName) ?: return
        val groupTasks = todoTaskDao.getTasksByReference(TodoTask.TYPE_GROUP, group.id)
        if (groupTasks.isEmpty()) return

        val allDone = database.exerciseDao().getExercisesByGroup(groupName).all {
            CompatibilityHistory.hasSetOn(database, it.id, today, zone)
        }
        if (!allDone) return
        groupTasks.forEach { groupTask ->
            if (groupTask.isRepeating()) {
                // A repeating group entry counts only on its days, and once a day.
                if (today.dayOfWeek.value !in groupTask.getRepeatDayNumbers()) return@forEach
                if (groupTask.lastCompletedDate == today.toString()) return@forEach
                todoTaskDao.updateLastCompletedDateById(groupTask.id, today.toString())
            } else {
                todoTaskDao.deleteById(groupTask.id)
            }
        }
    }
}
