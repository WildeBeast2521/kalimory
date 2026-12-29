package io.github.gonbei774.calisthenicsmemory.util

import kotlinx.coroutines.Deferred
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ExerciseGroup
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.v2.BodySide
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.Laterality
import io.github.gonbei774.calisthenicsmemory.data.v2.ProgramRun
import io.github.gonbei774.calisthenicsmemory.data.v2.ProgramRunExercise
import io.github.gonbei774.calisthenicsmemory.data.v2.ProgramRunSet
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

/**
 * The run is saved as one v2 session (see [toProgramRun]).
 */
fun saveProgramResults(
    viewModel: TrainingViewModel,
    session: ProgramExecutionSession,
    completeTodo: Boolean,
    onSaved: () -> Unit,
): Deferred<Boolean> = viewModel.recordProgramWorkout(session.toProgramRun(viewModel.groups.value, System.currentTimeMillis()), completeTodo, onSaved)

/**
 * This run as one v2 session. Every exercise occurrence keeps its own sets in execution
 * order, loop rounds included; sets that were completed or skipped are recorded, and those
 * without a value become skipped sets, which the legacy save dropped.
 */
fun ProgramExecutionSession.toProgramRun(groups: List<ExerciseGroup>, savedAtWallMillis: Long): ProgramRun =
    ProgramRun(
        programId = program.id,
        programName = program.name,
        exercises = exercises.mapIndexed { exerciseIndex, (programExercise, exercise) ->
            ProgramRunExercise(
                // 0 is a resumed exercise the program no longer has.
                programExerciseId = programExercise.id.takeIf { it != 0L },
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                kind = if (exercise.type == "Isometric") ExerciseKind.ISOMETRIC else ExerciseKind.DYNAMIC,
                laterality = if (exercise.laterality == "Unilateral") Laterality.UNILATERAL else Laterality.BILATERAL,
                groupId = exercise.group?.let { name -> groups.find { it.name == name }?.id },
                groupName = exercise.group,
                targetSets = programExercise.sets,
                targetValue = programExercise.targetValue,
                sets = sets.filter { it.exerciseIndex == exerciseIndex && (it.isCompleted || it.isSkipped || it.actualValue > 0) }.map { set ->
                    ProgramRunSet(
                        setNumber = set.setNumber,
                        roundNumber = set.roundNumber.takeIf { set.loopId != null },
                        side = when (set.side) {
                            "Right" -> BodySide.RIGHT
                            "Left" -> BodySide.LEFT
                            else -> BodySide.BILATERAL
                        },
                        value = set.actualValue.coerceAtLeast(0),
                        targetValue = set.targetValue,
                        distanceCm = set.distanceCm,
                        weightG = set.weightG,
                        assistanceG = set.assistanceG,
                        completedAtWallMillis = set.completedAtWallMillis,
                        warmUp = set.isWarmUp,
                        effortLeft = set.effortLeft,
                    )
                },
            )
        },
        comment = comment,
        startedAtWallMillis = startedAtWallMillis,
        savedAtWallMillis = savedAtWallMillis,
    )

/**
 * Builds the set list.
 * Use the program's values.
 * @param originalSets the current list (keeps previousValue and the loops)
 */
fun buildProgramValueSets(
    exercises: List<Pair<ProgramExercise, Exercise>>,
    originalSets: List<ProgramWorkoutSet> = emptyList()
): MutableList<ProgramWorkoutSet> {
    val sets = mutableListOf<ProgramWorkoutSet>()
    // Take the (exercise, round) block order from originalSets:
    // expanding all rounds per exercise would turn a loop into exercise-first order (A x3, B x3...),
    // so the order of the existing sets (rounds first) is kept.
    val blockOrder = originalSets.map { it.exerciseIndex to it.roundNumber }.distinct()
    blockOrder.forEach { (index, round) ->
        val (pe, exercise) = exercises[index]
        val exerciseSets = originalSets.filter { it.exerciseIndex == index }
        val firstSet = exerciseSets.firstOrNull()
        val loopId = firstSet?.loopId
        val totalRounds = firstSet?.totalRounds ?: 1

        val existingRoundSets = exerciseSets.filter { it.roundNumber == round }
        val loopRestAfter = existingRoundSets.lastOrNull()?.loopRestAfterSeconds ?: 0

        for (setNum in 1..pe.sets) {
            val isLastSetOfRound = setNum == pe.sets
            if (exercise.laterality == "Unilateral") {
                val priorRight = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == "Right" && it.roundNumber == round }
                val priorLeft = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == "Left" && it.roundNumber == round }
                val priorTracking = priorRight ?: priorLeft  // Tracked values are shared by R and L.
                sets.add(ProgramWorkoutSet(
                    exerciseIndex = index,
                    setNumber = setNum,
                    side = "Right",
                    targetValue = pe.targetValue,
                    intervalSeconds = pe.intervalSeconds,
                    previousValue = priorRight?.previousValue,
                    loopId = loopId,
                    roundNumber = round,
                    totalRounds = totalRounds,
                    loopRestAfterSeconds = 0,  // Left follows Right.
                    weightG = priorTracking?.weightG,
                    distanceCm = priorTracking?.distanceCm,
                    assistanceG = priorTracking?.assistanceG,
                    previousWeightG = priorTracking?.previousWeightG,
                    previousDistanceCm = priorTracking?.previousDistanceCm,
                    previousAssistanceG = priorTracking?.previousAssistanceG
                ))
                sets.add(ProgramWorkoutSet(
                    exerciseIndex = index,
                    setNumber = setNum,
                    side = "Left",
                    targetValue = pe.targetValue,
                    intervalSeconds = pe.intervalSeconds,
                    previousValue = priorLeft?.previousValue,
                    loopId = loopId,
                    roundNumber = round,
                    totalRounds = totalRounds,
                    loopRestAfterSeconds = if (isLastSetOfRound) loopRestAfter else 0,
                    weightG = (priorLeft ?: priorTracking)?.weightG,
                    distanceCm = (priorLeft ?: priorTracking)?.distanceCm,
                    assistanceG = (priorLeft ?: priorTracking)?.assistanceG,
                    previousWeightG = (priorLeft ?: priorTracking)?.previousWeightG,
                    previousDistanceCm = (priorLeft ?: priorTracking)?.previousDistanceCm,
                    previousAssistanceG = (priorLeft ?: priorTracking)?.previousAssistanceG
                ))
            } else {
                val priorSet = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == null && it.roundNumber == round }
                sets.add(ProgramWorkoutSet(
                    exerciseIndex = index,
                    setNumber = setNum,
                    side = null,
                    targetValue = pe.targetValue,
                    intervalSeconds = pe.intervalSeconds,
                    previousValue = priorSet?.previousValue,
                    loopId = loopId,
                    roundNumber = round,
                    totalRounds = totalRounds,
                    loopRestAfterSeconds = if (isLastSetOfRound) loopRestAfter else 0,
                    weightG = priorSet?.weightG,
                    distanceCm = priorSet?.distanceCm,
                    assistanceG = priorSet?.assistanceG,
                    previousWeightG = priorSet?.previousWeightG,
                    previousDistanceCm = priorSet?.previousDistanceCm,
                    previousAssistanceG = priorSet?.previousAssistanceG
                ))
            }
            }
        }
    return sets
}

/**
 * Builds the set list.
 * Use the exercise's targets, else the program's.
 * @param originalSets the current list (keeps previousValue and the loops)
 */
fun buildChallengeValueSets(
    exercises: List<Pair<ProgramExercise, Exercise>>,
    originalSets: List<ProgramWorkoutSet> = emptyList()
): MutableList<ProgramWorkoutSet> {
    val sets = mutableListOf<ProgramWorkoutSet>()
    // Take the (exercise, round) block order from originalSets:
    // expanding all rounds per exercise would turn a loop into exercise-first order (A x3, B x3...),
    // so the order of the existing sets (rounds first) is kept.
    val blockOrder = originalSets.map { it.exerciseIndex to it.roundNumber }.distinct()
    blockOrder.forEach { (index, round) ->
        val (pe, exercise) = exercises[index]
        val setCount = exercise.targetSets ?: pe.sets
        val targetValue = exercise.targetValue ?: pe.targetValue
        val interval = exercise.restInterval ?: pe.intervalSeconds

        val exerciseSets = originalSets.filter { it.exerciseIndex == index }
        val firstSet = exerciseSets.firstOrNull()
        val loopId = firstSet?.loopId
        val totalRounds = firstSet?.totalRounds ?: 1

        val existingRoundSets = exerciseSets.filter { it.roundNumber == round }
        val loopRestAfter = existingRoundSets.lastOrNull()?.loopRestAfterSeconds ?: 0

        for (setNum in 1..setCount) {
            val isLastSetOfRound = setNum == setCount
            if (exercise.laterality == "Unilateral") {
                val priorRight = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == "Right" && it.roundNumber == round }
                val priorLeft = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == "Left" && it.roundNumber == round }
                val priorTracking = priorRight ?: priorLeft  // Tracked values are shared by R and L.
                sets.add(ProgramWorkoutSet(
                    exerciseIndex = index,
                    setNumber = setNum,
                    side = "Right",
                    targetValue = targetValue,
                    intervalSeconds = interval,
                    previousValue = priorRight?.previousValue,
                    loopId = loopId,
                    roundNumber = round,
                    totalRounds = totalRounds,
                    loopRestAfterSeconds = 0,  // Left follows Right.
                    weightG = priorTracking?.weightG,
                    distanceCm = priorTracking?.distanceCm,
                    assistanceG = priorTracking?.assistanceG,
                    previousWeightG = priorTracking?.previousWeightG,
                    previousDistanceCm = priorTracking?.previousDistanceCm,
                    previousAssistanceG = priorTracking?.previousAssistanceG
                ))
                sets.add(ProgramWorkoutSet(
                    exerciseIndex = index,
                    setNumber = setNum,
                    side = "Left",
                    targetValue = targetValue,
                    intervalSeconds = interval,
                    previousValue = priorLeft?.previousValue,
                    loopId = loopId,
                    roundNumber = round,
                    totalRounds = totalRounds,
                    loopRestAfterSeconds = if (isLastSetOfRound) loopRestAfter else 0,
                    weightG = (priorLeft ?: priorTracking)?.weightG,
                    distanceCm = (priorLeft ?: priorTracking)?.distanceCm,
                    assistanceG = (priorLeft ?: priorTracking)?.assistanceG,
                    previousWeightG = (priorLeft ?: priorTracking)?.previousWeightG,
                    previousDistanceCm = (priorLeft ?: priorTracking)?.previousDistanceCm,
                    previousAssistanceG = (priorLeft ?: priorTracking)?.previousAssistanceG
                ))
            } else {
                val priorSet = originalSets.find { it.exerciseIndex == index && it.setNumber == setNum && it.side == null && it.roundNumber == round }
                sets.add(ProgramWorkoutSet(
                    exerciseIndex = index,
                    setNumber = setNum,
                    side = null,
                    targetValue = targetValue,
                    intervalSeconds = interval,
                    previousValue = priorSet?.previousValue,
                    loopId = loopId,
                    roundNumber = round,
                    totalRounds = totalRounds,
                    loopRestAfterSeconds = if (isLastSetOfRound) loopRestAfter else 0,
                    weightG = priorSet?.weightG,
                    distanceCm = priorSet?.distanceCm,
                    assistanceG = priorSet?.assistanceG,
                    previousWeightG = priorSet?.previousWeightG,
                    previousDistanceCm = priorSet?.previousDistanceCm,
                    previousAssistanceG = priorSet?.previousAssistanceG
                ))
            }
            }
        }
    return sets
}

/**
 * Builds the set list.
 * Use the suggested [targets] (by exercise id), else the program's values. In a loop
 * only the value is taken: the rounds already repeat the sets (GitHub issue 18).
 * @param previousRecords each exercise's last session, by exercise id, shown on sets the suggestion adds
 */
fun buildSuggestedValueSets(
    exercises: List<Pair<ProgramExercise, Exercise>>,
    originalSets: List<ProgramWorkoutSet>,
    targets: Map<Long, Standard>,
    previousRecords: Map<Long, List<HistorySet>>,
): MutableList<ProgramWorkoutSet> {
    var sets: List<ProgramWorkoutSet> = buildProgramValueSets(exercises, originalSets)
    exercises.forEachIndexed { index, (pe, exercise) ->
        val target = targets[exercise.id] ?: return@forEachIndexed
        if (pe.loopId == null) {
            val last = previousRecords[exercise.id].orEmpty().previousFor(exercises, index)
            sets = sets.withSetCount(index, target.sets, pe, exercise.laterality == "Unilateral", last) ?: sets
        }
        sets = sets.map { if (it.exerciseIndex == index) it.copy(targetValue = target.value) else it }
    }
    return sets.toMutableList()
}
