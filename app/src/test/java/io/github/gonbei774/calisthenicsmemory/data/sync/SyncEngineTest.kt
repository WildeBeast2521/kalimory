package io.github.gonbei774.calisthenicsmemory.data.sync

import io.github.gonbei774.calisthenicsmemory.data.ProgressionPreferences
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
internal class SyncEngineTest {
    private val root: File = Files.createTempDirectory("sync").toFile()
    private val cloud = Cloud()
    private var time = 1_000_000L
    private val devices = ArrayList<Device>()

    private fun device(name: String, skew: Long = 0) = Device(name, cloud, root) { ++time + skew }.also { devices += it }

    @After fun close() {
        devices.forEach { it.close() }
        root.deleteRecursively()
    }

    /** Every device receives and syncs until nothing moves. */
    private fun settle() {
        repeat(6) { devices.forEach { it.folder.receive(); assertGood(it.sync()) } }
        val before = devices.sumOf { it.folder.created }
        repeat(2) { devices.forEach { it.folder.receive(); assertEquals(SyncOutcome.UpToDate, it.sync()) } }
        assertEquals("Nothing is written when nothing changed", before, devices.sumOf { it.folder.created })
        devices.drop(1).forEach { assertSame(devices[0], it) }
    }

    private fun assertGood(outcome: SyncOutcome) =
        assertTrue("$outcome", outcome == SyncOutcome.UpToDate || outcome is SyncOutcome.Applied)

    private fun assertSame(a: Device, b: Device) {
        val one = a.rows()
        val two = b.rows()
        TABLES.forEach { assertEquals("${it.name} differs between ${a.name} and ${b.name}", one[it.name], two[it.name]) }
    }

    /** Two devices that already share [seed]. */
    private fun pair(seed: Device.() -> Unit = {}): Pair<Device, Device> {
        val a = device("a")
        val b = device("b")
        a.seed()
        a.turnOn()
        assertEquals(SyncOutcome.UpToDate, a.sync())
        b.turnOn()
        b.folder.receive()
        b.sync()
        settle()
        return a to b
    }

    @Test fun `the first sync waits for a saved workout, which names items by number`() {
        val a = device("a")
        a.addExercise("Push-up").also { a.addWorkout(it, "kept", 10) }
        val before = a.longs("SELECT id FROM exercises")
        a.turnOn()
        a.savedWorkout = setOf("exercises/1")
        assertEquals(SyncOutcome.TryLater, a.sync())
        assertTrue(a.engine.waitingForSavedWorkout.value)
        assertEquals(before, a.longs("SELECT id FROM exercises"))
        assertEquals(0, a.folder.created)
        a.savedWorkout = emptySet()
        assertEquals(SyncOutcome.UpToDate, a.sync())
        assertTrue(a.longs("SELECT id FROM exercises").single() >= SHARED_IDS)
        assertEquals(listOf("kept"), a.tokens())
    }

    @Test fun `two devices that start before seeing each other still end up with everything once`() {
        val devices = listOf(device("a"), device("b"), device("c"))
        val (a, b, c) = devices
        a.addExercise("Push-up").also { a.addWorkout(it, "a", 10) }
        b.addExercise("Push-up").also { b.addWorkout(it, "b", 20) }
        devices.forEach { it.turnOn() }
        a.sync()
        b.sync()
        // c reads b's first file alone, then everything.
        c.folder.receive()
        c.folder.files.keys.removeAll { !it.contains(b.engineDevice()) }
        c.sync()
        b.addExercise("Squat")
        settle()
        assertEquals(listOf("a", "b"), c.tokens().sorted())
        assertEquals(2, c.longs("SELECT id FROM exercises").size)
    }

    @Test fun `a new install takes the folder's data without a question`() {
        val a = device("a")
        a.addExercise("Push-up").also { a.addWorkout(it, "one", 10) }
        a.turnOn()
        a.sync()
        val b = device("b")
        b.turnOn()
        b.folder.receive()
        val outcome = runBlocking { b.engine.run(b.folder) { true } }
        assertEquals(SyncOutcome.Applied(1, 0, 1, 0), outcome)
        assertEquals(listOf("one"), b.tokens())
    }

    @Test fun `joining with data asks, adds everything once and keeps both safety copies`() {
        val a = device("a")
        val b = device("b")
        a.addExercise("Push-up").also { a.addWorkout(it, "a1", 10); a.addProgram("Plan", it); a.addTodo(it) }
        a.weigh("2026-01-01", 70_000)
        b.addExercise("Squat").also { b.addWorkout(it, "b1", 20) }
        b.addExercise("push-up").also { b.addWorkout(it, "b2", 30); b.addProgram("Plan", it); b.addTodo(it) }
        b.weigh("2026-01-01", 70_000)
        a.turnOn()
        a.sync()
        b.turnOn()
        b.folder.receive()
        val asked = runBlocking { b.engine.run(b.folder) { true } }
        assertEquals(1, (asked as SyncOutcome.AskToCombine).workoutsInFolder)
        assertEquals(2, asked.workoutsHere)
        assertEquals(listOf("b1", "b2"), b.tokens().sorted())
        runBlocking { b.engine.join(b.folder, asked) { true } }
        assertEquals(2, b.engine.safetyCopies.list().count { it.name.startsWith("combined_") })
        settle()
        assertEquals(listOf("a1", "b1", "b2"), a.tokens().sorted())
        assertEquals(2, a.longs("SELECT id FROM exercises").size)
        assertEquals("The same program and To Do on both are one", 1, a.longs("SELECT id FROM programs").size)
        assertEquals(1, a.longs("SELECT id FROM todo_tasks").size)
        assertEquals(1, a.longs("SELECT id FROM body_weights").size)
    }

    @Test fun `training on both devices keeps both, and new rows never share an id`() {
        val (a, b) = pair { addExercise("Push-up") }
        val id = a.longs("SELECT id FROM exercises").single()
        a.addWorkout(id, "a", 100)
        b.addWorkout(id, "b", 200)
        assertTrue(a.longs("SELECT id FROM workout_sessions") != b.longs("SELECT id FROM workout_sessions"))
        settle()
        assertEquals(listOf("a", "b"), a.tokens().sorted())
    }

    @Test fun `a delete stays deleted, and unless the item was used elsewhere`() {
        val (a, b) = pair { addExercise("Push-up"); addExercise("Squat") }
        val push = a.longs("SELECT id FROM exercises WHERE name = 'Push-up'").single()
        val squat = a.longs("SELECT id FROM exercises WHERE name = 'Squat'").single()
        a.deleteExercise(push)
        a.deleteExercise(squat)
        b.addProgram("Legs", squat)
        settle()
        assertEquals(listOf("Squat"), a.strings("SELECT name FROM exercises"))
        assertEquals(1, a.longs("SELECT id FROM program_exercises").size)
    }

    @Test fun `an exercise deleted on one device and trained on the other keeps its history`() {
        val (a, b) = pair {
            addGroup("Push")
            addExercise("Dip", group = "Push").also { addWorkout(it, "old", 10) }
        }
        val dip = a.longs("SELECT id FROM exercises").single()
        a.deleteExercise(dip)
        a.sql("DELETE FROM exercise_groups")
        b.addWorkout(dip, "new", 20)
        settle()
        assertEquals(listOf("Dip"), a.strings("SELECT name FROM exercises"))
        assertEquals(listOf(dip, dip), a.longs("SELECT exerciseId FROM session_exercises"))
        assertEquals("The group nothing new used stays deleted", emptyList<String>(), a.strings("SELECT name FROM exercise_groups"))
    }

    @Test fun `a new exercise in a group deleted elsewhere brings the group back`() {
        val (a, b) = pair { addGroup("Push") }
        a.sql("DELETE FROM exercise_groups")
        b.addExercise("Dip", group = "Push")
        settle()
        assertEquals(listOf("Push"), a.strings("SELECT name FROM exercise_groups"))
        assertEquals(listOf("Push"), a.strings("SELECT `group` FROM exercises"))
    }

    @Test fun `different fields are both kept, and the same field keeps the later one and lists it`() {
        val (a, b) = pair { addExercise("Push-up") }
        a.sql("UPDATE exercises SET isFavorite = 1")
        b.sql("UPDATE exercises SET restInterval = 45")
        settle()
        assertEquals(listOf(1L), b.longs("SELECT isFavorite FROM exercises"))
        assertEquals(listOf(45L), a.longs("SELECT restInterval FROM exercises"))
        a.sql("UPDATE exercises SET restInterval = 10")
        a.sync()
        b.sql("UPDATE exercises SET restInterval = 20")
        settle()
        assertEquals(listOf(20L), a.longs("SELECT restInterval FROM exercises"))
        assertTrue((a.engine.clashes.value + b.engine.clashes.value).any { it == "exercises\tPush-up" })
    }

    @Test fun `two difficulties for one exercise are a conflict, though the column is named like an order`() {
        val (a, b) = pair { addExercise("Push-up") }
        a.sql("UPDATE exercises SET sortOrder = 3")
        a.sync()
        b.sql("UPDATE exercises SET sortOrder = 5")
        b.folder.receive()
        b.sync()
        assertEquals(listOf("exercises\tPush-up"), b.engine.clashes.value)
    }

    @Test fun `the device whose change wins lists the conflict too`() {
        val (a, b) = pair { addExercise("Push-up") }
        a.sql("UPDATE exercises SET restInterval = 10")
        a.sync()
        b.sql("UPDATE exercises SET restInterval = 20")
        b.folder.receive()
        b.sync()
        assertEquals(listOf(20L), b.longs("SELECT restInterval FROM exercises"))
        assertEquals(listOf("exercises\tPush-up"), b.engine.clashes.value)
    }

    @Test fun `the same id on two copied databases is not taken for the same workout`() {
        val devices = listOf(device("a"), device("b"))
        val (a, b) = devices
        // A transferred phone: ids already out of the low range, equal on both.
        devices.forEach {
            it.addExercise("Push-up")
            it.sql("PRAGMA foreign_keys = OFF")
            it.sql("UPDATE exercises SET id = ${SHARED_IDS + 1}")
        }
        a.addWorkout(SHARED_IDS + 1, "a", 10)
        b.addWorkout(SHARED_IDS + 1, "b", 20)
        devices.forEach { d ->
            d.sql("UPDATE set_entries SET id = ${SHARED_IDS + 3}, sessionExerciseId = ${SHARED_IDS + 2}")
            d.sql("UPDATE session_exercises SET id = ${SHARED_IDS + 2}, workoutSessionId = ${SHARED_IDS + 4}")
            d.sql("UPDATE workout_sessions SET id = ${SHARED_IDS + 4}")
            d.sql("PRAGMA foreign_keys = ON")
        }
        devices.forEach { it.turnOn() }
        settle()
        assertEquals(listOf("a", "b"), a.tokens().sorted())
        assertEquals(listOf("a", "b"), b.tokens().sorted())
    }

    @Test fun `a third device does not bring back a name changed before it joined`() {
        val (a, b) = pair { addExercise("Old") }
        a.sql("UPDATE exercises SET name = 'New'")
        a.sync()
        b.addExercise("Other")
        b.sync()
        val c = device("c")
        c.turnOn()
        c.folder.receive()
        c.sync()
        assertEquals(listOf("New", "Other"), c.strings("SELECT name FROM exercises ORDER BY name"))
    }

    @Test fun `an item removed and made again with the same id stays`() {
        val (a, b) = pair { addExercise("Push-up") }
        val id = a.longs("SELECT id FROM exercises").single()
        val add = "INSERT INTO chain_placements(exerciseId, chainId, afterStepId) VALUES($id, 'push', NULL)"
        a.sql(add)
        settle()
        a.sql("DELETE FROM chain_placements")
        settle()
        a.sql(add)
        b.addExercise("Other")
        settle()
        assertEquals(listOf(id), a.longs("SELECT exerciseId FROM chain_placements"))
        assertEquals(listOf(id), b.longs("SELECT exerciseId FROM chain_placements"))
    }

    @Test fun `a saved workout on a joining device writes no safety copies while it waits`() {
        val a = device("a")
        a.addExercise("Push-up")
        a.turnOn()
        a.sync()
        val b = device("b")
        b.addExercise("Squat")
        b.turnOn()
        b.savedWorkout = setOf("exercises/1")
        b.folder.receive()
        assertEquals(SyncOutcome.TryLater, b.sync())
        assertEquals(0, b.engine.safetyCopies.list().size)
    }

    @Test fun `a rename and a new date made while sync was off are still the same items after rejoining`() {
        val (a, b) = pair { addExercise("Mine").also { addWorkout(it, "a", 10) } }
        kotlinx.coroutines.runBlocking { b.engine.turnOff() }
        b.sql("UPDATE exercises SET name = 'Renamed'")
        b.sql("UPDATE workout_sessions SET startedAtEpochMillis = startedAtEpochMillis - 86400000, endedAtEpochMillis = endedAtEpochMillis - 86400000")
        b.turnOn()
        settle()
        listOf(a, b).forEach {
            assertEquals(listOf("Renamed"), it.strings("SELECT name FROM exercises"))
            assertEquals(1, it.longs("SELECT id FROM workout_sessions").size)
            assertEquals(listOf("a"), it.tokens())
        }
    }

    @Test fun `a deleted workout restored from a safety copy survives rejoining`() {
        val (a, b) = pair { addExercise("Push-up").also { addWorkout(it, "keep", 10) } }
        val before = kotlinx.coroutines.runBlocking { b.export() }
        a.sql("DELETE FROM workout_sessions")
        settle()
        assertEquals(emptyList<String>(), b.tokens())
        b.restore(before)
        b.turnOn()
        settle()
        assertEquals(listOf("keep"), b.tokens())
        assertEquals(listOf("keep"), a.tokens())
    }

    @Test fun `combining keeps a program in the rotation when only one side had it there`() {
        val devices = listOf(device("a"), device("b"))
        val (a, b) = devices
        devices.forEach { d -> d.addProgram("P", d.addExercise("Push-up")) }
        a.sql("UPDATE programs SET rotationOrder = 0")
        devices.forEach { it.turnOn() }
        // The device without it joins second, so its "not in the rotation" is the later value.
        settle()
        devices.forEach { assertEquals(listOf(1L), it.longs("SELECT COUNT(*) FROM programs WHERE rotationOrder = 0")) }
    }

    @Test fun `combining two rotation places keeps the later one`() {
        val devices = listOf(device("a"), device("b"))
        devices.forEachIndexed { place, d ->
            d.addProgram("P", d.addExercise("Push-up"))
            d.sql("UPDATE programs SET rotationOrder = $place")
            d.turnOn()
        }
        settle()
        devices.forEach { assertEquals(listOf(1L), it.longs("SELECT rotationOrder FROM programs")) }
    }

    @Test fun `the tables a saved workout names exist`() =
        assertTrue(TABLES.map { it.name }.containsAll(listOf("exercises", "programs", "intervalPrograms")))

    @Test fun `a device that comes back after months does not undo newer changes`() {
        val (a, b) = pair { addExercise("Push-up") }
        time += 100L * 24 * 60 * 60 * 1000
        repeat(3) { n ->
            a.sql("UPDATE exercises SET restInterval = ${50 + n}")
            a.sync()
        }
        b.addExercise("Squat")
        b.sync()
        settle()
        assertEquals(listOf(52L), b.longs("SELECT restInterval FROM exercises WHERE name = 'Push-up'"))
    }

    @Test fun `sync waits rather than delete what a saved workout names`() {
        val (a, b) = pair { addExercise("Push-up") }
        val id = b.longs("SELECT id FROM exercises").single()
        b.savedWorkout = setOf("exercises/$id")
        a.sql("DELETE FROM exercises")
        a.sync()
        b.folder.receive()
        assertEquals(SyncOutcome.TryLater, b.sync())
        assertTrue(b.engine.waitingForSavedWorkout.value)
        assertEquals(listOf(id), b.longs("SELECT id FROM exercises"))
        b.savedWorkout = emptySet()
        settle()
        assertFalse(b.engine.waitingForSavedWorkout.value)
        assertEquals(emptyList<Long>(), b.longs("SELECT id FROM exercises"))
    }

    @Test fun `a saved workout does not hold back changes that leave its items alone`() {
        val (a, b) = pair { addExercise("Push-up") }
        b.savedWorkout = setOf("exercises/${b.longs("SELECT id FROM exercises").single()}", "programs/424242")
        a.addExercise("Squat")
        settle()
        assertEquals(2, b.longs("SELECT id FROM exercises").size)
    }

    @Test fun `the same names added on both become one, and renames that collide are numbered`() {
        val (a, b) = pair { addExercise("One"); addExercise("Two") }
        listOf(a, b).forEach { it.addGroup("Core"); it.addExercise("Plank", group = "Core") }
        a.addWorkout(a.longs("SELECT id FROM exercises WHERE name = 'Plank'").single(), "a", 10)
        b.addWorkout(b.longs("SELECT id FROM exercises WHERE name = 'Plank'").single(), "b", 20)
        a.sql("UPDATE exercises SET name = 'Same' WHERE name = 'One'")
        b.sql("UPDATE exercises SET name = 'Same' WHERE name = 'Two'")
        settle()
        assertEquals(listOf("Plank", "Same", "Same (2)"), a.strings("SELECT name FROM exercises ORDER BY name"))
        assertEquals(1, a.longs("SELECT id FROM exercise_groups").size)
        assertEquals(1, a.longs("SELECT DISTINCT exerciseId FROM session_exercises").size)
    }

    @Test fun `sets added to one workout on both devices are both kept in order`() {
        val (a, b) = pair { addExercise("Push-up").also { addWorkout(it, "first", 10) } }
        val item = a.longs("SELECT id FROM session_exercises").single()
        a.addSet(item, "a")
        b.addSet(item, "b")
        settle()
        assertEquals(listOf(1L, 2L, 3L), a.longs("SELECT setNumber FROM set_entries ORDER BY orderIndex"))
        assertEquals(listOf("a", "b", "first"), b.tokens().sorted())
    }

    @Test fun `To Do ticks, body weights and catalogue links settle`() {
        val (a, b) = pair { addExercise("Push-up"); addExercise("Squat") }
        a.weigh("2026-02-02", 70_000)
        a.sync()
        b.weigh("2026-02-02", 71_000)
        a.addExercise("Pull", catalogId = "pull-1")
        b.addExercise("Pull-up", catalogId = "pull-1")
        settle()
        assertEquals(listOf(71_000L), a.longs("SELECT weightG FROM body_weights"))
        assertEquals(1, a.longs("SELECT id FROM exercises WHERE catalogId = 'pull-1'").size)
    }

    @Test fun `shared settings travel and device settings do not`() {
        val (a, b) = pair()
        ProgressionPreferences(a.context).setWeeklyGoal(4)
        a.context.getSharedPreferences("theme_preferences", 0).edit().putString("app_theme", "amoled").commit()
        settle()
        assertEquals(4, ProgressionPreferences(b.context).weeklyGoal())
        assertEquals(null, b.context.getSharedPreferences("theme_preferences", 0).getString("app_theme", null))
    }

    @Test fun `damaged, half copied and foreign files are passed over`() {
        val (a, b) = pair { addExercise("Push-up") }
        a.addWorkout(a.longs("SELECT id FROM exercises").single(), "good", 10)
        a.sync()
        val newest = cloud.files.keys.filter { it.contains(a.engineDevice()) }.maxBy { SyncCodec.parseName(it)!!.second }
        val whole = cloud.files.getValue(newest)
        cloud.files[newest] = whole.copyOf(whole.size / 2)
        cloud.files[newest.replace(".json", " (conflict).json")] = whole
        cloud.files["notes.txt"] = "hello".toByteArray()
        b.folder.receive()
        assertEquals(SyncOutcome.UpToDate, b.sync())
        assertEquals(emptyList<String>(), b.tokens())
        cloud.files[newest] = whole
        b.folder.receive()
        assertGood(b.sync())
        assertEquals(listOf("good"), b.tokens())
    }

    private fun Device.engineDevice(): String =
        context.getSharedPreferences("sync_state", 0).getString("device", null)!!

    @Test fun `a newer or older format pauses without changing anything`() {
        val (a, b) = pair()
        a.addExercise("Push-up")
        a.sync()
        val newest = cloud.files.keys.filter { it.contains(a.engineDevice()) }.maxBy { SyncCodec.parseName(it)!!.second }
        val text = String(cloud.files.getValue(newest))
        cloud.files[newest] = text.replaceFirst("\"format\":1", "\"format\":2").toByteArray()
        b.folder.receive()
        assertEquals(SyncOutcome.UpdateThisDevice, b.sync())
        cloud.files[newest] = text.replaceFirst("\"format\":1", "\"format\":0").toByteArray()
        b.folder.receive()
        assertEquals(SyncOutcome.UpdateOtherDevice, b.sync())
        assertEquals(emptyList<String>(), b.strings("SELECT name FROM exercises"))
    }

    @Test fun `nothing is applied while it must wait, and the device's own change still goes out`() {
        val (a, b) = pair { addExercise("Push-up") }
        a.addExercise("Squat")
        a.sync()
        b.addExercise("Lunge")
        b.folder.receive()
        b.mayApply = false
        val before = b.folder.created
        assertEquals(SyncOutcome.TryLater, b.sync())
        assertEquals(before + 1, b.folder.created)
        assertEquals(2, b.longs("SELECT id FROM exercises").size)
        b.mayApply = true
        settle()
        assertEquals(3, a.longs("SELECT id FROM exercises").size)
    }

    @Test fun `restore turns sync off before anything is taken for a deletion`() {
        val (a, b) = pair { addExercise("Push-up").also { addWorkout(it, "kept", 10) } }
        runBlocking { a.engine.turnOffForRestore() }
        a.sql("DELETE FROM workout_sessions")
        assertEquals(SyncOutcome.Off, a.sync())
        assertTrue(a.engine.turnedOffByRestore.value)
        assertFalse(a.newEngine().isOn.value)
        b.folder.receive()
        b.sync()
        assertEquals(listOf("kept"), b.tokens())
        a.turnOn()
        assertFalse(a.engine.turnedOffByRestore.value)
        settle()
        assertEquals("Turning it on again combines", listOf("kept"), a.tokens())
    }

    @Test fun `a replaced database turns sync off instead of deleting everywhere`() {
        val (a, b) = pair { addExercise("Push-up").also { addWorkout(it, "kept", 10) } }
        a.sql("DELETE FROM workout_sessions")
        a.sql("DELETE FROM exercises")
        a.sql("DELETE FROM sqlite_sequence")
        assertEquals(SyncOutcome.Off, a.sync())
        b.folder.receive()
        b.sync()
        assertEquals(listOf("kept"), b.tokens())
    }

    @Test fun `a crash around the commit is recovered without losing either side`() {
        listOf(true, false).forEach { committed ->
            devices.forEach { it.close() }
            devices.clear()
            cloud.files.clear()
            root.deleteRecursively()
            val (a, b) = pair { addExercise("Push-up") }
            a.addExercise("Squat")
            a.sync()
            b.folder.receive()
            val head = File(root, "b/sync/head.json")
            val old = head.readBytes()
            val beforeData = b.rows()
            assertGood(b.sync())
            // As if the process died between saving the pending version and promoting it.
            File(root, "b/sync/pending.json").writeBytes(head.readBytes())
            head.writeBytes(old)
            if (!committed) b.sql("DELETE FROM exercises WHERE name = 'Squat'")
            if (!committed) assertEquals(beforeData["exercises"], b.rows()["exercises"])
            b.engine = b.newEngine()
            settle()
            assertEquals(2, a.longs("SELECT id FROM exercises").size)
        }
    }

    @Test fun `copies and own files stay few`() {
        val (a, b) = pair { addExercise("Push-up") }
        repeat(12) { a.addGroup("g$it"); settle() }
        assertTrue(cloud.files.size <= 6)
        assertTrue(File(root, "a/sync/copies").list()!!.size < 8)
        assertTrue(File(root, "b/sync/copies").list()!!.size < 8)
        assertEquals(12, b.longs("SELECT id FROM exercise_groups").size)
    }
}
