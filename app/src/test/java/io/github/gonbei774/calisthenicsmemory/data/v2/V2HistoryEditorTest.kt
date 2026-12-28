package io.github.gonbei774.calisthenicsmemory.data.v2

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class V2HistoryEditorTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()

    @After fun close() = database.close()

    @Test fun `editing only the comment keeps the exact times, another minute moves them`() = runBlocking {
        val dao = database.workoutSessionDao()
        val start = Instant.parse("2026-03-09T18:30:42Z").toEpochMilli()
        val id = dao.insertSession(
            WorkoutSessionEntity(
                status = WorkoutSessionStatus.COMPLETED, sourceType = WorkoutSourceType.entries.first(), startedAtEpochMillis = start,
                endedAtEpochMillis = start + 60_000, updatedAtEpochMillis = start, timePrecision = TimePrecision.EXACT,
            ),
        )

        V2HistoryEditor.updateSession(database, id, "2026-03-09", "18:30", "easy", ZoneOffset.UTC, nowEpochMillis = 1)
        val kept = dao.session(id)!!
        assertEquals(listOf(start, start + 60_000, TimePrecision.EXACT, "easy"), listOf(kept.startedAtEpochMillis, kept.endedAtEpochMillis, kept.timePrecision, kept.comment))

        V2HistoryEditor.updateSession(database, id, "2026-03-09", "18:31", "easy", ZoneOffset.UTC, nowEpochMillis = 2)
        val moved = dao.session(id)!!
        assertEquals(listOf(start + 18_000, start + 78_000, TimePrecision.MINUTE), listOf(moved.startedAtEpochMillis, moved.endedAtEpochMillis, moved.timePrecision))
    }
}
