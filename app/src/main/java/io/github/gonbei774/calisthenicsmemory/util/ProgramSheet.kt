package io.github.gonbei774.calisthenicsmemory.util

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramLoop
import io.github.gonbei774.calisthenicsmemory.data.isSupersetShape

/** One exercise on a printed program: how many sets, the target of each, and the rest after a set. */
data class SheetRow(
    val name: String,
    val sets: Int,
    /** Reps, or seconds for a hold; 0 means the program sets no target. */
    val target: Int,
    val isHold: Boolean,
    val oneSided: Boolean,
    val restSeconds: Int,
)

/** What a printed program lists, in the order it is done. */
sealed interface SheetItem {
    /** The boxes to tick on paper: one for each set, or one for each round of a loop. */
    val boxes: Int

    data class Single(val row: SheetRow) : SheetItem {
        override val boxes get() = row.sets
    }

    data class Loop(
        val rounds: Int,
        val restBetweenRounds: Int,
        /** Two exercises at one set each: its rounds are the superset's sets. */
        val superset: Boolean,
        val rows: List<SheetRow>,
    ) : SheetItem {
        override val boxes get() = rounds
    }
}

/**
 * A program as a printed sheet. Standalone exercises and loops share one order, and an empty loop is
 * left out, as when the program runs (see [ProgramSetPlanner]); an exercise whose record is gone is skipped.
 */
fun programSheet(pairs: List<Pair<ProgramExercise, Exercise>>, loops: List<ProgramLoop>): List<SheetItem> {
    fun row(pe: ProgramExercise, exercise: Exercise) = SheetRow(
        name = exercise.name,
        sets = pe.sets,
        target = pe.targetValue,
        isHold = exercise.type != "Dynamic",
        oneSided = exercise.laterality == "Unilateral",
        restSeconds = pe.intervalSeconds,
    )

    val ordered = mutableListOf<Pair<Int, SheetItem>>()
    pairs.filter { (pe, _) -> pe.loopId == null }.forEach { (pe, exercise) -> ordered += pe.sortOrder to SheetItem.Single(row(pe, exercise)) }
    loops.forEach { loop ->
        val members = pairs.filter { (pe, _) -> pe.loopId == loop.id }.sortedBy { (pe, _) -> pe.sortOrder }
        if (members.isNotEmpty()) {
            ordered += loop.sortOrder to SheetItem.Loop(
                rounds = loop.rounds,
                restBetweenRounds = loop.restBetweenRounds,
                superset = isSupersetShape(members.map { (pe, _) -> pe.sets }),
                rows = members.map { (pe, exercise) -> row(pe, exercise) },
            )
        }
    }
    // A stable sort, so a standalone exercise goes before a loop with the same position, as it does when the program runs.
    return ordered.sortedBy { it.first }.map { it.second }
}
