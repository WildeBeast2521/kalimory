package io.github.gonbei774.calisthenicsmemory.data.sync

import io.github.gonbei774.calisthenicsmemory.viewmodel.BackupData
import java.security.MessageDigest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/** Data as the merge sees it: list name, row id, fields. Shared settings are the one row of [SETTINGS]. */
internal typealias Rows = Map<String, Map<Long, JsonObject>>

internal const val SETTINGS = "settings"

/** The settings both devices share; the rest belong to one device (look, sound, screen, language). */
internal val SHARED_SETTINGS = setOf(
    "weeklyGoal", "showSuggestions", "unfollowedChains", "ownedEquipment", "firstDayOfWeek",
    "startCountdownSeconds", "startCountdownEnabled", "restSeconds", "restEnabled", "prefillPrevious",
    "warmUpSets", "effortRating", "finishAutomatically", "repCount", "breathingGuide",
)

/** What a device nobody has set up would share. */
internal val DEFAULT_SETTINGS: Map<Long, JsonObject> = mapOf(
    0L to Json.parseToJsonElement(
        """{"weeklyGoal":0,"showSuggestions":true,"unfollowedChains":[],"ownedEquipment":null,"firstDayOfWeek":0,
        "startCountdownSeconds":5,"startCountdownEnabled":true,"restSeconds":240,"restEnabled":true,"prefillPrevious":true,
        "warmUpSets":false,"effortRating":false,"finishAutomatically":false,"repCount":true,"breathingGuide":false}""",
    ) as JsonObject,
)

/** How a list links to another. */
internal enum class Link {
    /** The row cannot exist without its parent, which comes back if the row stays. */
    REQUIRED,
    /** The database clears the link when the parent goes. */
    CLEARED,
    /** A plain number: the parent comes back if possible, and the row stays either way. */
    LOOSE,
    /** A plain number that only follows renumbering. */
    REMAP,
}

internal class Ref(val field: String, val link: Link, val target: (JsonObject) -> String?)

internal class Table(
    val name: String,
    val refs: List<Ref> = emptyList(),
    /** Positions. Changing one is not an edit of the item, and two changes are no clash. */
    val order: Set<String> = emptySet(),
    /** Fields that only make sense together. */
    val together: List<Set<String>> = emptyList(),
) {
    val idField = if (name == "chainPlacements") "exerciseId" else "id"
}

private fun ref(field: String, table: String, link: Link = Link.REQUIRED) = Ref(field, link) { table }

private fun todoTarget() = Ref("referenceId", Link.LOOSE) { row ->
    when (row.string("type")) {
        "EXERCISE" -> "exercises"
        "GROUP" -> "groups"
        "PROGRAM" -> "programs"
        "INTERVAL" -> "intervalPrograms"
        else -> null
    }
}

/** Parents come before their children. */
internal val TABLES = listOf(
    Table("groups", order = setOf("displayOrder")),
    Table(
        "exercises", listOf(ref("group", "groups", Link.CLEARED)), setOf("displayOrder"), // sortOrder is the difficulty
        listOf(setOf("type", "laterality", "targetSets", "targetValue")),
    ),
    Table("programs", order = setOf("rotationOrder")),
    Table("programLoops", listOf(ref("programId", "programs")), setOf("sortOrder")),
    Table(
        "programExercises",
        listOf(ref("programId", "programs"), ref("exerciseId", "exercises"), ref("loopId", "programLoops")),
        setOf("sortOrder"), listOf(setOf("exerciseId", "targetValue")),
    ),
    Table("intervalPrograms"),
    Table(
        "intervalProgramExercises", listOf(ref("programId", "intervalPrograms"), ref("exerciseId", "exercises")),
        setOf("sortOrder"),
    ),
    Table("records", listOf(ref("exerciseId", "exercises"))),
    Table("intervalRecords"),
    Table(
        "todoTasks", listOf(todoTarget()), setOf("sortOrder", "lastCompletedDate"),
        listOf(setOf("type", "referenceId"), setOf("repeatDays", "cycleLength", "cycleStart")),
    ),
    Table(
        "todoItems", listOf(ref("todoTaskId", "todoTasks"), todoTarget()), setOf("sortOrder", "lastCompletedDate"),
        listOf(setOf("type", "referenceId")),
    ),
    Table(
        "workoutSessions", listOf(Ref("sourceTemplateId", Link.REMAP) { row ->
            val source = row.string("sourceType").orEmpty()
            when {
                source.startsWith("PROGRAM") -> "programs"
                source.startsWith("INTERVAL") -> "intervalPrograms"
                else -> null
            }
        }),
        setOf("updatedAtEpochMillis"), listOf(setOf("startedAtEpochMillis", "endedAtEpochMillis", "timePrecision")),
    ),
    Table(
        "sessionExercises",
        listOf(
            ref("workoutSessionId", "workoutSessions"), ref("exerciseId", "exercises", Link.CLEARED),
            ref("groupId", "groups", Link.CLEARED), ref("sourceProgramExerciseId", "programExercises", Link.REMAP),
        ),
        setOf("orderIndex"),
    ),
    Table(
        "setEntries",
        listOf(ref("sessionExerciseId", "sessionExercises"), ref("legacyTrainingRecordId", "records", Link.REMAP)),
        setOf("orderIndex", "setNumber"),
    ),
    Table(
        "chainPlacements", listOf(ref("exerciseId", "exercises")),
        together = listOf(setOf("chainId", "afterStepId")),
    ),
    Table("bodyWeights"),
    Table(SETTINGS),
)

internal fun JsonObject.string(field: String): String? = (this[field] as? JsonPrimitive)?.takeIf { it.isString }?.content
internal fun JsonObject.long(field: String): Long? = (this[field] as? JsonPrimitive)?.takeIf { !it.isString }?.longOrNull

private val rowJson = Json { encodeDefaults = true; ignoreUnknownKeys = true }

/** A group is stored on the exercise by name; merging links it by id so a rename does not strand it. */
internal fun BackupData.toRows(): Rows {
    val root = rowJson.encodeToJsonElement(this).jsonObject
    val groupIds = groups.associate { it.name to it.id }
    return TABLES.associate { table ->
        val rows: Map<Long, JsonObject> = if (table.name == SETTINGS) {
            val shared = (settings as? JsonObject)?.filterKeys { it in SHARED_SETTINGS }.orEmpty()
            if (shared.isEmpty()) emptyMap() else mapOf(0L to JsonObject(shared))
        } else {
            root[table.name]?.jsonArray.orEmpty().associate { element ->
                var row = element.jsonObject
                if (table.name == "exercises") {
                    row.string("group")?.let { groupIds[it] }?.let { row = JsonObject(row + ("group" to JsonPrimitive(it))) }
                }
                (row.long(table.idField) ?: error("${table.name} row without id")) to row
            }
        }
        table.name to rows
    }
}

/** The backup holding [rows], with the header fields of [frame] and [settings] as the device's own. */
internal fun Rows.toBackupData(frame: BackupData, settings: JsonObject?): BackupData {
    val groupNames = this["groups"].orEmpty().mapValues { it.value.string("name") }
    val root = rowJson.encodeToJsonElement(frame).jsonObject.toMutableMap()
    TABLES.filter { it.name != SETTINGS }.forEach { table ->
        val rows = this[table.name].orEmpty().toSortedMap().values.map { row ->
            val group = if (table.name == "exercises") row.long("group") else null
            if (group == null) row else JsonObject(row + ("group" to (groupNames[group]?.let(::JsonPrimitive) ?: JsonNull)))
        }
        root[table.name] = JsonArray(rows)
    }
    val shared = this[SETTINGS]?.get(0L).orEmpty()
    root[SETTINGS] = settings?.let { JsonObject(it + shared) } ?: if (shared.isEmpty()) JsonNull else JsonObject(shared)
    return rowJson.decodeFromJsonElement(JsonObject(root))
}

/** The row without positions and empty values, for telling whether the item itself changed. */
internal fun Table.content(row: JsonObject): JsonObject = JsonObject(
    row.filter { (key, value) -> key !in order && value != JsonNull && value != JsonPrimitive(false) && value != JsonArray(emptyList()) }
        .toSortedMap(),
)

internal fun Table.hash(row: JsonObject): String = sha256(content(row).toString().toByteArray()).take(16)

internal fun sha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

internal fun JsonElement.asNames(): Set<String>? = (this as? JsonArray)?.map { (it as JsonPrimitive).content }?.toSet()
