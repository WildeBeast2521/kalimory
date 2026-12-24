package io.github.gonbei774.calisthenicsmemory.data.progression

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** Today's suggestions, from the library and history alone. */
class SuggestionsTest {
    private val today = LocalDate.of(2026, 10, 1)

    private fun exercise(id: Long, catalogId: String, targetSets: Int? = null, targetValue: Int? = null) =
        Exercise(id = id, name = "Exercise $id", type = "Dynamic", targetSets = targetSets, targetValue = targetValue, catalogId = catalogId)

    private fun session(exerciseId: Long, date: String, vararg values: Int, time: String = "08:00") =
        values.mapIndexed { index, value ->
            HistorySet(HistorySource.V2, null, emptyList(), exerciseId, date, time, index + 1, value, null, "", null, null, null)
        }

    @Test fun `an untrained step starts at its working standard`() {
        val step = Catalogue.step("push.incline")!!
        val suggestion = Suggestions.forDay(today, listOf(exercise(1, step.id)), emptyList()).single()

        assertEquals(SuggestionReason.FirstSession, suggestion.reason)
        assertEquals(step.working, suggestion.target)
    }

    @Test fun `the target adds one rep to the weakest set that counts`() {
        val exercises = listOf(exercise(1, "pull.chin", 3, 8))
        val suggestion = Suggestions.forDay(today, exercises, session(1, "2026-09-28", 7, 6, 6, 3)).single()

        assertEquals(SuggestionReason.Continue(TargetRule.ADD, listOf(7, 6, 6), extraSets = true), suggestion.reason)
        assertEquals(Standard(3, 7), suggestion.target)
        assertEquals(listOf(7, 6, 6, 3), suggestion.lastSession!!.values)
    }

    @Test fun `the target never passes the move-on standard and holds add seconds`() {
        assertEquals(Standard(3, 8), Suggestions.nextTarget(StepSession("d", "t", listOf(9, 8, 8)), Standard(3, 8), ExerciseKind.DYNAMIC))
        assertEquals(Standard(3, 23), Suggestions.nextTarget(StepSession("d", "t", listOf(30, 20, 20)), Standard(3, 30), ExerciseKind.ISOMETRIC))
    }

    @Test fun `a short hold grows by a second, a long one by five`() {
        fun next(moveOn: Int, vararg last: Int) =
            Suggestions.nextTarget(StepSession("d", "t", last.toList()), Standard(3, moveOn), ExerciseKind.ISOMETRIC)
        assertEquals(Standard(3, 4), next(8, 3, 3, 3))      // planche: 8 s standard, 1 s steps
        assertEquals(Standard(3, 4), next(10, 3, 3, 3))     // one-arm handstand
        assertEquals(Standard(3, 25), next(60, 20, 20, 20)) // plank keeps 5 s
        assertEquals(Standard(3, 8), next(8, 7, 7, 7))      // never past the standard
    }

    @Test fun `missing sets are completed before the reps go up`() {
        assertEquals(Standard(3, 5), Suggestions.nextTarget(StepSession("d", "t", listOf(6, 5)), Standard(3, 8), ExerciseKind.DYNAMIC))
    }

    @Test fun `a next step that needs equipment the user does not own is not offered, one already in the library always is`() {
        val mastered = session(1, "2026-09-28", 8, 8, 8)
        val notAdded = listOf(exercise(1, "pull.chin", 3, 8))
        assertEquals(true, Suggestions.forDay(today, notAdded, mastered).single().reason is SuggestionReason.StandardMet)
        assertEquals(
            false,
            (Suggestions.forDay(today, notAdded, mastered, ownedEquipment = setOf(Equipment.PULL_UP_BAR)).single().reason as SuggestionReason.StandardMet).added,
        )
        assertEquals(emptyList<Suggestion>(), Suggestions.forDay(today, notAdded, mastered, ownedEquipment = emptySet()))

        // The user's own exercise is shown whatever the profile says.
        val inLibrary = listOf(exercise(1, "pull.chin", 3, 8), exercise(2, "pull.full"))
        assertEquals(true, (Suggestions.forDay(today, inLibrary, mastered, ownedEquipment = emptySet()).single().reason as SuggestionReason.StandardMet).added)
    }

    @Test fun `a met standard suggests the next step at its working standard`() {
        val next = Catalogue.step("pull.full")!!
        val exercises = listOf(exercise(1, "pull.chin", 3, 8), exercise(2, next.id))
        val suggestion = Suggestions.forDay(today, exercises, session(1, "2026-09-28", 8, 8, 8)).single()

        assertEquals(SuggestionReason.StandardMet(Catalogue.step("pull.chin")!!, "Exercise 1", Standard(3, 8), 1, added = true), suggestion.reason)
        assertEquals(next, suggestion.step)
        assertEquals(2L, suggestion.exercise!!.id)
        assertEquals(next.working, suggestion.target)
    }

    @Test fun `a met standard names the next step even before it is added`() {
        val suggestion = Suggestions.forDay(today, listOf(exercise(1, "pull.chin", 3, 8)), session(1, "2026-09-28", 8, 8, 8)).single()

        assertEquals(false, (suggestion.reason as SuggestionReason.StandardMet).added)
        assertEquals("pull.full", suggestion.step.id)
        assertNull(suggestion.exercise)
    }

    @Test fun `a movement trained today or yesterday rests, and so does its pattern`() {
        // Dip and handstand push-up are both vertical pushes.
        val exercises = listOf(exercise(1, "dip.bench"), exercise(2, "vpush.pike"), exercise(3, "row.incline"))
        val history = session(1, "2026-09-30", 10) + session(3, "2026-09-29", 10)

        val chains = Suggestions.forDay(today, exercises, history).map { it.chain.id }

        assertEquals(listOf("row"), chains)
    }

    @Test fun `the least recently trained chain comes first, untrained before all`() {
        val exercises = listOf(exercise(1, "pull.chin"), exercise(2, "push.full"), exercise(3, "squat.full"))
        val history = session(1, "2026-09-20", 5) + session(2, "2026-09-25", 5)

        assertEquals(listOf("squat", "pull", "push"), Suggestions.forDay(today, exercises, history).map { it.chain.id })
    }

    @Test fun `a dismissed chain is left out for the day`() {
        val exercises = listOf(exercise(1, "pull.chin"), exercise(2, "push.full"))
        assertEquals(listOf("push"), Suggestions.forDay(today, exercises, emptyList(), dismissedChains = setOf("pull")).map { it.chain.id })
    }

    @Test fun `two sessions short of the working standard offer the easier step`() {
        val chin = Catalogue.step("pull.chin")!!
        val history = session(1, "2026-09-20", 2, 2, 1) + session(1, "2026-09-24", 3, 2, 2)

        val suggestion = Suggestions.forDay(today, listOf(exercise(1, chin.id)), history).single()

        assertTrue(Progressions.meets(StepSession("d", "t", listOf(chin.working.value, chin.working.value, chin.working.value)), chin.working))
        assertEquals(Catalogue.step("pull.band"), (suggestion.reason as SuggestionReason.EasierStep).easier)
        // Still a suggestion for the current step: the easier one is only offered.
        assertEquals(chin, suggestion.step)
    }

    @Test fun `an unfollowed chain is not suggested, but its training still rests the pattern`() {
        // Dip is no longer followed, yet a dip yesterday still rests the handstand push-up (both vertical pushes).
        val exercises = listOf(exercise(1, "dip.bench"), exercise(2, "vpush.pike"), exercise(3, "row.incline"))
        val history = session(1, "2026-09-30", 10)

        val chains = Suggestions.forDay(today, exercises, history, unfollowedChains = setOf("dip")).map { it.chain.id }

        assertEquals(listOf("row"), chains)
    }

    @Test fun `mobility needs no rest day, but is not repeated the same day`() {
        val exercises = listOf(exercise(1, "flex_lower.deep_squat"), exercise(2, "flex_upper.puppy"))
        val history = session(1, "2026-09-30", 30) + session(2, "2026-10-01", 30)

        // Lower body mobility was trained yesterday and is suggested again; shoulder mobility was trained today.
        assertEquals(listOf("flex_lower"), Suggestions.forDay(today, exercises, history).map { it.chain.id })
    }

    @Test fun `balance work needs no rest day either, but is not repeated the same day`() {
        val chains = { date: String ->
            Suggestions.forDay(today, listOf(exercise(1, "balance.single_stance")), session(1, date, 30)).map { it.chain.id }
        }
        assertTrue("balance yesterday is suggested again", "balance" in chains("2026-09-30"))
        assertFalse("balance today is left out", "balance" in chains("2026-10-01"))
    }

    @Test fun `a warm-up rests nothing and does not change the target`() {
        val exercises = listOf(exercise(1, "dip.bench"), exercise(3, "row.incline"))
        val warmUp = session(1, "2026-09-30", 5).map { it.copy(warmUp = true) }
        val chains = Suggestions.forDay(today, exercises, warmUp).map { it.chain.id }
        assertTrue("a warm-up yesterday does not rest the dip: $chains", "dip" in chains)
    }

    private fun reasonFor(exercise: Exercise, history: List<HistorySet>) =
        Suggestions.forDay(today, listOf(exercise), history).single().reason

    @Test fun `the rule says what the last session showed`() {
        val chin = exercise(1, "pull.chin", 3, 8)
        assertEquals(SuggestionReason.Continue(TargetRule.REACH, listOf(8, 8, 7), false), reasonFor(chin, session(1, "2026-09-28", 8, 8, 7)))
        assertEquals(SuggestionReason.Continue(TargetRule.FINISH_SETS, listOf(6, 5), false), reasonFor(chin, session(1, "2026-09-28", 6, 5)))
        assertEquals(SuggestionReason.Continue(TargetRule.ADD, listOf(7, 6, 6), true), reasonFor(chin, session(1, "2026-09-28", 7, 6, 6, 3)))
    }

    @Test fun `sets with assistance that reach the standard ask for the same without it`() {
        val assisted = session(1, "2026-09-28", 8, 8, 8).map { it.copy(assistanceG = 10_000) }
        assertEquals(SuggestionReason.Continue(TargetRule.WITHOUT_ASSISTANCE, listOf(8, 8, 8), false), reasonFor(exercise(1, "pull.chin", 3, 8), assisted))
    }

    @Test fun `a met standard counts the sessions that met it`() {
        val exercises = listOf(exercise(1, "pull.chin", 3, 8), exercise(2, "pull.full"))
        val twice = session(1, "2026-09-20", 8, 8, 8) + session(1, "2026-09-24", 9, 8, 8)
        val reason = Suggestions.forDay(today, exercises, twice).single().reason as SuggestionReason.StandardMet
        assertEquals(2, reason.sessions)
        assertEquals("Exercise 1", reason.metName)
    }

    @Test fun `warm-up sets do not make a step trained`() {
        val warmUp = session(1, "2026-09-28", 10).map { it.copy(warmUp = true) }
        assertEquals(SuggestionReason.FirstSession, reasonFor(exercise(1, "push.incline"), warmUp))
    }

    private val chin = exercise(1, "pull.chin", 3, 8)
    private fun stalledHistory(vararg sessions: IntArray) =
        sessions.flatMapIndexed { i, values -> session(1, "2026-09-%02d".format(10 + i * 4), *values) }

    @Test fun `three sessions without gain are a stall and offer the working standard`() {
        val history = stalledHistory(intArrayOf(7, 6, 6), intArrayOf(7, 6, 5), intArrayOf(6, 6, 6))
        val suggestion = Suggestions.forDay(today, listOf(chin), history).single()
        assertEquals(SuggestionReason.Stalled(listOf(7, 6, 6), Catalogue.step("pull.chin")!!.working), suggestion.reason)
        assertEquals(Standard(3, 7), suggestion.target)
    }

    @Test fun `any gain in the last two sessions is not a stall`() {
        val history = stalledHistory(intArrayOf(7, 6, 6), intArrayOf(7, 6, 5), intArrayOf(7, 7, 6))
        assertTrue(reasonFor(chin, history) is SuggestionReason.Continue)
    }

    @Test fun `more added weight at the same reps is progress, not a stall`() {
        fun withLoads(vararg loads: Int) =
            stalledHistory(intArrayOf(7, 6, 6), intArrayOf(7, 6, 5), intArrayOf(6, 6, 6)).map {
                it.copy(weightG = loads[(it.date.takeLast(2).toInt() - 10) / 4])
            }
        assertTrue(reasonFor(chin, withLoads(5_000, 7_500, 10_000)) is SuggestionReason.Continue)
        // The same reps at one unchanged load are still a stall.
        assertTrue(reasonFor(chin, withLoads(5_000, 5_000, 5_000)) is SuggestionReason.Stalled)
    }

    @Test fun `two sessions are not enough for a stall`() {
        assertTrue(reasonFor(chin, stalledHistory(intArrayOf(7, 6, 6), intArrayOf(7, 6, 6))) is SuggestionReason.Continue)
    }

    @Test fun `assisted sessions are never judged a stall`() {
        val history = stalledHistory(intArrayOf(7, 6, 6), intArrayOf(7, 6, 5), intArrayOf(6, 6, 6)).map { it.copy(assistanceG = 5_000) }
        assertFalse(reasonFor(chin, history) is SuggestionReason.Stalled)
    }

    @Test fun `after a lighter session at the working standard the stall does not repeat`() {
        val history = stalledHistory(intArrayOf(7, 6, 6), intArrayOf(7, 6, 5), intArrayOf(6, 6, 6), intArrayOf(4, 4, 4))
        assertEquals(SuggestionReason.Continue(TargetRule.ADD, listOf(4, 4, 4), false), reasonFor(chin, history))
    }

    @Test fun `warm-up sets do not count toward a stall`() {
        val real = stalledHistory(intArrayOf(7, 6, 6), intArrayOf(7, 6, 5))
        val warmUps = session(1, "2026-09-26", 9, 9, 9).map { it.copy(warmUp = true) }
        assertTrue(reasonFor(chin, real + warmUps) is SuggestionReason.Continue)
    }

    @Test fun `all lists a followed chain even when it was trained today, and leaves an unfollowed one out`() {
        val exercises = listOf(exercise(1, "pull.chin", 3, 8), exercise(2, "push.full"))
        val history = session(1, "2026-10-01", 6, 6, 6)

        assertEquals(setOf("pull", "push"), Suggestions.all(exercises, history).map { it.chain.id }.toSet())
        assertEquals(emptyList<Suggestion>(), Suggestions.forDay(today, exercises.take(1), history))
        assertEquals(listOf("push"), Suggestions.all(exercises, history, unfollowedChains = setOf("pull")).map { it.chain.id })
    }

    @Test fun `a program's exercises are each suggested a target, the easier one kept beside a harder one too`() {
        val easier = exercise(1, "pull.chin", 3, 8)
        val current = exercise(2, "pull.full", 3, 8)
        val own = Exercise(id = 3, name = "Own", type = "Dynamic")
        val history = session(1, "2026-09-28", 6, 6, 6) + session(2, "2026-09-28", 4, 4, 4) + session(3, "2026-09-28", 5)
        val library = listOf(easier, current, own)

        val suggestions = Suggestions.forProgram(listOf(easier, current, own, easier), library, history)

        assertEquals(mapOf(1L to Standard(3, 7), 2L to Standard(3, 5)), suggestions.mapValues { it.value.target })
        assertEquals(Suggestions.all(library, history).single(), suggestions[2L])
        assertEquals(emptyMap<Long, Suggestion>(), Suggestions.forProgram(listOf(easier), library, history, unfollowedChains = setOf("pull")))
        // Its standard is met and a harder step follows: nothing more to aim for here.
        assertEquals(emptyMap<Long, Suggestion>(), Suggestions.forProgram(listOf(easier), listOf(easier), session(1, "2026-09-28", 8, 8, 8)))
    }

    private fun nextSteps(
        planned: List<Exercise>, library: List<Exercise>, history: List<HistorySet>, unfollowed: Set<String> = emptySet(), owned: Set<Equipment>? = null,
    ) = Suggestions.nextSteps(planned, planned.map { it.id }.toSet(), library, history, unfollowed, owned)

    @Test fun `a program's exercise whose standard is met is offered its next step, added or not`() {
        val chin = exercise(1, "pull.chin", 3, 8)
        val full = exercise(2, "pull.full", 3, 8)
        val met = session(1, "2026-09-28", 8, 8, 8)
        val working = Catalogue.step("pull.full")!!.working

        assertEquals(emptyMap<Long, Suggestion>(), nextSteps(listOf(chin), listOf(chin), session(1, "2026-09-28", 8, 8, 7)))
        val toAdd = nextSteps(listOf(chin, chin), listOf(chin), met).getValue(1)
        assertEquals(listOf("pull.full", null, working), listOf(toAdd.step.id, toAdd.exercise, toAdd.target))
        assertEquals(full, nextSteps(listOf(chin), listOf(chin, full), met).getValue(1).exercise)
        assertEquals(emptyMap<Long, Suggestion>(), nextSteps(listOf(chin), listOf(chin), met, unfollowed = setOf("pull")))
    }

    @Test fun `a next step that needs equipment the user lacks is offered only when it is already theirs`() {
        val chin = exercise(1, "pull.chin", 3, 8)
        val met = session(1, "2026-09-28", 8, 8, 8)
        assertEquals(emptyMap<Long, Suggestion>(), nextSteps(listOf(chin), listOf(chin), met, owned = emptySet()))
        assertEquals(setOf(1L), nextSteps(listOf(chin), listOf(chin, exercise(2, "pull.full")), met, owned = emptySet()).keys)
    }

    @Test fun `a next step trained outside the program goes on from its last session, or leads on once met`() {
        val chin = exercise(1, "pull.chin", 3, 8)
        val library = listOf(chin, exercise(2, "pull.full", 3, 8))
        val met = session(1, "2026-09-20", 8, 8, 8)

        assertEquals(Standard(3, 6), nextSteps(listOf(chin), library, met + session(2, "2026-09-28", 5, 5, 5)).getValue(1).target)
        val further = nextSteps(listOf(chin), library, met + session(2, "2026-09-28", 8, 8, 8)).getValue(1)
        assertEquals("pull.l_sit_pull", further.step.id)
        // Met as well, but the step after it cannot be offered: it stays at its standard, not back at its start.
        val bothMet = met + session(2, "2026-09-28", 8, 8, 8)
        val lSit = exercise(3, "pull.l_sit_pull")
        listOf(
            nextSteps(listOf(chin), library, bothMet, owned = emptySet()),
            nextSteps(listOf(chin, lSit), library + lSit, bothMet),
        ).forEach { assertEquals(2L to Standard(3, 8), it.getValue(1).exercise!!.id to it.getValue(1).target) }
        // Already in the program beside the easier one: nothing to offer.
        assertEquals(emptyMap<Long, Suggestion>(), nextSteps(library, library, met + session(2, "2026-09-28", 5, 5, 5)))
    }
}
