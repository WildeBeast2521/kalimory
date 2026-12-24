package io.github.gonbei774.calisthenicsmemory.util

import io.github.gonbei774.calisthenicsmemory.data.v2.leftAssistanceG
import io.github.gonbei774.calisthenicsmemory.data.v2.leftDistanceCm
import io.github.gonbei774.calisthenicsmemory.data.v2.leftWeightG
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet

/**
 * The sets a program run will contain, in the order they are done: standalone exercises and
 * loops by their sort order, each loop repeated for its rounds. The set counts and targets are the
 * program's own; the last session gives the "previous" values and the loads. Applying its sets is the
 * start screen's Previous button.
 *
 * The program start screen runs exactly these sets, and the Train and To Do lists estimate the
 * time from them, so every screen shows the same estimate for the same run.
 */
object ProgramSetPlanner {

    private sealed class ExecutionItem {
        data class StandaloneExercise(
            val exerciseIndex: Int,
            val pe: ProgramExercise,
            val exercise: Exercise,
            val sortOrder: Int
        ) : ExecutionItem()

        data class Loop(
            val loop: ProgramLoop,
            val exercises: List<Triple<Int, ProgramExercise, Exercise>>
        ) : ExecutionItem()
    }

    /**
     * @param exercisePairs the program's exercises with their definitions, in program order; the
     *   index into this list is each set's `exerciseIndex`.
     * @param previousRecords each exercise's last session, by exercise id (missing means none).
     */
    fun plan(
        exercisePairs: List<Pair<ProgramExercise, Exercise>>,
        programLoops: List<ProgramLoop>,
        previousRecords: Map<Long, List<HistorySet>>,
    ): List<ProgramWorkoutSet> {
        // Order single exercises and loops by sortOrder.
        val executionItems = mutableListOf<ExecutionItem>()

        // Add the single exercises.
        exercisePairs.forEachIndexed { index, (pe, exercise) ->
            if (pe.loopId == null) {
                executionItems.add(ExecutionItem.StandaloneExercise(index, pe, exercise, pe.sortOrder))
            }
        }

        // Add the loops (with their exercises).
        programLoops.forEach { loop ->
            val loopExercises = exercisePairs
                .mapIndexedNotNull { index, (pe, exercise) ->
                    if (pe.loopId == loop.id) Triple(index, pe, exercise) else null
                }
                .sortedBy { it.second.sortOrder }
            if (loopExercises.isNotEmpty()) {
                executionItems.add(ExecutionItem.Loop(loop, loopExercises))
            }
        }

        // Sort by sortOrder (pe.sortOrder for single ones, loop.sortOrder for loops).
        val sortedItems = executionItems.sortedBy { item ->
            when (item) {
                is ExecutionItem.StandaloneExercise -> item.sortOrder
                is ExecutionItem.Loop -> item.loop.sortOrder
            }
        }

        // Build the sets in the order done (with previous values).
        val allSets = mutableListOf<ProgramWorkoutSet>()

        // Helper: add an exercise's sets.
        fun addExerciseSets(
            exerciseIndex: Int,
            pe: ProgramExercise,
            exercise: Exercise,
            loopId: Long? = null,
            roundNumber: Int = 1,
            totalRounds: Int = 1,
            loopRestAfterSeconds: Int = 0,
            isLastExerciseInRound: Boolean = false
        ) {
            val latestRecords = previousRecords[exercise.id] ?: emptyList()
            for (setNum in 1..pe.sets) {
                // Loop exercises use the same previous value (last time's round 1) in every round,
                // because the confirm screen shows round 1 only and no unseen value should run.
                val matchingRecord = latestRecords.find { it.setNumber == setNum }
                val isLastSetOfExercise = setNum == pe.sets

                // The rest between rounds goes after the last set of the loop's last exercise, except in the last round.
                val actualLoopRestAfter = if (isLastExerciseInRound && isLastSetOfExercise) loopRestAfterSeconds else 0

                if (exercise.laterality == "Unilateral") {
                    val prevRight = matchingRecord?.valueRight
                    val prevLeft = matchingRecord?.valueLeft ?: matchingRecord?.valueRight
                    allSets.add(
                        ProgramWorkoutSet(
                            exerciseIndex = exerciseIndex,
                            setNumber = setNum,
                            side = "Right",
                            targetValue = pe.targetValue,
                            intervalSeconds = pe.intervalSeconds,
                            previousValue = prevRight,
                            loopId = loopId,
                            roundNumber = roundNumber,
                            totalRounds = totalRounds,
                            loopRestAfterSeconds = 0,  // 0, because Left follows Right.
                            weightG = matchingRecord?.weightG,
                            distanceCm = matchingRecord?.distanceCm,
                            assistanceG = matchingRecord?.assistanceG,
                            previousWeightG = matchingRecord?.weightG,
                            previousDistanceCm = matchingRecord?.distanceCm,
                            previousAssistanceG = matchingRecord?.assistanceG
                        )
                    )
                    allSets.add(
                        ProgramWorkoutSet(
                            exerciseIndex = exerciseIndex,
                            setNumber = setNum,
                            side = "Left",
                            targetValue = pe.targetValue,
                            intervalSeconds = pe.intervalSeconds,
                            previousValue = prevLeft,
                            loopId = loopId,
                            roundNumber = roundNumber,
                            totalRounds = totalRounds,
                            loopRestAfterSeconds = actualLoopRestAfter,
                            weightG = matchingRecord?.leftWeightG,
                            distanceCm = matchingRecord?.leftDistanceCm,
                            assistanceG = matchingRecord?.leftAssistanceG,
                            previousWeightG = matchingRecord?.leftWeightG,
                            previousDistanceCm = matchingRecord?.leftDistanceCm,
                            previousAssistanceG = matchingRecord?.leftAssistanceG
                        )
                    )
                } else {
                    val prevValue = matchingRecord?.valueRight

                    allSets.add(
                        ProgramWorkoutSet(
                            exerciseIndex = exerciseIndex,
                            setNumber = setNum,
                            side = null,
                            targetValue = pe.targetValue,
                            intervalSeconds = pe.intervalSeconds,
                            previousValue = prevValue,
                            loopId = loopId,
                            roundNumber = roundNumber,
                            totalRounds = totalRounds,
                            loopRestAfterSeconds = actualLoopRestAfter,
                            weightG = matchingRecord?.weightG,
                            distanceCm = matchingRecord?.distanceCm,
                            assistanceG = matchingRecord?.assistanceG,
                            previousWeightG = matchingRecord?.weightG,
                            previousDistanceCm = matchingRecord?.distanceCm,
                            previousAssistanceG = matchingRecord?.assistanceG
                        )
                    )
                }
            }
        }

        // Process the items in order.
        sortedItems.forEach { item ->
            when (item) {
                is ExecutionItem.StandaloneExercise -> {
                    addExerciseSets(item.exerciseIndex, item.pe, item.exercise)
                }
                is ExecutionItem.Loop -> {
                    val loop = item.loop
                    val loopExercises = item.exercises

                    // Process each round.
                    for (round in 1..loop.rounds) {
                        // Rest after the last round too (time to get ready for what follows).
                        val loopRestAfter = loop.restBetweenRounds

                        loopExercises.forEachIndexed { loopExIdx, (exerciseIndex, pe, exercise) ->
                            val isLastExerciseInRound = loopExIdx == loopExercises.size - 1
                            addExerciseSets(
                                exerciseIndex = exerciseIndex,
                                pe = pe,
                                exercise = exercise,
                                loopId = loop.id,
                                roundNumber = round,
                                totalRounds = loop.rounds,
                                loopRestAfterSeconds = loopRestAfter,
                                isLastExerciseInRound = isLastExerciseInRound
                            )
                        }
                    }
                }
            }
        }

        return allSets
    }
}

/**
 * These sets with exercise [exerciseIndex] given [count] sets in each of its rounds; null when nothing
 * would change. A set that stays keeps its values, each side its own; a new set starts from the last
 * one of that side. A set taken away and added again shows [last] time's values for it again, and
 * with [fromLast], which is the start screen on Previous, it runs them too.
 */
fun List<ProgramWorkoutSet>.withSetCount(
    exerciseIndex: Int,
    count: Int,
    programExercise: ProgramExercise,
    unilateral: Boolean,
    last: List<HistorySet> = emptyList(),
    fromLast: Boolean = false,
): List<ProgramWorkoutSet>? {
    val own = filter { it.exerciseIndex == exerciseIndex }
    val firstRound = own.filter { it.roundNumber == 1 }
    val current = if (unilateral) firstRound.count { it.side == "Right" } else firstRound.size
    if (count == current || count < 1) return null
    val sides = if (unilateral) listOf("Right", "Left") else listOf(null)
    val template = firstRound.lastOrNull()
    return map { it.exerciseIndex to it.roundNumber }.distinct().flatMap { (index, round) ->
        val inRound = filter { it.exerciseIndex == index && it.roundNumber == round }
        if (index != exerciseIndex) return@flatMap inRound
        val restAfterRound = inRound.lastOrNull()?.loopRestAfterSeconds ?: 0
        (1..count).flatMap { number ->
            sides.map { side ->
                val existing = inRound.find { it.setNumber == number && it.side == side }
                // A new set takes the load of the last set on its own side.
                val from = existing ?: firstRound.lastOrNull { it.side == side }
                val record = last.find { it.setNumber == number }
                val left = side == "Left"
                val lastValue = record?.let { if (left) it.valueLeft ?: it.valueRight else it.valueRight }
                val lastWeight = record?.let { if (left) it.leftWeightG else it.weightG }
                val lastDistance = record?.let { if (left) it.leftDistanceCm else it.distanceCm }
                val lastAssistance = record?.let { if (left) it.leftAssistanceG else it.assistanceG }
                val refill = fromLast && existing == null && record != null
                ProgramWorkoutSet(
                    exerciseIndex = index,
                    setNumber = number,
                    side = side,
                    targetValue = existing?.targetValue ?: lastValue.takeIf { refill } ?: template?.targetValue ?: programExercise.targetValue,
                    intervalSeconds = template?.intervalSeconds ?: programExercise.intervalSeconds,
                    previousValue = existing?.previousValue ?: lastValue,
                    loopId = own.firstOrNull()?.loopId,
                    roundNumber = round,
                    totalRounds = own.firstOrNull()?.totalRounds ?: 1,
                    loopRestAfterSeconds = if (number == count && side == sides.last()) restAfterRound else 0,
                    weightG = if (refill) lastWeight else from?.weightG,
                    distanceCm = if (refill) lastDistance else from?.distanceCm,
                    assistanceG = if (refill) lastAssistance else from?.assistanceG,
                    previousWeightG = existing?.previousWeightG ?: lastWeight,
                    previousDistanceCm = existing?.previousDistanceCm ?: lastDistance,
                    previousAssistanceG = existing?.previousAssistanceG ?: lastAssistance,
                )
            }
        }
    }
}

/**
 * This run with the exercise at [exerciseIndex] replaced by its next step [to], aiming at [target]. The place, loop, sets
 * and rest are the program's, the loads those of [last], its last session. Every other exercise keeps its sets as they are.
 */
fun ProgramExecutionSession.withNextStep(exerciseIndex: Int, to: Exercise, target: Int, last: List<HistorySet>): ProgramExecutionSession {
    val swapped = exercises.mapIndexed { index, pair -> if (index == exerciseIndex) pair.first.copy(exerciseId = to.id, targetValue = target) to to else pair }
    val plan = ProgramSetPlanner.plan(swapped, loops, mapOf(to.id to last))
    val blocks = sets.map { it.exerciseIndex to it.roundNumber }.distinct()
    return copy(
        exercises = swapped,
        sets = blocks.flatMap { (index, round) ->
            (if (index == exerciseIndex) plan else sets).filter { it.exerciseIndex == index && it.roundNumber == round }
        }.toMutableList(),
    )
}

/**
 * Whether saved sets can resume this plan: the same exercises in the same loops and rounds. Set counts
 * may differ, because Previous and the set stepper change them before a run starts.
 */
fun List<ProgramWorkoutSet>.fitsPlan(plan: List<ProgramWorkoutSet>): Boolean {
    fun blocks(sets: List<ProgramWorkoutSet>) = sets.map { Triple(it.exerciseIndex, it.loopId, it.roundNumber) }.toSet()
    return isNotEmpty() && blocks(this) == blocks(plan)
}

/**
 * The exercises these saved sets go on with: those the run was started with ([startedWith], by `exerciseIndex`), even
 * where the program now has another in that place, so a finished set is never recorded under an exercise that was not
 * done. Null when one of them is no longer in the [library]. A run saved without the list takes the program's, [now].
 */
fun List<ProgramWorkoutSet>.exercisesToResume(
    startedWith: List<Long>?,
    now: List<Pair<ProgramExercise, Exercise>>,
    library: List<Exercise>,
): List<Pair<ProgramExercise, Exercise>>? {
    if (startedWith == null) return now
    if (startedWith.size != now.size) return null
    return now.mapIndexed { index, step ->
        val id = startedWith[index]
        if (step.second.id == id) return@mapIndexed step
        val exercise = library.find { it.id == id } ?: return null
        // The program's sets and target are the replacement's now: the run's own are in its sets.
        val own = filter { it.exerciseIndex == index }
        step.first.copy(exerciseId = id, sets = own.maxOfOrNull { it.setNumber } ?: 0, targetValue = own.firstOrNull()?.targetValue ?: 0) to exercise
    }
}
