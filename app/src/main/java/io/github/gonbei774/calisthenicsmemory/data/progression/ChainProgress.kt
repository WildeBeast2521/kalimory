package io.github.gonbei774.calisthenicsmemory.data.progression

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueChain
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.v2.leftAssistanceG
import io.github.gonbei774.calisthenicsmemory.data.v2.leftWeightG
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork

/** One session of a step: its sets, best first. Unilateral sets use the weaker side. */
/**
 * One session of a step: [values] of every set, best first, as shown and used for the next target;
 * [unassisted] the same without band or machine assistance, which alone count toward moving on.
 */
data class StepSession(
    val date: String,
    val time: String,
    val values: List<Int>,
    val unassisted: List<Int> = values,
    /** The heaviest added weight of the session's sets, in grams; 0 when none carried weight. */
    val weightG: Int = 0,
    /** The values in the order the sets were done, for showing; [values] is sorted for judging. */
    val inOrder: List<Int> = values,
)

/** Where the user stands in one chain they follow. */
data class ChainProgress(
    val chain: CatalogueChain,
    /** The step being worked: the hardest one trained, or the easiest one in the library. */
    val step: CatalogueStep,
    val exercise: Exercise,
    /** The exercise's own target when set, which the user may have changed, else the step's. */
    val moveOn: Standard,
    /** The latest session of the current step, or null when it has not been trained. */
    val lastSession: StepSession?,
    /** How close the latest session came to the move-on standard, from 0 to 100. */
    val percent: Int,
    /** Some session of the current step met the move-on standard. */
    val mastered: Boolean,
    /** The step after the current one, in the library or not; null at the top of the chain. */
    val next: CatalogueStep?,
)

/** One trained step of a chain over time (phase 6 trends). Dates are stored dates, never invented. */
data class StepJourney(
    val step: CatalogueStep,
    /** The first session of this step. */
    val firstOn: String,
    /** The first session that met the move-on standard, or null when none has. */
    val metOn: String?,
)

/**
 * The Progressions view as pure functions of the library, the history and the catalogue.
 * A chain is followed when one of its steps is in the library, unless the user stopped following it.
 * Nothing here locks anything: it only describes where the user stands.
 */
object Progressions {

    fun chains(
        exercises: List<Exercise>,
        history: List<HistorySet>,
        unfollowed: Set<String> = emptySet(),
        catalogue: List<CatalogueChain> = Catalogue.chains,
    ): List<ChainProgress> {
        val byCatalogId = exercises.filter { it.catalogId != null }.associateBy { it.catalogId!! }
        val historyByExercise = history.groupBy { it.exerciseId }
        return catalogue.filter { it.progression && it.id !in unfollowed }.mapNotNull { chain ->
            val linked = chain.steps.filter { it.id in byCatalogId }
            if (linked.isEmpty()) return@mapNotNull null
            val sessionsByStep = linked.associateWith { step ->
                val exercise = byCatalogId.getValue(step.id)
                sessions(historyByExercise[exercise.id].orEmpty(), exercise.laterality == "Unilateral")
            }
            val step = linked.lastOrNull { sessionsByStep.getValue(it).isNotEmpty() } ?: linked.first()
            val exercise = byCatalogId.getValue(step.id)
            val moveOn = moveOnFor(exercise, step)
            val sessions = sessionsByStep.getValue(step)
            val last = sessions.lastOrNull()
            ChainProgress(
                chain = chain,
                step = step,
                exercise = exercise,
                moveOn = moveOn,
                lastSession = last,
                percent = last?.let { percentOf(it, moveOn) } ?: 0,
                mastered = sessions.any { meets(it, moveOn) },
                next = chain.steps.getOrNull(chain.steps.indexOf(step) + 1),
            )
        }
    }

    /** The chain's trained steps, easiest first, with when each was first trained and first met. */
    fun journey(chain: CatalogueChain, exercises: List<Exercise>, history: List<HistorySet>): List<StepJourney> {
        val byCatalogId = exercises.filter { it.catalogId != null }.associateBy { it.catalogId!! }
        val historyByExercise = history.groupBy { it.exerciseId }
        return chain.steps.mapNotNull { step ->
            val exercise = byCatalogId[step.id] ?: return@mapNotNull null
            val sessions = sessions(historyByExercise[exercise.id].orEmpty(), exercise.laterality == "Unilateral")
            val first = sessions.firstOrNull() ?: return@mapNotNull null
            val moveOn = moveOnFor(exercise, step)
            StepJourney(step, first.date, sessions.firstOrNull { meets(it, moveOn) }?.date)
        }
    }

    fun moveOnFor(exercise: Exercise, step: CatalogueStep): Standard {
        val sets = exercise.targetSets
        val value = exercise.targetValue
        return if (sets != null && value != null && sets > 0 && value > 0) Standard(sets, value) else step.moveOn
    }

    /**
     * Sessions oldest first. Sets logged at the same date and time from one source are one session.
     * Warm-up sets are left out, so a session of warm-ups only is no session.
     */
    fun sessions(history: List<HistorySet>, unilateral: Boolean): List<StepSession> =
        history
            .filter { it.countsAsWork }
            .groupBy { Triple(it.source, it.date, it.time) }
            .map { (key, sets) ->
                fun value(set: HistorySet): Int {
                    val left = set.valueLeft
                    return if (unilateral && left != null) minOf(set.valueRight, left) else set.valueRight
                }
                StepSession(
                    key.second, key.third,
                    sets.map(::value).sortedDescending(),
                    sets.filter { (it.assistanceG ?: 0) == 0 && (it.leftAssistanceG ?: 0) == 0 }.map(::value).sortedDescending(),
                    sets.maxOf { maxOf(it.weightG ?: 0, it.leftWeightG ?: 0) },
                    inOrder = sets.sortedBy { it.setNumber }.map(::value),
                )
            }
            .sortedWith(compareBy({ it.date }, { it.time }))

    /** The move-on standard is met when enough sets, done without assistance, each reach its value. */
    fun meets(session: StepSession, standard: Standard): Boolean =
        session.unassisted.count { it >= standard.value } >= standard.sets

    /** The best sets, each counted up to the standard's value, as a share of the standard. */
    fun percentOf(session: StepSession, standard: Standard): Int {
        val total = standard.sets * standard.value
        if (total <= 0) return 0
        return doneToward(session, standard) * 100 / total
    }

    /** The best sets, each counted up to the standard's value: the whole standard only when it is met. */
    fun doneToward(session: StepSession, standard: Standard): Int =
        session.unassisted.take(standard.sets).sumOf { minOf(it, standard.value) }
}
