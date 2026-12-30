package io.github.gonbei774.calisthenicsmemory.data.sync

import android.content.Context
import android.content.SharedPreferences
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.SavedWorkoutState
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.ResumeSources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

/** The one sync engine of the app. */
internal object KalimorySync {
    @Volatile private var engine: SyncEngine? = null

    fun engine(context: Context): SyncEngine = engine ?: synchronized(this) {
        engine ?: context.applicationContext.let { app ->
            SyncEngine(app, { AppDatabase.getDatabase(app) }, changes(app), savedWorkout = { savedWorkout(app) })
                .also { engine = it }
        }
    }

    private suspend fun savedWorkout(context: Context): Set<String> = withContext(Dispatchers.IO) {
        val saved = ResumeSources.load(context)
        buildSet {
            fun exercises(ids: List<Long>?) = ids?.forEach { add("exercises/$it") }
            saved.single?.let { add("exercises/${it.exerciseId}") }
            saved.program?.let {
                add("programs/${it.programId}")
                exercises(it.exerciseIds)
            }
            saved.savedProgramId?.let {
                add("programs/$it")
                exercises(SavedWorkoutState(context).getExerciseIds())
            }
            saved.interval?.interval?.programId?.let { add("intervalPrograms/$it") }
        }
    }

    /** Saved data or a shared setting changed. */
    private fun changes(context: Context): Flow<Unit> = merge(
        flow {
            val tables = SyncEngine.ID_TABLES + "chain_placements"
            emitAll(
                AppDatabase.getDatabase(context).invalidationTracker
                    .createFlow(*tables.toTypedArray(), emitInitialState = false).map { },
            )
        },
        callbackFlow {
            val preferences = listOf(
                "workout_preferences", "theme_preferences", "progression_preferences", "equipment_preferences",
            ).map { context.getSharedPreferences(it, Context.MODE_PRIVATE) }
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> trySend(Unit) }
            preferences.forEach { it.registerOnSharedPreferenceChangeListener(listener) }
            awaitClose { preferences.forEach { it.unregisterOnSharedPreferenceChangeListener(listener) } }
        },
    )
}
