package io.github.gonbei774.calisthenicsmemory.data

import kotlinx.serialization.Serializable

/**
 * One set of a program run.
 */
@Serializable
data class ProgramWorkoutSet(
    val exerciseIndex: Int,       // Index of the exercise within the program.
    val setNumber: Int,           // Set number, from 1.
    val side: String?,            // "Right" or "Left" or null
    var targetValue: Int,         // Target value.
    override var actualValue: Int = 0,     // Actual value.
    var isCompleted: Boolean = false,
    // The set beat the exercise's best; only the live workout uses it, to show the medal.
    var isPersonalBest: Boolean = false,
    override var isSkipped: Boolean = false,
    var intervalSeconds: Int,     // Rest after this set.
    override val previousValue: Int? = null, // Previous value, for display.
    // Loops
    val loopId: Long? = null,     // The loop it belongs to; null outside a loop.
    val roundNumber: Int = 1,     // Round number, from 1.
    val totalRounds: Int = 1,     // Total rounds.
    val loopRestAfterSeconds: Int = 0,  // Rest between rounds, added after this set; 0 in the last round.
    // Tracked values of the set, used only where the exercise tracks them.
    override var weightG: Int? = null,     // Added weight (g)
    override var distanceCm: Int? = null,  // Distance (cm)
    override var assistanceG: Int? = null, // Assistance (g)
    // Previous value, for display.
    val previousWeightG: Int? = null,
    val previousDistanceCm: Int? = null,
    val previousAssistanceG: Int? = null,
    // When the set was observed to finish (wall clock); null when not timed.
    var completedAtWallMillis: Long? = null,
    // The user marked the set as a warm-up; the default keeps older checkpoints loadable.
    override var isWarmUp: Boolean = false,
    // The user's effort rating, 0..4; null when not rated.
    override var effortLeft: Int? = null,
) : EditableSet

/**
 * One run of a program.
 */
data class ProgramExecutionSession(
    val program: Program,
    val exercises: List<Pair<ProgramExercise, Exercise>>, // Each ProgramExercise with its Exercise.
    val sets: MutableList<ProgramWorkoutSet>,             // All sets in the order they are done.
    var comment: String = "",
    val loops: List<ProgramLoop> = emptyList(),           // Loops.
    // When the first set, or its countdown, began (wall clock); null until then.
    var startedAtWallMillis: Long? = null
)

/**
 * The steps of the program run screen (a state machine).
 */
sealed class ProgramExecutionStep {
    data class Confirm(val session: ProgramExecutionSession) : ProgramExecutionStep()
    data class StartInterval(val session: ProgramExecutionSession, val currentSetIndex: Int) : ProgramExecutionStep()
    data class Executing(val session: ProgramExecutionSession, val currentSetIndex: Int) : ProgramExecutionStep()
    data class Interval(val session: ProgramExecutionSession, val currentSetIndex: Int) : ProgramExecutionStep()
    data class Result(val session: ProgramExecutionSession) : ProgramExecutionStep()
}
/** What follows a finished set; [index] is the set to go to, or the finished set itself for a rest. */
data class AfterSet(val kind: Kind, val index: Int, val redoMode: Boolean) {
    enum class Kind { REST, COUNTDOWN, RUN, RESULT }
}

/** A set still to do: neither finished nor skipped. */
val ProgramWorkoutSet.isPending: Boolean get() = !isCompleted && !isSkipped

/** True when [b] is the other side of the same one-sided set as [a]: no rest between the two. */
fun isOtherSide(a: ProgramWorkoutSet, b: ProgramWorkoutSet): Boolean =
    a.side != null && b.side != null && a.side != b.side &&
        a.exerciseIndex == b.exerciseIndex && a.setNumber == b.setNumber && a.roundNumber == b.roundNumber

/**
 * A distance, weight or assistance change on [target], given to its own side of the set in every round. A change on the
 * Right side also moves the Left side while that still held the old right value, so one value for both sides takes the
 * same taps as before, and a left value that was set apart is never overwritten.
 */
fun <T> List<ProgramWorkoutSet>.withSideChange(
    target: ProgramWorkoutSet,
    get: (ProgramWorkoutSet) -> T,
    set: (ProgramWorkoutSet, T) -> ProgramWorkoutSet,
    value: T,
): List<ProgramWorkoutSet> {
    val old = get(target)
    return map { s ->
        when {
            s.exerciseIndex != target.exerciseIndex || s.setNumber != target.setNumber -> s
            s.side == target.side -> set(s, value)
            target.side == "Right" && s.side == "Left" && get(s) == old -> set(s, value)
            else -> s
        }
    }
}

/** True when [value] has reached [target]. A set with no target (0) never reaches it. */
fun reached(value: Int, target: Int): Boolean = target > 0 && value >= target

/**
 * After the set at [index] was done: the sets still to do for the same exercise and side aim for at least what
 * was just done. It only raises, never lowers, and a skipped set or a warm-up changes nothing.
 * Returns the targets it raised, by index, as they were.
 */
fun MutableList<ProgramWorkoutSet>.raiseLaterTargets(index: Int): Map<Int, Int> {
    val done = this[index]
    if (!done.isCompleted || done.isWarmUp || done.actualValue <= 0) return emptyMap()
    val before = mutableMapOf<Int, Int>()
    for (i in index + 1..lastIndex) {
        val later = this[i]
        if (later.isPending && later.exerciseIndex == done.exerciseIndex && later.side == done.side && later.targetValue > 0 && later.targetValue < done.actualValue) {
            before[i] = later.targetValue
            this[i] = later.copy(targetValue = done.actualValue)
        }
    }
    return before
}

/** Takes the set at [index] back: open again, and the later targets it raised go back to [raised]. */
fun MutableList<ProgramWorkoutSet>.takeBack(index: Int, raised: Map<Int, Int>) {
    val reached = this[index].actualValue
    this[index] = this[index].copy(actualValue = 0, isCompleted = false, isPersonalBest = false, completedAtWallMillis = null)
    // A target changed by hand since is left alone.
    raised.forEach { (i, target) -> if (this[i].isPending && this[i].targetValue == reached) this[i] = this[i].copy(targetValue = target) }
}

/** The set saved last, which Undo takes back: after a redo or a jump that is not the last one in the list. */
fun lastSavedIndex(sets: List<ProgramWorkoutSet>): Int =
    sets.indices.filter { sets[it].isCompleted }.maxWithOrNull(compareBy({ sets[it].completedAtWallMillis ?: 0L }, { it })) ?: -1

/** Where a workout saved at [index] goes on: that set, the next open one when it is already done, or null when none is left. */
fun resumeIndex(sets: List<ProgramWorkoutSet>, index: Int): Int? {
    val saved = index.coerceIn(0, sets.lastIndex)
    return if (sets[saved].isCompleted) nextPendingIndex(sets, saved) else saved
}

/** The first set after [after] that is still to do, or null when nothing is left. */
fun nextPendingIndex(sets: List<ProgramWorkoutSet>, after: Int): Int? =
    (after + 1 until sets.size).firstOrNull { sets[it].isPending }

/** Marks the set at [index] skipped: no value, no finish time. A set already done is left as it is. */
fun MutableList<ProgramWorkoutSet>.markSkipped(index: Int) {
    val set = this[index]
    if (set.isCompleted) return
    this[index] = set.copy(isSkipped = true, actualValue = 0, completedAtWallMillis = null)
}

/** Going from the set at [from] to the one at [to] skips the sets between. There is no [from] (-1) once every set is done or skipped. */
fun MutableList<ProgramWorkoutSet>.skipBetween(from: Int, to: Int) {
    if (from >= 0) for (i in from until to) markSkipped(i)
}

/**
 * Skip exercise from [index]: marks the rest of this exercise's run in this round, both sides of a
 * one-sided set, as skipped. Sets already done stay as they are, and other rounds are not touched.
 * Returns the index of the last set of the run.
 */
fun skipExercise(sets: MutableList<ProgramWorkoutSet>, index: Int): Int {
    val first = sets[index]
    var last = index
    while (last + 1 < sets.size && sets[last + 1].let { it.exerciseIndex == first.exerciseIndex && it.roundNumber == first.roundNumber }) last++
    for (i in index..last) sets.markSkipped(i)
    return last
}

/**
 * Where a program goes after the set at [index] is done or skipped, the same for every timer mode and for
 * the end of a rest ([restDone]). The next set is the first one still to do. The first side of a one-sided
 * set goes straight to the other side. A skipped set has no rest of its own, but the rest between rounds is kept. The next set starts at once after a finished set: the start
 * countdown belongs before the first set and after a retry or a jump, so it shows after a skip or a redo,
 * when [startCountdownSeconds] is above zero.
 */
fun afterSet(
    sets: List<ProgramWorkoutSet>,
    index: Int,
    redoMode: Boolean,
    startCountdownSeconds: Int,
    restDone: Boolean = false,
): AfterSet {
    val target = nextPendingIndex(sets, index) ?: return AfterSet(AfterSet.Kind.RESULT, index, redoMode = false)
    val done = sets[index]
    val ready = if (startCountdownSeconds > 0) AfterSet.Kind.COUNTDOWN else AfterSet.Kind.RUN
    // The first side of a one-sided set is followed by the other side, not by a rest: the countdown is
    // the pause to switch sides. The rest comes after the second side.
    if (isOtherSide(done, sets[target])) return AfterSet(ready, target, redoMode)
    val skipped = done.isSkipped && !done.isCompleted
    val rest = (if (skipped) 0 else done.intervalSeconds) + done.loopRestAfterSeconds
    if (!restDone && rest > 0) return AfterSet(AfterSet.Kind.REST, index, redoMode)
    return AfterSet(if (redoMode || skipped) ready else AfterSet.Kind.RUN, target, redoMode = false)
}

/** True when [set] belongs to a superset: a loop of two exercises with one set each (its rounds are the sets). */
fun List<ProgramWorkoutSet>.isSupersetSet(set: ProgramWorkoutSet): Boolean {
    if (set.loopId == null) return false
    val loopSets = filter { it.loopId == set.loopId }
    return loopSets.map { it.exerciseIndex }.distinct().size == 2 && loopSets.all { it.setNumber == 1 }
}

/** The set number and set count to show for [set]: the round of a superset, else the set of its exercise in this round. */
fun List<ProgramWorkoutSet>.setPosition(set: ProgramWorkoutSet): Pair<Int, Int> =
    if (isSupersetSet(set)) {
        set.roundNumber to set.totalRounds
    } else {
        set.setNumber to filter { it.exerciseIndex == set.exerciseIndex && it.roundNumber == set.roundNumber }.map { it.setNumber }.distinct().size
    }
