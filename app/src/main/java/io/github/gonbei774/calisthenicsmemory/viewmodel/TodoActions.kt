package io.github.gonbei774.calisthenicsmemory.viewmodel

import androidx.room.withTransaction
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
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
     * Adds one entry that holds all of [items] (type and reference id each), in that order, after the
     * existing ones. It is done once every item is.
     */
    suspend fun addTogether(items: List<Pair<String, Long>>, name: String? = null) {
        if (items.isEmpty()) return
        database.withTransaction {
            todoTaskDao.insertWithItems(TodoTask(type = items.first().first, referenceId = items.first().second, sortOrder = todoTaskDao.getNextSortOrder(), name = name?.trim()?.ifEmpty { null }), items)
        }
    }

    /**
     * Plans [referenceId] on [repeat] (weekdays 1 to 7 or days of a cycle; empty days make it one-off): the
     * item's own entry takes them, or an entry is added when it has none. An entry that holds several items
     * keeps its own days; this only touches an entry that holds just this item.
     */
    suspend fun planDays(type: String, referenceId: Long, repeat: TodoRepeat) {
        database.withTransaction {
            val existing = todoTaskDao.getTasksByReference(type, referenceId).firstOrNull { todoTaskDao.getItems(it.id).size == 1 }
            if (existing != null) todoTaskDao.updateRepeat(existing.id, repeat)
            else todoTaskDao.insert(TodoTask(type = type, referenceId = referenceId, sortOrder = todoTaskDao.getNextSortOrder(), repeatDays = repeat.days, cycleLength = repeat.cycleLength, cycleStart = repeat.cycleStart))
        }
    }

    /** Completes the entry of [type] and [referenceId] on [today]; history days are read in [zone]. */
    suspend fun complete(type: String, referenceId: Long, today: LocalDate, zone: ZoneId) {
        completeEntries(type, referenceId, today, onItsDaysOnly = false)
        if (type == TodoTask.TYPE_EXERCISE) completeGroupIfDone(referenceId, today, zone)
    }

    /** Ticks or unticks a repeating entry, and every item in it, for [today]. */
    suspend fun setDone(taskId: Long, done: Boolean, today: LocalDate) {
        val date = today.toString().takeIf { done }
        todoTaskDao.updateLastCompletedDateById(taskId, date)
        todoTaskDao.getItems(taskId).forEach { todoTaskDao.updateItemDate(it.id, date) }
    }

    /**
     * Completes every entry that holds the item. The same item can be listed more than once, for example
     * on different days: each entry is completed on its own terms. An entry with several items ticks this
     * item and is done once every item is ticked (on [today], for a repeating entry).
     */
    private suspend fun completeEntries(type: String, referenceId: Long, today: LocalDate, onItsDaysOnly: Boolean) {
        val todayText = today.toString()
        todoTaskDao.getTasksByReference(type, referenceId).forEach { task ->
            if (onItsDaysOnly && task.isRepeating()) {
                // A repeating entry counts only on its days, and once a day.
                if (!task.repeatsOn(today)) return@forEach
                if (task.lastCompletedDate == todayText) return@forEach
            }
            val items = todoTaskDao.getItems(task.id)
            if (items.size > 1) {
                items.filter { it.type == type && it.referenceId == referenceId }.forEach { todoTaskDao.updateItemDate(it.id, todayText) }
                val ticked = todoTaskDao.getItems(task.id).all { if (task.isRepeating()) it.lastCompletedDate == todayText else it.lastCompletedDate != null }
                if (!ticked) return@forEach
            }
            if (task.isRepeating()) todoTaskDao.updateLastCompletedDateById(task.id, todayText)
            else todoTaskDao.deleteById(task.id)
        }
    }

    private suspend fun completeGroupIfDone(exerciseId: Long, today: LocalDate, zone: ZoneId) {
        val groupName = database.exerciseDao().getExerciseById(exerciseId)?.group ?: return
        val group = database.exerciseGroupDao().getGroupByName(groupName) ?: return
        if (todoTaskDao.getTasksByReference(TodoTask.TYPE_GROUP, group.id).isEmpty()) return

        val allDone = database.exerciseDao().getExercisesByGroup(groupName).all {
            CompatibilityHistory.hasSetOn(database, it.id, today, zone)
        }
        if (!allDone) return
        completeEntries(TodoTask.TYPE_GROUP, group.id, today, onItsDaysOnly = true)
    }
}
