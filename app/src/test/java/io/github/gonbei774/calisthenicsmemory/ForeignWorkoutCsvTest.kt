package io.github.gonbei774.calisthenicsmemory

import io.github.gonbei774.calisthenicsmemory.viewmodel.ForeignApp
import io.github.gonbei774.calisthenicsmemory.viewmodel.ForeignWorkoutCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Strong and Hevy exports are read at their own start time, weight unit and distance unit. */
class ForeignWorkoutCsvTest {
    private val strong = """Date,Workout Name,Duration,Exercise Name,Set Order,Weight,Reps,Distance,Seconds,Notes,Workout Notes,RPE
2026-01-15 10:30:00,Pull day,45m,Pull Up,1,0,8,0,0,,Felt strong,
2026-01-15 10:30:00,Pull day,45m,Pull Up,2,10,6,0,0,,Felt strong,
2026-01-15 10:30:00,Pull day,45m,Plank,1,0,0,0,60,,Felt strong,
2026-01-15 10:30:00,Pull day,45m,Rest,1,0,0,0,0,,Felt strong,
"""
    private val hevy = """"title","start_time","end_time","description","exercise_title","superset_id","exercise_notes","set_index","set_type","weight_lbs","reps","distance_km","duration_seconds","rpe"
"Legs","15 Jan 2026, 18:05","15 Jan 2026, 19:00","","Pistol Squat","","","0","warmup","","5","","","",
"Legs","15 Jan 2026, 18:05","15 Jan 2026, 19:00","","Pistol Squat","","","1","normal","22","5","","","",
"""

    @Test
    fun readsStrongSetsAndSkipsRowsWithoutRepsOrTime() {
        val file = ForeignWorkoutCsv.parse(strong)!!
        assertEquals(ForeignApp.STRONG, file.app)
        assertEquals(3, file.sets.size)
        assertEquals(1, file.unreadable.size)
        val second = file.sets[1]
        assertEquals("2026-01-15", second.date); assertEquals("10:30", second.time)
        assertEquals(10_000, second.weightG); assertEquals(6, second.reps)
        assertNull(file.sets[0].weightG)
        assertEquals(60, file.sets[2].seconds); assertEquals("Felt strong", file.sets[2].comment)
    }

    @Test
    fun readsHevyPoundsAndWarmUps() {
        val file = ForeignWorkoutCsv.parse(hevy)!!
        assertEquals(ForeignApp.HEVY, file.app)
        assertEquals(listOf(true, false), file.sets.map { it.warmUp })
        assertEquals("18:05", file.sets[0].time)
        assertEquals(9_979, file.sets[1].weightG) // 22 lb
    }

    @Test
    fun ignoresFilesFromElsewhere() {
        assertNull(ForeignWorkoutCsv.detect("exerciseName,exerciseType,date\n"))
        assertNull(ForeignWorkoutCsv.parse("a,b\n1,2\n"))
    }

    @Test
    fun theImportScreenTakesTheseFilesForWorkoutsNotBodyWeights() {
        assertEquals(io.github.gonbei774.calisthenicsmemory.viewmodel.CsvType.RECORDS, io.github.gonbei774.calisthenicsmemory.ui.screens.detectCsvType(strong))
    }

    private val fitNotes = """Date,Exercise,Category,Weight (lbs),Reps,Distance,Distance Unit,Time
2026-01-15,Pull Up,Back,0,8,,,
2026-01-15,Plank,Abs,,0,,,01:30
2026-01-15,Run,Cardio,,0,2,km,00:12:00
"""

    @Test
    fun readsFitNotesByDayWithClockTimesAndDistanceUnits() {
        val file = ForeignWorkoutCsv.parse(fitNotes)!!
        assertEquals(ForeignApp.FITNOTES, file.app)
        assertEquals(3, file.sets.size)
        assertEquals(listOf(true, true, true), file.sets.map { it.dayOnly })
        assertEquals("00:00", file.sets[0].time)
        assertEquals(90, file.sets[1].seconds)
        assertEquals(720, file.sets[2].seconds); assertEquals(200_000, file.sets[2].distanceCm)
        assertEquals(io.github.gonbei774.calisthenicsmemory.viewmodel.CsvType.RECORDS, io.github.gonbei774.calisthenicsmemory.ui.screens.detectCsvType(fitNotes))
    }
}
