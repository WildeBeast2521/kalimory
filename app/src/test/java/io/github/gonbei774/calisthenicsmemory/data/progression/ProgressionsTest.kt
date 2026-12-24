package io.github.gonbei774.calisthenicsmemory.data.progression

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where the user stands in each chain, from the library and history alone. */
class ProgressionsTest {
    private val pull = Catalogue.chain("pull")!!
    private val negative = Catalogue.step("pull.negative")!!
    private val chinUp = Catalogue.step("pull.chin")!!
    private val oneArm = pull.steps.last()

    private fun exercise(id: Long, catalogId: String?, targetSets: Int? = null, targetValue: Int? = null, laterality: String = "Bilateral") =
        Exercise(id = id, name = "Exercise $id", type = "Dynamic", laterality = laterality, targetSets = targetSets, targetValue = targetValue, catalogId = catalogId)

    private fun set(exerciseId: Long, date: String, value: Int, left: Int? = null, time: String = "08:00", source: HistorySource = HistorySource.V2) =
        HistorySet(source, null, emptyList(), exerciseId, date, time, 1, value, left, "", null, null, null)

    @Test fun `chains without a step in the library are not followed`() {
        assertTrue(Progressions.chains(listOf(exercise(1, null)), emptyList()).isEmpty())
    }

    @Test fun `an untrained chain starts at its easiest step in the library`() {
        val result = Progressions.chains(listOf(exercise(1, chinUp.id), exercise(2, negative.id)), emptyList()).single()

        assertEquals(negative, result.step)
        assertNull(result.lastSession)
        assertEquals(0, result.percent)
        assertFalse(result.mastered)
        assertEquals(pull.steps[pull.steps.indexOf(negative) + 1], result.next)
    }

    @Test fun `the current step is the hardest one trained`() {
        val exercises = listOf(exercise(1, negative.id), exercise(2, chinUp.id), exercise(3, oneArm.id))
        val history = listOf(set(1, "2026-09-01", 5), set(2, "2026-09-03", 4))

        val result = Progressions.chains(exercises, history).single()

        assertEquals(chinUp, result.step)
        assertEquals(listOf(4), result.lastSession!!.values)
    }

    @Test fun `progress counts the best sets up to the standard, from the latest session`() {
        val exercises = listOf(exercise(1, chinUp.id, targetSets = 3, targetValue = 8))
        val history = listOf(
            set(1, "2026-09-01", 8), set(1, "2026-09-01", 8), set(1, "2026-09-01", 8),
            set(1, "2026-09-05", 12), set(1, "2026-09-05", 6), set(1, "2026-09-05", 4), set(1, "2026-09-05", 2),
        )

        val result = Progressions.chains(exercises, history).single()

        // 8 (12 capped) + 6 + 4 of 24.
        assertEquals(75, result.percent)
        assertTrue("met on 1 September", result.mastered)
        assertEquals(listOf(12, 6, 4, 2), result.lastSession!!.values)
    }

    @Test fun `a big first set does not make up for short ones`() {
        val session = StepSession("2026-09-01", "08:00", listOf(16, 8, 0))
        assertFalse(Progressions.meets(session, Standard(3, 8)))
        assertEquals(66, Progressions.percentOf(session, Standard(3, 8)))
    }

    @Test fun `the user's own target is the move-on standard`() {
        assertEquals(Standard(5, 5), Progressions.moveOnFor(exercise(1, chinUp.id, 5, 5), chinUp))
        assertEquals(chinUp.moveOn, Progressions.moveOnFor(exercise(1, chinUp.id), chinUp))
    }

    @Test fun `unilateral sets count the weaker side`() {
        val sessions = Progressions.sessions(listOf(set(1, "2026-09-01", 6, left = 4)), unilateral = true)
        assertEquals(listOf(4), sessions.single().values)
    }

    @Test fun `sets at the same time from different stores are separate sessions`() {
        val sessions = Progressions.sessions(
            listOf(set(1, "2026-09-01", 5, source = HistorySource.LEGACY), set(1, "2026-09-01", 6)),
            unilateral = false,
        )
        assertEquals(2, sessions.size)
    }

    @Test fun `the top step has no next step`() {
        val result = Progressions.chains(listOf(exercise(1, oneArm.id)), emptyList()).single()
        assertNull(result.next)
    }

    @Test fun `a chain the user stopped following is left out`() {
        val exercises = listOf(exercise(1, chinUp.id), exercise(2, "push.full"))
        assertEquals(listOf("push"), Progressions.chains(exercises, emptyList(), unfollowed = setOf("pull")).map { it.chain.id })
    }

    @Test fun `the journey dates when each step was first trained and first met`() {
        val exercises = listOf(exercise(1, negative.id, targetSets = 1, targetValue = 5), exercise(2, chinUp.id), exercise(3, oneArm.id))
        val history = listOf(
            set(1, "2026-08-01", 3), set(1, "2026-08-10", 5), set(1, "2026-08-20", 6),
            set(2, "2026-09-03", 4),
        )

        val journey = Progressions.journey(pull, exercises, history)

        assertEquals(listOf(negative, chinUp), journey.map { it.step })
        assertEquals("2026-08-01", journey[0].firstOn)
        assertEquals("met first on 10 August, not later", "2026-08-10", journey[0].metOn)
        assertEquals("2026-09-03", journey[1].firstOn)
        assertNull(journey[1].metOn)
    }

    @Test fun `the journey is empty for untrained or unlinked chains`() {
        assertTrue(Progressions.journey(pull, listOf(exercise(1, negative.id)), emptyList()).isEmpty())
        assertTrue(Progressions.journey(pull, listOf(exercise(1, null)), listOf(set(1, "2026-08-01", 5))).isEmpty())
    }

    @Test fun `warm-ups never meet a standard and a session of warm-ups only is no session`() {
        val exercises = listOf(exercise(1, negative.id, targetSets = 1, targetValue = 5))
        val warmUps = listOf(set(1, "2026-09-01", 9).copy(warmUp = true))
        val result = Progressions.chains(exercises, warmUps).single()
        assertNull(result.lastSession)
        assertFalse(result.mastered)
        assertTrue(Progressions.journey(pull, exercises, warmUps).isEmpty())
        // The work set in the same session still counts.
        val mixed = warmUps + set(1, "2026-09-01", 6)
        assertEquals(listOf(6), Progressions.chains(exercises, mixed).single().lastSession!!.values)
    }

    @Test fun `assisted sets show and start a step but never meet its standard`() {
        val exercises = listOf(exercise(1, negative.id, targetSets = 1, targetValue = 5))
        val banded = listOf(set(1, "2026-09-01", 9).copy(assistanceG = 20_000))
        val result = Progressions.chains(exercises, banded).single()
        assertEquals(listOf(9), result.lastSession!!.values)
        assertFalse(result.mastered)
        assertEquals(0, result.percent)
        assertEquals("2026-09-01", Progressions.journey(pull, exercises, banded).single().firstOn)
        assertNull(Progressions.journey(pull, exercises, banded).single().metOn)
        // A 0 kg assistance is none, and an unassisted set the same day still counts.
        assertTrue(Progressions.chains(exercises, banded + set(1, "2026-09-01", 6).copy(assistanceG = 0)).single().mastered)
    }

    @Test fun `the last session is listed in the order it was done`() {
        val sets = listOf(2, 1, 4).mapIndexed { i, v -> set(1, "2026-09-01", v).copy(setNumber = i + 1) }
        val session = Progressions.sessions(sets, unilateral = false).single()
        Assert.assertEquals(listOf(2, 1, 4), session.inOrder)
        Assert.assertEquals(listOf(4, 2, 1), session.values)
    }
}
