package io.github.gonbei774.calisthenicsmemory.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** What stays of a To Do entry when an item in it is deleted from the library. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class TodoTidyTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()
    private val dao = database.todoTaskDao()

    @After fun close() = database.close()

    /** An entry of programs 1 to 3 with 1 and 2 ticked on [dates]; 3 is then deleted. */
    private suspend fun entry(repeatDays: String, vararg dates: String): TodoTask? {
        val id = dao.insertWithItems(TodoTask(type = TodoTask.TYPE_PROGRAM, referenceId = 1, sortOrder = 0, repeatDays = repeatDays), (1L..3L).map { TodoTask.TYPE_PROGRAM to it })
        dao.getItems(id).zip(dates).forEach { (item, date) -> dao.updateItemDate(item.id, date) }
        dao.deleteByReference(TodoTask.TYPE_PROGRAM, 3)
        return dao.getAllTasks().first().find { it.id == id }
    }

    @Test fun `an entry whose last open item goes is done`() = runBlocking {
        assertEquals(null, entry("", "2026-03-09", "2026-03-10"))
        assertEquals("2026-03-10", entry("1,2", "2026-03-10", "2026-03-10")?.lastCompletedDate)
    }

    @Test fun `an entry with something open stays open`() = runBlocking {
        assertEquals(null, entry("", "2026-03-09")!!.lastCompletedDate)
        assertEquals(null, entry("1,2", "2026-03-09", "2026-03-10")!!.lastCompletedDate)
    }
}
