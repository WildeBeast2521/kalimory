package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.data.v2.IntervalHistoryItem
import io.github.gonbei774.calisthenicsmemory.data.v2.setsPerDate
import io.github.gonbei774.calisthenicsmemory.data.canStart
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import android.app.Application
import androidx.lifecycle.viewModelScope
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.TodoItem
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.Rotation
import io.github.gonbei774.calisthenicsmemory.widget.NextWorkoutWidget
import io.github.gonbei774.calisthenicsmemory.widget.WidgetItem
import io.github.gonbei774.calisthenicsmemory.widget.WidgetRotationEntry
import io.github.gonbei774.calisthenicsmemory.widget.WidgetSnapshot
import io.github.gonbei774.calisthenicsmemory.widget.WidgetTodo
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.Dispatchers

// The widget reads this snapshot instead of the database; it is rewritten whenever what it shows can change.
internal fun TrainingViewModel.publishWidgetSnapshots() {
    viewModelScope.launch(Dispatchers.Default) {
        combine(todoTasks, exercises, groups, programs, intervalPrograms, lastDone, todoItems, history, intervalHistory) { values ->
            @Suppress("UNCHECKED_CAST")
            val tasks = values[0] as List<TodoTask>
            val exerciseNames = (values[1] as List<Exercise>).associate { it.id to it.name }
            val groupNames = (values[2] as List<ExerciseGroup>).associate { it.id to it.name }
            val programList = values[3] as List<Program>
            val intervalNames = (values[4] as List<IntervalProgram>).associate { it.id to it.name }
            val last = values[5] as LastDone
            val itemsByTask = values[6] as Map<Long, List<TodoItem>>
            val programNames = programList.associate { it.id to it.name }
            val todayKey = AppClock.today().toString()
            val setsToday = setsPerDate(values[7] as List<HistorySet>, values[8] as List<IntervalHistoryItem>)[todayKey] ?: 0
            val startable = programList.filter { getProgramExercisesSync(it.id).isNotEmpty() }.map { it.id }.toSet()
            fun startableName(type: String, ref: Long, name: String?) = name?.takeIf { canStart(type, ref) { id -> if (id in startable) 1 else 0 } }
            WidgetSnapshot(
                setsToday = setsToday,
                setsDate = todayKey,
                todos = tasks.mapNotNull { t ->
                    fun nameOf(type: String, ref: Long) = when (type) {
                        TodoTask.TYPE_EXERCISE -> exerciseNames[ref]
                        TodoTask.TYPE_GROUP -> groupNames[ref]
                        TodoTask.TYPE_PROGRAM -> startableName(type, ref, programNames[ref])
                        TodoTask.TYPE_INTERVAL -> intervalNames[ref]
                        else -> null
                    }
                    // All items go in; the widget picks the first one not ticked on the day it draws.
                    val items = itemsByTask[t.id].orEmpty().mapNotNull { i ->
                        nameOf(i.type, i.referenceId)?.let { WidgetItem(i.type, i.referenceId, it, i.lastCompletedDate) }
                    }
                    nameOf(t.type, t.referenceId)?.let { WidgetTodo(t.type, t.referenceId, it, t.repeatDays, t.lastCompletedDate, items, t.cycleLength, t.cycleStart) }
                        ?: items.firstOrNull()?.let { WidgetTodo(it.type, it.referenceId, it.name, t.repeatDays, t.lastCompletedDate, items, t.cycleLength, t.cycleStart) }
                },
                // shortcut: adding the first exercise to an empty program shows on the widget at its next refresh.
                rotation = Rotation.members(programList).filter { it in startable }.mapNotNull { id ->
                    programNames[id]?.let { WidgetRotationEntry(id, it, last.programStarts[id]) }
                },
            )
        }.distinctUntilChanged().collect { snapshot ->
            val app = getApplication<Application>()
            snapshot.save(app)
            NextWorkoutWidget.updateAll(app)
        }
    }
}
