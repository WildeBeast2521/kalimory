package io.github.gonbei774.calisthenicsmemory

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStepText
import io.github.gonbei774.calisthenicsmemory.viewmodel.ProgramActions
import io.github.gonbei774.calisthenicsmemory.viewmodel.ProgramDraft
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Programs and interval programs are copied, deleted and reordered whole. */
@RunWith(AndroidJUnit4::class)
class ProgramActionsTest {
    private val database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
    private val actions = ProgramActions(database)

    @After
    fun close() = database.close()

    private suspend fun exercise(name: String) = database.exerciseDao().insertExercise(Exercise(name = name, type = "Dynamic"))

    @Test
    fun aCopyKeepsEveryExerciseInItsOwnCopiedLoop() = runBlocking {
        val pushUp = exercise("Push-up")
        val squat = exercise("Squat")
        val program = database.programDao().insert(Program(name = "Full body"))
        val loop = database.programLoopDao().insert(ProgramLoop(programId = program, sortOrder = 0, rounds = 3, restBetweenRounds = 60))
        val pes = database.programExerciseDao()
        pes.insert(ProgramExercise(programId = program, exerciseId = pushUp, sortOrder = 0, sets = 3, targetValue = 10, intervalSeconds = 90, loopId = loop))
        pes.insert(ProgramExercise(programId = program, exerciseId = squat, sortOrder = 1, sets = 2, targetValue = 15, intervalSeconds = 60))

        val copy = actions.duplicateProgram(program, "(copy)")!!

        assertEquals("Full body (copy)", database.programDao().getProgramById(copy)!!.name)
        val copiedLoop = database.programLoopDao().getLoopsForProgramSync(copy).single()
        assertEquals(3, copiedLoop.rounds)
        val copied = pes.getExercisesForProgramSync(copy)
        assertEquals(listOf(pushUp, squat), copied.map { it.exerciseId })
        assertEquals(listOf(copiedLoop.id, null), copied.map { it.loopId })
        // The original is untouched.
        assertEquals(loop, pes.getExercisesForProgramSync(program).first().loopId)
    }

    @Test
    fun aDeletedProgramTakesItsToDoWithIt() = runBlocking {
        val program = database.programDao().insert(Program(name = "Upper body"))
        val interval = database.intervalProgramDao().insert(IntervalProgram(name = "Core", workSeconds = 30, restSeconds = 15, rounds = 4, roundRestSeconds = 0))
        val todos = database.todoTaskDao()
        todos.insert(TodoTask(type = TodoTask.TYPE_PROGRAM, referenceId = program, sortOrder = 0))
        todos.insert(TodoTask(type = TodoTask.TYPE_INTERVAL, referenceId = interval, sortOrder = 1))

        actions.deleteProgram(program)
        actions.deleteIntervalProgram(interval)

        assertNull(database.programDao().getProgramById(program))
        assertNull(database.intervalProgramDao().getProgramById(interval))
        assertNull(todos.getTaskByReference(TodoTask.TYPE_PROGRAM, program))
        assertNull(todos.getTaskByReference(TodoTask.TYPE_INTERVAL, interval))
    }

    @Test
    fun anIntervalCopyKeepsItsSettingsAndExercises() = runBlocking {
        val plank = exercise("Plank")
        val burpee = exercise("Burpee")
        val interval = database.intervalProgramDao().insert(IntervalProgram(name = "Tabata", workSeconds = 20, restSeconds = 10, rounds = 8, roundRestSeconds = 60))
        database.intervalProgramExerciseDao().insert(IntervalProgramExercise(programId = interval, exerciseId = plank, sortOrder = 0))
        database.intervalProgramExerciseDao().insert(IntervalProgramExercise(programId = interval, exerciseId = burpee, sortOrder = 1))

        val copy = actions.duplicateIntervalProgram(interval, "(copy)")!!

        val copied = database.intervalProgramDao().getProgramById(copy)!!
        assertEquals(listOf("Tabata (copy)", 20, 10, 8, 60), listOf(copied.name, copied.workSeconds, copied.restSeconds, copied.rounds, copied.roundRestSeconds))
        assertEquals(listOf(plank, burpee), database.intervalProgramExerciseDao().getExercisesForProgramSync(copy).map { it.exerciseId })
        assertNull(actions.duplicateIntervalProgram(-1, "(copy)"))
    }

    @Test
    fun movingAnExerciseRenumbersTheProgram() = runBlocking {
        val program = database.programDao().insert(Program(name = "Legs"))
        val ids = listOf("A", "B", "C").mapIndexed { i, name ->
            database.programExerciseDao().insert(
                ProgramExercise(programId = program, exerciseId = exercise(name), sortOrder = i, sets = 1, targetValue = 5, intervalSeconds = 60)
            )
        }

        actions.moveProgramExercise(program, 0, 2)
        actions.moveProgramExercise(program, 5, 0) // Out of range: nothing changes.

        val after = database.programExerciseDao().getExercisesForProgramSync(program)
        assertEquals(listOf(ids[1], ids[2], ids[0]), after.map { it.id })
        assertEquals(listOf(0, 1, 2), after.map { it.sortOrder })
    }

    @Test
    fun anEditIsAppliedOnceWithItsNewLoopMapped() = runBlocking {
        val pushUp = exercise("Push-up")
        val squat = exercise("Squat")
        val program = database.programDao().insert(Program(name = "Old name"))
        val kept = database.programExerciseDao().insert(
            ProgramExercise(programId = program, exerciseId = pushUp, sortOrder = 0, sets = 3, targetValue = 10, intervalSeconds = 60)
        )
        val original = database.programExerciseDao().getExercisesForProgramSync(program)
        // The editor adds a loop and an exercise inside it, both with temporary ids.
        val newLoop = ProgramLoop(id = 9_000, programId = program, sortOrder = 1, rounds = 2, restBetweenRounds = 30)
        val added = ProgramExercise(id = 9_001, programId = program, exerciseId = squat, sortOrder = 1, sets = 2, targetValue = 15, intervalSeconds = 45, loopId = 9_000)
        val draft = ProgramDraft(
            program = database.programDao().getProgramById(program),
            name = "New name",
            originalLoops = emptyList(),
            loops = listOf(newLoop),
            originalExercises = original,
            exercises = original + added,
        )

        actions.saveProgram(program, draft)

        assertEquals("New name", database.programDao().getProgramById(program)!!.name)
        val loop = database.programLoopDao().getLoopsForProgramSync(program).single()
        val saved = database.programExerciseDao().getExercisesForProgramSync(program)
        assertEquals(kept, saved.first().id) // The existing exercise is kept, not re-added.
        assertEquals(listOf(null, loop.id), saved.map { it.loopId })
        assertEquals(2, saved.size)
    }

    @Test
    fun aNewProgramIsSavedWithItsLoop() = runBlocking {
        val plank = exercise("Plank")
        val draft = ProgramDraft(
            program = null,
            name = "Core",
            originalLoops = emptyList(),
            loops = listOf(ProgramLoop(id = 5, programId = 0, sortOrder = 0, rounds = 3, restBetweenRounds = 60)),
            originalExercises = emptyList(),
            exercises = listOf(ProgramExercise(id = 6, programId = 0, exerciseId = plank, sortOrder = 0, sets = 1, targetValue = 30, intervalSeconds = 60, loopId = 5)),
        )

        actions.saveProgram(null, draft)

        val program = database.programDao().getProgramByName("Core")!!
        val loop = database.programLoopDao().getLoopsForProgramSync(program.id).single()
        assertEquals(loop.id, database.programExerciseDao().getExercisesForProgramSync(program.id).single().loopId)
    }

    @Test
    fun aNewLoopKeepsItsPlaceAmongTheExercises() = runBlocking {
        val squat = exercise("Squat")
        val plank = exercise("Plank")
        val lunge = exercise("Lunge")
        // Squat, then the loop (position 1), then lunge: the loop must not jump to the top.
        val draft = ProgramDraft(
            program = null,
            name = "Order",
            originalLoops = emptyList(),
            loops = listOf(ProgramLoop(id = 5, programId = 0, sortOrder = 1, rounds = 3, restBetweenRounds = 60)),
            originalExercises = emptyList(),
            exercises = listOf(
                ProgramExercise(id = 1, programId = 0, exerciseId = squat, sortOrder = 0, sets = 3, targetValue = 10, intervalSeconds = 60),
                ProgramExercise(id = 6, programId = 0, exerciseId = plank, sortOrder = 0, sets = 1, targetValue = 30, intervalSeconds = 0, loopId = 5),
                ProgramExercise(id = 2, programId = 0, exerciseId = lunge, sortOrder = 2, sets = 3, targetValue = 10, intervalSeconds = 60),
            ),
        )

        actions.saveProgram(null, draft)

        val program = database.programDao().getProgramByName("Order")!!
        assertEquals(1, database.programLoopDao().getLoopsForProgramSync(program.id).single().sortOrder)
    }

    @Test
    fun aSaveThatFailsPartWayChangesNothing() = runBlocking {
        val pushUp = exercise("Push-up")
        val program = database.programDao().insert(Program(name = "Keep me"))
        database.programExerciseDao().insert(ProgramExercise(programId = program, exerciseId = pushUp, sortOrder = 0, sets = 3, targetValue = 10, intervalSeconds = 60))
        val original = database.programExerciseDao().getExercisesForProgramSync(program)
        // The second new exercise names no exercise, so its insert fails after the rename and the first insert.
        val draft = ProgramDraft(
            program = database.programDao().getProgramById(program),
            name = "Renamed",
            originalLoops = emptyList(),
            loops = emptyList(),
            originalExercises = original,
            exercises = original + listOf(
                ProgramExercise(id = 9_001, programId = program, exerciseId = pushUp, sortOrder = 1, sets = 1, targetValue = 5, intervalSeconds = 60),
                ProgramExercise(id = 9_002, programId = program, exerciseId = 999_999, sortOrder = 2, sets = 1, targetValue = 5, intervalSeconds = 60),
            ),
        )

        assertThrows(SQLiteConstraintException::class.java) { runBlocking { actions.saveProgram(program, draft) } }

        assertEquals("Keep me", database.programDao().getProgramById(program)!!.name)
        assertEquals(original, database.programExerciseDao().getExercisesForProgramSync(program))
    }

    @Test
    fun aProgramJoinsTheRotationAtTheEndAndLeavesWithoutMovingTheOthers() = runBlocking {
        val a = database.programDao().insert(Program(name = "A"))
        val b = database.programDao().insert(Program(name = "B"))
        val c = database.programDao().insert(Program(name = "C"))
        actions.addToRotation(b)
        actions.addToRotation(a)
        actions.addToRotation(b) // already in: keeps its place
        assertEquals(0, database.programDao().getProgramById(b)!!.rotationOrder)
        assertEquals(1, database.programDao().getProgramById(a)!!.rotationOrder)
        assertNull(database.programDao().getProgramById(c)!!.rotationOrder)

        actions.removeFromRotation(b)
        assertNull(database.programDao().getProgramById(b)!!.rotationOrder)
        assertEquals(1, database.programDao().getProgramById(a)!!.rotationOrder)
    }

    @Test
    fun aCopyIsNotInTheRotation() = runBlocking {
        val program = database.programDao().insert(Program(name = "A", rotationOrder = 0))
        val copy = actions.duplicateProgram(program, "(copy)")!!
        assertNull(database.programDao().getProgramById(copy)!!.rotationOrder)
    }

    @Test
    fun aNextStepTakesItsPlaceOnlyWhenAskedAndNeverUnderAnotherStepsName() = runBlocking {
        val step = Catalogue.step("pull.full")!!
        val text = CatalogueStepText("Pull-up", "", "Pull")
        val chin = exercise("Chin-up")
        val program = database.programDao().insert(Program(name = "Pull"))
        val loop = database.programLoopDao().insert(ProgramLoop(programId = program, sortOrder = 0, rounds = 3, restBetweenRounds = 60))
        val pes = database.programExerciseDao()
        val ids = (0..1).map {
            pes.insert(ProgramExercise(programId = program, exerciseId = chin, sortOrder = it, sets = 2, targetValue = 8, intervalSeconds = 45, loopId = loop))
        }
        val before = pes.getExercisesForProgramSync(program)

        // The name belongs to another step: nothing changes.
        val taken = database.exerciseDao().insertExercise(Exercise(name = "Pull-up", type = "Dynamic", catalogId = "pull.archer"))
        assertNull(actions.takeNextStep(step, text, 5, ids[1]))
        assertEquals(before, pes.getExercisesForProgramSync(program))
        database.exerciseDao().updateExercise(database.exerciseDao().getExerciseById(taken)!!.copy(name = "Archer"))

        val today = actions.takeNextStep(step, text, 5, null)!!
        assertEquals("pull.full", today.catalogId)
        assertEquals(before, pes.getExercisesForProgramSync(program))

        // The same exercise is in the other place too, which stays.
        assertEquals(today, actions.takeNextStep(step, text, 5, ids[1]))
        assertEquals(listOf(before[0], before[1].copy(exerciseId = today.id, targetValue = 5)), pes.getExercisesForProgramSync(program))
    }
}
