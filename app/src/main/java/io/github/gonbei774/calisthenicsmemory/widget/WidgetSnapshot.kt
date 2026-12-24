package io.github.gonbei774.calisthenicsmemory.widget

import android.content.Context
import androidx.core.content.edit
import io.github.gonbei774.calisthenicsmemory.data.Rotation
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId

/** One item of a To Do entry with its target's name and when it was last ticked. */
@Serializable
data class WidgetItem(val type: String, val referenceId: Long, val name: String, val lastCompletedDate: String? = null)

/**
 * A To Do entry as the widget needs it: its target's name and the fields that decide whether it is due. An entry
 * with several [items] offers the first one not ticked yet, chosen when the widget draws so that it follows the
 * date instead of the day the snapshot was written.
 */
@Serializable
data class WidgetTodo(
    val type: String,
    val referenceId: Long,
    val name: String,
    val repeatDays: String = "",
    val lastCompletedDate: String? = null,
    val items: List<WidgetItem> = emptyList(),
    val cycleLength: Int? = null,
    val cycleStart: String? = null,
)

/** A program in the rotation, in order, with when it was last started (epoch millis). */
@Serializable
data class WidgetRotationEntry(val id: Long, val name: String, val lastStart: Long? = null)

/** What the widget needs from the database, so it never opens the database itself. */
@Serializable
data class WidgetSnapshot(
    val todos: List<WidgetTodo> = emptyList(),
    val rotation: List<WidgetRotationEntry> = emptyList(),
    /** Sets of work on [setsDate], for the widget's small cairn; shown only while that is still today. */
    val setsToday: Int = 0,
    val setsDate: String? = null,
) {
    /** What to start next: the first To Do due on [today], else the rotation's next program, else nothing. */
    fun nextUp(today: LocalDate, zone: ZoneId): WidgetTarget? {
        todos.firstOrNull {
            TodoTask(type = it.type, referenceId = it.referenceId, sortOrder = 0, repeatDays = it.repeatDays, lastCompletedDate = it.lastCompletedDate, cycleLength = it.cycleLength, cycleStart = it.cycleStart).isDueOn(today)
        }?.let { todo ->
            val repeating = todo.repeatDays.isNotEmpty()
            val open = todo.items.firstOrNull { if (repeating) it.lastCompletedDate != today.toString() else it.lastCompletedDate == null }
            return open?.let { WidgetTarget(it.type, it.referenceId, it.name) } ?: WidgetTarget(todo.type, todo.referenceId, todo.name)
        }
        val members = rotation.map { it.id }
        val starts = rotation.mapNotNull { e -> e.lastStart?.let { e.id to it } }.toMap()
        val id = Rotation.offer(members, starts, today, zone) ?: return null
        return rotation.firstOrNull { it.id == id }?.let { WidgetTarget(TodoTask.TYPE_PROGRAM, it.id, it.name) }
    }

    fun save(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit { putString(KEY, json.encodeToString(serializer(), this@WidgetSnapshot)) }
    }

    companion object {
        private const val FILE = "widget_snapshot"
        private const val KEY = "snapshot"
        private val json = Json { ignoreUnknownKeys = true }

        /** The saved snapshot, or an empty one when none was written or it cannot be read. */
        fun read(context: Context): WidgetSnapshot =
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
                ?.let { runCatching { json.decodeFromString(serializer(), it) }.getOrNull() } ?: WidgetSnapshot()
    }
}

/** What the widget's button opens: a To Do type and the id of its target. */
data class WidgetTarget(val type: String, val referenceId: Long, val name: String)
