package io.github.gonbei774.calisthenicsmemory.data.v2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutSummaryBuilderTest {

    private val start = 1_790_000_000_000L

    private fun session(type: WorkoutSourceType = WorkoutSourceType.AD_HOC, name: String? = null, minutes: Long? = 21, precision: TimePrecision = TimePrecision.EXACT) =
        WorkoutSessionEntity(
            id = 9, status = WorkoutSessionStatus.COMPLETED, sourceType = type, sourceNameSnapshot = name,
            startedAtEpochMillis = start, endedAtEpochMillis = minutes?.let { start + it * 60_000 },
            updatedAtEpochMillis = start, timePrecision = precision,
        )

    private fun exercise(id: Long, name: String, kind: ExerciseKind = ExerciseKind.DYNAMIC, laterality: Laterality = Laterality.BILATERAL) =
        SessionExerciseEntity(id = id * 10, workoutSessionId = 9, orderIndex = id.toInt(), exerciseId = id, exerciseNameSnapshot = name, exerciseKindSnapshot = kind, lateralitySnapshot = laterality)

    private var nextEntry = 100L
    private fun set(number: Int, reps: Int? = null, seconds: Int? = null, side: BodySide = BodySide.BILATERAL, status: SetEntryStatus = SetEntryStatus.COMPLETED, weight: Int? = null) =
        SetEntryEntity(
            id = nextEntry++, sessionExerciseId = 0, orderIndex = number, setNumber = number, status = status, side = side,
            repetitions = reps, durationMillis = seconds?.let { it * 1_000L }, addedWeightGrams = weight, timePrecision = TimePrecision.EXACT,
        )

    @Test
    fun `each set keeps its target, a hold's in seconds`() {
        val graph = WorkoutSessionGraph(
            session(),
            listOf(
                exercise(1, "Squat") to listOf(set(1, reps = 9).copy(targetRepetitions = 12)),
                exercise(2, "Plank", ExerciseKind.ISOMETRIC) to listOf(set(1, seconds = 20).copy(targetDurationMillis = 30_000)),
            ),
        )
        assertEquals(listOf(12, 30), WorkoutSummaryBuilder.build(graph, emptyList()).exercises.map { it.sets.single().target })
    }

    private fun history(exerciseId: Long, date: String, time: String, right: Int, left: Int? = null, setEntryIds: List<Long> = emptyList(), weight: Int? = null) =
        HistorySet(
            source = if (setEntryIds.isEmpty()) HistorySource.LEGACY else HistorySource.V2, legacyRecordId = null, setEntryIds = setEntryIds,
            exerciseId = exerciseId, date = date, time = time, setNumber = 1, valueRight = right, valueLeft = left, comment = "",
            distanceCm = null, weightG = weight, assistanceG = null,
        )

    @Test fun `totals split reps from hold time and count minutes`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(
                session(WorkoutSourceType.PROGRAM_TEMPLATE, "Upper body"),
                listOf(
                    exercise(1, "Push-up") to listOf(set(1, reps = 15), set(2, reps = 12), set(3, status = SetEntryStatus.SKIPPED)),
                    exercise(2, "L-sit", ExerciseKind.ISOMETRIC) to listOf(set(1, seconds = 20), set(2, seconds = 18)),
                ),
            ),
            history = emptyList(),
        )
        assertEquals("Upper body", summary.title)
        assertEquals(4, summary.completedSets)
        assertEquals(27, summary.totalRepetitions)
        assertEquals(38, summary.totalHoldSeconds)
        assertEquals(21, summary.durationMinutes)
        assertEquals(3, summary.exercises[0].plannedSets)
        assertEquals(2, summary.exercises[0].sets.size)
    }

    @Test fun `a run stopped early says so, and an interval ring counts the planned rounds`() {
        val skipped = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Push-up") to listOf(set(1, reps = 10), set(2, status = SetEntryStatus.SKIPPED)))),
            history = emptyList(),
        )
        assertTrue(skipped.stoppedEarly)
        val interval = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(
                session(WorkoutSourceType.INTERVAL_TEMPLATE, "Tabata"),
                listOf(exercise(1, "Burpee").copy(targetSets = 3) to listOf(set(1), set(2))),
            ),
            history = emptyList(),
        )
        assertEquals(3, interval.exercises[0].plannedSets)
        assertTrue(interval.stoppedEarly)
        val full = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Push-up") to listOf(set(1, reps = 10), set(2, reps = 9)))),
            history = emptyList(),
        )
        assertEquals(false, full.stoppedEarly)
    }

    @Test fun `one-sided sets pair their sides`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(
                session(),
                listOf(exercise(3, "Pistol squat", laterality = Laterality.UNILATERAL) to listOf(
                    set(1, reps = 6, side = BodySide.RIGHT), set(1, reps = 5, side = BodySide.LEFT),
                    set(2, reps = 5, side = BodySide.RIGHT), set(2, reps = 5, side = BodySide.LEFT),
                )),
            ),
            history = emptyList(),
        )
        assertNull(summary.title)
        assertEquals(listOf(SetResult(6, 5), SetResult(5, 5)), summary.exercises[0].sets)
        assertEquals(21, summary.totalRepetitions)
    }

    @Test fun `last time is the latest earlier workout, not this one`() {
        val sets = listOf(set(1, reps = 15), set(2, reps = 14))
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Push-up") to sets)),
            history = listOf(
                history(1, "2026-09-20", "07:00", 10), history(1, "2026-09-20", "07:00", 10),
                history(1, "2026-09-27", "07:30", 12), history(1, "2026-09-27", "07:30", 11),
                // This workout, already in the history.
                history(1, "2026-09-30", "08:00", 15, setEntryIds = listOf(sets[0].id)),
                history(1, "2026-09-30", "08:00", 14, setEntryIds = listOf(sets[1].id)),
            ),
        )
        assertEquals(23, summary.exercises[0].lastTimeTotal)
    }

    @Test fun `first time has no last time and no best`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Push-up") to listOf(set(1, reps = 15)))),
            history = emptyList(),
        )
        assertNull(summary.exercises[0].lastTimeTotal)
        assertTrue(summary.personalBests.isEmpty())
    }

    @Test fun `a higher set than ever before is a personal best`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Push-up") to listOf(set(1, reps = 16), set(2, reps = 12)))),
            history = listOf(history(1, "2026-09-27", "07:30", 15), history(1, "2026-09-26", "07:30", 14)),
        )
        assertEquals(listOf(PersonalBest("Push-up", ExerciseKind.DYNAMIC, 16, 15)), summary.personalBests)
    }

    @Test fun `equal to the best is not a new best`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Push-up") to listOf(set(1, reps = 15)))),
            history = listOf(history(1, "2026-09-27", "07:30", 15)),
        )
        assertTrue(summary.personalBests.isEmpty())
    }

    @Test fun `weighted sets never count as a best`() {
        val weightedNow = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Pull-up") to listOf(set(1, reps = 20, weight = 5_000)))),
            history = listOf(history(1, "2026-09-27", "07:30", 8)),
        )
        assertTrue(weightedNow.personalBests.isEmpty())
        val onlyWeightedBefore = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Pull-up") to listOf(set(1, reps = 9)))),
            history = listOf(history(1, "2026-09-27", "07:30", 8, weight = 10_000)),
        )
        assertTrue(onlyWeightedBefore.personalBests.isEmpty())
    }

    @Test fun `a weighted set no longer hides a best among the plain sets`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Pull-up") to listOf(set(1, reps = 20, weight = 5_000), set(2, reps = 16)))),
            history = listOf(history(1, "2026-09-27", "07:30", 15)),
        )
        assertEquals(listOf(PersonalBest("Pull-up", ExerciseKind.DYNAMIC, 16, 15)), summary.personalBests)
    }

    @Test fun `a typed 0 kg is no weight`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Pull-up") to listOf(set(1, reps = 16, weight = 0)))),
            history = listOf(history(1, "2026-09-27", "07:30", 15, weight = 0)),
        )
        assertEquals(listOf(PersonalBest("Pull-up", ExerciseKind.DYNAMIC, 16, 15)), summary.personalBests)
    }

    @Test fun `no duration without an exact start`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(precision = TimePrecision.MINUTE), emptyList()),
            history = emptyList(),
        )
        assertNull(summary.durationMinutes)
    }

    // Warm-ups

    @Test fun `a warm-up is shown with its set but left out of the totals, last time and bests`() {
        val warmUp = set(1, reps = 20).copy(isWarmUp = true)
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Push-up") to listOf(warmUp, set(2, reps = 12)))),
            history = listOf(
                history(1, "2026-01-01", "08:00", 30).copy(warmUp = true),
                history(1, "2026-01-01", "08:00", 10),
            ),
        )
        val result = summary.exercises.single()
        assertEquals(listOf(SetResult(20, null, warmUp = true), SetResult(12, null)), result.sets)
        assertEquals(1, summary.completedSets)
        assertEquals(12, summary.totalRepetitions)
        assertEquals(12, result.total)
        assertEquals(10, result.lastTimeTotal)
        // 12 beats the 10 of work before; neither 20 nor 30 counts, as both were warm-ups.
        assertEquals(listOf(PersonalBest("Push-up", ExerciseKind.DYNAMIC, 12, 10)), summary.personalBests)
    }

    @Test fun `a workout resumed the next day shows no duration`() {
        val hour = 60 * 60_000L
        fun duration(vararg completedAfter: Long) = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(
                session(minutes = 20 * 60),
                listOf(exercise(1, "Push-up") to completedAfter.mapIndexed { i, after -> set(i + 1, reps = 10).copy(completedAtEpochMillis = start + after) }),
            ),
            emptyList(),
        ).durationMinutes
        assertNull(duration(hour / 6, 20 * hour))
        // A very long workout with sets all along keeps its time.
        assertEquals(20 * 60, duration(*LongArray(20) { it * hour }))
    }

    @Test fun `one name done twice in a workout gives one personal best`() {
        val summary = WorkoutSummaryBuilder.build(
            WorkoutSessionGraph(session(), listOf(exercise(1, "Push-up") to listOf(set(1, reps = 12)), exercise(1, "Push-up").copy(id = 11) to listOf(set(1, reps = 14)))),
            history = listOf(history(1, "2025-01-01", "08:00", right = 10)),
        )
        assertEquals(listOf(14), summary.personalBests.map { it.value })
    }
}
