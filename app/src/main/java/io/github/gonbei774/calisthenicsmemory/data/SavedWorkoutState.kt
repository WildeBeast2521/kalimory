package io.github.gonbei774.calisthenicsmemory.data

import androidx.core.content.edit
import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.json.Json

/**
 * Saves, reads and clears an unfinished workout.
 *
 * Used by Save & Exit. Holds the state of one program only.
 */
class SavedWorkoutState(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val json = Json { ignoreUnknownKeys = true }

    fun save(
        programId: Long,
        currentSetIndex: Int,
        sets: List<ProgramWorkoutSet>,
        comment: String,
        startedAtWallMillis: Long? = null,
        exerciseIds: List<Long>? = null,
        loopLimits: Map<Long, ProgramLoopLimit> = emptyMap(),
        fromToDo: Boolean = false,
    ) {
        val setsJson = json.encodeToString(sets)
        prefs.edit {
            putLong(KEY_PROGRAM_ID, programId)
            putInt(KEY_CURRENT_SET_INDEX, currentSetIndex)
            putString(KEY_SETS, setsJson)
            putString(KEY_COMMENT, comment)
            putLong(KEY_SAVED_AT, System.currentTimeMillis())
            if (startedAtWallMillis != null) putLong(KEY_STARTED_AT, startedAtWallMillis) else remove(KEY_STARTED_AT)
            putString(KEY_EXERCISE_IDS, exerciseIds?.joinToString(","))
            putString(KEY_LOOP_LIMITS, json.encodeToString(loopLimits))
            putBoolean(KEY_FROM_TODO, fromToDo)
        }
    }

    fun hasSavedState(): Boolean {
        return prefs.contains(KEY_PROGRAM_ID)
    }

    fun getSavedProgramId(): Long? {
        return if (hasSavedState()) {
            prefs.getLong(KEY_PROGRAM_ID, -1L).takeIf { it >= 0 }
        } else {
            null
        }
    }

    fun getCurrentSetIndex(): Int {
        return prefs.getInt(KEY_CURRENT_SET_INDEX, 0)
    }

    fun getSets(): List<ProgramWorkoutSet>? {
        val setsJson = prefs.getString(KEY_SETS, null) ?: return null
        return try {
            json.decodeFromString<List<ProgramWorkoutSet>>(setsJson)
        } catch (e: Exception) {
            null
        }
    }

    fun getComment(): String {
        return prefs.getString(KEY_COMMENT, "") ?: ""
    }

    fun getSavedAt(): Long {
        return prefs.getLong(KEY_SAVED_AT, 0L)
    }

    /** When the saved run began, or null when it was not recorded. */
    fun getStartedAt(): Long? =
        if (prefs.contains(KEY_STARTED_AT)) prefs.getLong(KEY_STARTED_AT, 0L) else null

    /** The exercise at each `exerciseIndex` of the saved sets, or null when it was not recorded. */
    fun getExerciseIds(): List<Long>? =
        prefs.getString(KEY_EXERCISE_IDS, null)?.split(",")?.mapNotNull { it.toLongOrNull() }

    fun getLoopLimits(): Map<Long, ProgramLoopLimit> =
        prefs.getString(KEY_LOOP_LIMITS, null)?.let {
            runCatching { json.decodeFromString<Map<Long, ProgramLoopLimit>>(it) }.getOrNull()
        }.orEmpty()

    fun getFromToDo(): Boolean = prefs.getBoolean(KEY_FROM_TODO, false)

    fun clear() {
        prefs.edit { clear() }
    }

    companion object {
        private const val PREFS_NAME = "saved_workout_state"
        private const val KEY_PROGRAM_ID = "program_id"
        private const val KEY_CURRENT_SET_INDEX = "current_set_index"
        private const val KEY_SETS = "sets"
        private const val KEY_COMMENT = "comment"
        private const val KEY_SAVED_AT = "saved_at"
        private const val KEY_STARTED_AT = "started_at"
        private const val KEY_LOOP_LIMITS = "loop_limits"
        private const val KEY_EXERCISE_IDS = "exercise_ids"
        private const val KEY_FROM_TODO = "from_todo"
    }
}