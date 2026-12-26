package io.github.gonbei774.calisthenicsmemory.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.JsonIgnoreUnknownKeys

/** A loop limit belongs to the current workout, including its saved or interrupted state. */
@OptIn(ExperimentalSerializationApi::class)
@JsonIgnoreUnknownKeys
@Serializable
data class ProgramLoopLimit(
    val minutes: Int,
    val remainingMillis: Long = minutes * 60_000L,
    @Transient val startedAtMillis: Long? = null,
) {
    fun start(nowMillis: Long): ProgramLoopLimit =
        if (startedAtMillis == null) copy(startedAtMillis = nowMillis) else this

    fun pause(nowMillis: Long): ProgramLoopLimit =
        copy(remainingMillis = timeLeft(nowMillis), startedAtMillis = null)

    fun timeLeft(nowMillis: Long): Long =
        (remainingMillis - (startedAtMillis?.let { nowMillis - it } ?: 0L)).coerceAtLeast(0)
}

/** The next side of the current set is part of the same effort. */
internal fun List<ProgramWorkoutSet>.shouldEndLoopAt(index: Int, loopId: Long): Boolean {
    val next = nextPendingIndex(this, index)?.let(::get) ?: return false
    return next.loopId == loopId && !isOtherSide(this[index], next)
}

/** An upcoming set can be skipped at the cutoff unless its other side was already handled. */
internal fun List<ProgramWorkoutSet>.canSkipAtLoopCutoff(index: Int): Boolean {
    val previous = getOrNull(index - 1) ?: return true
    val current = this[index]
    return previous.loopId != current.loopId || previous.isPending || !isOtherSide(previous, current)
}

/** Preserve completed sets and bypass any rest attached to the loop's final set. */
internal fun MutableList<ProgramWorkoutSet>.endLoop(loopId: Long, countdown: Int): AfterSet {
    val last = indexOfLast { it.loopId == loopId }
    for (position in 0..last) {
        if (this[position].loopId == loopId) markSkipped(position)
    }
    return afterSet(this, last, redoMode = false, startCountdownSeconds = countdown, restDone = true)
}
