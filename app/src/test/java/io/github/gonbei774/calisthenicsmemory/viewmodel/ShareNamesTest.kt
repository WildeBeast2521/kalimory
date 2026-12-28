package io.github.gonbei774.calisthenicsmemory.viewmodel

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ShareNamesTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()

    @After fun close() = database.close()

    @Test fun `a share of same-named programs and a very long name is one the app accepts`() = runBlocking {
        val exercise = database.exerciseDao().insertExercise(Exercise(name = "x".repeat(130), type = "Dynamic"))
        val programs = List(2) { database.programDao().insert(Program(name = "Push")) } + database.programDao().insert(Program(name = "p".repeat(120)))
        programs.forEach { database.programExerciseDao().insert(ProgramExercise(programId = it, exerciseId = exercise, sortOrder = 0, sets = 1, targetValue = 5, intervalSeconds = 0)) }

        val data = Json.decodeFromString<CommunityShareData>(CommunityShareTransfer(database, { "test" }) {}.exportCommunityShare(programs.toSet(), emptySet(), emptySet()))

        assertEquals(emptyList<ImportIssue>(), validateCommunityShareContent(data))
        assertEquals(listOf("Push", "Push (2)", "p".repeat(100)), data.data.programs.map { it.name })
    }
}
