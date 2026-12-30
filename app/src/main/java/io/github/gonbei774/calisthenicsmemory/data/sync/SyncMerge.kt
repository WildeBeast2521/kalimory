package io.github.gonbei774.calisthenicsmemory.data.sync

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** One device's data as it saved it. */
internal data class Version(
    val rows: Rows,
    val savedAt: Long,
    val device: String,
    /** "list/id" to the hash of the row when it went. */
    val deleted: Map<String, String> = emptyMap(),
    /** "list/old id" to the id used instead. */
    val replaced: Map<String, Long> = emptyMap(),
)

/** An item both devices changed; the later change stays. */
internal data class Clash(val list: String, val id: Long, val label: String)

internal data class Merged(
    val rows: Rows,
    val deleted: Map<String, String>,
    val replaced: Map<String, Long>,
    val clashes: List<Clash>,
)

/**
 * Three-way merge of two devices' data against [base], the data both had last. Pure, and the same
 * whichever device runs it: every choice comes from the two versions, never from which one is local.
 */
internal fun merge(base: Rows, one: Version, two: Version): Merged {
    val (later, earlier) = if (compareValuesBy(one, two, { it.savedAt }, { it.device }) >= 0) one to two else two to one
    val aliases = HashMap(earlier.replaced + later.replaced)
    var old = base.renumbered(aliases)
    var high = later.rows.renumbered(aliases)
    var low = earlier.rows.renumbered(aliases)

    // The same new item on both sides becomes one, table by table so children see their parent's id.
    UNIQUE_KEYS.forEach { (list, keys) ->
        keys.forEach { key ->
            val known = old[list].orEmpty().keys
            val added = high[list].orEmpty().filterKeys { it !in known && it !in low[list].orEmpty() }
                .entries.mapNotNull { (id, row) -> key(row)?.let { it to id } }.toMap()
            val found = low[list].orEmpty()
                .filterKeys { it !in known && it !in high[list].orEmpty() }
                .mapNotNull { (id, row) -> added[key(row)]?.let { id to it } }
            if (found.isNotEmpty()) {
                found.forEach { (a, b) -> aliases["$list/${maxOf(a, b)}"] = minOf(a, b) }
                old = old.renumbered(aliases)
                high = high.renumbered(aliases)
                low = low.renumbered(aliases)
            }
        }
    }

    high = high.keepingLinks(old)
    low = low.keepingLinks(old)

    val clashes = LinkedHashSet<Clash>()
    val out = LinkedHashMap<String, MutableMap<Long, JsonObject>>()
    TABLES.forEach { table ->
        val x = old[table.name].orEmpty()
        val y = high[table.name].orEmpty()
        val z = low[table.name].orEmpty()
        val rows = sortedMapOf<Long, JsonObject>()
        (x.keys + y.keys + z.keys).forEach { id ->
            val was = x[id]
            val mine = y[id]
            val theirs = z[id]
            if (mine != null && theirs != null) {
                rows[id] = mergeRow(table, was, mine, theirs) { clashes += Clash(table.name, id, label(table.name, mine)) }
            } else {
                val row = mine ?: theirs ?: return@forEach
                val other = if (mine != null) earlier else later
                val unchanged = (was != null && table.content(was) == table.content(row)) ||
                    other.deleted["${table.name}/$id"] == table.hash(row)
                if (!unchanged) rows[id] = row
            }
        }
        out[table.name] = rows
    }

    // An entry emptied by a deletion goes first, so an edit to it does not bring the deleted item back.
    val kept = out.getValue("todoItems").values.map { it.long("todoTaskId") }.toSet()
    val had = listOf(old, high, low).flatMap { it["todoItems"].orEmpty().values }.map { it.long("todoTaskId") }.toSet()
    out.getValue("todoTasks").keys.removeAll { it in had && it !in kept }
    bringBackParents(out, listOf(high, low, old))
    settleUniqueKeys(out, old, high, clashes)
    settleTodos(out, old, high, low)

    val deleted = HashMap(earlier.deleted + later.deleted)
    TABLES.forEach { table ->
        listOf(old, high, low).forEach { side ->
            side[table.name].orEmpty().forEach { (id, row) ->
                val key = "${table.name}/$id"
                if (id !in out.getValue(table.name) && key !in deleted) deleted[key] = table.hash(row)
            }
        }
    }
    deleted.keys.removeAll { key -> key.substringAfter('/').toLong() in out[key.substringBefore('/')].orEmpty() }
    return Merged(out, deleted, aliases, clashes.toList())
}

/** The rows that must be unique, so the same one added twice can be told apart from two items. */
private val UNIQUE_KEYS: List<Pair<String, List<(JsonObject) -> String?>>> = listOf(
    "groups" to listOf({ row -> row.string("name") }),
    "exercises" to listOf(
        { row -> row.string("catalogId") },
        { row -> "${row.string("name")?.lowercase()}\u0000${row.string("type")}" },
    ),
    "bodyWeights" to listOf({ row -> row.string("date") }),
)

/** Follows [aliases] to the id in use; a loop in a damaged file ends where it started. */
private fun resolve(aliases: Map<String, Long>, list: String, id: Long): Long {
    var current = id
    val seen = hashSetOf(id)
    while (true) {
        current = aliases["$list/$current"] ?: return current
        if (!seen.add(current)) return id
    }
}

internal fun Rows.renumbered(aliases: Map<String, Long>): Rows {
    if (aliases.isEmpty()) return this
    return TABLES.associate { table ->
        val rows = sortedMapOf<Long, JsonObject>()
        this[table.name].orEmpty().toSortedMap().forEach { (id, row) ->
            var changed = row
            table.refs.forEach { ref ->
                val target = ref.target(row) ?: return@forEach
                val value = row.long(ref.field) ?: return@forEach
                val to = resolve(aliases, target, value)
                if (to != value) changed = JsonObject(changed + (ref.field to JsonPrimitive(to)))
            }
            val newId = if (table.name == SETTINGS) {
                id
            } else if (table.name == "chainPlacements") {
                resolve(aliases, "exercises", id)
            } else {
                resolve(aliases, table.name, id)
            }
            if (newId != id) {
                // Two rows became one: the one that already had the id stays.
                if (newId in this[table.name].orEmpty()) return@forEach
                changed = JsonObject(changed + (table.idField to JsonPrimitive(newId)))
            }
            rows[newId] = changed
        }
        table.name to rows
    }
}

/** A link the database cleared because this side deleted the parent is not an edit of the row. */
private fun Rows.keepingLinks(old: Rows): Rows = TABLES.associate { table ->
    val cleared = table.refs.filter { it.link == Link.CLEARED }
    table.name to this[table.name].orEmpty().mapValues { (id, row) ->
        val was = old[table.name]?.get(id)
        var kept = row
        if (was != null) cleared.forEach { ref ->
            val before = was.long(ref.field) ?: return@forEach
            val value = row[ref.field]
            if ((value == null || value == JsonNull) && before !in this[ref.target(was)].orEmpty()) {
                kept = JsonObject(kept + (ref.field to JsonPrimitive(before)))
            }
        }
        kept
    }
}

private fun mergeRow(table: Table, was: JsonObject?, mine: JsonObject, theirs: JsonObject, clash: () -> Unit): JsonObject {
    val result = LinkedHashMap<String, JsonElement>()
    val fields = (mine.keys + theirs.keys).toMutableSet()
    val groups = table.together.map { it.intersect(fields) }.filter { it.isNotEmpty() }.toMutableList()
    val grouped = groups.flatten().toSet()
    groups += (fields - grouped).map { setOf(it) }
    groups.forEach { group ->
        fun of(row: JsonObject?) = group.map { row?.get(it) ?: JsonNull }
        val y = of(mine)
        val z = of(theirs)
        val x = was?.let(::of)
        val single = group.singleOrNull()
        val chosen: List<JsonElement> = when {
            y == z -> y
            // A side that does not state a setting has no opinion on it.
            table.name == SETTINGS && group.all { it !in mine } -> z
            table.name == SETTINGS && group.all { it !in theirs } -> y
            x != null && y == x -> z
            x != null && z == x -> y
            // Never merged before, so "not in the rotation" is only the side that never had it there.
            x == null && single == "rotationOrder" && (y[0] == JsonNull) != (z[0] == JsonNull) -> listOf(if (y[0] == JsonNull) z[0] else y[0])
            single == "updatedAtEpochMillis" -> listOf(maxOfNumbers(y[0], z[0]))
            single == "lastCompletedDate" -> listOf(maxOfText(y[0], z[0]))
            single == "ownedEquipment" || single == "unfollowedChains" -> listOf(mergeNames(x?.get(0), y[0], z[0]))
            else -> {
                if (table.name != SETTINGS && group.none { it in table.order }) clash()
                y
            }
        }
        group.forEachIndexed { i, field -> if (field in mine || field in theirs) result[field] = chosen[i] }
    }
    return JsonObject(result)
}

private fun maxOfNumbers(a: JsonElement, b: JsonElement) =
    if (((a as? JsonPrimitive)?.content?.toLongOrNull() ?: Long.MIN_VALUE) >=
        ((b as? JsonPrimitive)?.content?.toLongOrNull() ?: Long.MIN_VALUE)
    ) a else b

private fun maxOfText(a: JsonElement, b: JsonElement) = when {
    a == JsonNull -> b
    b == JsonNull -> a
    else -> if ((a as JsonPrimitive).content >= (b as JsonPrimitive).content) a else b
}

/** Additions and removals from both sides. "Never chosen" (null) is a value of its own. */
private fun mergeNames(was: JsonElement?, mine: JsonElement, theirs: JsonElement): JsonElement {
    val y = mine.asNames()
    val z = theirs.asNames()
    if (y == null || z == null) return if (was != null && mine == was) theirs else if (was != null && theirs == was) mine else if (y == null) theirs else mine
    val x = was?.asNames().orEmpty()
    return JsonArray(((y intersect z) + (y - x) + (z - x)).sorted().map(::JsonPrimitive))
}

/** A row kept from one side needs what the other side deleted: the parent, and what went with it. */
private fun bringBackParents(out: Map<String, MutableMap<Long, JsonObject>>, sources: List<Rows>) {
    do {
        var added = false
        TABLES.forEach { table ->
            // A link that the database would clear still counts as use when the row is new.
            val known = sources.last()[table.name].orEmpty().keys
            table.refs.filter { it.link != Link.REMAP }.forEach { ref ->
                out.getValue(table.name).entries.toList().forEach rows@{ (rowId, row) ->
                    if (ref.link == Link.CLEARED && rowId in known) return@rows
                    val target = ref.target(row) ?: return@rows
                    val id = row.long(ref.field) ?: return@rows
                    if (id in out.getValue(target)) return@rows
                    val source = sources.firstOrNull { id in it[target].orEmpty() } ?: return@rows
                    restore(out, source, target, id)
                    added = true
                }
            }
        }
    } while (added)
    // What still points at nothing: a required parent that exists nowhere, or a link to clear.
    TABLES.forEach { table ->
        val rows = out.getValue(table.name)
        rows.entries.toList().forEach { (id, row) ->
            table.refs.forEach { ref ->
                val target = ref.target(row) ?: return@forEach
                val value = row.long(ref.field) ?: return@forEach
                if (value !in out.getValue(target)) when (ref.link) {
                    Link.REQUIRED -> rows.remove(id)
                    Link.CLEARED -> rows[id] = JsonObject(rows[id].orEmpty() + (ref.field to JsonNull))
                    else -> Unit
                }
            }
        }
    }
}

private fun restore(out: Map<String, MutableMap<Long, JsonObject>>, source: Rows, list: String, id: Long) {
    out.getValue(list)[id] = source.getValue(list).getValue(id)
    TABLES.forEach { child ->
        child.refs.filter { it.link == Link.REQUIRED }.forEach { ref ->
            source[child.name].orEmpty().forEach { (childId, row) ->
                if (ref.target(row) == list && row.long(ref.field) == id && childId !in out.getValue(child.name)) {
                    restore(out, source, child.name, childId)
                }
            }
        }
    }
}

/** Every unique index the database has; one violation would make every later sync fail. */
private fun settleUniqueKeys(
    out: Map<String, MutableMap<Long, JsonObject>>,
    old: Rows,
    high: Rows,
    clashes: MutableSet<Clash>,
) {
    fun MutableMap<Long, JsonObject>.set(id: Long, field: String, value: JsonElement) {
        this[id] = JsonObject(getValue(id) + (field to value))
    }

    fun rename(list: String, key: (JsonObject, String) -> Any) {
        val rows = out.getValue(list)
        val taken = hashSetOf<Any>()
        rows.keys.sorted().forEach { id ->
            val row = rows.getValue(id)
            val name = row.string("name") ?: return@forEach
            var candidate = name
            var n = 2
            while (key(row, candidate) in taken) candidate = "$name (${n++})"
            taken += key(row, candidate)
            if (candidate != name) rows.set(id, "name", JsonPrimitive(candidate))
        }
    }
    rename("groups") { _, name -> name }
    rename("exercises") { row, name -> name to row.string("type") }

    val exercises = out.getValue("exercises")
    exercises.keys.sorted().groupBy { exercises.getValue(it).string("catalogId") }
        .filterKeys { it != null }.values.forEach { ids -> ids.drop(1).forEach { exercises.set(it, "catalogId", JsonNull) } }

    val weights = out.getValue("bodyWeights")
    weights.keys.sorted().groupBy { weights.getValue(it).string("date") }.values.filter { it.size > 1 }.forEach { ids ->
        val kept = ids.firstOrNull { high["bodyWeights"]?.get(it) == weights[it] && old["bodyWeights"]?.get(it) != weights[it] }
            ?: ids.first()
        ids.filter { it != kept }.forEach { weights.remove(it) }
        clashes += Clash("bodyWeights", kept, label("bodyWeights", weights.getValue(kept)))
    }

    val sessionExercises = out.getValue("sessionExercises")
    sessionExercises.keys.sorted().groupBy { sessionExercises.getValue(it).long("workoutSessionId") }.values.forEach { ids ->
        renumber(sessionExercises, ids, "orderIndex")
    }

    val sets = out.getValue("setEntries")
    sets.keys.sorted().groupBy { sets.getValue(it).long("sessionExerciseId") }.values.forEach { ids ->
        // Sets added on both devices share numbers: they follow each other instead of merging.
        fun key(id: Long) = sets.getValue(id).let { Triple(it.long("setNumber"), it.string("side"), it.long("roundNumber")) }
        if (ids.map(::key).distinct().size != ids.size) {
            val numbers = ids.sortedWith(compareBy<Long> { sets.getValue(it).long("setNumber") }.thenBy { origin(it, old, high) }.thenBy { it })
                .groupBy { sets.getValue(it).long("setNumber") to origin(it, old, high) }.values
            var next = sets.getValue(numbers.first().first()).long("setNumber") ?: 1L
            numbers.forEach { same ->
                same.forEach { sets.set(it, "setNumber", JsonPrimitive(next)) }
                next++
            }
        }
        renumber(sets, ids, "orderIndex", "setNumber")
    }
    val linked = hashSetOf<Pair<Long, String?>>()
    sets.keys.sorted().forEach { id ->
        val record = sets.getValue(id).long("legacyTrainingRecordId") ?: return@forEach
        if (!linked.add(record to sets.getValue(id).string("side"))) sets.set(id, "legacyTrainingRecordId", JsonNull)
    }
}

private fun origin(id: Long, old: Rows, high: Rows): Int = when {
    id in old["setEntries"].orEmpty() -> 0
    id in high["setEntries"].orEmpty() -> 1
    else -> 2
}

/** Makes [field] unique again among [ids], keeping the order; rows that do not collide are left alone. */
private fun renumber(rows: MutableMap<Long, JsonObject>, ids: List<Long>, field: String, then: String = field) {
    if (ids.map { rows.getValue(it).long(field) }.distinct().size == ids.size) return
    val sorted = ids.sortedWith(
        compareBy<Long> { rows.getValue(it).long(field) }.thenBy { rows.getValue(it).long(then) }.thenBy { it },
    )
    val first = rows.getValue(sorted.first()).long(field) ?: 0L
    sorted.forEachIndexed { i, id -> rows[id] = JsonObject(rows.getValue(id) + (field to JsonPrimitive(first + i))) }
}

/** The app's own tidy rules: an entry without items goes, mirrors its first item, and is done when all are. */
private fun settleTodos(out: Map<String, MutableMap<Long, JsonObject>>, old: Rows, high: Rows, low: Rows) {
    val tasks = out.getValue("todoTasks")
    val items = out.getValue("todoItems").values.groupBy { it.long("todoTaskId") }
    val hadItems = listOf(old, high, low).flatMap { it["todoItems"].orEmpty().values }.map { it.long("todoTaskId") }.toSet()
    tasks.keys.toList().forEach { id ->
        val own = items[id].orEmpty().sortedWith(compareBy<JsonObject> { it.long("sortOrder") }.thenBy { it.long("id") })
        if (own.isEmpty()) {
            if (id in hadItems) tasks.remove(id)
            return@forEach
        }
        var task = tasks.getValue(id)
        val first = own.first()
        task = JsonObject(task + mapOf("type" to first.getValue("type"), "referenceId" to first.getValue("referenceId")))
        val dates = own.map { it.string("lastCompletedDate") }
        // Only ticks that come together from two devices can finish an entry here.
        val together = own.size > 1 && dates.none { it == null } &&
            listOf(high, low).none { side -> own.all { side["todoItems"]?.get(it.long("id"))?.string("lastCompletedDate") != null } }
        if (together && task.string("repeatDays").isNullOrEmpty()) {
            tasks.remove(id)
            out.getValue("todoItems").values.removeAll { it.long("todoTaskId") == id }
        } else {
            if (together && dates.distinct().size == 1) task = JsonObject(task + ("lastCompletedDate" to JsonPrimitive(dates[0])))
            tasks[id] = task
        }
    }
}

/** What to call a row when telling the person about it. */
internal fun label(list: String, row: JsonObject): String =
    row.string("name") ?: row.string("sourceNameSnapshot") ?: row.string("exerciseNameSnapshot")
        ?: row.string("programName") ?: row.string("date") ?: ""
