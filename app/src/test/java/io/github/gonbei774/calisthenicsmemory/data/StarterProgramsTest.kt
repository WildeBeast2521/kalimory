package io.github.gonbei774.calisthenicsmemory.data

import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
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

    private val res = File("src/main/res").let { if (it.exists()) it else File("app/src/main/res") }

    @Test fun `every starter string is in every language`() {
        val keys = listOf(
            "starter_programs_title", "starter_programs_supporting", "starter_programs_intro", "starter_equipment_none",
            "starter_equipment_owned", "starter_add", "starter_added", "starter_day_push", "starter_day_pull", "starter_day_legs",
        ) + listOf("full_body", "ppl", "superset", "mobility").flatMap { listOf("starter_${it}_name", "starter_${it}_for") }
        res.listFiles { f -> f.name.startsWith("values") }!!.forEach { dir ->
            val xml = File(dir, "strings.xml").takeIf { it.exists() }?.readText() ?: return@forEach
            if (!xml.contains("name=\"nav_climb\"")) return@forEach
            val missing = keys.filter { !xml.contains("name=\"$it\"") }
            assertTrue("${dir.name} is missing $missing", missing.isEmpty())
        }
    }
}
