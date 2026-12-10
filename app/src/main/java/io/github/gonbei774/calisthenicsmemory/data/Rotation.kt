package io.github.gonbei774.calisthenicsmemory.data

/**
 * A rotation takes programs in turn: the next one is the one after the member done last, and the
 * first when none has been done. It reads only real runs, never a guess, and compares instants, so
 * time zones, midnight and the first day of the week do not matter.
 */
object Rotation {
    /** The program ids in the rotation, in order. */
    fun members(programs: List<Program>): List<Long> =
        programs.filter { it.rotationOrder != null }.sortedWith(compareBy({ it.rotationOrder }, { it.id })).map { it.id }

    /** The member whose latest run is the most recent, or null when no member has been run. */
    fun lastMember(members: List<Long>, lastRuns: Map<Long, Long>): Long? =
        members.filter { it in lastRuns }.maxByOrNull { lastRuns.getValue(it) }

    /**
     * The program Today offers: the next one, unless a member was already done today, so a finished
     * day is not nagged. [zone] decides which day a run belongs to.
     */
    fun offer(members: List<Long>, lastRuns: Map<Long, Long>, today: java.time.LocalDate, zone: java.time.ZoneId): Long? {
        val doneToday = members.any { id ->
            lastRuns[id]?.let { java.time.Instant.ofEpochMilli(it).atZone(zone).toLocalDate() == today } == true
        }
        return if (doneToday) null else next(members, lastRuns)
    }

    /** The member to do next, wrapping round at the end; null for an empty rotation. */
    fun next(members: List<Long>, lastRuns: Map<Long, Long>): Long? {
        if (members.isEmpty()) return null
        val last = lastMember(members, lastRuns) ?: return members.first()
        return members[(members.indexOf(last) + 1) % members.size]
    }
}
