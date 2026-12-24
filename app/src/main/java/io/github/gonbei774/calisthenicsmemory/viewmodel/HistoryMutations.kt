package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.IntervalRecord
import io.github.gonbei774.calisthenicsmemory.ui.UiMessage
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.V2HistoryEditor
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutDraft
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutEditor
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutRef
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSaveResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope

/** Editing and deleting saved workouts and interval records. */
internal class HistoryMutations(
    private val database: AppDatabase,
    private val scope: CoroutineScope,
    private val message: MutableStateFlow<UiMessage?>,
) {
    private val intervalRecordDao = database.intervalRecordDao()

    fun updateV2SetValues(set: HistorySet, valueRight: Int, valueLeft: Int?) = editV2(UiMessage.RecordUpdated) {
        V2HistoryEditor.updateSetValues(database, set, valueRight, valueLeft)
    }

    /** The workout as the editor shows it, or null when there is nothing to edit. */
    suspend fun loadWorkoutDraft(ref: WorkoutRef): WorkoutDraft? = withContext(Dispatchers.IO) {
        when (ref) {
            is WorkoutRef.V2 -> WorkoutEditor.loadV2(database, ref.sessionId, ZoneId.systemDefault())
            is WorkoutRef.Legacy -> WorkoutEditor.loadLegacy(database, ref.date, ref.time, ref.comment, database.backupDao().exercises())
        }
    }

    /**
     * Saves an edited workout in one transaction and says so; null when the save failed, with the
     * error shown. A stale draft or a taken time writes nothing and is for the editor to explain.
     */
    suspend fun saveWorkoutDraft(ref: WorkoutRef, original: WorkoutDraft, edited: WorkoutDraft): WorkoutSaveResult? =
        withContext(Dispatchers.IO) {
            try {
                val library = database.backupDao().exercises()
                val result = when (ref) {
                    is WorkoutRef.V2 -> WorkoutEditor.saveV2(
                        database, ref.sessionId, original, edited, library, database.backupDao().groups(),
                        ZoneId.systemDefault(), System.currentTimeMillis(),
                    )
                    is WorkoutRef.Legacy -> WorkoutEditor.saveLegacy(database, original, edited, library)
                }
                when (result) {
                    WorkoutSaveResult.SAVED -> message.value = UiMessage.RecordUpdated
                    WorkoutSaveResult.DELETED -> message.value = UiMessage.RecordDeleted
                    else -> {}
                }
                result
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
                null
            }
        }

    fun deleteV2Sets(sets: List<HistorySet>) = editV2(UiMessage.RecordDeleted) {
        V2HistoryEditor.delete(database, sets)
    }

    private fun editV2(done: UiMessage, edit: suspend () -> Unit) {
        scope.launch {
            try {
                edit()
                message.value = done
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }

    fun updateV2IntervalSession(sessionId: Long, date: String, time: String, comment: String) =
        editV2(UiMessage.RecordUpdated) {
            V2HistoryEditor.updateSession(
                database, sessionId, date, time, comment, ZoneId.systemDefault(), System.currentTimeMillis()
            )
        }

    fun deleteV2IntervalSession(sessionId: Long) = editV2(UiMessage.RecordDeleted) {
        V2HistoryEditor.deleteSession(database, sessionId)
    }

    suspend fun updateIntervalRecord(record: IntervalRecord) {
        try {
            intervalRecordDao.update(record)
        } catch (e: Exception) {
            message.value = UiMessage.ErrorOccurred
        }
    }

    fun updateIntervalRecordAsync(record: IntervalRecord) {
        scope.launch {
            updateIntervalRecord(record)
        }
    }

    fun deleteIntervalRecord(recordId: Long) {
        scope.launch {
            try {
                intervalRecordDao.deleteById(recordId)
            } catch (e: Exception) {
                message.value = UiMessage.ErrorOccurred
            }
        }
    }
}
