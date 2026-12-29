package io.github.gonbei774.calisthenicsmemory.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/** Keeps entries in step with their items after items are deleted; only the entries that lost an item are touched. */
interface TodoCleanup {
    /** An entry's own type and reference mirror its first item, so a single-item entry reads as it always did. */
    @Query(
        """
        UPDATE todo_tasks SET
            type = (SELECT type FROM todo_items WHERE todoTaskId = todo_tasks.id ORDER BY sortOrder, id LIMIT 1),
            referenceId = (SELECT referenceId FROM todo_items WHERE todoTaskId = todo_tasks.id ORDER BY sortOrder, id LIMIT 1)
        WHERE id IN (:entryIds) AND EXISTS (SELECT 1 FROM todo_items WHERE todoTaskId = todo_tasks.id)
        """
    )
    suspend fun resyncTodoMirrors(entryIds: List<Long>)

    /** An entry with no item left has nothing to do. */
    @Query("DELETE FROM todo_tasks WHERE id IN (:entryIds) AND id NOT IN (SELECT todoTaskId FROM todo_items)")
    suspend fun deleteEmptyTodoTasks(entryIds: List<Long>)

    /** A one-time entry whose remaining items are all ticked is done, and goes as it does when its last item is ticked. */
    @Query(
        """
        DELETE FROM todo_tasks WHERE id IN (:entryIds) AND repeatDays = ''
            AND NOT EXISTS (SELECT 1 FROM todo_items WHERE todoTaskId = todo_tasks.id AND lastCompletedDate IS NULL)
        """
    )
    suspend fun deleteFinishedTodoTasks(entryIds: List<Long>)

    /** A repeating entry whose remaining items were all ticked on one day is done for that day. */
    @Query(
        """
        UPDATE todo_tasks SET lastCompletedDate = (SELECT MAX(lastCompletedDate) FROM todo_items WHERE todoTaskId = todo_tasks.id)
        WHERE id IN (:entryIds) AND repeatDays != ''
            AND EXISTS (SELECT 1 FROM todo_items WHERE todoTaskId = todo_tasks.id)
            AND NOT EXISTS (SELECT 1 FROM todo_items WHERE todoTaskId = todo_tasks.id AND lastCompletedDate IS NULL)
            AND (SELECT COUNT(DISTINCT lastCompletedDate) FROM todo_items WHERE todoTaskId = todo_tasks.id) = 1
        """
    )
    suspend fun completeFinishedTodoTasks(entryIds: List<Long>)

    /** Everything an entry needs after it lost an item. */
    suspend fun tidyTodoTasks(entryIds: List<Long>) {
        resyncTodoMirrors(entryIds)
        deleteEmptyTodoTasks(entryIds)
        deleteFinishedTodoTasks(entryIds)
        completeFinishedTodoTasks(entryIds)
    }
}

@Dao
interface TodoTaskDao : TodoCleanup {

    @Query("SELECT * FROM todo_tasks ORDER BY sortOrder ASC")
    fun getAllTasks(): Flow<List<TodoTask>>

    @Query("SELECT * FROM todo_items ORDER BY todoTaskId, sortOrder, id")
    fun getAllItems(): Flow<List<TodoItem>>

    @Query("SELECT * FROM todo_items WHERE todoTaskId = :taskId ORDER BY sortOrder, id")
    suspend fun getItems(taskId: Long): List<TodoItem>

    @Insert
    suspend fun insertEntry(task: TodoTask): Long

    @Insert
    suspend fun insertItems(items: List<TodoItem>)

    /** Adds an entry holding one item, the entry's own type and reference. */
    @Transaction
    suspend fun insert(task: TodoTask): Long {
        val id = insertEntry(task)
        insertItems(listOf(TodoItem(todoTaskId = id, type = task.type, referenceId = task.referenceId, sortOrder = 0)))
        return id
    }

    /** Adds an entry that holds [items] (at least one), in order; the entry mirrors the first. */
    @Transaction
    suspend fun insertWithItems(task: TodoTask, items: List<Pair<String, Long>>): Long {
        require(items.isNotEmpty()) { "An entry needs at least one item" }
        val first = items.first()
        val id = insertEntry(task.copy(type = first.first, referenceId = first.second))
        insertItems(items.mapIndexed { i, (type, ref) -> TodoItem(todoTaskId = id, type = type, referenceId = ref, sortOrder = i) })
        return id
    }

    /** Puts a deleted entry back as it was, with its items, for Undo. */
    @Transaction
    suspend fun restore(tasks: List<TodoTask>, items: List<TodoItem>) {
        tasks.forEach { insertEntry(it) }
        insertItems(items)
    }

    @Delete
    suspend fun delete(task: TodoTask)

    @Query("DELETE FROM todo_tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM todo_items WHERE type = :type AND referenceId = :referenceId")
    suspend fun deleteItemRows(type: String, referenceId: Long)

    @Query("SELECT DISTINCT todoTaskId FROM todo_items WHERE type = :type AND referenceId = :referenceId")
    suspend fun entriesHolding(type: String, referenceId: Long): List<Long>

    /** Removes every item that points at [referenceId]; an entry left with none goes too. */
    @Transaction
    suspend fun deleteByReference(type: String, referenceId: Long) {
        val entries = entriesHolding(type, referenceId)
        deleteItemRows(type, referenceId)
        tidyTodoTasks(entries)
    }

    @Query("SELECT EXISTS(SELECT 1 FROM todo_items WHERE type = :type AND referenceId = :referenceId)")
    suspend fun existsTask(type: String, referenceId: Long): Boolean

    @Query("SELECT COALESCE(MAX(sortOrder), 0) + 1 FROM todo_tasks")
    suspend fun getNextSortOrder(): Int

    @Query("UPDATE todo_tasks SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: Long, sortOrder: Int)

    @Transaction
    suspend fun reorderTasks(taskIds: List<Long>) {
        taskIds.forEachIndexed { index, id ->
            updateSortOrder(id, index)
        }
    }

    @Query("UPDATE todo_tasks SET repeatDays = :repeatDays, cycleLength = :cycleLength, cycleStart = :cycleStart WHERE id = :id")
    suspend fun updateRepeatDays(id: Long, repeatDays: String, cycleLength: Int?, cycleStart: String?)

    @Query("SELECT repeatDays FROM todo_tasks WHERE id = :id")
    suspend fun getRepeatDays(id: Long): String?

    // A one-time entry reads any date as done, so the ticks of the days it repeated on are cleared with them.
    @Transaction
    suspend fun updateRepeat(id: Long, repeat: TodoRepeat) {
        if (repeat.days.isEmpty() && !getRepeatDays(id).isNullOrEmpty()) {
            updateLastCompletedDateById(id, null)
            clearItemDates(id)
        }
        updateRepeatDays(id, repeat.days, repeat.cycleLength, repeat.cycleStart)
    }

    @Query("UPDATE todo_tasks SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String?)

    @Query("UPDATE todo_tasks SET referenceId = :referenceId, repeatDays = :repeatDays, cycleLength = :cycleLength, cycleStart = :cycleStart, lastCompletedDate = NULL WHERE id = :id")
    suspend fun updateEntryTarget(id: Long, referenceId: Long, repeatDays: String, cycleLength: Int?, cycleStart: String?)

    @Query("UPDATE todo_items SET referenceId = :referenceId, lastCompletedDate = NULL WHERE todoTaskId = :taskId")
    suspend fun updateItemsTarget(taskId: Long, referenceId: Long)

    // A To Do pointed at another item starts fresh: the old item's completion date does not carry over.
    @Transaction
    suspend fun updateTarget(id: Long, referenceId: Long, repeat: TodoRepeat) {
        updateEntryTarget(id, referenceId, repeat.days, repeat.cycleLength, repeat.cycleStart)
        updateItemsTarget(id, referenceId)
    }

    @Query("UPDATE todo_tasks SET lastCompletedDate = :date WHERE id = :id")
    suspend fun updateLastCompletedDateById(id: Long, date: String?)

    @Query("UPDATE todo_items SET lastCompletedDate = :date WHERE id = :id")
    suspend fun updateItemDate(id: Long, date: String?)

    @Query("UPDATE todo_items SET lastCompletedDate = NULL WHERE todoTaskId = :taskId")
    suspend fun clearItemDates(taskId: Long)

    @Query(
        "SELECT * FROM todo_tasks WHERE id IN (SELECT todoTaskId FROM todo_items WHERE type = :type AND referenceId = :referenceId) ORDER BY sortOrder ASC"
    )
    suspend fun getTasksByReference(type: String, referenceId: Long): List<TodoTask>

    @Query(
        "SELECT * FROM todo_tasks WHERE id IN (SELECT todoTaskId FROM todo_items WHERE type = :type AND referenceId = :referenceId) ORDER BY sortOrder ASC LIMIT 1"
    )
    suspend fun getTaskByReference(type: String, referenceId: Long): TodoTask?
}
