package io.github.gonbei774.calisthenicsmemory

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.viewmodel.LibraryActions
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Moving an exercise within its group, on a real database. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExerciseReorderTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java).allowMainThreadQueries().build()
    private val library = LibraryActions(database)

    @Before fun seed() = runBlocking {
        // Ties and gaps in the stored order, as an import can leave them.
        listOf("A" to 0, "B" to 5, "C" to 5, "D" to 9).forEach { (name, order) ->
            database.exerciseDao().insertExercise(Exercise(name = name, type = "Dynamic", group = "Push", displayOrder = order))
            database.exerciseDao().insertExercise(Exercise(name = "free $name", type = "Dynamic", displayOrder = order))
        }
    }

    @After fun close() = database.close()

    private fun push() = runBlocking { database.exerciseDao().getExercisesByGroup("Push").map { it.name to it.displayOrder } }

    @Test fun `a move renumbers its own group only`() = runBlocking {
        library.moveExercise("Push", 0, 2)
        assertEquals(listOf("B" to 0, "C" to 1, "A" to 2, "D" to 3), push())
        library.moveExercise("Push", 3, 0)
        assertEquals(listOf("D" to 0, "B" to 1, "C" to 2, "A" to 3), push())
        assertEquals(listOf(0, 5, 5, 9), database.exerciseDao().getUngroupedExercises().map { it.displayOrder })

        library.moveExercise(null, 3, 0)
        assertEquals(listOf("free D", "free A", "free B", "free C"), database.exerciseDao().getUngroupedExercises().map { it.name })
    }

    @Test fun `a move out of range or within the favourites changes nothing`() = runBlocking {
        val before = push()
        library.moveExercise("Push", 0, 4)
        library.moveExercise("Push", -1, 0)
        library.moveExercise(TrainingViewModel.FAVORITE_GROUP_KEY, 0, 1)
        assertEquals(before, push())
    }
}
