package io.github.gonbei774.calisthenicsmemory.viewmodel

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SaveProgramTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()

    @After fun close() = database.close()

    @Test fun `an exercise moved out of a loop stays when the loop is deleted`() = runBlocking {
        val push = database.exerciseDao().insertExercise(Exercise(name = "Push-up", type = "Dynamic"))
        val programId = database.programDao().insert(Program(name = "P"))
        val loopId = database.programLoopDao().insert(ProgramLoop(programId = programId, sortOrder = 0, rounds = 3, restBetweenRounds = 60))
        repeat(2) { database.programExerciseDao().insert(ProgramExercise(programId = programId, exerciseId = push, sortOrder = it, sets = 1, targetValue = 5, intervalSeconds = 0, loopId = loopId)) }
        val loops = database.programLoopDao().getLoopsForProgramSync(programId)
        val exercises = database.programExerciseDao().getExercisesForProgramSync(programId)

        // The first is moved out; the second is deleted with the loop.
        ProgramActions(database).saveProgram(
            programId,
            ProgramDraft(
                program = Program(id = programId, name = "P"), name = "P",
                exercises = listOf(exercises[0].copy(loopId = null)), loops = emptyList(),
                originalExercises = exercises, originalLoops = loops,
            ),
        )

        assertEquals(listOf(exercises[0].id to null), database.programExerciseDao().getExercisesForProgramSync(programId).map { it.id to it.loopId })
        assertEquals(emptyList<ProgramLoop>(), database.programLoopDao().getLoopsForProgramSync(programId))
    }
}
