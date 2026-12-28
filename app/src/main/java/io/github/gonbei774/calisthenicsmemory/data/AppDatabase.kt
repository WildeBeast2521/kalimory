// AppDatabase.kt
package io.github.gonbei774.calisthenicsmemory.data

import android.content.Context
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainPlacement
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainPlacementDao
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import io.github.gonbei774.calisthenicsmemory.data.v2.SessionExerciseEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.SetEntryEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionDao
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutSessionEntity
import io.github.gonbei774.calisthenicsmemory.data.v2.WorkoutTypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Exercise::class, TrainingRecord::class, ExerciseGroup::class, TodoTask::class, TodoItem::class, Program::class, ProgramExercise::class, ProgramLoop::class, IntervalProgram::class, IntervalProgramExercise::class, IntervalRecord::class, WorkoutSessionEntity::class, SessionExerciseEntity::class, SetEntryEntity::class, ChainPlacement::class, BodyWeight::class, ProfileSyncState::class],
    version = 32,
    exportSchema = true
)
@TypeConverters(WorkoutTypeConverters::class, MuscleSetConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun trainingRecordDao(): TrainingRecordDao
    abstract fun exerciseGroupDao(): ExerciseGroupDao
    abstract fun todoTaskDao(): TodoTaskDao
    abstract fun programDao(): ProgramDao
    abstract fun programExerciseDao(): ProgramExerciseDao
    abstract fun programLoopDao(): ProgramLoopDao
    abstract fun intervalProgramDao(): IntervalProgramDao
    abstract fun intervalProgramExerciseDao(): IntervalProgramExerciseDao
    abstract fun intervalRecordDao(): IntervalRecordDao
    abstract fun backupDao(): BackupDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun chainPlacementDao(): ChainPlacementDao
    abstract fun bodyWeightDao(): BodyWeightDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                // Checked again: another thread may have built it while this one waited for the lock.
                INSTANCE ?: build(context, DATABASE_NAME).also { INSTANCE = it }
            }
        }

        const val DATABASE_NAME = "bodyweight_trainer_database"

        /** Closes the open database so its files can be replaced by a restore; the app restarts after. */
        internal fun closeForRestore() = synchronized(this) {
            INSTANCE?.close()
            INSTANCE = null
        }

        // Must equal the version in @Database; MigrationRegistrationTest checks it against the schemas.
        const val CURRENT_VERSION = 32

        // The production configuration. Migration tests open their databases through it.
        // Unsupported installed versions are refused before Room can modify the file, and
        // SQLite corruption keeps the file instead of deleting it.
        internal fun build(context: Context, name: String): AppDatabase {
            InstalledDatabaseVersion.requireSupported(
                context.applicationContext.getDatabasePath(name),
                OLDEST_SUPPORTED_VERSION..CURRENT_VERSION,
            )
            return Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, name)
                .addMigrations(*ALL_MIGRATIONS)
                .openHelperFactory(CorruptionPreservingOpenHelperFactory())
                .build()
        }

        // Migration 9 to 10: adds displayOrder, restInterval and repDuration.
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // 1. displayOrder, for reordering
                database.execSQL(
                    "ALTER TABLE exercises ADD COLUMN displayOrder INTEGER NOT NULL DEFAULT 0"
                )

                // 2. restInterval, for the timer settings
                database.execSQL(
                    "ALTER TABLE exercises ADD COLUMN restInterval INTEGER"
                )

                // 3. repDuration, for the timer settings
                database.execSQL(
                    "ALTER TABLE exercises ADD COLUMN repDuration INTEGER"
                )

                // 4. initial displayOrder values
                //    Within a group, number 0, 1, 2... by ascending sortOrder.
                //    Outside groups, number by ascending name.

                // Number the exercises in groups.
                database.execSQL("""
                    UPDATE exercises
                    SET displayOrder = (
                        SELECT COUNT(*)
                        FROM exercises e2
                        WHERE e2.`group` IS NOT NULL
                        AND e2.`group` = exercises.`group`
                        AND (
                            e2.sortOrder < exercises.sortOrder
                            OR (e2.sortOrder = exercises.sortOrder AND e2.id < exercises.id)
                        )
                    )
                    WHERE exercises.`group` IS NOT NULL
                """)

                // Number the ungrouped exercises by name.
                database.execSQL("""
                    UPDATE exercises
                    SET displayOrder = (
                        SELECT COUNT(*)
                        FROM exercises e2
                        WHERE e2.`group` IS NULL
                        AND e2.name < exercises.name
                    )
                    WHERE exercises.`group` IS NULL
                """)
            }
        }

        // Migration 10 to 11: distance and weight tracking.
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Tracking flags on the Exercise table.
                database.execSQL(
                    "ALTER TABLE exercises ADD COLUMN distanceTrackingEnabled INTEGER NOT NULL DEFAULT 0"
                )
                database.execSQL(
                    "ALTER TABLE exercises ADD COLUMN weightTrackingEnabled INTEGER NOT NULL DEFAULT 0"
                )

                // Distance and weight values on TrainingRecord.
                database.execSQL(
                    "ALTER TABLE training_records ADD COLUMN distanceCm INTEGER"
                )
                database.execSQL(
                    "ALTER TABLE training_records ADD COLUMN weightG INTEGER"
                )
            }
        }

        // Migration 11 to 12: To Do (the TodoTask table).
        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS todo_tasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        exerciseId INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL
                    )
                """)
            }
        }

        // Migration 12 to 13: programs and their exercises.
        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS programs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        timerMode INTEGER NOT NULL DEFAULT 0,
                        startInterval INTEGER NOT NULL DEFAULT 5
                    )
                """)

                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS program_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        programId INTEGER NOT NULL,
                        exerciseId INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        sets INTEGER NOT NULL DEFAULT 1,
                        targetValue INTEGER NOT NULL,
                        intervalSeconds INTEGER NOT NULL DEFAULT 60,
                        FOREIGN KEY (programId) REFERENCES programs(id) ON DELETE CASCADE,
                        FOREIGN KEY (exerciseId) REFERENCES exercises(id) ON DELETE CASCADE
                    )
                """)

                database.execSQL("CREATE INDEX IF NOT EXISTS index_program_exercises_programId ON program_exercises(programId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_program_exercises_exerciseId ON program_exercises(exerciseId)")
            }
        }

        // Migration 13 to 14: timerMode and startInterval move to SharedPreferences,
        // because they are the user's preferences, not part of a program.
        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // SQLite cannot drop a column, so the table is rebuilt.
                // 1. new table without timerMode and startInterval
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS programs_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL
                    )
                """)

                // 2. copy the data (id and name only)
                database.execSQL("""
                    INSERT INTO programs_new (id, name)
                    SELECT id, name FROM programs
                """)

                // 3. drop the old table
                database.execSQL("DROP TABLE programs")

                // 4. rename the new table
                database.execSQL("ALTER TABLE programs_new RENAME TO programs")
            }
        }

        // Migration 14 to 15: loops.
        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // 1. the ProgramLoop table
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS program_loops (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        programId INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        rounds INTEGER NOT NULL,
                        restBetweenRounds INTEGER NOT NULL,
                        FOREIGN KEY (programId) REFERENCES programs(id) ON DELETE CASCADE
                    )
                """)
                database.execSQL("CREATE INDEX IF NOT EXISTS index_program_loops_programId ON program_loops(programId)")

                // 2. rebuild ProgramExercise to add the foreign key,
                // because SQLite cannot add one with ALTER TABLE.
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS program_exercises_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        programId INTEGER NOT NULL,
                        exerciseId INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        sets INTEGER NOT NULL,
                        targetValue INTEGER NOT NULL,
                        intervalSeconds INTEGER NOT NULL,
                        loopId INTEGER DEFAULT NULL,
                        FOREIGN KEY (programId) REFERENCES programs(id) ON DELETE CASCADE,
                        FOREIGN KEY (exerciseId) REFERENCES exercises(id) ON DELETE CASCADE,
                        FOREIGN KEY (loopId) REFERENCES program_loops(id) ON DELETE CASCADE
                    )
                """)

                database.execSQL("""
                    INSERT INTO program_exercises_new (id, programId, exerciseId, sortOrder, sets, targetValue, intervalSeconds, loopId)
                    SELECT id, programId, exerciseId, sortOrder, sets, targetValue, intervalSeconds, NULL
                    FROM program_exercises
                """)

                database.execSQL("DROP TABLE program_exercises")

                database.execSQL("ALTER TABLE program_exercises_new RENAME TO program_exercises")

                database.execSQL("CREATE INDEX IF NOT EXISTS index_program_exercises_programId ON program_exercises(programId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_program_exercises_exerciseId ON program_exercises(exerciseId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_program_exercises_loopId ON program_exercises(loopId)")
            }
        }

        // Migration 15 to 16: assistance tracking.
        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // The tracking flag on Exercise.
                database.execSQL(
                    "ALTER TABLE exercises ADD COLUMN assistanceTrackingEnabled INTEGER NOT NULL DEFAULT 0"
                )

                // The assistance value on TrainingRecord.
                database.execSQL(
                    "ALTER TABLE training_records ADD COLUMN assistanceG INTEGER"
                )
            }
        }

        // Migration 16 to 17: the exercise description.
        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE exercises ADD COLUMN description TEXT"
                )
            }
        }

        // Migration 17 to 18: the interval mode tables.
        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS interval_programs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        workSeconds INTEGER NOT NULL,
                        restSeconds INTEGER NOT NULL,
                        rounds INTEGER NOT NULL,
                        roundRestSeconds INTEGER NOT NULL
                    )
                """)

                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS interval_program_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        programId INTEGER NOT NULL,
                        exerciseId INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        FOREIGN KEY (programId) REFERENCES interval_programs(id) ON DELETE CASCADE,
                        FOREIGN KEY (exerciseId) REFERENCES exercises(id) ON DELETE CASCADE
                    )
                """)
                database.execSQL("CREATE INDEX IF NOT EXISTS index_interval_program_exercises_programId ON interval_program_exercises(programId)")
                database.execSQL("CREATE INDEX IF NOT EXISTS index_interval_program_exercises_exerciseId ON interval_program_exercises(exerciseId)")

                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS interval_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        programName TEXT NOT NULL,
                        date TEXT NOT NULL,
                        time TEXT NOT NULL,
                        workSeconds INTEGER NOT NULL,
                        restSeconds INTEGER NOT NULL,
                        rounds INTEGER NOT NULL,
                        roundRestSeconds INTEGER NOT NULL,
                        completedRounds INTEGER NOT NULL,
                        completedExercisesInLastRound INTEGER NOT NULL,
                        exercisesJson TEXT NOT NULL,
                        comment TEXT
                    )
                """)
            }
        }
        // Migration 18 to 19: adds type and referenceId to TodoTask (programs and intervals).
        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("""
                    CREATE TABLE IF NOT EXISTS todo_tasks_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        type TEXT NOT NULL DEFAULT 'EXERCISE',
                        referenceId INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL
                    )
                """)

                // Move the data; every existing row is an EXERCISE.
                database.execSQL("""
                    INSERT INTO todo_tasks_new (id, type, referenceId, sortOrder)
                    SELECT id, 'EXERCISE', exerciseId, sortOrder FROM todo_tasks
                """)

                // Swap the tables.
                database.execSQL("DROP TABLE todo_tasks")
                database.execSQL("ALTER TABLE todo_tasks_new RENAME TO todo_tasks")
            }
        }
        // Migration 19 to 20: repeat days for To Dos.
        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE todo_tasks ADD COLUMN repeatDays TEXT NOT NULL DEFAULT ''"
                )
                database.execSQL(
                    "ALTER TABLE todo_tasks ADD COLUMN lastCompletedDate TEXT"
                )
            }
        }

        // Migration 20 to 21: displayOrder on exercise_groups, for reordering groups.
        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE exercise_groups ADD COLUMN displayOrder INTEGER NOT NULL DEFAULT 0"
                )
                // Number the existing groups by name.
                database.execSQL("""
                    UPDATE exercise_groups
                    SET displayOrder = (
                        SELECT COUNT(*)
                        FROM exercise_groups e2
                        WHERE e2.name < exercise_groups.name
                    )
                """)
            }
        }

        // Migration 21 to 22: the v2 workout history tables; existing tables are untouched.
        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(database: SupportSQLiteDatabase) {
                MIGRATION_21_22_SQL.forEach(database::execSQL)
            }
        }

        // Copied from the Room-generated schema 22 (app/schemas/.../22.json).
        private val MIGRATION_21_22_SQL = listOf(
            "CREATE TABLE IF NOT EXISTS `workout_sessions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `status` TEXT NOT NULL, `sourceType` TEXT NOT NULL, `sourceTemplateId` INTEGER, `sourceNameSnapshot` TEXT, `startedAtEpochMillis` INTEGER NOT NULL, `endedAtEpochMillis` INTEGER, `updatedAtEpochMillis` INTEGER NOT NULL, `timePrecision` TEXT NOT NULL, `comment` TEXT)",
            "CREATE INDEX IF NOT EXISTS `index_workout_sessions_startedAtEpochMillis` ON `workout_sessions` (`startedAtEpochMillis`)",
            "CREATE INDEX IF NOT EXISTS `index_workout_sessions_status` ON `workout_sessions` (`status`)",
            "CREATE TABLE IF NOT EXISTS `session_exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workoutSessionId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, `exerciseId` INTEGER, `groupId` INTEGER, `sourceProgramExerciseId` INTEGER, `exerciseNameSnapshot` TEXT NOT NULL, `exerciseKindSnapshot` TEXT NOT NULL, `lateralitySnapshot` TEXT NOT NULL, `groupNameSnapshot` TEXT, `targetSets` INTEGER, `targetRepetitions` INTEGER, `targetDurationMillis` INTEGER, FOREIGN KEY(`workoutSessionId`) REFERENCES `workout_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , FOREIGN KEY(`groupId`) REFERENCES `exercise_groups`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_session_exercises_workoutSessionId_orderIndex` ON `session_exercises` (`workoutSessionId`, `orderIndex`)",
            "CREATE INDEX IF NOT EXISTS `index_session_exercises_exerciseId` ON `session_exercises` (`exerciseId`)",
            "CREATE INDEX IF NOT EXISTS `index_session_exercises_groupId` ON `session_exercises` (`groupId`)",
            "CREATE TABLE IF NOT EXISTS `set_entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `sessionExerciseId` INTEGER NOT NULL, `orderIndex` INTEGER NOT NULL, `setNumber` INTEGER NOT NULL, `roundNumber` INTEGER, `status` TEXT NOT NULL, `side` TEXT NOT NULL, `repetitions` INTEGER, `durationMillis` INTEGER, `distanceCm` INTEGER, `addedWeightGrams` INTEGER, `assistanceGrams` INTEGER, `targetRepetitions` INTEGER, `targetDurationMillis` INTEGER, `startedAtEpochMillis` INTEGER, `completedAtEpochMillis` INTEGER, `timePrecision` TEXT NOT NULL, `comment` TEXT, `legacyTrainingRecordId` INTEGER, FOREIGN KEY(`sessionExerciseId`) REFERENCES `session_exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_set_entries_sessionExerciseId_orderIndex` ON `set_entries` (`sessionExerciseId`, `orderIndex`)",
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_set_entries_legacyTrainingRecordId` ON `set_entries` (`legacyTrainingRecordId`)",
        )

        // Migration 22 to 23: the unique constraint on set_entries.legacyTrainingRecordId now includes the side,
        // since one old record of a one-sided exercise becomes two SetEntry rows, left and right.
        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("DROP INDEX IF EXISTS `index_set_entries_legacyTrainingRecordId`")
                database.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_set_entries_legacyTrainingRecordId_side` " +
                        "ON `set_entries` (`legacyTrainingRecordId`, `side`)"
                )
            }
        }

        // Version 24: the interval settings a v2 interval workout ran with (nullable, other sources leave them empty).
        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(database: SupportSQLiteDatabase) {
                for (column in listOf("intervalWorkSeconds", "intervalRestSeconds", "intervalRounds", "intervalRoundRestSeconds")) {
                    database.execSQL("ALTER TABLE `workout_sessions` ADD COLUMN `$column` INTEGER")
                }
            }
        }

        // Version 25: the progression data model: a library exercise's link to a catalogue
        // step, and custom exercises placed in built-in chains. Additive only.
        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `catalogId` TEXT")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercises_catalogId` ON `exercises` (`catalogId`)")
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `chain_placements` (`exerciseId` INTEGER NOT NULL, `chainId` TEXT NOT NULL, " +
                        "`afterStepId` TEXT, PRIMARY KEY(`exerciseId`), FOREIGN KEY(`exerciseId`) REFERENCES `exercises`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_chain_placements_chainId` ON `chain_placements` (`chainId`)")
            }
        }

        // Version 26: a set's warm-up mark and its effort rating. Additive only: every
        // existing set is kept unmarked and unrated, which is what it was, since neither could be
        // recorded before.
        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `set_entries` ADD COLUMN `isWarmUp` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `set_entries` ADD COLUMN `effortLeft` INTEGER")
            }
        }

        // Version 27: the muscles chosen for an exercise of your own. Additive only: every
        // existing exercise is kept with no muscles, which is what it had, since none could be chosen.
        val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `primaryMuscles` TEXT NOT NULL DEFAULT ''")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `secondaryMuscles` TEXT NOT NULL DEFAULT ''")
            }
        }

        // Version 28: a list of body weights and, on an exercise, its share of body weight.
        // Additive only: every exercise is kept with no share and the list starts empty; nothing is guessed.
        val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `bodyWeightPercent` INTEGER")
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `body_weights` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`date` TEXT NOT NULL, `weightG` INTEGER NOT NULL, `importId` INTEGER)"
                )
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_body_weights_date` ON `body_weights` (`date`)")
            }
        }

        // Version 29: a program's place in the rotation (#172). Additive only: every program is kept,
        // outside the rotation, as it was; nothing is guessed.
        val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `programs` ADD COLUMN `rotationOrder` INTEGER")
            }
        }

        // Version 30: To Do entries that hold several items (#402). Additive only: every entry keeps its row and
        // becomes a single item copied from its own type and reference, with no name; nothing is guessed.
        val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `todo_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `todoTaskId` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, `referenceId` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL, `lastCompletedDate` TEXT, " +
                        "FOREIGN KEY(`todoTaskId`) REFERENCES `todo_tasks`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_todo_items_todoTaskId` ON `todo_items` (`todoTaskId`)")
                // The entry's own date still says whether it is done, so the item's date starts empty.
                database.execSQL("INSERT INTO todo_items (todoTaskId, type, referenceId, sortOrder) SELECT id, type, referenceId, 0 FROM todo_tasks")
                database.execSQL("ALTER TABLE `todo_tasks` ADD COLUMN `name` TEXT")
            }
        }

        // Version 31: To Do entries that repeat on a cycle of days instead of the week (#457). Additive only: both columns
        // start empty, so every entry stays a weekly or one-off entry exactly as it was.
        val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `todo_tasks` ADD COLUMN `cycleLength` INTEGER")
                database.execSQL("ALTER TABLE `todo_tasks` ADD COLUMN `cycleStart` TEXT")
            }
        }

        // Version 32: the sync baseline is committed with the profile it describes.
        val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `profile_sync_state` (" +
                        "`id` INTEGER NOT NULL PRIMARY KEY, `session` TEXT NOT NULL, " +
                        "`baseline` TEXT, `observedHeads` TEXT NOT NULL, " +
                        "`pendingRevision` TEXT, `pendingLocalHash` TEXT, `pendingDocument` TEXT)"
                )
            }
        }

        // Oldest installed database version that can migrate to the current version.
        const val OLDEST_SUPPORTED_VERSION = 9

        // Every registered migration, in order. Declared after the migrations so they
        // are initialized first. Production and migration tests both use this array.
        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
            MIGRATION_12_13,
            MIGRATION_13_14,
            MIGRATION_14_15,
            MIGRATION_15_16,
            MIGRATION_16_17,
            MIGRATION_17_18,
            MIGRATION_18_19,
            MIGRATION_19_20,
            MIGRATION_20_21,
            MIGRATION_21_22,
            MIGRATION_22_23,
            MIGRATION_23_24,
            MIGRATION_24_25,
            MIGRATION_25_26,
            MIGRATION_26_27,
            MIGRATION_27_28,
            MIGRATION_28_29,
            MIGRATION_29_30,
            MIGRATION_30_31,
            MIGRATION_31_32,
        )
    }
}