package io.github.gonbei774.calisthenicsmemory.widget

import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

/** The widget picks what Today would offer, from the snapshot alone. */
class WidgetSnapshotTest {
    private val thursday = LocalDate.of(2026, 12, 10)
    private val zone = ZoneOffset.UTC

    private fun todo(name: String, ref: Long = 1, days: String = "", done: String? = null) =
        WidgetTodo(TodoTask.TYPE_PROGRAM, ref, name, days, done)

    @Test fun `an empty snapshot offers nothing`() = assertNull(WidgetSnapshot().nextUp(thursday, zone))

    @Test fun `the first due To Do wins`() {
        val target = WidgetSnapshot(todos = listOf(todo("Pull", 1, days = "1"), todo("Push", 2), todo("Legs", 3))).nextUp(thursday, zone)
        assertEquals("Push", target?.name)
    }

    @Test fun `a repeating To Do done today is skipped`() {
        val snapshot = WidgetSnapshot(todos = listOf(todo("Push", 1, days = "4", done = "2026-12-10"), todo("Legs", 2, days = "4")))
        assertEquals("Legs", snapshot.nextUp(thursday, zone)?.name)
    }

    @Test fun `the rotation's next program is offered when nothing is due`() {
        val rotation = listOf(WidgetRotationEntry(1, "A", 10), WidgetRotationEntry(2, "B"))
        assertEquals("B", WidgetSnapshot(rotation = rotation).nextUp(thursday, zone)?.name)
    }

    @Test fun `a due To Do comes before the rotation`() {
        val snapshot = WidgetSnapshot(todos = listOf(todo("Due", 9)), rotation = listOf(WidgetRotationEntry(1, "A")))
        assertEquals("Due", snapshot.nextUp(thursday, zone)?.name)
    }

    @Test fun `the snapshot survives its own JSON`() {
        val snapshot = WidgetSnapshot(listOf(todo("Push", 2, "1,3")), listOf(WidgetRotationEntry(1, "A", 5)))
        val json = Json.encodeToString(WidgetSnapshot.serializer(), snapshot)
        assertEquals(snapshot, Json.decodeFromString(WidgetSnapshot.serializer(), json))
    }

    private fun multi(days: String, vararg done: String?) = WidgetTodo(
        TodoTask.TYPE_PROGRAM, 1, "First", days, null,
        items = done.mapIndexed { n, d -> WidgetItem(TodoTask.TYPE_PROGRAM, n + 1L, if (n == 0) "First" else "Second", d) },
    )

    @Test fun `an entry with several items offers its first open item on the day it is drawn`() {
        val snapshot = WidgetSnapshot(todos = listOf(multi("4,5", "2026-12-10", null)))
        // Thursday: the first item is ticked, so the second is next.
        assertEquals("Second", snapshot.nextUp(thursday, zone)?.name)
        // The next day the tick is from yesterday, so the first item is offered again.
        assertEquals("First", snapshot.nextUp(thursday.plusDays(1), zone)?.name)
    }

    @Test fun `a To Do on a day cycle is due only on its days of the cycle`() {
        fun cycleTodo(start: String) = WidgetTodo(TodoTask.TYPE_PROGRAM, 1, "Cycle", "1", null, cycleLength = 9, cycleStart = start)
        assertEquals("Cycle", WidgetSnapshot(todos = listOf(cycleTodo("2026-12-10"))).nextUp(thursday, zone)?.name)
        assertNull(WidgetSnapshot(todos = listOf(cycleTodo("2026-12-09"))).nextUp(thursday, zone))
    }
}
