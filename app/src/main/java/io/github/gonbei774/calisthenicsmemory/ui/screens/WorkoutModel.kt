package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import io.github.gonbei774.calisthenicsmemory.data.v2.isPlain
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.EditableSet
import io.github.gonbei774.calisthenicsmemory.data.AfterSet
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import kotlinx.serialization.Serializable

// A workout set (serializable, for the checkpoint).
@Serializable
data class WorkoutSet(
    val setNumber: Int,
    val side: String?, // "Right" or "Left" or null (Bilateral)
    val targetValue: Int, // Target value.
    override var actualValue: Int = 0, // Actual value.
    var isCompleted: Boolean = false,
    override var isSkipped: Boolean = false,
    override val previousValue: Int? = null, // Previous value, for reference.
    // Tracked values per set: the setup screen's values are copied to every set and can be edited on confirmation.
    override var distanceCm: Int? = null, // Distance (cm)
    override var weightG: Int? = null,    // Added weight (g)
    override var assistanceG: Int? = null, // Assistance (g)
    // When the set was observed to finish (wall clock); null when not timed.
    var completedAtWallMillis: Long? = null,
    // The user marked the set as a warm-up; the default keeps older checkpoints loadable.
    override var isWarmUp: Boolean = false,
    // The user's effort rating, 0..4; null when not rated.
    override var effortLeft: Int? = null,
    // The set beat the exercise's best; only the live workout uses it, to show the medal.
    var isPersonalBest: Boolean = false,
) : EditableSet

/** The single-workout twin of [raiseLaterTargets] for programs: later sets of the same side aim for at least what was just done. Returns the targets it raised, by index, as they were. */
internal fun raiseLaterTargets(sets: MutableList<WorkoutSet>, index: Int): Map<Int, Int> {
    val done = sets[index]
    if (!done.isCompleted || done.isWarmUp || done.actualValue <= 0) return emptyMap()
    val before = mutableMapOf<Int, Int>()
    for (i in index + 1..sets.lastIndex) {
        val later = sets[i]
        if (!later.isCompleted && !later.isSkipped && later.side == done.side && later.targetValue < done.actualValue) {
            before[i] = later.targetValue
            sets[i] = later.copy(targetValue = done.actualValue)
        }
    }
    return before
}

/**
 * Ending a workout early: the sets from [from] on that were never reached (not done, not skipped on purpose,
 * no value) are left out of the record instead of being saved as skipped. If that would leave the workout with
 * no sets at all, the first of them stays, as a skipped set.
 */
internal fun dropUnreached(session: WorkoutSession, from: Int) {
    val sets = session.sets
    val unreached = (from.coerceAtLeast(0)..sets.lastIndex).filter { sets[it].let { s -> !s.isCompleted && !s.isSkipped && s.actualValue == 0 } }
    if (unreached.isEmpty()) return
    if (unreached.size == sets.size) {
        sets[unreached.first()].isSkipped = true
        unreached.drop(1).asReversed().forEach { sets.removeAt(it) }
    } else {
        unreached.asReversed().forEach { sets.removeAt(it) }
    }
    // The two sides of a one-sided set are one set.
    session.totalSets = sets.distinctBy { it.setNumber }.size
}

/**
 * Where a single workout goes after the set at [index] is done or skipped: the result after the last set,
 * otherwise a rest of [restSeconds] when the set was finished, otherwise the next set. A skipped set has no
 * rest, and neither has the first side of a one-sided set: both go to the next set with the start countdown
 * when [countdownSeconds] is above zero, since that is the pause (the countdown does not run between other
 * sets). For REST the index is the finished set; otherwise it is the next set.
 */
internal fun singleAfterSet(sets: List<WorkoutSet>, index: Int, restSeconds: Int, countdownSeconds: Int): AfterSet {
    if (index + 1 >= sets.size) return AfterSet(AfterSet.Kind.RESULT, index, redoMode = false)
    val done = sets[index]
    val next = sets[index + 1]
    val skipped = done.isSkipped && !done.isCompleted
    // Skipping, or going from one side to the other, is a pause rather than a rest: the countdown shows.
    val otherSide = done.side != null && next.side != null && done.side != next.side && done.setNumber == next.setNumber
    if (skipped || otherSide) {
        return AfterSet(if (countdownSeconds > 0) AfterSet.Kind.COUNTDOWN else AfterSet.Kind.RUN, index + 1, redoMode = false)
    }
    return if (restSeconds > 0) AfterSet(AfterSet.Kind.REST, index, redoMode = false) else AfterSet(AfterSet.Kind.RUN, index + 1, redoMode = false)
}

// A workout session.
data class WorkoutSession(
    val exercise: Exercise,
    var totalSets: Int, // Grows when a set is added on the result screen.
    val targetValue: Int, // Target value.
    val repDuration: Int?, // Rep exercises: seconds per rep.
    val startInterval: Int, // Start countdown (s).
    var intervalDuration: Int, // Rest between sets (s).
    val sets: MutableList<WorkoutSet>,
    var comment: String = "",
    val isAutoMode: Boolean = true, // Auto mode: move on at the target.
    val isDynamicCountSoundEnabled: Boolean = true, // Count sound on.
    // When the first set, or its countdown, began (wall clock); null until then.
    var startedAtWallMillis: Long? = null
)

// The state of the workout screen.
sealed class WorkoutStep {
    object ExerciseSelection : WorkoutStep()
    object Settings : WorkoutStep()
    data class StartInterval(val session: WorkoutSession, val currentSetIndex: Int) : WorkoutStep()
    data class Executing(val session: WorkoutSession, val currentSetIndex: Int) : WorkoutStep()
    data class Interval(val session: WorkoutSession, val currentSetIndex: Int) : WorkoutStep()
    data class Confirmation(val session: WorkoutSession) : WorkoutStep()
}

/**
 * The best that [value] beat, or null. Only plain work sets count: the earlier ones in [history]
 * and [here], this workout's. A first ever session beats nothing.
 */
internal fun beatenBest(history: List<HistorySet>, exerciseId: Long, here: List<Int>, value: Int): Int? {
    val past = history.filter { it.exerciseId == exerciseId && it.countsAsWork && it.isPlain }.map { maxOf(it.valueRight, it.valueLeft ?: 0) }
    val before = (past + here).maxOrNull() ?: return null
    return before.takeIf { past.isNotEmpty() && value > it }
}
