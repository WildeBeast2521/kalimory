package io.github.gonbei774.calisthenicsmemory.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainPlacement
import io.github.gonbei774.calisthenicsmemory.data.v2.SessionExerciseEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.SetEntryEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionEntity

data class BackupSnapshot(
    val groups: List<ExerciseGroup>,
    val exercises: List<Exercise>,
    val records: List<TrainingRecord>,
    val programs: List<Program>,
    val programExercises: List<ProgramExercise>,
    val programLoops: List<ProgramLoop>,
    val intervalPrograms: List<IntervalProgram>,
    val intervalProgramExercises: List<IntervalProgramExercise>,
    val intervalRecords: List<IntervalRecord>,
    val todoTasks: List<TodoTask>,
    val workoutSessions: List<WorkoutSessionEntity> = emptyList(),
    val sessionExercises: List<SessionExerciseEntity> = emptyList(),
    val setEntries: List<SetEntryEntity> = emptyList(),
    val chainPlacements: List<ChainPlacement> = emptyList(),
    val bodyWeights: List<BodyWeight> = emptyList(),
    val todoItems: List<TodoItem> = emptyList(),
)

@Dao
interface BackupDao {
    @Query("SELECT * FROM profile_sync_state WHERE id = 1")
    suspend fun profileSyncState(): ProfileSyncState?

    @Upsert
    suspend fun writeProfileSyncState(state: ProfileSyncState)

    @Query("SELECT * FROM exercise_groups ORDER BY id")
    suspend fun groups(): List<ExerciseGroup>

    @Query("SELECT * FROM exercises ORDER BY id")
    suspend fun exercises(): List<Exercise>

    @Query("SELECT * FROM training_records ORDER BY id")
    suspend fun records(): List<TrainingRecord>

    @Query("SELECT * FROM programs ORDER BY id")
    suspend fun programs(): List<Program>

    @Query("SELECT * FROM program_exercises ORDER BY id")
    suspend fun programExercises(): List<ProgramExercise>

    @Query("SELECT * FROM program_loops ORDER BY id")
    suspend fun programLoops(): List<ProgramLoop>

    @Query("SELECT * FROM interval_programs ORDER BY id")
    suspend fun intervalPrograms(): List<IntervalProgram>

    @Query("SELECT * FROM interval_program_exercises ORDER BY id")
    suspend fun intervalProgramExercises(): List<IntervalProgramExercise>

    @Query("SELECT * FROM interval_records ORDER BY id")
    suspend fun intervalRecords(): List<IntervalRecord>

    @Query("SELECT * FROM todo_tasks ORDER BY id")
    suspend fun todoTasks(): List<TodoTask>

    @Query("SELECT * FROM todo_items ORDER BY id")
    suspend fun todoItems(): List<TodoItem>

    @Query("SELECT * FROM workout_sessions ORDER BY id")
    suspend fun workoutSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM session_exercises ORDER BY id")
    suspend fun sessionExercises(): List<SessionExerciseEntity>

    @Query("SELECT * FROM set_entries ORDER BY id")
    suspend fun setEntries(): List<SetEntryEntity>

    @Query("SELECT * FROM chain_placements ORDER BY exerciseId")
    suspend fun chainPlacements(): List<ChainPlacement>

    /**
     * Rows the user owns across the backed-up tables (child rows need these parents, so they are
     * not counted). 0 means a restore can overwrite nothing.
     */
    @Query(
        "SELECT (SELECT COUNT(*) FROM exercise_groups) + (SELECT COUNT(*) FROM exercises) + " +
            "(SELECT COUNT(*) FROM training_records) + (SELECT COUNT(*) FROM programs) + " +
            "(SELECT COUNT(*) FROM interval_programs) + (SELECT COUNT(*) FROM interval_records) + " +
            "(SELECT COUNT(*) FROM todo_tasks) + (SELECT COUNT(*) FROM workout_sessions) + (SELECT COUNT(*) FROM body_weights)"
    )
    suspend fun userRowCount(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM training_records) OR EXISTS(SELECT 1 FROM workout_sessions)")
    suspend fun hasWorkouts(): Boolean

    @Query("SELECT * FROM body_weights ORDER BY date")
    suspend fun bodyWeights(): List<BodyWeight>

    @Query("DELETE FROM body_weights")
    suspend fun deleteBodyWeights()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBodyWeights(items: List<BodyWeight>)

    @Query("DELETE FROM chain_placements")
    suspend fun deleteChainPlacements()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChainPlacements(items: List<ChainPlacement>)

    /** Every table, read in one transaction so a workout saved meanwhile is either wholly in or wholly out. */
    @Transaction
    suspend fun snapshot(): BackupSnapshot = BackupSnapshot(
        groups(), exercises(), records(), programs(), programExercises(), programLoops(),
        intervalPrograms(), intervalProgramExercises(), intervalRecords(), todoTasks(),
        workoutSessions(), sessionExercises(), setEntries(), chainPlacements(), bodyWeights(), todoItems(),
    )

    @Query("DELETE FROM set_entries")
    suspend fun deleteSetEntries()

    @Query("DELETE FROM session_exercises")
    suspend fun deleteSessionExercises()

    @Query("DELETE FROM workout_sessions")
    suspend fun deleteWorkoutSessions()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertWorkoutSessions(items: List<WorkoutSessionEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSessionExercises(items: List<SessionExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSetEntries(items: List<SetEntryEntity>)

    @Query("DELETE FROM todo_items")
    suspend fun deleteTodoItems()

    @Query("DELETE FROM todo_tasks")
    suspend fun deleteTodoTasks()

    @Query("DELETE FROM training_records")
    suspend fun deleteRecords()

    @Query("DELETE FROM program_exercises")
    suspend fun deleteProgramExercises()

    @Query("DELETE FROM program_loops")
    suspend fun deleteProgramLoops()

    @Query("DELETE FROM interval_program_exercises")
    suspend fun deleteIntervalProgramExercises()

    @Query("DELETE FROM interval_records")
    suspend fun deleteIntervalRecords()

    @Query("DELETE FROM programs")
    suspend fun deletePrograms()

    @Query("DELETE FROM interval_programs")
    suspend fun deleteIntervalPrograms()

    @Query("DELETE FROM exercises")
    suspend fun deleteExercises()

    @Query("DELETE FROM exercise_groups")
    suspend fun deleteGroups()

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGroups(items: List<ExerciseGroup>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExercises(items: List<Exercise>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRecords(items: List<TrainingRecord>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPrograms(items: List<Program>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProgramLoops(items: List<ProgramLoop>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProgramExercises(items: List<ProgramExercise>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertIntervalPrograms(items: List<IntervalProgram>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertIntervalProgramExercises(items: List<IntervalProgramExercise>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertIntervalRecords(items: List<IntervalRecord>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTodoTasks(items: List<TodoTask>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertTodoItems(items: List<TodoItem>)

    @Transaction
    suspend fun replaceAll(snapshot: BackupSnapshot) {
        // Children first. Keep this explicit so any failed insert rolls the whole transaction back.
        deleteBodyWeights()
        deleteSetEntries()
        deleteSessionExercises()
        deleteChainPlacements()
        deleteWorkoutSessions()
        deleteTodoItems()
        deleteTodoTasks()
        deleteRecords()
        deleteProgramExercises()
        deleteProgramLoops()
        deleteIntervalProgramExercises()
        deleteIntervalRecords()
        deletePrograms()
        deleteIntervalPrograms()
        deleteExercises()
        deleteGroups()

        // Parents first. ABORT conflict handling makes invalid snapshots fail closed.
        insertGroups(snapshot.groups)
        insertExercises(snapshot.exercises)
        insertPrograms(snapshot.programs)
        insertProgramLoops(snapshot.programLoops)
        insertProgramExercises(snapshot.programExercises)
        insertIntervalPrograms(snapshot.intervalPrograms)
        insertIntervalProgramExercises(snapshot.intervalProgramExercises)
        insertRecords(snapshot.records)
        insertIntervalRecords(snapshot.intervalRecords)
        insertTodoTasks(snapshot.todoTasks)
        insertTodoItems(snapshot.todoItems)
        // v2 history last: it references exercises and groups.
        insertWorkoutSessions(snapshot.workoutSessions)
        insertSessionExercises(snapshot.sessionExercises)
        insertSetEntries(snapshot.setEntries)
        // Placements reference exercises.
        insertChainPlacements(snapshot.chainPlacements)
        insertBodyWeights(snapshot.bodyWeights)
    }
}
