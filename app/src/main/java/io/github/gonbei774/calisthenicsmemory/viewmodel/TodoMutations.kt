package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.TodoItem
import io.github.gonbei774.calisthenicsmemory.data.TodoRepeat
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred

/** Changes to the To Do list, and the Undo of a delete. */
internal class TodoMutations(
    database: AppDatabase,
    private val todoTasks: StateFlow<List<TodoTask>>,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<UiMessage?>,
) {
    private val todoTaskDao = database.todoTaskDao()

    private val todoActions = TodoActions(database)

    private fun addTodo(type: String, referenceIds: List<Long>) {
        scope.launch {
            try {
                todoActions.add(type, referenceIds)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun addTodoTasks(exerciseIds: List<Long>) = addTodo(TodoTask.TYPE_EXERCISE, exerciseIds)

    fun addTodoTaskPrograms(programIds: List<Long>) = addTodo(TodoTask.TYPE_PROGRAM, programIds)

    fun addTodoTaskGroups(groupIds: List<Long>) = addTodo(TodoTask.TYPE_GROUP, groupIds)

    /** Adds one entry holding all of [items] (To Do type and reference id each), optionally named. */
    fun addTodoTogether(items: List<Pair<String, Long>>, name: String?) {
        scope.launch {
            try {
                todoActions.addTogether(items, name)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun addTodoTaskIntervals(intervalProgramIds: List<Long>) = addTodo(TodoTask.TYPE_INTERVAL, intervalProgramIds)

    /** The items of the entries deleted last, so Undo can put them back with their entries. */
    private var lastDeletedItems: List<TodoItem> = emptyList()

    /** Deletes at once, so leaving the screen cannot cancel it; Undo puts the same rows back with [restoreTodoTasks]. */
    fun deleteTodoTasks(taskIds: List<Long>) {
        scope.launch {
            try {
                lastDeletedItems = taskIds.flatMap { todoTaskDao.getItems(it) }
                taskIds.forEach { todoTaskDao.deleteById(it) }
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun setTodoDone(taskId: Long, done: Boolean) {
        scope.launch {
            try {
                todoActions.setDone(taskId, done, AppClock.today())
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun restoreTodoTasks(tasks: List<TodoTask>) {
        scope.launch {
            try {
                val ids = tasks.mapTo(hashSetOf()) { it.id }
                val items = lastDeletedItems.filter { it.todoTaskId in ids }
                val itemless = tasks.filter { t -> items.none { it.todoTaskId == t.id } }
                // An entry whose items were not kept comes back as the single item it mirrors.
                todoTaskDao.restore(tasks, items)
                itemless.forEach { t -> todoTaskDao.insertItems(listOf(TodoItem(todoTaskId = t.id, type = t.type, referenceId = t.referenceId, sortOrder = 0))) }
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun completeTodoTaskByReference(type: String, referenceId: Long) {
        scope.launch {
            try {
                completeTodoTask(type, referenceId)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    /** The same once [save] has succeeded; the screen that asked may be gone by then. */
    fun completeTodoTaskWhenSaved(save: Deferred<Boolean>, type: String, referenceId: Long) {
        scope.launch { if (save.await()) completeTodoTaskByReference(type, referenceId) }
    }

    suspend fun completeTodoTask(type: String, referenceId: Long) =
        todoActions.complete(type, referenceId, AppClock.today(), ZoneId.systemDefault())

    fun updateTodoRepeatDays(taskIds: Collection<Long>, repeat: TodoRepeat) {
        scope.launch {
            try {
                taskIds.forEach { todoTaskDao.updateRepeat(it, repeat) }
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun updateTodoTask(taskId: Long, referenceId: Long, repeat: TodoRepeat) {
        scope.launch {
            try {
                val task = todoTaskDao.getAllTasks().first().firstOrNull { it.id == taskId } ?: return@launch
                if (task.referenceId == referenceId) todoTaskDao.updateRepeat(taskId, repeat)
                else todoTaskDao.updateTarget(taskId, referenceId, repeat)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun reorderTodoTasks(taskIds: List<Long>) {
        scope.launch {
            try {
                todoTaskDao.reorderTasks(taskIds)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun reorderTodoTasks(fromIndex: Int, toIndex: Int) {
        val currentTasks = todoTasks.value.toMutableList()
        if (fromIndex < 0 || toIndex < 0 ||
            fromIndex >= currentTasks.size || toIndex >= currentTasks.size) {
            return
        }

        // Move the item in the list
        val item = currentTasks.removeAt(fromIndex)
        currentTasks.add(toIndex, item)

        // Update database with new order
        val reorderedIds = currentTasks.map { it.id }
        reorderTodoTasks(reorderedIds)
    }

    /** Plans a program on the given weekdays or cycle days through its To Do entry. */
    fun planProgramDays(programId: Long, repeat: TodoRepeat) = scope.launch {
        try { todoActions.planDays(TodoTask.TYPE_PROGRAM, programId, repeat) } catch (e: Exception) { message.value = UiMessage.ErrorOccurred }
    }
}
