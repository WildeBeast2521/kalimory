package io.github.gonbei774.calisthenicsmemory.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which tour pages an update shows, that every page has its words in every language, and that the ROADMAP is covered. */
class ReleaseTourTest {
    private val ids = ReleaseTour.entries.filter { it.milestone == "1.2" }.map { it.id }
    private val ids13 = ReleaseTour.entries.filter { it.milestone == "1.3" }.map { it.id }
    private fun shown(last: String?, current: String) = ReleaseTour.entriesFor(last, current).map { it.id }

    @Test fun `going from 1_1_2 to 1_2_0 shows every 1_2 page`() = assertEquals(ids, shown("1.1.2", "1.2.0"))

    @Test fun `skipping from 1_1_0 to 1_2_1 shows the pages once`() = assertEquals(ids, shown("1.1.0", "1.2.1"))

    @Test fun `going from 1_2_1 to 1_3_0 shows only the 1_3 pages`() = assertEquals(ids13, shown("1.2.1", "1.3.0"))

    @Test fun `skipping from 1_1_2 to 1_3_0 shows the 1_3 pages only`() = assertEquals(ids13, shown("1.1.2", "1.3.0"))

    @Test fun `a version's tour holds its own pages and no other milestone's`() {
        assertEquals(ids13, ReleaseTour.entriesOf("1.3.1").map { it.id })
        assertEquals(ids, ReleaseTour.entriesOf("1.2.0").map { it.id })
        assertTrue(ReleaseTour.entriesOf("1.1.0").isEmpty())
        assertTrue(ReleaseTour.entriesOf("dev").isEmpty())
        // The button on the What's new sheet must never mix milestones.
        ReleaseTour.entries.map { it.milestone }.toSet().forEach { m ->
            assertEquals(setOf(m), ReleaseTour.entriesOf("$m.0").map { it.milestone }.toSet())
        }
    }

    @Test fun `a patch release of the same milestone shows nothing`() {
        assertTrue(shown("1.2.0", "1.2.1").isEmpty())
        assertTrue(shown("1.3.0", "1.3.1").isEmpty())
    }

    private val gradle = File("build.gradle.kts").let { if (it.exists()) it else File("app/build.gradle.kts") }

    @Test fun `the installed minor release has a tour page or a ROADMAP reason`() {
        // A milestone with no page at all would pass the ROADMAP check below, so the build's own milestone is required.
        val version = Regex("versionName = \"(\\d+)\\.(\\d+)\\.").find(gradle.readText())!!.groupValues
        val milestone = "${version[1]}.${version[2]}"
        assertTrue("No tour page for $milestone: add one to ReleaseTour (see TourEntry)", ReleaseTour.entries.any { it.milestone == milestone })
    }

    @Test fun `the milestone being built is not shown before it ships`() = assertTrue(shown("1.1.1", "1.1.2").isEmpty())

    @Test fun `a downgrade or an unreadable version shows nothing`() {
        assertTrue(shown("1.4.0", "1.3.0").isEmpty())
        assertTrue(shown("1.1.0", "dev").isEmpty())
    }

    @Test fun `an install from before the sheet existed sees the installed version's pages`() {
        assertEquals(ids, shown(null, "1.2.0"))
        assertEquals(ids, shown("unknown", "1.2.0"))
        assertEquals(ids13, shown(null, "1.3.0"))
    }

    private val res = File("src/main/res").let { if (it.exists()) it else File("app/src/main/res") }

    @Test fun `every page has its words in every language`() {
        val keys = ReleaseTour.entries.flatMap { e -> listOf("title", "what", "how", "use").map { "tour_${e.id}_$it" } } +
            listOf("tour_title_fmt", "tour_done", "tour_all_changes", "tour_open", "tour_what_label", "tour_how_label", "tour_use_label")
        res.listFiles { f -> f.name.startsWith("values") }!!.forEach { dir ->
            val xml = File(dir, "strings.xml").takeIf { it.exists() }?.readText() ?: return@forEach
            if (!xml.contains("name=\"nav_climb\"")) return@forEach
            val missing = keys.filter { !xml.contains("name=\"$it\"") }
            assertTrue("${dir.name} is missing $missing", missing.isEmpty())
        }
    }

    private val roadmap = File("../ROADMAP.md").let { if (it.exists()) it else File("ROADMAP.md") }

    @Test fun `every done item of a toured milestone has a page or a reason`() {
        val toured = ReleaseTour.entries.map { it.milestone }.toSet()
        val covered = ReleaseTour.entries.flatMap { it.issues }.toSet() + ReleaseTour.notToured.keys
        var milestone: String? = null
        val missing = mutableListOf<String>()
        roadmap.readLines().forEach { line ->
            Regex("^## (\\d+\\.\\d+)").find(line)?.let { milestone = it.groupValues[1] }
            if (milestone in toured && line.startsWith("- [x]")) {
                val issue = Regex("issues/(\\d+)").find(line)?.groupValues?.get(1)?.toInt()
                if (issue != null && issue !in covered) missing += line.take(80)
            }
        }
        assertTrue("ROADMAP items without a tour page or a reason in notToured: $missing", missing.isEmpty())
    }

    @Test fun `every page names an issue that is on the ROADMAP`() {
        val onRoadmap = Regex("issues/(\\d+)").findAll(roadmap.readText()).map { it.groupValues[1].toInt() }.toSet()
        ReleaseTour.entries.forEach { e -> e.issues.forEach { assertTrue("${e.id}: #$it", it in onRoadmap) } }
    }
}
