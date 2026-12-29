package io.github.gonbei774.calisthenicsmemory.data.sync

import java.io.File
import java.nio.file.Files
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Random edits on 2 to 4 devices, files arriving late and clocks that are wrong. Afterwards every
 * device holds the same data, nothing added and not deleted is missing, and nothing keeps writing.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class SyncRandomHistoryTest {
    private val runs = System.getProperty("syncRuns")?.toInt() ?: System.getenv("SYNC_RUNS")?.toInt() ?: 25

    @Test fun `random histories on two devices converge`() = (0 until runs).forEach { history(it, 2) }
    @Test fun `random histories on three devices converge`() = (0 until runs).forEach { history(1000 + it, 3) }
    @Test fun `random histories on four devices converge`() = (0 until runs).forEach { history(2000 + it, 4) }

    private fun history(seed: Int, count: Int) {
        val random = Random(seed)
        val root: File = Files.createTempDirectory("random").toFile()
        val cloud = Cloud()
        var time = 1_000_000L
        val skews = List(count) { random.nextLong(-10_000, 10_000) }
        val devices = List(count) { i -> Device("d$i", cloud, root) { ++time + skews[i] } }
        val added = HashSet<String>()
        val removed = HashSet<String>()
        var token = 0

        fun edit(d: Device) {
            fun pick(table: String) = d.longs("SELECT id FROM $table ORDER BY id").randomOrNull(random)
            val names = listOf("Push", "Pull", "Squat", "Plank", "Dip")
            fun exercise() = pick("exercises") ?: d.addExercise(names.random(random))
            fun drop(query: String) = d.strings(query).forEach { removed += it }
            when (random.nextInt(16)) {
                0 -> d.addExercise(names.random(random), catalogId = if (random.nextBoolean()) "c${random.nextInt(3)}" else null)
                1, 2, 3 -> "t${token++}".let { added += it; d.addWorkout(exercise(), it, (time * 10) + token) }
                4 -> pick("session_exercises")?.let { "t${token++}".let { t -> added += t; d.addSet(it, t) } }
                5 -> pick("workout_sessions")?.let {
                    drop("SELECT comment FROM set_entries s JOIN session_exercises e ON e.id = s.sessionExerciseId WHERE e.workoutSessionId = $it")
                    d.sql("DELETE FROM workout_sessions WHERE id = ?", it)
                }
                6 -> pick("set_entries")?.let {
                    drop("SELECT comment FROM set_entries WHERE id = $it")
                    d.sql("DELETE FROM set_entries WHERE id = ?", it)
                }
                7 -> pick("exercises")?.let { d.deleteExercise(it) }
                8 -> d.addGroup("g${random.nextInt(3)}")
                9 -> pick("exercise_groups")?.let {
                    d.sql("UPDATE exercises SET `group` = NULL WHERE `group` IN (SELECT name FROM exercise_groups WHERE id = ?)", it)
                    d.sql("DELETE FROM exercise_groups WHERE id = ?", it)
                }
                10 -> d.addProgram("p${random.nextInt(3)}", exercise())
                11 -> pick("programs")?.let { d.sql("DELETE FROM programs WHERE id = ?", it) }
                12 -> d.addTodo(exercise())
                13 -> d.weigh("2026-01-0${1 + random.nextInt(4)}", 60_000 + random.nextInt(100))
                14 -> pick("exercises")?.let {
                    val name = names.random(random) + random.nextInt(3)
                    if (d.longs("SELECT id FROM exercises WHERE name = '$name'").isEmpty()) {
                        d.sql("UPDATE exercises SET name = ?, isFavorite = ? WHERE id = ?", name, random.nextInt(2), it)
                    }
                }
                15 -> pick("exercises")?.let {
                    val group = d.strings("SELECT name FROM exercise_groups").randomOrNull(random)
                    d.sql("UPDATE exercises SET `group` = ? WHERE id = ?", group, it)
                }
            }
        }

        fun sync(d: Device) {
            val outcome = d.sync()
            assertTrue("seed $seed ${d.name}: $outcome", outcome != SyncOutcome.Failed)
        }

        try {
            devices.forEach { d ->
                repeat(random.nextInt(4)) { edit(d) }
                d.turnOn()
            }
            repeat(random.nextInt(4, 30)) {
                val d = devices.random(random)
                // Now and then sync is off for a while and the device joins again.
                val away = random.nextInt(10) == 0
                if (away) kotlinx.coroutines.runBlocking { d.engine.turnOff() }
                repeat(random.nextInt(0, 4)) { edit(d) }
                if (away) d.turnOn()
                if (random.nextInt(3) > 0) d.folder.receive()
                if (random.nextInt(4) > 0) sync(d)
            }
            repeat(8) { devices.forEach { it.folder.receive(); sync(it) } }
            val written = devices.sumOf { it.folder.created }
            repeat(2) { devices.forEach { it.folder.receive(); sync(it) } }
            assertEquals("seed $seed: still writing when idle", written, devices.sumOf { it.folder.created })
            val first = devices[0].rows()
            devices.drop(1).forEach { d ->
                val other = d.rows()
                TABLES.forEach { assertEquals("seed $seed: ${it.name} differs on ${d.name}", first[it.name], other[it.name]) }
            }
            val tokens = devices[0].tokens()
            assertEquals("seed $seed: a set was duplicated", tokens.size, tokens.toSet().size)
            assertEquals("seed $seed: lost sets", emptySet<String>(), added - removed - tokens.toSet())
        } finally {
            devices.forEach { it.close() }
            root.deleteRecursively()
        }
    }
}
