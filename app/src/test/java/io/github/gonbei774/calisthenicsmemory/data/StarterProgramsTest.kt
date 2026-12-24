package io.github.gonbei774.calisthenicsmemory.data

import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.data.progression.Progressions
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySource
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The starters only name real catalogue steps, can always be filled, and have their words in every language. */
class StarterProgramsTest {
    private val slots = StarterPrograms.all.flatMap { it.days }.flatMap { it.items }.flatMap { it.slots }

    @Test fun `every step named exists and is offered`() {
        slots.flatten().forEach { id ->
            val step = Catalogue.step(id)
            assertNotNull("unknown step $id", step)
            assertTrue("$id is retired", !step!!.retired)
        }
    }

    @Test fun `the last step of every slot needs no equipment`() {
        slots.forEach { assertTrue("${it.last()} needs equipment", Catalogue.step(it.last())!!.equipment.isEmpty()) }
    }

    @Test fun `every slot resolves for no profile, an empty one, each single item and all of it`() {
        val profiles = listOf<Set<Equipment>?>(null, emptySet(), Equipment.entries.toSet()) + Equipment.entries.map { setOf(it) }
        profiles.forEach { owned -> slots.forEach { StarterPrograms.resolve(it, owned) } }
    }

    @Test fun `an unset profile is treated as owning nothing`() {
        slots.forEach { assertTrue(StarterPrograms.resolve(it, null).equipment.isEmpty()) }
    }

    @Test fun `a day uses each step once and a superset is a distinct pair`() {
        StarterPrograms.all.flatMap { it.days }.forEach { day ->
            Equipment.entries.map { setOf(it) }.plus(listOf<Set<Equipment>?>(null, Equipment.entries.toSet())).forEach { owned ->
                val steps = day.items.flatMap { item -> item.slots.map { StarterPrograms.resolve(it, owned).id } }
                assertEquals("repeated step in a day", steps.size, steps.toSet().size)
            }
        }
        StarterPrograms.all.flatMap { it.days }.flatMap { it.items }.filter { it.slots.size > 1 }.forEach { assertEquals(2, it.slots.size) }
    }

    @Test fun `a program has an id of its own`() {
        assertEquals(StarterPrograms.all.size, StarterPrograms.all.map { it.id }.toSet().size)
    }

    /** The step ids of a starter's [day] for someone who did three sets of each value in [done], all steps being in their library. */
    private fun atYourStep(
        id: String, vararg done: Pair<String, Int>, day: Int = 0, owned: Set<Equipment>? = null, unfollowed: Set<String> = emptySet(), warmUp: Boolean = false,
    ): List<List<String>> {
        val exercises = Catalogue.chains.flatMap { it.steps }.mapIndexed { index, step ->
            Exercise(id = index + 1L, name = step.id, type = "Dynamic", catalogId = step.id)
        }
        val history = done.flatMap { (step, value) ->
            val exercise = exercises.first { it.catalogId == step }.id
            (1..3).map { HistorySet(HistorySource.V2, null, emptyList(), exercise, "2026-09-01", "08:00", it, value, null, "", null, null, null, warmUp = warmUp) }
        }
        val starter = StarterPrograms.all.first { it.id == id }
        return StarterPrograms.atYourStep(starter.days[day], owned, Progressions.chains(exercises, history, unfollowed)).map { item -> item.map { it.id } }
    }

    private fun starterSteps(id: String, day: Int = 0, owned: Set<Equipment>? = null) =
        StarterPrograms.all.first { it.id == id }.days[day].items.map { item -> item.slots.map { StarterPrograms.resolve(it, owned).id } }

    @Test fun `with nothing trained every starter keeps its own steps`() {
        StarterPrograms.all.forEach { starter ->
            starter.days.indices.forEach { day -> assertEquals(starterSteps(starter.id, day), atYourStep(starter.id, day = day)) }
        }
        assertEquals("a warm-up is no history", starterSteps("full_body"), atYourStep("full_body", "push.archer" to 5, warmUp = true))
        assertEquals("a chain no longer followed", starterSteps("full_body"), atYourStep("full_body", "push.archer" to 5, unfollowed = setOf("push")))
    }

    @Test fun `only the trained chain moves, up or down, to the step being worked`() {
        assertEquals(starterSteps("full_body").map { if (it == listOf("push.knee")) listOf("push.archer") else it }, atYourStep("full_body", "push.archer" to 5))
        assertEquals("push.wall", atYourStep("ppl", "push.wall" to 12)[0].single())
        assertEquals("a superset too", listOf("push.archer", "floor_pull.y_raise"), atYourStep("superset", "push.archer" to 5)[0])
    }

    @Test fun `a met standard moves to the next step`() {
        assertEquals("push.full", atYourStep("full_body", "push.knee" to 15)[1].single())
    }

    @Test fun `a step that needs something not owned gives way to an easier one`() {
        // After the diamond push-up comes the decline push-up, on a bench.
        assertEquals("push.diamond", atYourStep("full_body", "push.diamond" to 10, owned = emptySet())[1].single())
        assertEquals("push.diamond", atYourStep("full_body", "push.diamond" to 10)[1].single())
        assertEquals("push.decline", atYourStep("full_body", "push.diamond" to 10, owned = setOf(Equipment.BENCH))[1].single())
        assertEquals("push.diamond", atYourStep("full_body", "push.decline" to 6, owned = emptySet())[1].single())
        assertEquals("nothing in the chain fits", starterSteps("ppl", 1, emptySet()), atYourStep("ppl", "pull.chin" to 4, day = 1, owned = emptySet()))
    }

    @Test fun `with no profile the bar someone trains on is one they have`() {
        assertEquals("pull.chin", atYourStep("ppl", "pull.chin" to 4, day = 1)[0].single())
    }

    @Test fun `a step already in the day is not used twice`() {
        Catalogue.chains.flatMap { it.steps }.forEach { step ->
            listOf(null, emptySet(), Equipment.entries.toSet()).forEach { owned ->
                StarterPrograms.all.forEach { starter ->
                    starter.days.indices.forEach { day ->
                        val steps = atYourStep(starter.id, step.id to 1, day = day, owned = owned).flatten()
                        assertEquals("${step.id} in ${starter.id} $day", steps.size, steps.toSet().size)
                    }
                }
            }
        }
    }

    private val res = File("src/main/res").let { if (it.exists()) it else File("app/src/main/res") }

    @Test fun `every starter string is in every language`() {
        val keys = listOf(
            "starter_programs_title", "starter_programs_supporting", "starter_programs_intro", "starter_equipment_none",
            "starter_equipment_owned", "starter_at_your_steps", "starter_at_your_steps_supporting", "starter_instead_of", "starter_add", "starter_added", "starter_day_push", "starter_day_pull", "starter_day_legs",
        ) + listOf("full_body", "ppl", "superset", "mobility").flatMap { listOf("starter_${it}_name", "starter_${it}_for") }
        res.listFiles { f -> f.name.startsWith("values") }!!.forEach { dir ->
            val xml = File(dir, "strings.xml").takeIf { it.exists() }?.readText() ?: return@forEach
            if (!xml.contains("name=\"nav_climb\"")) return@forEach
            val missing = keys.filter { !xml.contains("name=\"$it\"") }
            assertTrue("${dir.name} is missing $missing", missing.isEmpty())
        }
    }
}
