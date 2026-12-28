package io.github.gonbei774.calisthenicsmemory.migration

import android.database.Cursor
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Exact values produced by individual migrations. */
@RunWith(AndroidJUnit4::class)
class MigrationDataPreservationTest {
    private val dbName = "migration-data-preservation"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java.canonicalName,
        FrameworkSQLiteOpenHelperFactory(),
    )

    @After
    fun deleteDatabase() {
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(dbName)
    }

    private fun migrate(from: Int, to: Int, extraSeed: (SupportSQLiteDatabase) -> Unit = {}): SupportSQLiteDatabase {
        helper.createDatabase(dbName, from).use { db ->
            MigrationFixtures.seed(db, from)
            extraSeed(db)
        }
        val migrations = AppDatabase.ALL_MIGRATIONS.filter { it.startVersion >= from && it.endVersion <= to }
        return helper.runMigrationsAndValidate(dbName, to, true, *migrations.toTypedArray())
    }

    private fun SupportSQLiteDatabase.rows(sql: String): List<List<Any?>> = query(sql).use { cursor ->
        buildList {
            while (cursor.moveToNext()) {
                add((0 until cursor.columnCount).map { column ->
                    when {
                        cursor.isNull(column) -> null
                        cursor.getType(column) == Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(column)
                        else -> cursor.getString(column)
                    }
                })
            }
        }
    }

    @Test
    fun migrate10To11DefaultsTrackingFlagsAndLeavesNewRecordColumnsNull() {
        val db = migrate(10, 11)

        assertEquals(
            List(7) { listOf<Any?>(0L, 0L) },
            db.rows("SELECT distanceTrackingEnabled, weightTrackingEnabled FROM exercises ORDER BY id"),
        )
        assertEquals(
            List(5) { listOf<Any?>(null, null) },
            db.rows("SELECT distanceCm, weightG FROM training_records ORDER BY id"),
        )
        assertEquals(
            listOf(listOf<Any?>(2L, "Incline Push-up", 3L, 1L)),
            db.rows("SELECT id, name, targetSets, isFavorite FROM exercises WHERE id = 2"),
        )

        // The new columns accept values after the migration.
        db.execSQL("UPDATE exercises SET distanceTrackingEnabled = 1 WHERE id = 7")
        db.execSQL(
            "INSERT INTO training_records (id, exerciseId, valueRight, valueLeft, setNumber, date, time, comment, distanceCm, weightG) " +
                "VALUES (6, 7, 1, NULL, 1, '2025-01-08', '10:30', '', 500, NULL)"
        )
        assertEquals(listOf(listOf<Any?>(500L, null)), db.rows("SELECT distanceCm, weightG FROM training_records WHERE id = 6"))
        db.close()
    }

    @Test
    fun migrate9To10OrdersGroupedBySortOrderThenIdAndUngroupedByName() {
        val db = migrate(9, 10)
        // Push: 2 (sortOrder 1), then 1 and 3 tie on sortOrder 2 and follow id order.
        // Ungrouped: "Bulgarian Split Squat", then both "Plank" rows share position 1.
        assertEquals(
            listOf(
                listOf<Any?>(1L, 1L, null, null),
                listOf<Any?>(2L, 0L, null, null),
                listOf<Any?>(3L, 2L, null, null),
                listOf<Any?>(4L, 1L, null, null),
                listOf<Any?>(5L, 0L, null, null),
                listOf<Any?>(6L, 0L, null, null),
                listOf<Any?>(7L, 1L, null, null),
            ),
            db.rows("SELECT id, displayOrder, restInterval, repDuration FROM exercises ORDER BY id"),
        )
        assertEquals(7L, db.rows("SELECT COUNT(*) FROM exercises").single().single())
        db.close()
    }

    @Test
    fun migrate12To13CreatesUsableProgramTablesWithDefaultsAndCascades() {
        val db = migrate(12, 13)
        db.execSQL("INSERT INTO programs (id, name) VALUES (1, 'Program')")
        db.execSQL("INSERT INTO program_exercises (id, programId, exerciseId, sortOrder, targetValue) VALUES (1, 1, 2, 0, 10)")
        assertEquals(listOf(listOf<Any?>(0L, 5L)), db.rows("SELECT timerMode, startInterval FROM programs"))
        assertEquals(listOf(listOf<Any?>(1L, 60L)), db.rows("SELECT sets, intervalSeconds FROM program_exercises"))

        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("DELETE FROM programs WHERE id = 1")
        assertEquals(0L, db.rows("SELECT COUNT(*) FROM program_exercises").single().single())
        db.close()
    }

    @Test
    fun migrate13To14RebuildsProgramsWithoutLosingChildRows() {
        val db = migrate(13, 14)
        assertEquals(
            listOf(listOf<Any?>(1L, "Beginner Push"), listOf<Any?>(2L, "Empty Program")),
            db.rows("SELECT * FROM programs ORDER BY id"),
        )
        assertEquals(
            listOf(
                listOf<Any?>(1L, 1L, 2L, 0L, 3L, 10L, 90L),
                listOf<Any?>(2L, 1L, 1L, 1L, 2L, 12L, 60L),
            ),
            db.rows("SELECT * FROM program_exercises ORDER BY id"),
        )
        MigrationFixtures.assertNoForeignKeyViolations(db)

        // The children still reference the rebuilt table.
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("DELETE FROM programs WHERE id = 1")
        assertEquals(0L, db.rows("SELECT COUNT(*) FROM program_exercises").single().single())
        db.close()
    }

    @Test
    fun migrate14To15KeepsProgramExercisesWithNullLoop() {
        val db = migrate(14, 15)
        assertEquals(
            listOf(
                listOf<Any?>(1L, 1L, 2L, 0L, 3L, 10L, 90L, null),
                listOf<Any?>(2L, 1L, 1L, 1L, 2L, 12L, 60L, null),
            ),
            db.rows("SELECT id, programId, exerciseId, sortOrder, sets, targetValue, intervalSeconds, loopId FROM program_exercises ORDER BY id"),
        )

        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("INSERT INTO program_loops (id, programId, sortOrder, rounds, restBetweenRounds) VALUES (1, 1, 2, 3, 120)")
        db.execSQL("UPDATE program_exercises SET loopId = 1 WHERE id = 2")
        db.execSQL("DELETE FROM program_loops WHERE id = 1")
        assertEquals(listOf(listOf<Any?>(1L)), db.rows("SELECT id FROM program_exercises"))
        db.close()
    }

    @Test
    fun migrate15To16DefaultsAssistanceTracking() {
        val db = migrate(15, 16)
        assertEquals(List(7) { listOf<Any?>(0L) }, db.rows("SELECT assistanceTrackingEnabled FROM exercises ORDER BY id"))
        assertEquals(List(5) { listOf<Any?>(null) }, db.rows("SELECT assistanceG FROM training_records ORDER BY id"))
        db.close()
    }

    @Test
    fun migrate16To17LeavesDescriptionNull() {
        val db = migrate(16, 17)
        assertEquals(List(7) { listOf<Any?>(null) }, db.rows("SELECT description FROM exercises ORDER BY id"))
        db.close()
    }

    @Test
    fun migrate17To18CreatesUsableIntervalTablesThatCascade() {
        val db = migrate(17, 18)
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("INSERT INTO interval_programs (id, name, workSeconds, restSeconds, rounds, roundRestSeconds) VALUES (1, 'Tabata', 20, 10, 8, 60)")
        db.execSQL("INSERT INTO interval_program_exercises (id, programId, exerciseId, sortOrder) VALUES (1, 1, 4, 0)")
        db.execSQL("INSERT INTO interval_program_exercises (id, programId, exerciseId, sortOrder) VALUES (2, 1, 7, 1)")
        db.execSQL(
            "INSERT INTO interval_records (programName, date, time, workSeconds, restSeconds, rounds, roundRestSeconds, " +
                "completedRounds, completedExercisesInLastRound, exercisesJson) VALUES ('Tabata', '2025-01-07', '06:00', 20, 10, 8, 60, 8, 0, '[]')"
        )
        assertEquals(listOf(listOf<Any?>(null)), db.rows("SELECT comment FROM interval_records"))

        db.execSQL("DELETE FROM exercises WHERE id = 7")
        assertEquals(listOf(listOf<Any?>(1L)), db.rows("SELECT id FROM interval_program_exercises"))
        db.execSQL("DELETE FROM interval_programs WHERE id = 1")
        assertEquals(0L, db.rows("SELECT COUNT(*) FROM interval_program_exercises").single().single())
        db.close()
    }

    @Test
    fun migrate18To19ConvertsTodoExerciseIdToExerciseReference() {
        val db = migrate(18, 19)
        assertEquals(
            listOf(
                listOf<Any?>(1L, "EXERCISE", 1L, 2L),
                listOf<Any?>(3L, "EXERCISE", 5L, 1L),
                listOf<Any?>(7L, "EXERCISE", 2L, 0L),
            ),
            db.rows("SELECT id, type, referenceId, sortOrder FROM todo_tasks ORDER BY id"),
        )
        db.close()
    }

    @Test
    fun migrate18To19KeepsTodoRowsWhoseExerciseNoLongerExists() {
        // todo_tasks has no foreign key, so a stale reference is possible; the migration must keep it.
        val db = migrate(18, 19) { it.execSQL("INSERT INTO todo_tasks (id, exerciseId, sortOrder) VALUES (20, 999, 5)") }
        assertEquals(
            listOf(listOf<Any?>(20L, "EXERCISE", 999L, 5L)),
            db.rows("SELECT id, type, referenceId, sortOrder FROM todo_tasks WHERE id = 20"),
        )
        assertEquals(4L, db.rows("SELECT COUNT(*) FROM todo_tasks").single().single())
        db.close()
    }

    @Test
    fun migrate19To20DefaultsRepeatDaysAndLastCompletedDate() {
        val db = migrate(19, 20)
        assertEquals(
            List(4) { listOf<Any?>("", null) },
            db.rows("SELECT repeatDays, lastCompletedDate FROM todo_tasks ORDER BY id"),
        )
        db.close()
    }

    @Test
    fun migrate20To21OrdersGroupsByBinaryName() {
        val db = migrate(20, 21)
        // Names are unique, so there are no ties; SQLite's BINARY collation puts "abs" last.
        assertEquals(
            listOf(
                listOf<Any?>(1L, "Push", 2L),
                listOf<Any?>(2L, "Pull", 1L),
                listOf<Any?>(3L, "Legs", 0L),
                listOf<Any?>(4L, "abs", 3L),
            ),
            db.rows("SELECT id, name, displayOrder FROM exercise_groups ORDER BY id"),
        )
        db.close()
    }

    @Test
    fun migrate23To24KeepsSessionsAndLeavesIntervalSettingsEmpty() {
        val db = migrate(23, 24) {
            it.execSQL(
                "INSERT INTO workout_sessions (id, status, sourceType, startedAtEpochMillis, updatedAtEpochMillis, timePrecision, comment) " +
                    "VALUES (1, 'COMPLETED', 'AD_HOC', 1000, 2000, 'EXACT', 'kept')"
            )
            it.execSQL(
                "INSERT INTO session_exercises (id, workoutSessionId, orderIndex, exerciseId, exerciseNameSnapshot, exerciseKindSnapshot, lateralitySnapshot) " +
                    "VALUES (1, 1, 0, 2, 'Incline Push-up', 'DYNAMIC', 'BILATERAL')"
            )
            it.execSQL(
                "INSERT INTO set_entries (id, sessionExerciseId, orderIndex, setNumber, status, side, repetitions, timePrecision) " +
                    "VALUES (1, 1, 0, 1, 'COMPLETED', 'BILATERAL', 12, 'EXACT')"
            )
        }
        assertEquals(
            listOf(listOf<Any?>(1L, "COMPLETED", "AD_HOC", 1000L, 2000L, "EXACT", "kept", null, null, null, null)),
            db.rows(
                "SELECT id, status, sourceType, startedAtEpochMillis, updatedAtEpochMillis, timePrecision, comment, " +
                    "intervalWorkSeconds, intervalRestSeconds, intervalRounds, intervalRoundRestSeconds FROM workout_sessions WHERE id = 1"
            ),
        )
        assertEquals(listOf(listOf<Any?>(12L)), db.rows("SELECT repetitions FROM set_entries WHERE id = 1"))

        // The new columns accept values after the migration.
        db.execSQL("UPDATE workout_sessions SET intervalWorkSeconds = 20, intervalRestSeconds = 10, intervalRounds = 8, intervalRoundRestSeconds = 60")
        assertEquals(
            listOf(listOf<Any?>(20L, 10L, 8L, 60L)),
            db.rows("SELECT intervalWorkSeconds, intervalRestSeconds, intervalRounds, intervalRoundRestSeconds FROM workout_sessions WHERE id = 1"),
        )
        db.close()
    }

    @Test
    fun migrate24To25KeepsExercisesUnlinkedAndAddsChainPlacements() {
        val db = migrate(24, 25) {
            it.execSQL(
                "INSERT INTO exercises (id, name, type, sortOrder, displayOrder, laterality, isFavorite, distanceTrackingEnabled, weightTrackingEnabled, assistanceTrackingEnabled) " +
                    "VALUES (900, 'Kept push-up', 'Dynamic', 2, 0, 'Bilateral', 0, 0, 0, 0)"
            )
        }
        // Existing exercises are unchanged and have no catalogue link.
        assertEquals(
            listOf(listOf<Any?>("Kept push-up", 2L, null)),
            db.rows("SELECT name, sortOrder, catalogId FROM exercises WHERE id = 900"),
        )
        // A catalogue step links to at most one exercise.
        db.execSQL("UPDATE exercises SET catalogId = 'push.push_up' WHERE id = 900")
        db.execSQL(
            "INSERT INTO exercises (id, name, type, sortOrder, displayOrder, laterality, isFavorite, distanceTrackingEnabled, weightTrackingEnabled, assistanceTrackingEnabled) " +
                "VALUES (901, 'Other', 'Dynamic', 0, 0, 'Bilateral', 0, 0, 0, 0)"
        )
        val duplicate = runCatching { db.execSQL("UPDATE exercises SET catalogId = 'push.push_up' WHERE id = 901") }
        assertTrue("a second link to one step must be refused", duplicate.isFailure)
        // Placements live in the new table and go with their exercise.
        db.execSQL("PRAGMA foreign_keys = ON")
        db.execSQL("INSERT INTO chain_placements (exerciseId, chainId, afterStepId) VALUES (901, 'push', 'push.push_up')")
        assertEquals(listOf(listOf<Any?>(901L, "push", "push.push_up")), db.rows("SELECT exerciseId, chainId, afterStepId FROM chain_placements"))
        db.execSQL("DELETE FROM exercises WHERE id = 901")
        assertEquals(emptyList<List<Any?>>(), db.rows("SELECT exerciseId FROM chain_placements"))
        db.close()
    }

    @Test
    fun migrate25To26KeepsEverySetUnmarkedAndUnrated() {
        val db = migrate(25, 26) {
            it.execSQL(
                "INSERT INTO workout_sessions (id, status, sourceType, startedAtEpochMillis, updatedAtEpochMillis, timePrecision) " +
                    "VALUES (1, 'COMPLETED', 'AD_HOC', 1000, 2000, 'EXACT')"
            )
            it.execSQL(
                "INSERT INTO session_exercises (id, workoutSessionId, orderIndex, exerciseId, exerciseNameSnapshot, exerciseKindSnapshot, lateralitySnapshot) " +
                    "VALUES (1, 1, 0, 2, 'Incline Push-up', 'DYNAMIC', 'BILATERAL')"
            )
            it.execSQL(
                "INSERT INTO set_entries (id, sessionExerciseId, orderIndex, setNumber, status, side, repetitions, timePrecision, comment) " +
                    "VALUES (1, 1, 0, 1, 'COMPLETED', 'BILATERAL', 12, 'EXACT', 'kept'), " +
                    "(2, 1, 1, 2, 'SKIPPED', 'BILATERAL', NULL, 'MINUTE', NULL)"
            )
        }
        // Every set is kept as it was, and none is given a mark or a rating it never had.
        assertEquals(
            listOf(listOf<Any?>(1L, "COMPLETED", 12L, "kept", 0L, null), listOf<Any?>(2L, "SKIPPED", null, null, 0L, null)),
            db.rows("SELECT id, status, repetitions, comment, isWarmUp, effortLeft FROM set_entries WHERE id < 40 ORDER BY id"),
        )
        // The new columns accept the values the app writes.
        db.execSQL("UPDATE set_entries SET isWarmUp = 1, effortLeft = 2 WHERE id = 1")
        assertEquals(listOf(listOf<Any?>(1L, 2L)), db.rows("SELECT isWarmUp, effortLeft FROM set_entries WHERE id = 1"))
        db.close()
    }

    @Test
    fun migrate26To27KeepsExercisesWithNoMuscles() {
        val db = migrate(26, 27) {
            it.execSQL(
                "INSERT INTO exercises (id, name, type, sortOrder, displayOrder, laterality, isFavorite, distanceTrackingEnabled, weightTrackingEnabled, assistanceTrackingEnabled) " +
                    "VALUES (900, 'Biceps curl', 'Dynamic', 0, 0, 'Bilateral', 0, 0, 0, 0)"
            )
        }
        // The exercise is kept and no muscle is guessed for it.
        assertEquals(
            listOf(listOf<Any?>("Biceps curl", "", "")),
            db.rows("SELECT name, primaryMuscles, secondaryMuscles FROM exercises WHERE id = 900"),
        )
        // The new columns take the values the app writes.
        db.execSQL("UPDATE exercises SET primaryMuscles = 'biceps', secondaryMuscles = 'forearms,lower back' WHERE id = 900")
        assertEquals(
            listOf(listOf<Any?>("biceps", "forearms,lower back")),
            db.rows("SELECT primaryMuscles, secondaryMuscles FROM exercises WHERE id = 900"),
        )
        db.close()
    }

    @Test
    fun migrate27To28KeepsExercisesWithNoShareAndStartsAnEmptyBodyWeightList() {
        val db = migrate(27, 28) {
            it.execSQL(
                "INSERT INTO exercises (id, name, type, sortOrder, displayOrder, laterality, isFavorite, distanceTrackingEnabled, weightTrackingEnabled, assistanceTrackingEnabled) " +
                    "VALUES (900, 'Kept push-up', 'Dynamic', 0, 0, 'Bilateral', 0, 0, 0, 0)"
            )
        }
        // The exercise is kept and no share is guessed for it.
        assertEquals(listOf(listOf<Any?>("Kept push-up", null)), db.rows("SELECT name, bodyWeightPercent FROM exercises WHERE id = 900"))
        // The list starts empty and takes one entry per date.
        assertEquals(emptyList<List<Any?>>(), db.rows("SELECT * FROM body_weights"))
        db.execSQL("INSERT INTO body_weights (date, weightG) VALUES ('2026-11-11', 62850)")
        assertEquals(listOf(listOf<Any?>("2026-11-11", 62850L, null)), db.rows("SELECT date, weightG, importId FROM body_weights"))
        val duplicate = runCatching { db.execSQL("INSERT INTO body_weights (date, weightG) VALUES ('2026-11-11', 70000)") }
        assertTrue("a second entry for one date must be refused", duplicate.isFailure)
        db.execSQL("UPDATE exercises SET bodyWeightPercent = 65 WHERE id = 900")
        assertEquals(listOf(listOf<Any?>(65L)), db.rows("SELECT bodyWeightPercent FROM exercises WHERE id = 900"))
        db.close()
    }

    @Test
    fun migrate28To29KeepsEveryProgramOutsideTheRotation() {
        val db = migrate(28, 29) {
            it.execSQL("INSERT INTO programs (id, name) VALUES (900, 'Kept program')")
        }
        // The program is kept and is not put in a rotation.
        assertEquals(listOf(listOf<Any?>("Kept program", null)), db.rows("SELECT name, rotationOrder FROM programs WHERE id = 900"))
        db.execSQL("UPDATE programs SET rotationOrder = 0 WHERE id = 900")
        assertEquals(listOf(listOf<Any?>(0L)), db.rows("SELECT rotationOrder FROM programs WHERE id = 900"))
        db.close()
    }

    @Test
    fun migrate29To30TurnsEveryTodoIntoOneItemAndKeepsItsDays() {
        val db = migrate(29, 30) {
            it.execSQL("INSERT INTO todo_tasks (id, type, referenceId, sortOrder, repeatDays, lastCompletedDate) VALUES (900, 'PROGRAM', 7, 3, '1,3', '2026-11-02')")
            it.execSQL("INSERT INTO todo_tasks (id, type, referenceId, sortOrder, repeatDays) VALUES (901, 'EXERCISE', 8, 4, '')")
        }
        assertEquals(
            listOf(listOf<Any?>(900L, "PROGRAM", 7L, 3L, "1,3", "2026-11-02", null), listOf<Any?>(901L, "EXERCISE", 8L, 4L, "", null, null)),
            db.rows("SELECT id, type, referenceId, sortOrder, repeatDays, lastCompletedDate, name FROM todo_tasks WHERE id >= 900 ORDER BY id"),
        )
        assertEquals(
            listOf(listOf<Any?>(900L, "PROGRAM", 7L, 0L, null), listOf<Any?>(901L, "EXERCISE", 8L, 0L, null)),
            db.rows("SELECT todoTaskId, type, referenceId, sortOrder, lastCompletedDate FROM todo_items WHERE todoTaskId >= 900 ORDER BY todoTaskId"),
        )
        db.close()
    }

    @Test
    fun migrate30To31KeepsEveryTodoAsItWasWithNoCycle() {
        val db = migrate(30, 31) {
            it.execSQL("INSERT INTO todo_tasks (id, type, referenceId, sortOrder, repeatDays, lastCompletedDate, name) VALUES (900, 'PROGRAM', 7, 3, '1,3', '2026-11-02', 'Upper')")
        }
        assertEquals(
            listOf(listOf<Any?>(900L, "PROGRAM", 7L, 3L, "1,3", "2026-11-02", "Upper", null, null)),
            db.rows("SELECT id, type, referenceId, sortOrder, repeatDays, lastCompletedDate, name, cycleLength, cycleStart FROM todo_tasks WHERE id = 900"),
        )
        db.close()
    }
}
