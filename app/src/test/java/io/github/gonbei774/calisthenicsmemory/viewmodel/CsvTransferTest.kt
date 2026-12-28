package io.github.gonbei774.calisthenicsmemory.viewmodel

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.CompatibilityHistory
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId

/** The CSV imports against a real database: what they refuse, what they create and what they already know. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CsvTransferTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()
    private val transfer = CsvTransfer(database) {}

    @After fun close() = database.close()

    private val exerciseHeader = "name,type,group,sortOrder,laterality,targetSets,targetValue,isFavorite,displayOrder,restInterval,repDuration"
    private val recordHeader = "exerciseName,exerciseType,date,time,setNumber,valueRight,valueLeft,comment"

    private suspend fun history() = CompatibilityHistory.read(database, ZoneId.systemDefault())

    @Test fun `files of 8, 11 and 13 columns read, with the missing ones at their defaults`() = runBlocking {
        val old = "name,type,group,sortOrder,laterality,targetSets,targetValue,isFavorite\nA,Dynamic,G,2,Unilateral,3,12,true"
        val middle = "$exerciseHeader\nB,Isometric,,0,Bilateral,,,false,4,90,\nC,Dynamic,,0,Bilateral,,,false,0,,5"
        val recent = "$exerciseHeader,distanceTrackingEnabled,weightTrackingEnabled\nD,Dynamic,,0,Bilateral,,,false,0,,,true,true"
        assertEquals(listOf(1, 2, 1), listOf(old, middle, recent).map { transfer.importExercises(it).successCount })
        val a = database.exerciseDao().getExerciseByNameAndType("A", "Dynamic")!!
        assertEquals(listOf("G", 2, "Unilateral", 3, 12, true, 0, null, null), listOf(a.group, a.sortOrder, a.laterality, a.targetSets, a.targetValue, a.isFavorite, a.displayOrder, a.restInterval, a.repDuration))
        val b = database.exerciseDao().getExerciseByNameAndType("B", "Isometric")!!
        assertEquals(listOf(null, null, 4, 90, null), listOf(b.group, b.targetSets, b.displayOrder, b.restInterval, b.repDuration))
        assertEquals(5, database.exerciseDao().getExerciseByNameAndType("C", "Dynamic")!!.repDuration)
        val d = database.exerciseDao().getExerciseByNameAndType("D", "Dynamic")!!
        assertEquals(listOf(true, true, false), listOf(d.distanceTrackingEnabled, d.weightTrackingEnabled, d.assistanceTrackingEnabled))
    }

    @Test fun `a number out of range or unreadable is refused by its line, and makes no group`() = runBlocking {
        val report = transfer.importExercises(
            "# help\n$exerciseHeader\nA,Dynamic,G,0,Bilateral,-3,,false,0,,\nB,Dynamic,G,0,Bilateral,3,many,false,0,,\nC,Dynamic,G,0,Bilateral,3,10,false,0,3601,",
        )
        assertEquals(listOf(R.string.csv_issue_range, R.string.csv_issue_number, R.string.csv_issue_range), report.errors.map { it.res })
        assertEquals(listOf<Any>(3, 4, 5), report.errors.map { it.args.first() })
        assertEquals(0, report.successCount)
        assertNull(database.exerciseGroupDao().getGroupByName("G"))
    }

    @Test fun `an exercise and a group named with a hash come back`() = runBlocking {
        database.exerciseDao().insertExercise(Exercise(name = "#1 Pull", type = "Dynamic"))
        val csv = transfer.exportExercises()
        database.clearAllTables()
        assertEquals(1, transfer.importExercises(csv).successCount)
        assertEquals("#1 Pull", database.exerciseDao().getExerciseByNameAndType("#1 Pull", "Dynamic")?.name)
    }

    @Test fun `record files of 8, 10 and 11 columns read`() = runBlocking {
        database.exerciseDao().insertExercise(Exercise(name = "Push-up", type = "Dynamic"))
        val eight = "$recordHeader\nPush-up,Dynamic,2026-01-01,10:00,1,10,,\"easy, slow\""
        val ten = "$recordHeader,distanceCm,weightG\nPush-up,Dynamic,2026-01-02,10:00,1,10,,,-5,2000"
        val eleven = "$recordHeader,distanceCm,weightG,assistanceG\nPush-up,Dynamic,2026-01-03,10:00,1,10,,,,,3000"
        listOf(eight, ten, eleven).forEach { assertEquals(1, transfer.importRecordsFromCsv(it).successCount) }
        val sets = history().sortedBy { it.date }
        assertEquals(listOf("easy, slow", "", ""), sets.map { it.comment })
        assertEquals(listOf(null, -5, null), sets.map { it.distanceCm })
        assertEquals(listOf(null, 2_000, null), sets.map { it.weightG })
        assertEquals(listOf(null, null, 3_000), sets.map { it.assistanceG })
    }

    @Test fun `a file with a gap in its set numbers adds nothing the second time, and nor does its export`() = runBlocking {
        database.exerciseDao().insertExercise(Exercise(name = "Push-up", type = "Dynamic"))
        val csv = "$recordHeader\nPush-up,Dynamic,2026-01-01,10:00,1,10,,\nPush-up,Dynamic,2026-01-01,10:00,3,8,,"
        assertEquals(2, transfer.importRecordsFromCsv(csv).successCount)
        listOf(csv, transfer.exportRecords()).forEach {
            val again = transfer.importRecordsFromCsv(it)
            assertEquals(0 to 2, again.successCount to again.skippedCount)
        }
        assertEquals(2, history().size)
    }

    @Test fun `a set done on the left alone stays on the left through an export and import`() = runBlocking {
        database.exerciseDao().insertExercise(Exercise(name = "Row", type = "Dynamic", laterality = "Unilateral"))
        val csv = "$recordHeader,distanceCm,weightG\nRow,Dynamic,2026-01-01,10:00,1,,8,\"first\nsecond\",,5000"
        assertEquals(1, transfer.importRecordsFromCsv(csv).successCount)
        val exported = transfer.exportRecords()
        database.clearAllTables()
        database.exerciseDao().insertExercise(Exercise(name = "Row", type = "Dynamic", laterality = "Unilateral"))
        assertEquals(1, transfer.importRecordsFromCsv(exported).successCount)
        val set = history().single()
        assertEquals(listOf(true, 8, null, 5_000, "first\nsecond"), listOf(set.leftOnly, set.valueRight, set.valueLeft, set.weightG, set.comment))
        // An exercise with no sides cannot have a left one alone.
        database.exerciseDao().insertExercise(Exercise(name = "Squat", type = "Dynamic"))
        val refused = transfer.importRecordsFromCsv("$recordHeader\nSquat,Dynamic,2026-01-02,10:00,1,,8,")
        assertEquals(0 to listOf(R.string.csv_issue_record_required), refused.successCount to refused.errors.map { it.res })
    }

    @Test fun `a Strong workout with its note on the first row is one workout, and a left-only set prefills the left`() = runBlocking {
        val strong = "Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE\n" +
            "2026-01-15 10:30:00,Pull,45m,Pull Up,1,0,8,0,0,,Good day,\n2026-01-15 10:30:00,Pull,45m,Pull Up,2,0,6,0,0,,,"
        assertEquals(2, transfer.importForeignWorkouts(strong).successCount)
        assertEquals(1, database.workoutSessionDao().v2OnlyHistoryRows().map { it.sessionStartedAtEpochMillis to it.sessionComment }.distinct().size)
        assertEquals(listOf("Good day", "Good day"), history().map { it.comment })

        val row = Exercise(name = "Row", type = "Dynamic", laterality = "Unilateral")
        database.exerciseDao().insertExercise(row)
        transfer.importRecordsFromCsv("$recordHeader\nRow,Dynamic,2026-01-01,10:00,1,,8,")
        val last = history().filter { it.leftOnly }
        val prefilled = io.github.gonbei774.calisthenicsmemory.ui.screens.startingSets(row, last, prefill = true).single()
        assertEquals("" to "8", prefilled.value to prefilled.valueLeft)
    }
}
