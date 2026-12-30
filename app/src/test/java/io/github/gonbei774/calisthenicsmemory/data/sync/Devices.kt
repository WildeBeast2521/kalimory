package io.github.gonbei774.calisthenicsmemory.data.sync

import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.v2.SessionExerciseEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.SetEntryEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.BodySide
import io.github.gonbei774.calisthenicsmemory.data.v2.SetEntryStatus
import io.github.gonbei774.calisthenicsmemory.data.v2.TimePrecision
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.Laterality
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSourceType
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionStatus
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupSettings
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking

/** The folder as the sync app holds it. */
internal class Cloud {
    val files = sortedMapOf<String, ByteArray>()
}

/** One device's copy of the folder; [receive] is the sync app catching up. */
internal class DeviceFolder(private val cloud: Cloud) : SyncFolder {
    val files = sortedMapOf<String, ByteArray>()
    var created = 0

    fun receive() {
        files.clear()
        files.putAll(cloud.files)
    }

    override suspend fun list() = files.map { SyncFile(it.key, it.key, it.value.size.toLong()) }
    override suspend fun read(file: SyncFile, maxBytes: Int): ByteArray {
        val bytes = files[file.documentId] ?: throw IOException("gone")
        if (bytes.size > maxBytes) throw IOException("too large")
        return bytes
    }
    override suspend fun create(name: String, bytes: ByteArray): SyncFile {
        check(name !in cloud.files) { "A file is never written twice: $name" }
        files[name] = bytes
        cloud.files[name] = bytes
        created++
        return SyncFile(name, name, bytes.size.toLong())
    }
    override suspend fun delete(file: SyncFile) {
        files.remove(file.documentId)
        cloud.files.remove(file.documentId)
    }
}

/** A whole device: its own database, preferences, private files and copy of the folder. */
internal class Device(val name: String, cloud: Cloud, private val root: File, var clock: () -> Long) {
    private val app = ApplicationProvider.getApplicationContext<Context>()
    val context: Context = object : ContextWrapper(app) {
        override fun getSharedPreferences(file: String, mode: Int): SharedPreferences =
            app.getSharedPreferences("${name}_${root.name}_$file", mode)
        override fun getApplicationContext(): Context = this
    }
    val db: AppDatabase = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
    val dao get() = db.backupDao()
    val folder = DeviceFolder(cloud)
    val settings = BackupSettings(context)
    var mayApply = true
    /** The "list/id" an unfinished, saved workout names. */
    var savedWorkout = emptySet<String>()
    var engine = newEngine()

    fun newEngine() = SyncEngine(
        context, { db }, emptyFlow(), File(root, "$name/sync"), File(root, "$name/safety"), "sync_state",
        settings, Dispatchers.Unconfined, Dispatchers.Unconfined, { clock() }, { savedWorkout },
    )

    fun sync(): SyncOutcome = runBlocking {
        var outcome = engine.run(folder) { mayApply }
        if (outcome is SyncOutcome.AskToCombine) outcome = engine.join(folder, outcome) { mayApply }
        outcome
    }

    fun turnOn() = runBlocking { engine.turnOn() }

    private val backups get() = BackupService(db.backupDao(), settings = settings)

    fun export(): String = runBlocking { (backups.export() as BackupResult.Success).value.json }

    /** What the app does: sync goes off first, then the data is replaced. */
    fun restore(json: String) = runBlocking {
        engine.turnOffForRestore()
        backups.restore((backups.parse(json) as BackupResult.Success).value.data)
    }

    fun sql(statement: String, vararg args: Any?) = db.openHelper.writableDatabase.execSQL(statement, args)

    fun longs(query: String): List<Long> = db.openHelper.writableDatabase.query(query).use {
        buildList { while (it.moveToNext()) add(it.getLong(0)) }
    }

    fun strings(query: String): List<String> = db.openHelper.writableDatabase.query(query).use {
        buildList { while (it.moveToNext()) add(it.getString(0).orEmpty()) }
    }

    fun addGroup(name: String) = runBlocking {
        if (name !in strings("SELECT name FROM exercise_groups")) dao.insertGroups(listOf(ExerciseGroup(name = name)))
    }

    fun addExercise(name: String, group: String? = null, catalogId: String? = null): Long = runBlocking {
        val existing = longs("SELECT id FROM exercises WHERE name = '$name' AND type = 'Dynamic'")
        existing.firstOrNull() ?: run {
            val free = catalogId?.takeIf { longs("SELECT id FROM exercises WHERE catalogId = '$it'").isEmpty() }
            dao.insertExercises(listOf(Exercise(name = name, type = "Dynamic", group = group, catalogId = free)))
            longs("SELECT id FROM exercises WHERE name = '$name' AND type = 'Dynamic'").single()
        }
    }

    fun addWorkout(exercise: Long, token: String, start: Long) = runBlocking {
        dao.insertWorkoutSessions(listOf(WorkoutSessionEntity(
            status = WorkoutSessionStatus.COMPLETED, sourceType = WorkoutSourceType.AD_HOC,
            startedAtEpochMillis = start, updatedAtEpochMillis = start, timePrecision = TimePrecision.EXACT,
        )))
        val session = longs("SELECT MAX(rowid) FROM workout_sessions WHERE startedAtEpochMillis = $start").single()
        dao.insertSessionExercises(listOf(SessionExerciseEntity(
            workoutSessionId = session, orderIndex = 0, exerciseId = exercise, exerciseNameSnapshot = "x",
            exerciseKindSnapshot = ExerciseKind.DYNAMIC, lateralitySnapshot = Laterality.BILATERAL,
        )))
        val item = longs("SELECT id FROM session_exercises WHERE workoutSessionId = $session").single()
        addSet(item, token)
    }

    fun addSet(sessionExercise: Long, token: String) = runBlocking {
        val next = longs("SELECT COALESCE(MAX(orderIndex) + 1, 0) FROM set_entries WHERE sessionExerciseId = $sessionExercise").single().toInt()
        dao.insertSetEntries(listOf(SetEntryEntity(
            sessionExerciseId = sessionExercise, orderIndex = next, setNumber = next + 1, status = SetEntryStatus.COMPLETED,
            side = BodySide.BILATERAL, repetitions = 5, timePrecision = TimePrecision.EXACT, comment = token,
        )))
    }

    fun addProgram(name: String, exercise: Long) = runBlocking {
        dao.insertPrograms(listOf(Program(name = name)))
        val program = longs("SELECT MAX(id) FROM programs WHERE name = '$name'").single()
        dao.insertProgramExercises(listOf(ProgramExercise(
            programId = program, exerciseId = exercise, sortOrder = 0, sets = 3, targetValue = 5, intervalSeconds = 60,
        )))
    }

    fun addTodo(exercise: Long) = runBlocking { db.todoTaskDao().insert(TodoTask(referenceId = exercise, sortOrder = 1)) }

    fun weigh(date: String, grams: Int) = runBlocking {
        sql("DELETE FROM body_weights WHERE date = ?", date)
        dao.insertBodyWeights(listOf(BodyWeight(date = date, weightG = grams)))
    }

    fun deleteExercise(id: Long) = runBlocking {
        db.todoTaskDao().deleteByReference(TodoTask.TYPE_EXERCISE, id)
        sql("DELETE FROM exercises WHERE id = ?", id)
    }

    fun rows(): Rows = runBlocking {
        (io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService(dao, settings = settings).export()
            as io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult.Success).value.data.toRows()
    }

    fun tokens(): List<String> = strings("SELECT comment FROM set_entries WHERE comment IS NOT NULL")

    fun close() = db.close()
}
