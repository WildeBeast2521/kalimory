package io.github.gonbei774.calisthenicsmemory.data.sync

import android.content.Context
import android.util.Log
import androidx.room.withTransaction
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupResult
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupService
import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupSettings
import io.github.gonbei774.calisthenicsmemory.viewmodel.toSnapshot
import java.io.File
import java.io.IOException
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject

/**
 * Folder sync: each device writes its own files, and merges what it reads against the version both
 * had last. The database is replaced only after a safety copy, in one transaction, and only if it
 * still holds what was merged.
 */
internal class SyncEngine(
    context: Context,
    private val database: () -> AppDatabase,
    override val changes: Flow<Unit>,
    directory: File = File(context.filesDir, "sync"),
    safetyDirectory: File = File(context.filesDir, "sync_safety"),
    preferences: String = PREFERENCES,
    private val settings: BackupSettings = BackupSettings(context),
    private val main: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val now: () -> Long = System::currentTimeMillis,
    /** The "list/id" of everything an unfinished, saved workout names. */
    private val savedWorkout: suspend () -> Set<String> = { emptySet() },
) : FolderSync {
    private val store = SyncStore(context, directory, preferences)
    val safetyCopies = SafetyCopies(safetyDirectory)
    private val mutex = Mutex()
    private val on = MutableStateFlow(store.isOn)
    private val restored = MutableStateFlow(store.turnedOffByRestore)
    private val changedBoth = MutableStateFlow(store.clashes)
    private val generation = MutableStateFlow(0)
    private val waiting = MutableStateFlow(false)

    override val isOn: StateFlow<Boolean> = on.asStateFlow()
    override val turnedOffByRestore: StateFlow<Boolean> = restored.asStateFlow()
    /** Items both devices changed, for the person to check. */
    val clashes: StateFlow<List<String>> = changedBoth.asStateFlow()
    /** Counts the times synced data replaced this device's, so screens can read settings again. */
    val applied: StateFlow<Int> = generation.asStateFlow()

    /** True while the first sync waits for a saved, unfinished workout to be finished or discarded. */
    val waitingForSavedWorkout: StateFlow<Boolean> = waiting.asStateFlow()

    private val dao get() = database().backupDao()
    private val backups get() = BackupService(dao, settings = settings)

    fun clearClashes() {
        store.clashes = emptyList()
        changedBoth.value = emptyList()
    }

    override suspend fun turnOn() = locked {
        val device = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }
        store.start(device)
        val db = database()
        db.withTransaction { jumpIds(db) }
        store.sequences = sequences(db)
        on.value = true
        restored.value = false
    }

    override suspend fun turnOff() = locked { forget(restored = false) }

    /** Called before a restore replaces the data, so the restored data is never taken for deletions. */
    suspend fun turnOffForRestore() = locked { if (store.isOn) forget(restored = true) }

    private fun forget(restored: Boolean) {
        store.forget(restored)
        on.value = false
        this.restored.value = restored
        changedBoth.value = emptyList()
        waiting.value = false
    }

    private suspend fun <T> locked(block: suspend () -> T): T = mutex.withLock { withContext(io) { block() } }

    override suspend fun run(folder: SyncFolder, mayApply: () -> Boolean): SyncOutcome =
        guarded { sync(folder, null, mayApply) }

    override suspend fun join(folder: SyncFolder, question: SyncOutcome.AskToCombine, mayApply: () -> Boolean): SyncOutcome =
        guarded { sync(folder, question, mayApply) }

    private suspend fun guarded(block: suspend () -> SyncOutcome): SyncOutcome = try {
        locked { block() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: SyncFolderLostException) {
        SyncOutcome.FolderLost
    } catch (e: Exception) {
        Log.w(TAG, "Sync failed", e)
        SyncOutcome.Failed
    }

    /** The data here as a backup, and as rows. */
    private class Local(val data: BackupData, val json: String, val rows: Rows)

    private suspend fun local(): Local {
        val exported = backups.export() as? BackupResult.Success ?: throw IOException("Cannot read the data")
        return Local(exported.value.data, exported.value.json, exported.value.data.toRows())
    }

    private class Incoming(val revision: Revision, val data: BackupData, val bytes: ByteArray)

    private class Folder(val others: List<Incoming>, val unreadable: Boolean, val own: List<SyncFile>)

    private sealed interface Read {
        data class Ok(val folder: Folder) : Read
        data class Pause(val outcome: SyncOutcome) : Read
    }

    private suspend fun readFolder(folder: SyncFolder, me: String, head: Revision?): Read {
        val files = folder.list().mapNotNull { file -> SyncCodec.parseName(file.name)?.let { it to file } }
        val own = files.filter { it.first.first == me }.sortedByDescending { it.first.second }.map { it.second }
        val others = ArrayList<Incoming>()
        var unreadable = false
        val peers = HashMap(store.peers)
        files.filter { it.first.first != me }.groupBy { it.first.first }.toSortedMap().forEach { (device, theirs) ->
            val newestFirst = theirs.sortedByDescending { it.first.second }
            if (head != null && head.covers(device, newestFirst.first().first.second)) return@forEach
            var found = false
            for ((name, file) in newestFirst) {
                if (head != null && head.covers(device, name.second)) {
                    found = true
                    break
                }
                val bytes = try {
                    folder.read(file, SyncCodec.MAX_BYTES)
                } catch (e: SyncFolderLostException) {
                    throw e
                } catch (e: IOException) {
                    Log.w(TAG, "Cannot read ${file.name}", e)
                    continue
                }
                when (val decoded = SyncCodec.decode(file.name, bytes, backups)) {
                    is Decoded.Pause -> return Read.Pause(
                        if (decoded.newer) SyncOutcome.UpdateThisDevice else SyncOutcome.UpdateOtherDevice,
                    )
                    Decoded.Skip -> continue
                    is Decoded.Ok -> {
                        others += Incoming(decoded.revision, decoded.data, bytes)
                        peers[device] = now()
                        found = true
                        break
                    }
                }
            }
            if (!found) unreadable = true
        }
        store.peers = peers
        return Read.Ok(Folder(others, unreadable, own))
    }

    private suspend fun sync(folder: SyncFolder, consent: SyncOutcome.AskToCombine?, mayApply: () -> Boolean): SyncOutcome {
        if (!store.isOn) return SyncOutcome.Off
        val me = checkNotNull(store.device)
        val db = database()
        val current = sequences(db)
        if (store.sequences.any { (table, seq) -> (current[table] ?: 0) < seq }) {
            // The counters only rise while sync is on. A lower one is another database, not deletions.
            forget(restored = true)
            return SyncOutcome.Off
        }
        finishInterrupted()
        waiting.value = false
        var local = local()
        var head = store.head(backups)

        // This device's own changes are written first, whether or not anything can be applied now.
        if (head != null && (head.rows != local.rows || store.backupVersion != BackupService.CURRENT_VERSION)) {
            head = next(head, local.rows, head.header.seen, now(), deletedBy(head, local.rows), head.header.replaced)
            save(head, local.data)
        }
        if (head != null) publish(folder, head)

        val read = when (val result = readFolder(folder, me, head)) {
            is Read.Pause -> return result.outcome
            is Read.Ok -> result.folder
        }

        if (head == null) return firstRun(folder, me, local, read, consent, mayApply)

        var merged: Revision = head
        val clashes = ArrayList<Clash>()
        for (incoming in read.others) {
            val other = incoming.revision
            if (merged.covers(other)) continue
            store.saveCopy(other.header.device, other.header.number, incoming.bytes)
            val seen = join(merged.header.seen, other.header.seen)
            merged = when {
                other.rows == merged.rows -> Revision(
                    merged.header.copy(
                        seen = seen,
                        deleted = merged.header.deleted + other.header.deleted,
                        replaced = merged.header.replaced + other.header.replaced,
                    ),
                    merged.rows,
                )
                // It was made from everything here, and nothing changed here since.
                other.includes(merged) ->
                    next(merged, other.rows, seen, other.header.savedAt, other.header.deleted, other.header.replaced)
                else -> {
                    val result = combine(me, merged, other)
                    clashes += result.clashes
                    val savedAt = maxOf(merged.header.savedAt, other.header.savedAt)
                    if (result.rows == merged.rows) {
                        Revision(merged.header.copy(seen = seen, deleted = result.deleted, replaced = result.replaced), merged.rows)
                    } else next(merged, result.rows, seen, savedAt, result.deleted, result.replaced)
                }
            }
        }

        val outcome = if (merged.rows == local.rows) {
            save(merged, local.data)
            // This device's side may have won, which changes nothing here and is still worth a look.
            note(clashes)
            if (read.unreadable && read.others.isEmpty()) SyncOutcome.WaitingForFiles else SyncOutcome.UpToDate
        } else {
            apply(local, merged, clashes, mayApply) ?: return SyncOutcome.TryLater
        }
        publish(folder, checkNotNull(store.head(backups)))
        prune()
        return outcome
    }

    private suspend fun firstRun(
        folder: SyncFolder,
        me: String,
        before: Local,
        read: Folder,
        consent: SyncOutcome.AskToCombine?,
        mayApply: () -> Boolean,
    ): SyncOutcome {
        if (read.others.isEmpty()) {
            if (read.unreadable) return SyncOutcome.WaitingForFiles
            val local = withOwnIds(me, before, mayApply) ?: return SyncOutcome.TryLater
            val number = store.nextNumber()
            val first = Revision(SyncHeader(SyncCodec.FORMAT, me, number, now(), mapOf(me to number)), local.rows)
            save(first, local.data)
            publish(folder, first)
            return SyncOutcome.UpToDate
        }
        // Older files still in the folder are where the others' common earlier version comes from.
        if (read.others.size > 1) keepOlder(folder, me, read)
        val between = ArrayList<Clash>()
        // The other devices' newest files, made into one.
        var theirs = read.others.first().revision
        for (incoming in read.others.drop(1)) {
            val other = incoming.revision
            theirs = when {
                other.includes(theirs) -> other
                theirs.includes(other) -> theirs
                else -> {
                    val result = combine(me, theirs, other)
                    between += result.clashes
                    Revision(
                        theirs.header.copy(
                            seen = join(theirs.header.seen, other.header.seen),
                            savedAt = maxOf(theirs.header.savedAt, other.header.savedAt),
                            deleted = result.deleted, replaced = result.replaced,
                        ),
                        result.rows,
                    )
                }
            }
        }
        var local = before
        val empty = isEmpty(local.rows)
        if (!empty) {
            val token = read.others.map { "${it.revision.header.device}_${it.revision.header.number}" }.sorted().joinToString()
            if (consent == null || consent.token != token) {
                return SyncOutcome.AskToCombine(workouts(local.rows), workouts(theirs.rows), token)
            }
            if (!withContext(main) { mayApply() }) return SyncOutcome.TryLater
            // Before any copy is written: the question is asked again and again while this holds.
            if (local.rows.hasLocalIds()) {
                waiting.value = savedWorkout().isNotEmpty()
                if (waiting.value) return SyncOutcome.TryLater
            }
            val at = now()
            safetyCopies.beforeCombining(at, "this-device", local.json, backups)
            safetyCopies.beforeCombining(at, "folder", json(theirs.rows, local.data), backups)
            local = withOwnIds(me, local, mayApply) ?: return SyncOutcome.TryLater
        }
        val result = if (empty) {
            // A new install: the folder's data as it is, with this device's settings where it says nothing.
            Merged(theirs.rows, theirs.header.deleted, theirs.header.replaced, emptyList())
        } else {
            val known = store.former(backups)?.rows.orEmpty()
                .flatMapTo(HashSet()) { (list, rows) -> rows.keys.map { "$list/$it" } }
            val paired = pair(theirs.rows, local.rows, known)
            // What is here stays, even if the folder once saw it deleted: it may be restored from a copy.
            val folder = theirs.version().copy(
                deleted = theirs.header.deleted.filterKeys {
                    it.substringAfter('/').toLong() !in paired.rows[it.substringBefore('/')].orEmpty()
                },
            )
            // Against the defaults, a setting someone chose wins over one nobody touched.
            merge(mapOf(SETTINGS to DEFAULT_SETTINGS), folder, Version(paired.rows, now(), me, replaced = paired.aliases))
        }
        val number = store.nextNumber()
        val joined = Revision(
            SyncHeader(
                SyncCodec.FORMAT, me, number, now(), theirs.header.seen + (me to number),
                deleted = result.deleted, replaced = result.replaced,
            ),
            result.rows,
        )
        // Kept so that the next merge has the version both started from.
        read.others.forEach { store.saveCopy(it.revision.header.device, it.revision.header.number, it.bytes) }
        val outcome = if (joined.rows == local.rows) {
            save(joined, local.data)
            note(between + result.clashes)
            SyncOutcome.UpToDate
        } else {
            apply(local, joined, between + result.clashes, mayApply) ?: return SyncOutcome.TryLater
        }
        publish(folder, checkNotNull(store.head(backups)))
        return outcome
    }

    private suspend fun keepOlder(folder: SyncFolder, me: String, read: Folder) {
        folder.list().forEach { file ->
            val (device, number) = SyncCodec.parseName(file.name) ?: return@forEach
            if (device == me) return@forEach
            val bytes = try {
                folder.read(file, SyncCodec.MAX_BYTES)
            } catch (e: SyncFolderLostException) {
                throw e
            } catch (e: IOException) {
                return@forEach
            }
            if (SyncCodec.decode(file.name, bytes, backups) is Decoded.Ok) store.saveCopy(device, number, bytes)
        }
        read.others.forEach { store.saveCopy(it.revision.header.device, it.revision.header.number, it.bytes) }
    }

    /** Two versions against the one they share, or paired when they never shared any. */
    private fun combine(me: String, mine: Revision, other: Revision): Merged {
        if (mine.header.seen.keys.intersect(other.header.seen.keys).isEmpty()) {
            val (kept, moving) = listOf(mine, other).sortedBy { it.header.device }
            val paired = pair(kept.rows, moving.rows)
            return merge(
                mapOf(SETTINGS to DEFAULT_SETTINGS), kept.version(),
                moving.version().copy(rows = paired.rows, replaced = moving.header.replaced + paired.aliases),
            )
        }
        val shared = store.copies(backups).filter { mine.covers(it) && other.covers(it) }
        val newest = shared.filter { copy -> shared.none { it !== copy && it.covers(copy) && !copy.covers(it) } }
            .sortedWith(compareBy<Revision> { it.header.seen.values.sum() }.thenBy { it.header.device }.thenBy { it.header.number })
        val base = TABLES.associate { table ->
            table.name to newest.fold(emptyMap<Long, JsonObject>()) { rows, copy -> rows + copy.rows[table.name].orEmpty() }
        }
        // Both knew of these deletions, so a row that is there now was made again.
        val known = newest.flatMap { it.header.deleted.keys }.toSet()
        fun Version.since() = copy(deleted = deleted - known)
        return merge(base, mine.version().since(), other.version().since())
    }

    private fun next(
        previous: Revision,
        rows: Rows,
        seen: Map<String, Long>,
        savedAt: Long,
        deleted: Map<String, String>,
        replaced: Map<String, Long>,
    ): Revision {
        val me = checkNotNull(store.device)
        val number = store.nextNumber()
        check(previous.header.device == me)
        return Revision(
            SyncHeader(SyncCodec.FORMAT, me, number, savedAt, seen + (me to number), deleted = deleted, replaced = replaced),
            rows,
        )
    }

    private fun deletedBy(previous: Revision, rows: Rows): Map<String, String> {
        val deleted = HashMap(previous.header.deleted)
        deleted.keys.removeAll { it.substringAfter('/').toLong() in rows[it.substringBefore('/')].orEmpty() }
        TABLES.forEach { table ->
            previous.rows[table.name].orEmpty().forEach { (id, row) ->
                if (id !in rows[table.name].orEmpty()) deleted["${table.name}/$id"] = table.hash(row)
            }
        }
        return deleted
    }

    private fun join(one: Map<String, Long>, two: Map<String, Long>): Map<String, Long> =
        (one.keys + two.keys).associateWith { maxOf(one[it] ?: -1, two[it] ?: -1) }

    private fun data(rows: Rows, frame: BackupData) = rows.toBackupData(frame, settings.read())
    private fun json(rows: Rows, frame: BackupData) = Json.encodeToString(BackupData.serializer(), data(rows, frame))
    private fun bytes(revision: Revision, frame: BackupData) = SyncCodec.encode(revision.header, data(revision.rows, frame))

    private fun save(head: Revision, frame: BackupData) {
        store.saveHead(bytes(head, frame))
        store.backupVersion = BackupService.CURRENT_VERSION
    }

    /**
     * Replaces the data with [merged]'s, or returns null when that must wait. The version is saved as
     * pending first and promoted after the commit, so a crash between the two is recognised.
     */
    private suspend fun apply(local: Local, merged: Revision, clashes: List<Clash>, mayApply: () -> Boolean): SyncOutcome? {
        val data = data(merged.rows, local.data)
        if (backups.parse(Json.encodeToString(BackupData.serializer(), data)) !is BackupResult.Success) {
            throw IOException("The merged data does not pass the restore checks")
        }
        // Deleting what a saved workout names would take it off the Resume list.
        fun Rows.has(key: String) = this[key.substringBefore('/')]?.containsKey(key.substringAfter('/').toLong()) == true
        waiting.value = savedWorkout().any { local.rows.has(it) && !merged.rows.has(it) }
        if (waiting.value || !withContext(main) { mayApply() }) return null
        safetyCopies.daily(now(), local.json, backups)
        store.savePending(bytes(merged, local.data))
        val db = database()
        return withContext(NonCancellable) {
            val replaced = db.withTransaction {
                if (local().rows != local.rows) return@withTransaction false
                replaceData(db, data)
                true
            }
            if (!replaced) {
                store.dropPending()
                return@withContext null
            }
            runCatching { settings.apply(merged.rows[SETTINGS]?.get(0L)) }
                .onFailure { Log.w(TAG, "Settings not applied", it) }
            store.promotePending()
            store.backupVersion = BackupService.CURRENT_VERSION
            store.sequences = sequences(db)
            note(clashes)
            generation.value++
            counted(local.rows, merged.rows, clashes.size)
        }
    }

    private fun note(clashes: List<Clash>) {
        if (clashes.isEmpty()) return
        val names = clashes.map { "${it.list}\t${it.label.replace('\n', ' ')}" }
        store.clashes = (store.clashes + names).distinct().takeLast(MAX_CLASHES)
        changedBoth.value = store.clashes
    }

    /** Replaces everything, inside a transaction. */
    private suspend fun replaceData(db: AppDatabase, data: BackupData) {
        val sqlite = db.openHelper.writableDatabase
        // Backups do not carry which weights an import added, so it is carried over here. A day has one weight.
        val imported = sqlite.query("SELECT date, importId FROM body_weights WHERE importId IS NOT NULL").use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getLong(1)) }
        }
        dao.replaceAll(data.toSnapshot())
        imported.forEach { (date, importId) ->
            sqlite.execSQL("UPDATE body_weights SET importId = ? WHERE date = ?", arrayOf<Any>(importId, date))
        }
        // The other device's ids raised the counters to its range; move past both.
        jumpIds(db)
    }

    /**
     * The data here, renumbered into this device's own range if it has not been yet, or null when that
     * must wait. A saved workout names exercises and programs by number, so it has to be done with first.
     */
    private suspend fun withOwnIds(me: String, local: Local, mayApply: () -> Boolean): Local? {
        if (!local.rows.hasLocalIds()) return local
        waiting.value = savedWorkout().isNotEmpty()
        if (waiting.value || !withContext(main) { mayApply() }) return null
        safetyCopies.daily(now(), local.json, backups)
        val data = data(local.rows.withOwnIds(me), local.data)
        val db = database()
        return withContext(NonCancellable) {
            val replaced = db.withTransaction {
                if (local().rows != local.rows) return@withTransaction false
                replaceData(db, data)
                true
            }
            if (!replaced) return@withContext null
            store.sequences = sequences(db)
            generation.value++
            local()
        }
    }

    /** A crash after the commit leaves the pending version matching the database. */
    private suspend fun finishInterrupted() {
        val pending = store.pending(backups) ?: return store.dropPending()
        val rows = local().rows
        if (TABLES.filter { it.name != SETTINGS }.all { rows[it.name].orEmpty() == pending.rows[it.name].orEmpty() }) {
            settings.apply(pending.rows[SETTINGS]?.get(0L))
            store.promotePending()
            store.sequences = sequences(database())
        } else {
            store.dropPending()
        }
    }

    private suspend fun publish(folder: SyncFolder, head: Revision) {
        val number = head.header.number
        if (number <= store.published) return
        val bytes = bytes(head, local().data)
        if (bytes.size > SyncCodec.MAX_BYTES) throw IOException("The data is too large to sync")
        val name = SyncCodec.name(head.header.device, number)
        // A run cut off after creating it leaves a file of this name, perhaps half written.
        folder.list().filter { it.name == name }.forEach { folder.delete(it) }
        val file = folder.create(name, bytes)
        if (!folder.read(file, SyncCodec.MAX_BYTES).contentEquals(bytes)) {
            folder.delete(file)
            throw IOException("The sync file does not read back")
        }
        store.saveCopy(head.header.device, number, bytes)
        store.published = number
        folder.list().mapNotNull { other -> SyncCodec.parseName(other.name)?.let { it to other } }
            .filter { it.first.first == head.header.device }.sortedByDescending { it.first.second }.drop(KEEP_FILES)
            .forEach { runCatching { folder.delete(it.second) } }
    }

    /** Drops copies that a newer one, known to every device still in use, has replaced. */
    private fun prune() {
        val copies = store.copies(backups)
        val active = store.peers.filterValues { now() - it < FORGET_AFTER }.keys
        val latest = active.mapNotNull { peer -> copies.filter { it.header.device == peer }.maxByOrNull { it.header.number } }
        if (latest.size < active.size) return
        val common = copies.filter { copy -> latest.all { it.covers(copy) } }.maxByOrNull { it.header.seen.values.sum() } ?: return
        // Each device's newest stays however long it is silent: it is the base when it comes back.
        val newest = copies.groupBy { it.header.device }.values.map { own -> own.maxBy { it.header.number } }
        copies.filter { it !== common && common.covers(it) && it !in newest }.forEach(store::deleteCopy)
    }

    private fun isEmpty(rows: Rows) = TABLES.all { it.name == SETTINGS || rows[it.name].isNullOrEmpty() }

    private fun workouts(rows: Rows): Int =
        rows["workoutSessions"].orEmpty().size + rows["intervalRecords"].orEmpty().size +
            rows["records"].orEmpty().values.map { it.string("date") to it.string("time") }.distinct().size

    private fun counted(before: Rows, after: Rows, clashes: Int): SyncOutcome.Applied {
        fun changed(list: String) = (before[list].orEmpty().keys + after[list].orEmpty().keys)
            .count { before[list]?.get(it) != after[list]?.get(it) }
        val workouts = changed("workoutSessions") + changed("intervalRecords")
        val programs = changed("programs") + changed("intervalPrograms")
        val other = listOf("exercises", "groups", "todoTasks", "bodyWeights", "chainPlacements", SETTINGS).sumOf(::changed)
        return SyncOutcome.Applied(workouts, programs, other, clashes)
    }

    private fun jumpIds(db: AppDatabase) {
        val sqlite = db.openHelper.writableDatabase
        ID_TABLES.forEach { table ->
            // Past SHARED_IDS, so a row made from here on is never renumbered when this device rejoins.
            val step = SHARED_IDS + (SecureRandom().nextLong() ushr 24)
            sqlite.execSQL(
                "INSERT INTO sqlite_sequence(name, seq) SELECT '$table', 0 " +
                    "WHERE NOT EXISTS (SELECT 1 FROM sqlite_sequence WHERE name = '$table')",
            )
            sqlite.execSQL(
                "UPDATE sqlite_sequence SET seq = MAX(seq, (SELECT COALESCE(MAX(id), 0) FROM $table)) + $step WHERE name = '$table'",
            )
        }
    }

    private fun sequences(db: AppDatabase): Map<String, Long> =
        db.openHelper.writableDatabase.query("SELECT name, seq FROM sqlite_sequence").use { cursor ->
            buildMap { while (cursor.moveToNext()) if (cursor.getString(0) in ID_TABLES) put(cursor.getString(0), cursor.getLong(1)) }
        }

    private fun SecureRandom.nextLong(bound: Long): Long = Math.floorMod(nextLong(), bound)

    companion object {
        const val PREFERENCES = "folder_sync_state"
        private const val TAG = "FolderSync"
        private const val KEEP_FILES = 3
        private const val MAX_CLASHES = 100
        private const val FORGET_AFTER = 90L * 24 * 60 * 60 * 1000

        val ID_TABLES = listOf(
            "exercise_groups", "exercises", "training_records", "programs", "program_loops", "program_exercises",
            "interval_programs", "interval_program_exercises", "interval_records", "todo_tasks", "todo_items",
            "workout_sessions", "session_exercises", "set_entries", "body_weights",
        )
    }
}
