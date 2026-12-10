package io.github.gonbei774.calisthenicsmemory.workout

import kotlin.math.roundToInt

/** What the phone says aloud (#174). Counts only: no exercise name or other personal data is ever spoken. */
sealed interface SpokenCue {
    data class Set(val set: SpokenSet) : SpokenCue
    data class Rest(val seconds: Int) : SpokenCue
    data class Work(val seconds: Int) : SpokenCue
}

/**
 * The cue to speak when a workout's progress goes from [previous] to [current], or null. A step is
 * announced once, when it starts: pausing, resuming, counting reps and adding or taking off rest time
 * publish again with the same step and say nothing. The rest or work length is what is left at
 * [nowWallMillis].
 */
fun selectSpokenCue(previous: WorkoutProgress?, current: WorkoutProgress, nowWallMillis: Long): SpokenCue? {
    if (current.paused) return null
    val newStep = previous == null || previous.phase != current.phase || previous.stepsDone != current.stepsDone
    return when (current.phase) {
        WorkoutPhase.REST -> if (newStep) secondsLeft(current, nowWallMillis)?.let { SpokenCue.Rest(it) } else null
        WorkoutPhase.WORK -> if (newStep) secondsLeft(current, nowWallMillis)?.let { SpokenCue.Work(it) } else null
        WorkoutPhase.GET_READY -> null
        WorkoutPhase.REPS, WorkoutPhase.HOLD -> {
            val set = current.set ?: return null
            // A set is announced when it starts: after getting ready, after a rest, or when the set or exercise changes.
            val starts = previous == null || previous.set != set || previous.title != current.title ||
                previous.phase == WorkoutPhase.REST || previous.phase == WorkoutPhase.GET_READY
            if (starts) SpokenCue.Set(set) else null
        }
    }
}

private fun secondsLeft(progress: WorkoutProgress, nowWallMillis: Long): Int? {
    val end = progress.countdownEndsAtMillis ?: return null
    return ((end - nowWallMillis) / 1000.0).roundToInt().takeIf { it > 0 }
}

/** The words of a cue, from the app's strings; a plain interface keeps the wording testable. */
interface SpokenCueLabels {
    fun set(number: Int, total: Int): String
    fun setWithSide(number: Int, total: Int, side: String): String
    fun side(side: String): String?
    fun minutes(count: Int): String
    fun seconds(count: Int): String
    fun minutesAndSeconds(minutes: String, seconds: String): String
    fun rest(duration: String): String
    fun work(duration: String): String
}

/** "1 minute 30 seconds", "45 seconds", "4 minutes". */
fun SpokenCueLabels.duration(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return when {
        minutes > 0 && seconds > 0 -> minutesAndSeconds(minutes(minutes), seconds(seconds))
        minutes > 0 -> minutes(minutes)
        else -> seconds(seconds)
    }
}

/** What to say for a cue. */
fun SpokenCue.text(labels: SpokenCueLabels): String = when (this) {
    is SpokenCue.Set -> {
        val side = set.side?.let(labels::side)
        if (side != null) labels.setWithSide(set.number, set.total, side) else labels.set(set.number, set.total)
    }
    is SpokenCue.Rest -> labels.rest(labels.duration(seconds))
    is SpokenCue.Work -> labels.work(labels.duration(seconds))
}
