package io.github.gonbei774.calisthenicsmemory.data.v2

import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class CompatibilityHistoryTest {
    private val zone = ZoneId.of("America/New_York")
    private val start = ZonedDateTime.of(2025, 2, 1, 9, 5, 30, 0, zone).toInstant().toEpochMilli()

    private fun row(id: Long, exercise: Long = 1, set: Int = 1, side: BodySide = BodySide.BILATERAL, reps: Int? = null,
                    durationMillis: Long? = null, kind: ExerciseKind = ExerciseKind.DYNAMIC, completedAt: Long? = null,
                    warmUp: Boolean = false, effort: Int? = null, weight: Int? = 2_000, assistance: Int? = null) =
        V2HistoryRow(id, sessionExerciseId = exercise * 10, exerciseId = exercise, exerciseKindSnapshot = kind, setNumber = set,
            orderIndex = id.toInt(), side = side, repetitions = reps, durationMillis = durationMillis, distanceCm = null,
            addedWeightGrams = weight, assistanceGrams = assistance, completedAtEpochMillis = completedAt,
            sessionStartedAtEpochMillis = start, sessionComment = "v2 workout", isWarmUp = warmUp, effortLeft = effort)

    @Test fun `legacy records pass through unchanged`() {
        val legacy = TrainingRecord(7, 1, 12, 11, 2, "2024-12-31", "18:00", "old", 100, 200, 300)
        val merged = CompatibilityHistory.merge(listOf(legacy), emptyList(), zone).single()
        assertEquals(
            HistorySet(HistorySource.LEGACY, 7, emptyList(), 1, "2024-12-31", "18:00", 2, 12, 11, "old", 100, 200, 300,
                distanceLeftCm = 100, weightLeftG = 200, assistanceLeftG = 300),
            merged,
        )
    }

    @Test fun `v2 sides pair into one row and values use legacy units`() {
        val rows = listOf(
            row(1, set = 1, side = BodySide.RIGHT, reps = 8),
            row(2, set = 1, side = BodySide.LEFT, reps = 7),
            row(3, exercise = 2, kind = ExerciseKind.ISOMETRIC, durationMillis = 45_900),
        )
        val merged = CompatibilityHistory.merge(emptyList(), rows, zone)
        val lunge = merged.single { it.exerciseId == 1L }
        assertEquals(listOf(1L, 2L), lunge.setEntryIds)
        assertEquals(8, lunge.valueRight)
        assertEquals(7, lunge.valueLeft)
        assertEquals(2_000, lunge.weightG)
        val plank = merged.single { it.exerciseId == 2L }
        assertEquals(45, plank.valueRight)
        assertEquals(null, plank.valueLeft)
    }

    @Test fun `v2 sets take their session's start time in the given zone, like one saved legacy workout`() {
        val completed = ZonedDateTime.of(2025, 2, 1, 23, 59, 59, 0, zone).toInstant().toEpochMilli()
        val merged = CompatibilityHistory.merge(emptyList(), listOf(row(1, reps = 5), row(2, exercise = 2, reps = 5, completedAt = completed)), zone)
        assertEquals(listOf("2025-02-01" to "09:05", "2025-02-01" to "09:05"), merged.map { it.date to it.time })
        assertEquals(setOf(HistorySource.V2), merged.map { it.source }.toSet())
    }

    @Test fun `newest first, legacy before v2 at the same minute`() {
        val legacy = listOf(
            TrainingRecord(1, 1, 1, null, 1, "2025-02-01", "09:05", ""),
            TrainingRecord(2, 1, 1, null, 1, "2025-01-01", "09:05", ""),
        )
        val merged = CompatibilityHistory.merge(legacy, listOf(row(9, reps = 3)), zone)
        assertEquals(listOf(HistorySource.LEGACY, HistorySource.V2, HistorySource.LEGACY), merged.map { it.source })
    }

    @Test fun `legacy rows convert back to the exact record for edits`() {
        val legacy = TrainingRecord(7, 1, 12, 11, 2, "2024-12-31", "18:00", "old", 100, 200, 300)
        assertEquals(legacy, CompatibilityHistory.merge(listOf(legacy), emptyList(), zone).single().toLegacyRecord())
    }

    @Test fun `v2 rows have no legacy record to edit`() {
        assertEquals(null, CompatibilityHistory.merge(emptyList(), listOf(row(1, reps = 5)), zone).single().toLegacyRecord())
    }

    private fun programRow(id: Long, occurrence: Long, occurrenceOrder: Int, set: Int, round: Int?, reps: Int, exercise: Long = 1) =
        row(id, exercise = exercise, set = set, reps = reps).copy(
            sessionExerciseId = occurrence, sessionExerciseOrderIndex = occurrenceOrder, roundNumber = round, workoutSessionId = 5,
        )

    @Test fun `loop rounds that repeat a set number stay separate sets`() {
        val rows = listOf(
            programRow(1, occurrence = 10, occurrenceOrder = 0, set = 1, round = 1, reps = 10),
            programRow(2, occurrence = 10, occurrenceOrder = 0, set = 1, round = 2, reps = 9),
            programRow(3, occurrence = 10, occurrenceOrder = 0, set = 1, round = 3, reps = 8),
        )
        val merged = CompatibilityHistory.merge(emptyList(), rows, zone)
        assertEquals(listOf(1 to 10, 2 to 9, 3 to 8), merged.map { it.setNumber to it.valueRight })
        assertEquals(listOf(listOf(1L), listOf(2L), listOf(3L)), merged.map { it.setEntryIds })
    }

    @Test fun `an exercise repeated in one workout is numbered in execution order, like a legacy save`() {
        val rows = listOf(
            programRow(1, occurrence = 10, occurrenceOrder = 0, set = 1, round = null, reps = 10),
            programRow(2, occurrence = 10, occurrenceOrder = 0, set = 2, round = null, reps = 9),
            programRow(3, occurrence = 12, occurrenceOrder = 2, set = 1, round = null, reps = 5),
            programRow(4, occurrence = 11, occurrenceOrder = 1, set = 1, round = null, reps = 30, exercise = 2),
        )
        val merged = CompatibilityHistory.merge(emptyList(), rows, zone)
        assertEquals(listOf(1 to 10, 2 to 9, 3 to 5), merged.filter { it.exerciseId == 1L }.map { it.setNumber to it.valueRight })
        assertEquals(listOf(1 to 30), merged.filter { it.exerciseId == 2L }.map { it.setNumber to it.valueRight })
        assertEquals(listOf(10L, 10L, 12L), merged.filter { it.exerciseId == 1L }.map { it.sessionExerciseId })
    }

    @Test fun `a skipped set leaves no gap in the displayed numbers`() {
        // Set 2 was skipped, so only sets 1 and 3 have completed rows.
        val merged = CompatibilityHistory.merge(emptyList(), listOf(row(1, set = 1, reps = 5), row(3, set = 3, reps = 4)), zone)
        assertEquals(listOf(1 to 5, 2 to 4), merged.map { it.setNumber to it.valueRight })
    }

    // Warm-up marks and effort

    @Test fun `a v2 set carries its warm-up mark and rating, and legacy sets have neither`() {
        val legacy = TrainingRecord(7, 1, 12, null, 1, "2024-12-31", "18:00", "")
        val merged = CompatibilityHistory.merge(listOf(legacy), listOf(row(1, reps = 5, warmUp = true, effort = 3)), zone)
        val v2 = merged.single { it.source == HistorySource.V2 }
        assertEquals(true to 3, v2.warmUp to v2.effortLeft)
        val old = merged.single { it.source == HistorySource.LEGACY }
        assertEquals(false to null, old.warmUp to old.effortLeft)
    }

    @Test fun `a one-sided set is a warm-up only when both sides are, and takes the harder rating`() {
        val half = CompatibilityHistory.merge(emptyList(), listOf(
            row(1, side = BodySide.RIGHT, reps = 8, warmUp = true, effort = 3),
            row(2, side = BodySide.LEFT, reps = 7, warmUp = false, effort = 1),
        ), zone).single()
        assertEquals(false, half.warmUp)
        assertEquals(1, half.effortLeft)
        val both = CompatibilityHistory.merge(emptyList(), listOf(
            row(1, side = BodySide.RIGHT, reps = 8, warmUp = true),
            row(2, side = BodySide.LEFT, reps = 7, warmUp = true),
        ), zone).single()
        assertEquals(true to null, both.warmUp to both.effortLeft)
    }

    @Test fun `a stored rating outside the scale reads as the scale allows`() {
        assertEquals(Effort.MAX_EFFORT_LEFT, CompatibilityHistory.merge(emptyList(), listOf(row(1, reps = 5, effort = 9)), zone).single().effortLeft)
        assertEquals(null, CompatibilityHistory.merge(emptyList(), listOf(row(1, reps = 5, effort = -1)), zone).single().effortLeft)
    }

    @Test fun `the two sides of a one-sided set keep their own weight and assistance`() {
        val rows = listOf(
            row(1, side = BodySide.RIGHT, reps = 3, weight = null, assistance = 5_000),
            row(2, side = BodySide.LEFT, reps = 3, weight = null, assistance = 9_000),
        )
        val set = CompatibilityHistory.merge(emptyList(), rows, zone).single()
        assertEquals(5_000, set.assistanceG)
        assertEquals(9_000, set.leftAssistanceG)
        assertEquals(null, set.weightG)
        assertEquals(null, set.leftWeightG)
    }

    @Test fun `a legacy row and a two-sided set read the single value for the left side`() {
        val legacy = CompatibilityHistory.merge(listOf(TrainingRecord(1, 1, 5, 4, 1, "2024-12-31", "18:00", "", null, 7_000, null)), emptyList(), zone).single()
        assertEquals(7_000, legacy.leftWeightG)
        val bilateral = CompatibilityHistory.merge(emptyList(), listOf(row(1, reps = 5, weight = 3_000)), zone).single()
        assertEquals(3_000, bilateral.leftWeightG)
        assertEquals(null, bilateral.weightLeftG)
    }

    @Test fun `a set loaded on one side only is not plain, on either side`() {
        val onlyLeft = CompatibilityHistory.merge(emptyList(), listOf(
            row(1, side = BodySide.RIGHT, reps = 5, weight = null),
            row(2, side = BodySide.LEFT, reps = 5, weight = 4_000),
        ), zone).single()
        assertEquals(false, onlyLeft.isPlain)
        val plain = CompatibilityHistory.merge(emptyList(), listOf(
            row(1, side = BodySide.RIGHT, reps = 5, weight = null),
            row(2, side = BodySide.LEFT, reps = 5, weight = null),
        ), zone).single()
        assertEquals(true, plain.isPlain)
    }

    @Test fun `sets of a deleted exercise stay, together by name and apart from the library`() {
        fun gone(id: Long, name: String, kind: ExerciseKind = ExerciseKind.DYNAMIC) =
            row(id, set = id.toInt(), reps = 5, kind = kind).copy(sessionExerciseId = id, exerciseId = null, exerciseNameSnapshot = name)
        val merged = CompatibilityHistory.merge(emptyList(), listOf(gone(1, "Dip"), gone(2, "Dip"), gone(3, "Row")), zone)
        val dip = DeletedExercise("Dip", ExerciseKind.DYNAMIC, Laterality.BILATERAL).toExercise()
        assertEquals(2, merged.count { it.exerciseId == dip.id })
        assertEquals(2, merged.map { it.exerciseId }.toSet().size)
        assertEquals(true, merged.all { it.exerciseId < 0 })
        assertEquals("Dip", dip.name)
    }
}
