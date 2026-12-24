package io.github.gonbei774.calisthenicsmemory.util

import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.data.isOtherSide
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import kotlin.math.roundToInt

/**
 * Estimates how long a program takes:
 *
 * the sum of
 *   - the work time of each set
 *       hold sets: targetValue seconds
 *       Dynamic: targetValue × (exercise.repDuration ?: DEFAULT_DYNAMIC_REP_SECONDS)
 *       An entry with no target (targetValue 0) adds no work time, only its countdowns and rests.
 *   - the countdown before each set (when enabled)
 *   - intervalSeconds and loopRestAfterSeconds after each set
 *   - minus the rest after the very last set, which does not happen
 */
object ProgramTimeEstimator {
    private const val DEFAULT_DYNAMIC_REP_SECONDS = 3

    fun estimateSeconds(
        session: ProgramExecutionSession,
        startCountdownSeconds: Int
    ): Int = estimateSeconds(session.sets, session.exercises, startCountdownSeconds)

    /**
     * The estimate for a program's own sets and targets, as the program editor shows them. It is
     * the start screen's estimate for the same sets: both go through [ProgramSetPlanner].
     */
    fun estimateSeconds(
        programExercises: List<ProgramExercise>,
        loops: List<ProgramLoop>,
        exerciseMap: Map<Long, Exercise>,
        startCountdownSeconds: Int
    ): Int {
        val pairs = programExercises.mapNotNull { pe -> exerciseMap[pe.exerciseId]?.let { pe to it } }
        return estimateSeconds(ProgramSetPlanner.plan(pairs, loops, emptyMap()), pairs, startCountdownSeconds)
    }

    /**
     * Work, the rest after every set but the last (none between the two sides of a one-sided set), and the
     * start countdown before the first set and at each switch of sides.
     */
    fun estimateSeconds(
        sets: List<ProgramWorkoutSet>,
        exercises: List<Pair<ProgramExercise, Exercise>>,
        startCountdownSeconds: Int,
    ): Int = computeFromFlatSets(sets) { set -> exercises.getOrNull(set.exerciseIndex)?.second } +
        startCountdownSeconds * countdownCount(sets)

    /**
     * The start countdown a program run adds before each set, as the user set it. Every screen
     * estimates with it, so one program shows the same time everywhere.
     */
    fun startCountdownSeconds(preferences: WorkoutPreferences): Int =
        preferences.effectiveStartCountdown()

    fun formatMinutes(seconds: Int): Int =
        (seconds / 60.0).roundToInt().coerceAtLeast(1)

    fun estimateExerciseSeconds(exercise: Exercise): Int? {
        val sets = exercise.targetSets ?: return null
        val targetValue = exercise.targetValue ?: return null
        val rest = exercise.restInterval ?: 0
        val sides = if (exercise.laterality == "Unilateral") 2 else 1
        val work = workSecondsFor(exercise, targetValue)
        val totalUnits = sets * sides
        // One rest between sets; the two sides of a set have none between them.
        return totalUnits * work + (sets - 1).coerceAtLeast(0) * rest
    }

    fun estimateIntervalSeconds(interval: IntervalProgram, exerciseCount: Int): Int {
        if (exerciseCount <= 0 || interval.rounds <= 0) return 0
        val perRoundWork = exerciseCount * interval.workSeconds
        val perRoundRest = (exerciseCount - 1).coerceAtLeast(0) * interval.restSeconds
        val rounds = interval.rounds
        return rounds * (perRoundWork + perRoundRest) +
            (rounds - 1).coerceAtLeast(0) * interval.roundRestSeconds
    }

    // Once before the first set, and once for each switch of sides.
    private fun countdownCount(sets: List<ProgramWorkoutSet>): Int =
        if (sets.isEmpty()) 0 else 1 + sets.zipWithNext().count { (a, b) -> isOtherSide(a, b) }

    private fun computeFromFlatSets(
        sets: List<ProgramWorkoutSet>,
        exerciseLookup: (ProgramWorkoutSet) -> Exercise?
    ): Int {
        if (sets.isEmpty()) return 0
        var total = 0
        val lastIndex = sets.lastIndex
        sets.forEachIndexed { index, set ->
            val exercise = exerciseLookup(set) ?: return@forEachIndexed
            total += workSecondsFor(exercise, set.targetValue)
            if (index != lastIndex && !isOtherSide(set, sets[index + 1])) {
                total += set.intervalSeconds + set.loopRestAfterSeconds
            }
        }
        return total
    }

    private fun workSecondsFor(exercise: Exercise, targetValue: Int): Int =
        when (exercise.type) {
            "Isometric" -> targetValue
            else -> targetValue * (exercise.repDuration ?: DEFAULT_DYNAMIC_REP_SECONDS)
        }
}