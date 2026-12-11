package io.github.gonbei774.calisthenicsmemory

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.viewmodel.CsvTransfer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** A Strong export becomes workouts at its own time, matches exercises by name, and is safe to import twice. */
@RunWith(AndroidJUnit4::class)
class ForeignImportTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
    private val transfer = CsvTransfer(database) { }
    private val csv = """Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE
2026-01-15 10:30:00,Pull day,45m,pull up,1,0,8,0,0,,,
2026-01-15 10:30:00,Pull day,45m,pull up,2,10,6,0,0,,,
2026-01-15 10:30:00,Pull day,45m,Plank,1,0,0,0,60,,,
"""

    @After
    fun close() = database.close()

    @Test
    fun importsOnceMatchesByNameAndCreatesTheRest() = runBlocking {
        database.exerciseDao().insertExercise(Exercise(name = "Pull Up", type = "Dynamic"))
        val first = transfer.importForeignWorkouts(csv)
        assertEquals(3, first.successCount)
        val exercises = database.exerciseDao().getAllExercises().first()
        assertEquals(listOf("Plank", "Pull Up"), exercises.map { it.name }.sorted())
        val sessions = database.backupDao().snapshot().workoutSessions
        assertEquals(1, sessions.size)

        val again = transfer.importForeignWorkouts(csv)
        assertEquals(0, again.successCount)
        assertEquals(1, database.backupDao().snapshot().workoutSessions.size)
    }

    @Test
    fun aFitNotesFileIsStoredAsDaysAndImportsOnce() = runBlocking {
        val fit = "Date,Exercise,Category,Weight (kgs),Reps,Distance,Distance Unit,Time\n2026-01-15,Pull Up,Back,0,8,,,\n2026-01-15,Pull Up,Back,5,6,,,\n"
        assertEquals(2, transfer.importForeignWorkouts(fit).successCount)
        val snapshot = database.backupDao().snapshot()
        assertEquals(listOf("DAY"), snapshot.workoutSessions.map { it.timePrecision.code })
        assertEquals(0, transfer.importForeignWorkouts(fit).successCount)
    }

    @Test
    fun aRowOfTheOtherKindIsReportedNotStoredAsAnEmptySet() = runBlocking {
        // "Plank" is first seen as a timed set, so its later row with reps only cannot be stored as time.
        val mixed = """Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE
2026-01-15 10:30:00,A,45m,Plank,1,0,0,0,60,,,
2026-01-15 10:30:00,A,45m,Plank,2,0,5,0,0,,,
"""
        val report = transfer.importForeignWorkouts(mixed)
        assertEquals(1, report.successCount)
        assertEquals(1, report.errors.size)
    }
}
