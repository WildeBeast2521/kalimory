package io.github.gonbei774.calisthenicsmemory.viewmodel

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/*
 * The JSON backup's wire format (BackupService.CURRENT_VERSION). Field names and defaults are the
 * file format: older backups omit newer fields, so every field added later has a default.
 */

// Backup data classes.
@Serializable
data class BackupData(
    val version: Int,
    val exportDate: String,
    val app: String,
    val groups: List<ExportGroup>,
    val exercises: List<ExportExercise>,
    val records: List<ExportRecord>,
    val programs: List<ExportProgram> = emptyList(),           // Added in v4.
    val programExercises: List<ExportProgramExercise> = emptyList(),  // Added in v4.
    val programLoops: List<ExportProgramLoop> = emptyList(),    // Added in v5 (empty by default, for older files).
    val intervalPrograms: List<ExportIntervalProgram> = emptyList(),              // Added in v7.
    val intervalProgramExercises: List<ExportIntervalProgramExercise> = emptyList(), // Added in v7.
    val intervalRecords: List<ExportIntervalRecord> = emptyList(),                 // Added in v7.
    val todoTasks: List<ExportTodoTask> = emptyList(),                            // Added in v8.
    // Format 16: the items of each To Do entry. A file below 16 has none: each entry is one item.
    val todoItems: List<ExportTodoItem> = emptyList(),
    val workoutSessions: List<ExportWorkoutSession> = emptyList(),                // Added in v9 (v2 history).
    val sessionExercises: List<ExportSessionExercise> = emptyList(),              // Added in v9.
    val setEntries: List<ExportSetEntry> = emptyList(),                           // Added in v9; v12: warm-up mark and effort.
    val chainPlacements: List<ExportChainPlacement> = emptyList(),                // v11: custom exercises in built-in chains
    // Format 14: the body weight list. Absent in older backups.
    val bodyWeights: List<ExportBodyWeight> = emptyList(),
    // Added within format 17, so older versions ignore it and restore the data. Read by BackupSettings.
    val settings: JsonElement? = null,
)

/** Format 11: a custom exercise placed in a built-in chain. */
@Serializable
data class ExportChainPlacement(
    val exerciseId: Long,
    val chainId: String,
    val afterStepId: String? = null,
)

@Serializable
data class ExportGroup(
    val id: Long,
    val name: String,
    val displayOrder: Int = 0
)

@Serializable
data class ExportExercise(
    val id: Long,
    val name: String,
    val type: String,
    val group: String?,
    val sortOrder: Int,
    val displayOrder: Int = 0,       // Display order (defaulted for older files).
    val laterality: String,
    val targetSets: Int? = null,
    val targetValue: Int? = null,
    val isFavorite: Boolean = false, // Favourite (defaulted for older files).
    val restInterval: Int? = null,   // The exercise's rest (defaulted for older files).
    val repDuration: Int? = null,    // The exercise's seconds per rep (defaulted for older files).
    val distanceTrackingEnabled: Boolean = false,  // Distance tracking (v3).
    val weightTrackingEnabled: Boolean = false,    // Weight tracking (v3).
    val assistanceTrackingEnabled: Boolean = false, // Assistance tracking (v6).
    val description: String? = null,               // Description (v6).
    val catalogId: String? = null,                 // Format 11: the catalogue step it was added from
    // Format 13: the muscles chosen for an own exercise, as muscle codes. Absent in older backups.
    val primaryMuscles: List<String> = emptyList(),
    val secondaryMuscles: List<String> = emptyList(),
    // Format 14: the share of body weight of a rep exercise, in whole percent.
    val bodyWeightPercent: Int? = null,
)

@Serializable
data class ExportRecord(
    val id: Long,
    val exerciseId: Long,
    val valueRight: Int,
    val valueLeft: Int?,
    val setNumber: Int,
    val date: String,
    val time: String,
    val comment: String,
    val distanceCm: Int? = null,  // Distance (cm, v3).
    val weightG: Int? = null,     // Added weight (g, v3).
    val assistanceG: Int? = null  // Assistance (g, v6).
)

@Serializable
data class ExportProgram(
    val id: Long,
    val name: String,
    // v15: the program's place in the rotation; older files have none.
    val rotationOrder: Int? = null,
    // timerMode and startInterval moved to SharedPreferences (v14);
    // ignoreUnknownKeys skips them in older JSON.
)

@Serializable
data class ExportProgramExercise(
    val id: Long,
    val programId: Long,
    val exerciseId: Long,
    val sortOrder: Int,
    val sets: Int,
    val targetValue: Int,
    val intervalSeconds: Int,
    val loopId: Long? = null  // Added in v5 (null by default, for older files).
)

@Serializable
data class ExportProgramLoop(
    val id: Long,
    val programId: Long,
    val sortOrder: Int,
    val rounds: Int,
    val restBetweenRounds: Int
)

@Serializable
data class ExportIntervalProgram(
    val id: Long,
    val name: String,
    val workSeconds: Int,
    val restSeconds: Int,
    val rounds: Int,
    val roundRestSeconds: Int
)

@Serializable
data class ExportIntervalProgramExercise(
    val id: Long,
    val programId: Long,
    val exerciseId: Long,
    val sortOrder: Int
)

@Serializable
data class ExportIntervalRecord(
    val id: Long,
    val programName: String,
    val date: String,
    val time: String,
    val workSeconds: Int,
    val restSeconds: Int,
    val rounds: Int,
    val roundRestSeconds: Int,
    val completedRounds: Int,
    val completedExercisesInLastRound: Int,
    val exercisesJson: String,
    val comment: String? = null
)

@Serializable
data class ExportTodoTask(
    val id: Long,
    val type: String,
    val referenceId: Long,
    val sortOrder: Int,
    val repeatDays: String = "",
    val lastCompletedDate: String? = null,
    // v16: an optional name for an entry that holds several items.
    val name: String? = null,
    // v17: a repeat on a cycle of days instead of the week.
    val cycleLength: Int? = null,
    val cycleStart: String? = null,
)

@Serializable
data class ExportTodoItem(
    val id: Long,
    val todoTaskId: Long,
    val type: String,
    val referenceId: Long,
    val sortOrder: Int,
    val lastCompletedDate: String? = null,
)

@Serializable
data class ExportBodyWeight(
    val id: Long,
    val date: String,
    val weightG: Int,
)
