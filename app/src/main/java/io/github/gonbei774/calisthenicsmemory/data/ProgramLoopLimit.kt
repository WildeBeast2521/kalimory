package io.github.gonbei774.calisthenicsmemory.data

import kotlinx.serialization.Serializable

/** A loop limit belongs to the current workout, including its saved or interrupted state. */
@Serializable
data class ProgramLoopLimit(val minutes: Int, val endsAtMillis: Long? = null) {
    fun start(nowMillis: Long): ProgramLoopLimit =
        if (endsAtMillis == null) copy(endsAtMillis = nowMillis + minutes * 60_000L) else this

    fun hasExpired(nowMillis: Long): Boolean = endsAtMillis?.let { nowMillis >= it } ?: false
}

/** Preserve completed sets and bypass any rest attached to the loop's final set. */
internal fun MutableList<ProgramWorkoutSet>.endLoop(loopId: Long, countdown: Int): AfterSet {
    val last = indexOfLast { it.loopId == loopId }
    for (position in 0..last) {
        if (this[position].loopId == loopId) markSkipped(position)
    }
    return afterSet(this, last, redoMode = false, startCountdownSeconds = countdown, restDone = true)
}
