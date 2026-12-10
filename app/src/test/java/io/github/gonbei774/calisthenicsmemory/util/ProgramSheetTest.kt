package io.github.gonbei774.calisthenicsmemory.util

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A printed program lists what the program runs, in the order it runs, with boxes to tick. */
class ProgramSheetTest {
    private fun exercise(id: Long, name: String, type: String = "Dynamic", laterality: String = "Bilateral") =
        Exercise(id = id, name = name, type = type, laterality = laterality)

    private fun pe(id: Long, exerciseId: Long, order: Int, sets: Int = 3, target: Int = 10, rest: Int = 60, loop: Long? = null) =
        ProgramExercise(id = id, programId = 1, exerciseId = exerciseId, sortOrder = order, sets = sets, targetValue = target, intervalSeconds = rest, loopId = loop)

    private fun loop(id: Long, order: Int, rounds: Int = 3, rest: Int = 90) =
        ProgramLoop(id = id, programId = 1, sortOrder = order, rounds = rounds, restBetweenRounds = rest)

    @Test fun `a plain exercise has one box per set`() {
        val items = programSheet(listOf(pe(1, 1, 0, sets = 4) to exercise(1, "Push-up")), emptyList())
        val single = items.single() as SheetItem.Single
        assertEquals("Push-up", single.row.name)
        assertEquals(4, single.boxes)
        assertFalse(single.row.isHold)
    }

    @Test fun `a hold is timed and a one-sided exercise says so`() {
        val items = programSheet(
            listOf(
                pe(1, 1, 0, target = 30) to exercise(1, "Plank", type = "Isometric"),
                pe(2, 2, 1) to exercise(2, "Pistol", laterality = "Unilateral"),
            ),
            emptyList(),
        )
        assertTrue((items[0] as SheetItem.Single).row.isHold)
        assertTrue((items[1] as SheetItem.Single).row.oneSided)
    }

    @Test fun `a loop has one box per round and its exercises in order`() {
        val items = programSheet(
            listOf(
                pe(2, 2, 1, loop = 7) to exercise(2, "Row"),
                pe(1, 1, 0, loop = 7) to exercise(1, "Squat"),
                pe(3, 3, 2, loop = 7) to exercise(3, "Dip"),
            ),
            listOf(loop(7, 0, rounds = 3)),
        )
        val block = items.single() as SheetItem.Loop
        assertEquals(3, block.boxes)
        assertEquals(listOf("Squat", "Row", "Dip"), block.rows.map { it.name })
        assertFalse(block.superset)
    }

    @Test fun `two exercises at one set each make a superset with one box per set`() {
        val items = programSheet(
            listOf(
                pe(1, 1, 0, sets = 1, loop = 7) to exercise(1, "Push-up"),
                pe(2, 2, 1, sets = 1, loop = 7) to exercise(2, "Row"),
            ),
            listOf(loop(7, 0, rounds = 4)),
        )
        val block = items.single() as SheetItem.Loop
        assertTrue(block.superset)
        assertEquals(4, block.boxes)
    }

    @Test fun `a loop with an exercise at two sets is not a superset`() {
        val items = programSheet(
            listOf(pe(1, 1, 0, sets = 2, loop = 7) to exercise(1, "A"), pe(2, 2, 1, sets = 1, loop = 7) to exercise(2, "B")),
            listOf(loop(7, 0)),
        )
        assertFalse((items.single() as SheetItem.Loop).superset)
    }

    @Test fun `an empty loop is left out`() {
        assertTrue(programSheet(listOf(pe(1, 1, 0) to exercise(1, "A")), listOf(loop(7, 1))).size == 1)
    }

    @Test fun `exercises and loops share one order, standalone first on a tie`() {
        val items = programSheet(
            listOf(
                pe(1, 1, 2) to exercise(1, "Last"),
                pe(2, 2, 0, sets = 1, loop = 7) to exercise(2, "In loop"),
                pe(3, 3, 0) to exercise(3, "First"),
                pe(4, 4, 1) to exercise(4, "Middle"),
            ),
            listOf(loop(7, 1)),
        )
        val names = items.map { if (it is SheetItem.Single) it.row.name else "loop" }
        assertEquals(listOf("First", "Middle", "loop", "Last"), names)
    }
}
