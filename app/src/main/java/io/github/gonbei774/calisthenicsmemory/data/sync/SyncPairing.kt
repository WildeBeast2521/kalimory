package io.github.gonbei774.calisthenicsmemory.data.sync

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Ids below this were handed out by one device alone, so two devices may use the same one. */
internal const val SHARED_IDS = 1L shl 40

/**
 * Moves every row a device numbered on its own into a range of its own, before anyone else sees it.
 * From then on an id names one item everywhere.
 */
internal fun Rows.withOwnIds(device: String): Rows {
    val offset = (1 + sha256(device.toByteArray()).take(5).toLong(16)) * SHARED_IDS
    var rows = this
    TABLES.filter { it.name != SETTINGS && it.name != "chainPlacements" }.forEach { table ->
        rows = rows.moved(table, rows[table.name].orEmpty().keys.filter { it < SHARED_IDS }.associate { "${table.name}/$it" to it + offset })
    }
    return rows
}

internal fun Rows.hasLocalIds(): Boolean =
    TABLES.any { table -> table.name != SETTINGS && this[table.name].orEmpty().keys.any { it < SHARED_IDS } }

internal class Paired(val rows: Rows, val aliases: Map<String, Long>)

/**
 * Rewrites [joining], which never merged with [kept], so that an item both have takes the kept id.
 * Merging the two afterwards then adds everything once. The renamings are returned to be recorded,
 * for a device that has seen only the joining side's ids. [known] are the "list/id" this device synced
 * before: the same id there is the same item, however much it was edited since.
 */
internal fun pair(kept: Rows, joining: Rows, known: Set<String> = emptySet()): Paired {
    val aliases = HashMap<String, Long>()
    var moving = joining
    TABLES.filter { it.name != SETTINGS && it.name != "chainPlacements" }.forEach { table ->
        val theirs = kept[table.name].orEmpty()
        // A copied or restored database can hand two different items the same id.
        val apart = moving[table.name].orEmpty().filter { (id, row) ->
            id in theirs && "${table.name}/$id" !in known && !sameOrigin(table.name, theirs.getValue(id), row)
        }
        moving = moving.moved(table, apart.entries.associate { (id, row) -> "${table.name}/$id" to freshId(table, id, row) })
        val mine = moving[table.name].orEmpty()
        val matches = HashMap<Long, Long>()
        mine.keys.filter { it in theirs }.forEach { matches[it] = it }
        matchers(table, kept, moving).forEach { key ->
            val taken = matches.values.toHashSet()
            val free = theirs.keys.sorted().filter { it !in taken }.groupByTo(HashMap()) { key.kept(theirs.getValue(it)) }
            mine.keys.sorted().filter { it !in matches }.forEach { id ->
                val wanted = key.joining(mine.getValue(id)) ?: return@forEach
                free[wanted]?.removeFirstOrNull()?.let { matches[id] = it }
            }
        }
        val renamed = matches.filter { it.key != it.value }.entries.associate { "${table.name}/${it.key}" to it.value }
        moving = moving.moved(table, renamed)
        aliases += renamed
    }
    return Paired(moving, aliases)
}

private val IDENTITY = mapOf(
    "groups" to listOf("name"),
    "exercises" to listOf("name", "type"),
    "programs" to listOf("name"),
    "programLoops" to listOf("programId"),
    "programExercises" to listOf("programId", "exerciseId"),
    "intervalPrograms" to listOf("name"),
    "intervalProgramExercises" to listOf("programId", "exerciseId"),
    "records" to listOf("exerciseId", "date", "time"),
    "intervalRecords" to listOf("programName", "date", "time"),
    "todoTasks" to listOf("type", "referenceId", "name"),
    "todoItems" to listOf("todoTaskId", "type", "referenceId"),
    "workoutSessions" to listOf("startedAtEpochMillis", "sourceType"),
    "sessionExercises" to listOf("workoutSessionId", "exerciseId"),
    "setEntries" to listOf("sessionExerciseId"),
    "bodyWeights" to listOf("date"),
)

private fun sameOrigin(table: String, one: JsonObject, two: JsonObject) =
    IDENTITY.getValue(table).all { one[it] == two[it] }

/** An id no counter hands out, the same each time the same row is moved. */
private fun freshId(table: Table, id: Long, row: JsonObject) =
    (1L shl 62) + sha256("${table.name}/$id/${table.content(row)}".toByteArray()).take(14).toLong(16)

/** Moves the rows of [table] and everything that points at them, each exactly once. */
private fun Rows.moved(table: Table, moves: Map<String, Long>): Rows {
    if (moves.isEmpty()) return this
    fun to(list: String, id: Long) = moves["$list/$id"] ?: id
    return TABLES.associate { other ->
        other.name to this[other.name].orEmpty().entries.associate { (id, row) ->
            var changed = row
            other.refs.forEach { ref ->
                val target = ref.target(row) ?: return@forEach
                val value = row.long(ref.field) ?: return@forEach
                if (to(target, value) != value) changed = JsonObject(changed + (ref.field to JsonPrimitive(to(target, value))))
            }
            val newId = when (other.name) {
                SETTINGS -> id
                "chainPlacements" -> to("exercises", id)
                else -> to(other.name, id)
            }
            if (newId != id) changed = JsonObject(changed + (other.idField to JsonPrimitive(newId)))
            newId to changed
        }
    }
}

private class Matcher(val kept: (JsonObject) -> Any?, val joining: (JsonObject) -> Any?) {
    constructor(key: (JsonObject) -> Any?) : this(key, key)
}

private fun matchers(table: Table, kept: Rows, joining: Rows): List<Matcher> = when (table.name) {
    "groups" -> listOf(Matcher { it.string("name") })
    "exercises" -> listOf(
        Matcher { it.string("catalogId") },
        Matcher { it.string("name")?.lowercase() to it.string("type") },
    )
    "programs" -> listOf(Matcher({ whole(kept, table, it) }, { whole(joining, table, it) }))
    "intervalPrograms" -> listOf(Matcher({ whole(kept, table, it) }, { whole(joining, table, it) }))
    "programLoops", "programExercises", "intervalProgramExercises" ->
        listOf(Matcher { it.long("programId") to table.content(it).without("id") })
    "todoTasks" -> listOf(Matcher({ todo(kept, table, it) }, { todo(joining, table, it) }))
    "todoItems" -> listOf(Matcher { Triple(it.long("todoTaskId"), it.string("type"), it.long("referenceId")) })
    "workoutSessions" -> listOf(
        // A start known only to the minute or the day can name two workouts, so they must share an exercise.
        Matcher({ session(kept, it) }, { session(joining, it) }),
    )
    "sessionExercises" -> listOf(Matcher { Triple(it.long("workoutSessionId"), it.long("orderIndex"), it.long("exerciseId")) })
    // Two sets logged apart can sit in the same place; only an identical one is the same set.
    "setEntries" -> listOf(Matcher { it.long("orderIndex") to table.content(it).without("id") })
    "bodyWeights" -> listOf(Matcher { it.string("date") })
    else -> listOf(Matcher { table.content(it).without("id") })
}

private fun JsonObject.without(field: String) = JsonObject(filterKeys { it != field })

/** A program or routine with everything in it, ignoring ids. */
private fun whole(rows: Rows, table: Table, program: JsonObject): Any {
    val id = program.long("id")
    val lists = if (table.name == "programs") listOf("programLoops", "programExercises") else listOf("intervalProgramExercises")
    return table.content(program).without("id") to lists.map { list ->
        rows[list].orEmpty().values.filter { it.long("programId") == id }
            .sortedWith(compareBy<JsonObject> { it.long("sortOrder") }.thenBy { it.long("id") })
            .map { row -> row.filterKeys { it !in setOf("id", "programId", "loopId") } }
    }
}

private fun todo(rows: Rows, table: Table, task: JsonObject): Any {
    val items = rows["todoItems"].orEmpty().values.filter { it.long("todoTaskId") == task.long("id") }
        .sortedWith(compareBy<JsonObject> { it.long("sortOrder") }.thenBy { it.long("id") })
        .map { it.string("type") to it.long("referenceId") }
    val repeat = listOf("name", "repeatDays", "cycleLength", "cycleStart").map { task[it] ?: JsonNull }
    return Triple(items, repeat, if (items.isEmpty()) task.string("type") to task.long("referenceId") else null)
}

private fun session(rows: Rows, session: JsonObject): Any {
    val exact = session.string("timePrecision") == "EXACT"
    val names = if (exact) emptyList() else rows["sessionExercises"].orEmpty().values
        .filter { it.long("workoutSessionId") == session.long("id") }.mapNotNull { it.string("exerciseNameSnapshot")?.lowercase() }.sorted()
    return Triple(session.long("startedAtEpochMillis"), session.string("sourceType"), names)
}
