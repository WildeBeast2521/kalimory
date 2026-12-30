package io.github.gonbei774.calisthenicsmemory.viewmodel

import android.util.Log
import io.github.gonbei774.calisthenicsmemory.data.BackupDao
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle
import io.github.gonbei774.calisthenicsmemory.data.muscleOfCode
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainPlacement
import io.github.gonbei774.calisthenicsmemory.data.BackupSnapshot
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalRecord
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.TodoItem
import io.github.gonbei774.calisthenicsmemory.data.TodoTask
import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import io.github.gonbei774.calisthenicsmemory.data.v2.Effort
import io.github.gonbei774.calisthenicsmemory.data.v2.SetEntryStatus
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class BackupFailureKind { INVALID_JSON, VALIDATION, DATABASE }

sealed interface BackupResult<out T> {
    data class Success<T>(val value: T) : BackupResult<T>
    data class Failure(
        val kind: BackupFailureKind,
        val message: String,
        val cause: Throwable? = null,
        /** The file is a valid backup of a format this app version does not know yet. */
        val newerVersion: Boolean = false,
    ) : BackupResult<Nothing>
}

data class BackupSummary(
    val groups: Int,
    val exercises: Int,
    val records: Int,
    val programs: Int,
    val programExercises: Int,
    val programLoops: Int,
    val intervalPrograms: Int,
    val intervalProgramExercises: Int,
    val intervalRecords: Int,
    val todoTasks: Int,
    val workoutSessions: Int = 0,
    val setEntries: Int = 0,
    /** Sets the user did, in both stores ([BackupData.setCount]); what the app reports. */
    val sets: Int = records,
)

/**
 * A value the database can hold but that does not match what the app writes.
 * Such rows are restored unchanged and reported rather than rejected, so every
 * backup this app exports can be restored.
 */
enum class BackupAnomalyKind {
    EXERCISE_MISSING_GROUP,
    TODO_MISSING_TARGET,
    TODO_UNKNOWN_TYPE,
    TODO_INVALID_REPEAT_DAYS,
    PROGRAM_EXERCISE_FOREIGN_LOOP,
    /**
     * A v2 set entry has a negative metric (other than distance, which may be negative) or target, or a
     * session a negative interval setting; the app never writes one.
     */
    V2_NEGATIVE_VALUE,
    /**
     * A v2 set entry names a legacy training record the backup does not contain. The
     * compatibility history hides such entries as copies, so the set would not show.
     */
    V2_LEGACY_RECORD_MISSING,
    /**
     * An exercise or chain placement names a catalogue step or chain this app does not know,
     * likely from a newer catalogue. Kept, so the link works again once the catalogue has it.
     */
    UNKNOWN_CATALOGUE_ID,
    /**
     * A v2 set entry has an effort rating outside 0..[Effort.MAX_EFFORT_LEFT], or a warm-up mark or
     * rating on a set that was not completed. The app never writes one; restored as it is.
     */
    V2_UNEXPECTED_MARK,
}

data class BackupAnomaly(val kind: BackupAnomalyKind, val entityId: Long, val detail: String)

data class ParsedBackup(val data: BackupData, val anomalies: List<BackupAnomaly>)

data class ExportedBackup(
    val data: BackupData,
    val json: String,
    val summary: BackupSummary
)

class BackupService(
    private val dao: BackupDao,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val now: () -> LocalDateTime = LocalDateTime::now,
    private val settings: BackupSettings? = null,
) {
    suspend fun export(): BackupResult<ExportedBackup> = try {
        val snapshot = dao.snapshot()
        val data = snapshot.toBackupData(
            now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        ).copy(settings = settings?.read())
        BackupResult.Success(ExportedBackup(data, json.encodeToString(data), data.summary()))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        BackupResult.Failure(BackupFailureKind.DATABASE, e.message ?: "Backup export failed", e)
    }

    fun parse(value: String): BackupResult<ParsedBackup> {
        val data = try {
            json.decodeFromString<BackupData>(value)
        } catch (e: SerializationException) {
            return BackupResult.Failure(BackupFailureKind.INVALID_JSON, e.message ?: "Invalid JSON", e)
        } catch (e: IllegalArgumentException) {
            return BackupResult.Failure(BackupFailureKind.INVALID_JSON, e.message ?: "Invalid JSON", e)
        }
        return validate(data)?.let {
            BackupResult.Failure(BackupFailureKind.VALIDATION, it, newerVersion = data.version > CURRENT_VERSION && data.app == APP_NAME)
        } ?: BackupResult.Success(ParsedBackup(data, anomalies(data)))
    }

    suspend fun restore(data: BackupData): BackupResult<BackupSummary> {
        validate(data)?.let {
            return BackupResult.Failure(BackupFailureKind.VALIDATION, it)
        }
        return try {
            dao.replaceAll(data.toSnapshot())
            // After the data, and on its own: the data is already replaced, so this cannot fail the restore.
            runCatching { settings?.apply(data.settings) }.onFailure { Log.w("BackupService", "Settings not restored", it) }
            BackupResult.Success(data.summary())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            BackupResult.Failure(BackupFailureKind.DATABASE, e.message ?: "Backup restore failed", e)
        }
    }

    private fun validate(data: BackupData): String? {
        if (data.app != APP_NAME) return "Unexpected backup app: ${data.app}"
        if (data.version !in MIN_VERSION..CURRENT_VERSION) return "Unsupported backup version: ${data.version}"

        data.exercises.forEach { exercise ->
            (exercise.primaryMuscles + exercise.secondaryMuscles).firstOrNull { code -> Muscle.entries.none { it.code == code } }
                ?.let { code -> return "Exercise ${exercise.id} names unknown muscle $code" }
        }

        data.exercises.firstOrNull { it.bodyWeightPercent != null && it.bodyWeightPercent !in 1..100 }
            ?.let { return "Exercise ${it.id} has a share of body weight of ${it.bodyWeightPercent} percent" }
        duplicateId("body weight", data.bodyWeights.map { it.id })?.let { return it }
        data.bodyWeights.groupBy { it.date }.entries.firstOrNull { it.value.size > 1 }?.let { return "Duplicate body weight date: ${it.key}" }
        data.bodyWeights.firstOrNull { runCatching { LocalDate.parse(it.date) }.isFailure }
            ?.let { return "Body weight ${it.id} has an unreadable date ${it.date}" }
        data.bodyWeights.firstOrNull { it.weightG !in 1..500_000 }?.let { return "Body weight ${it.id} is out of range: ${it.weightG} g" }
        duplicateId("group", data.groups.map { it.id })?.let { return it }
        duplicateId("exercise", data.exercises.map { it.id })?.let { return it }
        duplicateId("record", data.records.map { it.id })?.let { return it }
        duplicateId("program", data.programs.map { it.id })?.let { return it }
        duplicateId("program exercise", data.programExercises.map { it.id })?.let { return it }
        duplicateId("program loop", data.programLoops.map { it.id })?.let { return it }
        duplicateId("interval program", data.intervalPrograms.map { it.id })?.let { return it }
        duplicateId("interval program exercise", data.intervalProgramExercises.map { it.id })?.let { return it }
        duplicateId("interval record", data.intervalRecords.map { it.id })?.let { return it }
        duplicateId("todo task", data.todoTasks.map { it.id })?.let { return it }
        duplicateId("todo item", data.todoItems.map { it.id })?.let { return it }

        duplicateKey("group name", data.groups.map { it.name })?.let { return it }
        duplicateKey("exercise name/type", data.exercises.map { it.name to it.type })?.let { return it }

        val exerciseIds = data.exercises.mapTo(hashSetOf()) { it.id }
        val programIds = data.programs.mapTo(hashSetOf()) { it.id }
        val loopIds = data.programLoops.mapTo(hashSetOf()) { it.id }
        val intervalProgramIds = data.intervalPrograms.mapTo(hashSetOf()) { it.id }

        // These references are foreign keys in the database, so no exported backup can break them.
        data.records.firstOrNull { it.exerciseId !in exerciseIds }?.let {
            return "Record ${it.id} references missing exercise ${it.exerciseId}"
        }
        data.programLoops.firstOrNull { it.programId !in programIds }?.let {
            return "Program loop ${it.id} references missing program ${it.programId}"
        }
        data.programExercises.forEach {
            if (it.programId !in programIds) return "Program exercise ${it.id} references missing program ${it.programId}"
            if (it.exerciseId !in exerciseIds) return "Program exercise ${it.id} references missing exercise ${it.exerciseId}"
            if (it.loopId != null && it.loopId !in loopIds) return "Program exercise ${it.id} references missing loop ${it.loopId}"
        }
        data.intervalProgramExercises.forEach {
            if (it.programId !in intervalProgramIds) return "Interval program exercise ${it.id} references missing interval program ${it.programId}"
            if (it.exerciseId !in exerciseIds) return "Interval program exercise ${it.id} references missing exercise ${it.exerciseId}"
        }
        // An item is a foreign key to its entry in the database, so no exported backup can break it.
        val todoTaskIds = data.todoTasks.mapTo(hashSetOf()) { it.id }
        data.todoItems.firstOrNull { it.todoTaskId !in todoTaskIds }?.let {
            return "Todo item ${it.id} references missing todo task ${it.todoTaskId}"
        }
        validateV2(data, exerciseIds)?.let { return it }
        return validateProgression(data, exerciseIds)
    }

    /**
     * Format 11: a catalogue step links to at most one exercise, and each placement
     * names an existing exercise once. Both are enforced by the database.
     */
    private fun validateProgression(data: BackupData, exerciseIds: Set<Long>): String? {
        duplicateKey("exercise catalogue id", data.exercises.mapNotNull { it.catalogId })?.let { return it }
        duplicateId("chain placement", data.chainPlacements.map { it.exerciseId })?.let { return it }
        data.chainPlacements.firstOrNull { it.exerciseId !in exerciseIds }?.let {
            return "Chain placement references missing exercise ${it.exerciseId}"
        }
        return null
    }

    /** v2 history (format 9): ids, codes, foreign keys, and unique keys the database enforces. */
    private fun validateV2(data: BackupData, exerciseIds: Set<Long>): String? {
        duplicateId("workout session", data.workoutSessions.map { it.id })?.let { return it }
        duplicateId("session exercise", data.sessionExercises.map { it.id })?.let { return it }
        duplicateId("set entry", data.setEntries.map { it.id })?.let { return it }
        unknownV2Code(data)?.let { return it }

        val groupIds = data.groups.mapTo(hashSetOf()) { it.id }
        val sessionIds = data.workoutSessions.mapTo(hashSetOf()) { it.id }
        val sessionExerciseIds = data.sessionExercises.mapTo(hashSetOf()) { it.id }
        data.sessionExercises.forEach {
            if (it.workoutSessionId !in sessionIds) return "Session exercise ${it.id} references missing workout session ${it.workoutSessionId}"
            if (it.exerciseId != null && it.exerciseId !in exerciseIds) return "Session exercise ${it.id} references missing exercise ${it.exerciseId}"
            if (it.groupId != null && it.groupId !in groupIds) return "Session exercise ${it.id} references missing group ${it.groupId}"
        }
        data.setEntries.firstOrNull { it.sessionExerciseId !in sessionExerciseIds }?.let {
            return "Set entry ${it.id} references missing session exercise ${it.sessionExerciseId}"
        }
        duplicateKey("session exercise order", data.sessionExercises.map { it.workoutSessionId to it.orderIndex })?.let { return it }
        duplicateKey("set entry order", data.setEntries.map { it.sessionExerciseId to it.orderIndex })?.let { return it }
        duplicateKey(
            "set entry legacy record and side",
            data.setEntries.filter { it.legacyTrainingRecordId != null }.map { it.legacyTrainingRecordId to it.side },
        )?.let { return it }
        return null
    }

    /** Values without a database constraint that differ from what the app writes; restored unchanged. */
    fun anomalies(data: BackupData): List<BackupAnomaly> {
        val anomalies = mutableListOf<BackupAnomaly>()
        val groupNames = data.groups.mapTo(hashSetOf()) { it.name }
        val groupIds = data.groups.mapTo(hashSetOf()) { it.id }
        val exerciseIds = data.exercises.mapTo(hashSetOf()) { it.id }
        val programIds = data.programs.mapTo(hashSetOf()) { it.id }
        val loopById = data.programLoops.associateBy { it.id }
        val intervalProgramIds = data.intervalPrograms.mapTo(hashSetOf()) { it.id }

        data.exercises.filter { it.group != null && it.group !in groupNames }.forEach {
            anomalies += BackupAnomaly(BackupAnomalyKind.EXERCISE_MISSING_GROUP, it.id, "Exercise ${it.id} references missing group ${it.group}")
        }
        data.programExercises.forEach {
            val loop = it.loopId?.let(loopById::get)
            if (loop != null && loop.programId != it.programId) {
                anomalies += BackupAnomaly(
                    BackupAnomalyKind.PROGRAM_EXERCISE_FOREIGN_LOOP, it.id,
                    "Program exercise ${it.id} in program ${it.programId} uses loop ${loop.id} of program ${loop.programId}",
                )
            }
        }
        val recordIds = data.records.mapTo(hashSetOf()) { it.id }
        data.workoutSessions.forEach {
            val settings = listOfNotNull(it.intervalWorkSeconds, it.intervalRestSeconds, it.intervalRounds, it.intervalRoundRestSeconds)
            if (settings.any { v -> v < 0 }) {
                anomalies += BackupAnomaly(BackupAnomalyKind.V2_NEGATIVE_VALUE, it.id, "Workout session ${it.id} has a negative interval setting")
            }
        }
        data.setEntries.forEach {
            val values = listOfNotNull(
                // Distance is left out: it may be negative, as every distance input in the app allows.
                it.repetitions?.toLong(), it.durationMillis, it.addedWeightGrams?.toLong(),
                it.assistanceGrams?.toLong(), it.targetRepetitions?.toLong(), it.targetDurationMillis,
            )
            if (values.any { v -> v < 0 }) {
                anomalies += BackupAnomaly(BackupAnomalyKind.V2_NEGATIVE_VALUE, it.id, "Set entry ${it.id} has a negative value")
            }
            val completed = it.status == SetEntryStatus.COMPLETED.code
            if (!Effort.isValid(it.effortLeft) || (!completed && (it.isWarmUp || it.effortLeft != null))) {
                anomalies += BackupAnomaly(
                    BackupAnomalyKind.V2_UNEXPECTED_MARK, it.id,
                    "Set entry ${it.id} has warm-up ${it.isWarmUp} and effort ${it.effortLeft} the app does not write",
                )
            }
            if (it.legacyTrainingRecordId != null && it.legacyTrainingRecordId !in recordIds) {
                anomalies += BackupAnomaly(
                    BackupAnomalyKind.V2_LEGACY_RECORD_MISSING, it.id,
                    "Set entry ${it.id} is linked to missing legacy record ${it.legacyTrainingRecordId}",
                )
            }
        }
        data.todoTasks.forEach {
            if (!TodoTask.isValidCycle(it.cycleLength, it.cycleStart) || !TodoTask.isValidRepeatDays(it.repeatDays, it.cycleLength ?: 7)) {
                anomalies += BackupAnomaly(BackupAnomalyKind.TODO_INVALID_REPEAT_DAYS, it.id, "Todo task ${it.id} has invalid repeat days ${it.repeatDays}")
            }
            val todo = TodoTask(it.id, it.type, it.referenceId, it.sortOrder, it.repeatDays, it.lastCompletedDate)
            when (todo.hasTarget(exerciseIds, groupIds, programIds, intervalProgramIds)) {
                null -> anomalies += BackupAnomaly(BackupAnomalyKind.TODO_UNKNOWN_TYPE, it.id, "Todo task ${it.id} has unknown type ${it.type}")
                false -> anomalies += BackupAnomaly(
                    BackupAnomalyKind.TODO_MISSING_TARGET, it.id,
                    "Todo task ${it.id} references missing ${it.type.lowercase()} ${it.referenceId}",
                )
                true -> Unit
            }
        }
        // An entry's further items; its first is the one the entry itself names, checked above.
        val todoTargets = data.todoTasks.associate { it.id to (it.type to it.referenceId) }
        data.todoItems.filter { todoTargets[it.todoTaskId] != it.type to it.referenceId }.forEach {
            when (TodoTask(it.id, it.type, it.referenceId, it.sortOrder).hasTarget(exerciseIds, groupIds, programIds, intervalProgramIds)) {
                null -> anomalies += BackupAnomaly(BackupAnomalyKind.TODO_UNKNOWN_TYPE, it.todoTaskId, "Todo item ${it.id} has unknown type ${it.type}")
                false -> anomalies += BackupAnomaly(
                    BackupAnomalyKind.TODO_MISSING_TARGET, it.todoTaskId,
                    "Todo item ${it.id} references missing ${it.type.lowercase()} ${it.referenceId}",
                )
                true -> Unit
            }
        }
        data.exercises.forEach {
            if (it.catalogId != null && Catalogue.step(it.catalogId) == null) {
                anomalies += BackupAnomaly(BackupAnomalyKind.UNKNOWN_CATALOGUE_ID, it.id, "Exercise ${it.id} links to unknown catalogue step ${it.catalogId}")
            }
        }
        data.chainPlacements.forEach {
            val chain = Catalogue.chain(it.chainId)
            if (chain == null || (it.afterStepId != null && chain.steps.none { step -> step.id == it.afterStepId })) {
                anomalies += BackupAnomaly(
                    BackupAnomalyKind.UNKNOWN_CATALOGUE_ID, it.exerciseId,
                    "Exercise ${it.exerciseId} is placed in unknown chain ${it.chainId} after ${it.afterStepId}",
                )
            }
        }
        return anomalies
    }

    private fun duplicateId(label: String, ids: List<Long>): String? {
        ids.firstOrNull { it <= 0 }?.let { return "$label id must be positive: $it" }
        return ids.groupingBy { it }.eachCount().entries.firstOrNull { it.value > 1 }
            ?.let { "Duplicate $label id: ${it.key}" }
    }

    private fun <T> duplicateKey(label: String, values: List<T>): String? =
        values.groupingBy { it }.eachCount().entries.firstOrNull { it.value > 1 }
            ?.let { "Duplicate $label: ${it.key}" }

    companion object {
        const val APP_NAME = "CalisthenicsMemory"
        const val MIN_VERSION = 1
        const val CURRENT_VERSION = 17
    }
}

internal fun BackupSnapshot.toBackupData(exportDate: String) = BackupData(
    version = BackupService.CURRENT_VERSION,
    exportDate = exportDate,
    app = BackupService.APP_NAME,
    groups = groups.map { ExportGroup(it.id, it.name, it.displayOrder) },
    exercises = exercises.map { ExportExercise(it.id, it.name, it.type, it.group, it.sortOrder, it.displayOrder, it.laterality, it.targetSets, it.targetValue, it.isFavorite, it.restInterval, it.repDuration, it.distanceTrackingEnabled, it.weightTrackingEnabled, it.assistanceTrackingEnabled, it.description, it.catalogId, it.primaryMuscles.map { m -> m.code }, it.secondaryMuscles.map { m -> m.code }, it.bodyWeightPercent) },
    records = records.map { ExportRecord(it.id, it.exerciseId, it.valueRight, it.valueLeft, it.setNumber, it.date, it.time, it.comment, it.distanceCm, it.weightG, it.assistanceG) },
    programs = programs.map { ExportProgram(it.id, it.name, it.rotationOrder) },
    programExercises = programExercises.map { ExportProgramExercise(it.id, it.programId, it.exerciseId, it.sortOrder, it.sets, it.targetValue, it.intervalSeconds, it.loopId) },
    programLoops = programLoops.map { ExportProgramLoop(it.id, it.programId, it.sortOrder, it.rounds, it.restBetweenRounds) },
    intervalPrograms = intervalPrograms.map { ExportIntervalProgram(it.id, it.name, it.workSeconds, it.restSeconds, it.rounds, it.roundRestSeconds) },
    intervalProgramExercises = intervalProgramExercises.map { ExportIntervalProgramExercise(it.id, it.programId, it.exerciseId, it.sortOrder) },
    intervalRecords = intervalRecords.map { ExportIntervalRecord(it.id, it.programName, it.date, it.time, it.workSeconds, it.restSeconds, it.rounds, it.roundRestSeconds, it.completedRounds, it.completedExercisesInLastRound, it.exercisesJson, it.comment) },
    todoTasks = todoTasks.map { ExportTodoTask(it.id, it.type, it.referenceId, it.sortOrder, it.repeatDays, it.lastCompletedDate, it.name, it.cycleLength, it.cycleStart) },
    todoItems = todoItems.map { ExportTodoItem(it.id, it.todoTaskId, it.type, it.referenceId, it.sortOrder, it.lastCompletedDate) },
    workoutSessions = workoutSessions.map { it.toExport() },
    sessionExercises = sessionExercises.map { it.toExport() },
    setEntries = setEntries.map { it.toExport() },
    chainPlacements = chainPlacements.map { ExportChainPlacement(it.exerciseId, it.chainId, it.afterStepId) },
    bodyWeights = bodyWeights.map { ExportBodyWeight(it.id, it.date, it.weightG) },
)

internal fun BackupData.toSnapshot() = BackupSnapshot(
    groups.map { ExerciseGroup(it.id, it.name, it.displayOrder) },
    exercises.map { Exercise(it.id, it.name, it.type, it.group, it.sortOrder, it.displayOrder, it.laterality, it.targetSets, it.targetValue, it.isFavorite, it.restInterval, it.repDuration, it.distanceTrackingEnabled, it.weightTrackingEnabled, it.assistanceTrackingEnabled, it.description, it.catalogId, it.primaryMuscles.mapTo(linkedSetOf()) { c -> muscleOfCode(c) }, it.secondaryMuscles.mapTo(linkedSetOf()) { c -> muscleOfCode(c) }, it.bodyWeightPercent) },
    records.map { TrainingRecord(it.id, it.exerciseId, it.valueRight, it.valueLeft, it.setNumber, it.date, it.time, it.comment, it.distanceCm, it.weightG, it.assistanceG) },
    programs.map { Program(it.id, it.name, it.rotationOrder) },
    programExercises.map { ProgramExercise(it.id, it.programId, it.exerciseId, it.sortOrder, it.sets, it.targetValue, it.intervalSeconds, it.loopId) },
    programLoops.map { ProgramLoop(it.id, it.programId, it.sortOrder, it.rounds, it.restBetweenRounds) },
    intervalPrograms.map { IntervalProgram(it.id, it.name, it.workSeconds, it.restSeconds, it.rounds, it.roundRestSeconds) },
    intervalProgramExercises.map { IntervalProgramExercise(it.id, it.programId, it.exerciseId, it.sortOrder) },
    intervalRecords.map { IntervalRecord(it.id, it.programName, it.date, it.time, it.workSeconds, it.restSeconds, it.rounds, it.roundRestSeconds, it.completedRounds, it.completedExercisesInLastRound, it.exercisesJson, it.comment) },
    todoTasks.map { TodoTask(it.id, it.type, it.referenceId, it.sortOrder, it.repeatDays, it.lastCompletedDate, it.name, it.cycleLength, it.cycleStart) },
    workoutSessions.map { it.toEntity() },
    sessionExercises.map { it.toEntity() },
    setEntries.map { it.toEntity() },
    chainPlacements.map { ChainPlacement(it.exerciseId, it.chainId, it.afterStepId) },
    bodyWeights.map { BodyWeight(it.id, it.date, it.weightG) },
    // A file below format 16 has no items: each entry is one item, as the database migration makes it.
    todoItems = if (version < 16) {
        todoTasks.map { TodoItem(todoTaskId = it.id, type = it.type, referenceId = it.referenceId, sortOrder = 0) }
    } else {
        todoItems.map { TodoItem(it.id, it.todoTaskId, it.type, it.referenceId, it.sortOrder, it.lastCompletedDate) }
    },
)

private fun BackupData.summary() = BackupSummary(
    groups.size, exercises.size, records.size, programs.size, programExercises.size,
    programLoops.size, intervalPrograms.size, intervalProgramExercises.size,
    intervalRecords.size, todoTasks.size, workoutSessions.size, setEntries.size, setCount()
)

/**
 * The sets a backup holds, as the user counts them: rows of the original record table, plus completed
 * sets of Kalimory's workouts. A one-sided set is stored as one row per side but is one set; a row
 * copied from an original record is already counted there.
 */
internal fun BackupData.setCount(): Int =
    records.size + setEntries
        .filter { it.status == "COMPLETED" && it.legacyTrainingRecordId == null }
        .distinctBy { Triple(it.sessionExerciseId, it.setNumber, it.roundNumber) }
        .size
