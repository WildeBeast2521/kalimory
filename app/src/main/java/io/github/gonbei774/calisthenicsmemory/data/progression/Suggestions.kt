package io.github.gonbei774.calisthenicsmemory.data.progression

import io.github.gonbei774.calisthenicsmemory.data.catalogue.MovementPattern
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueChain
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueStep
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Equipment
import io.github.gonbei774.calisthenicsmemory.data.catalogue.EquipmentFit
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import java.time.LocalDate

/** How the next target follows from the last session. */
enum class TargetRule {
    /** One more rep (or a few seconds) than the weakest counted set. */
    ADD,
    /** Fewer sets than the standard: complete every set at that level first. */
    FINISH_SETS,
    /** One step from the move-on standard. */
    REACH,
    /** Assisted sets reached the standard, which only counts unassisted. */
    WITHOUT_ASSISTANCE,
}

/** Why a target was suggested, with the numbers behind it. */
sealed interface SuggestionReason {
    /** The step has not been trained yet: start at its working standard. */
    data object FirstSession : SuggestionReason

    /** Keep building towards the move-on standard. [counted] are the sets that count; [extraSets] is true when more were done. */
    data class Continue(val rule: TargetRule, val counted: List<Int>, val extraSets: Boolean) : SuggestionReason

    /** The standard of [metStep] was met in [sessions] sessions; the suggestion is the next step, [added] to the library or not. */
    data class StandardMet(
        val metStep: CatalogueStep,
        val metName: String,
        val standard: Standard,
        val sessions: Int,
        val added: Boolean,
    ) : SuggestionReason

    /** The standard of the last step of the chain was met; there is no next step. */
    data class TopOfChain(val standard: Standard) : SuggestionReason

    /** Two sessions short of the working standard: [easier] is an option, never forced. */
    data class EasierStep(val working: Standard, val easier: CatalogueStep) : SuggestionReason

    /** Three sessions here without gain. [since] are the counted sets of the first of them; [lighter] is the step's working standard. */
    data class Stalled(val since: List<Int>, val lighter: Standard) : SuggestionReason
}

/** One suggestion for today. It only suggests; starting it is up to the user. */
data class Suggestion(
    val chain: CatalogueChain,
    val step: CatalogueStep,
    /** The library exercise for [step]; null when the step is not in the library yet. */
    val exercise: Exercise?,
    val target: Standard,
    val reason: SuggestionReason,
    val lastSession: StepSession?,
)

object Suggestions {
    /**
     * Seconds added to a hold per session (one rep is added to a dynamic step): a tenth of the standard, from 1 to 5 s,
     * so a 3 s planche hold grows by 1 s while a minute-long plank still adds 5 s.
     */
    fun holdIncrementSeconds(moveOnSeconds: Int): Int = ((moveOnSeconds + 5) / 10).coerceIn(1, 5)

    /**
     * Suggestions for [today], least recently trained chain first. A chain is left out when it was
     * dismissed today, or when a chain of the same movement pattern was trained today or yesterday,
     * so the movement rests about two days. Mobility rests only for the day it was trained.
     * History holds dates, not exact hours, so rest is counted in days.
     */
    fun forDay(
        today: LocalDate,
        exercises: List<Exercise>,
        history: List<HistorySet>,
        dismissedChains: Set<String> = emptySet(),
        unfollowedChains: Set<String> = emptySet(),
        ownedEquipment: Set<Equipment>? = null,
    ): List<Suggestion> {
        // Warm-ups neither rest a movement nor count toward a target.
        val work = history.filter { it.countsAsWork }
        val progressions = Progressions.chains(exercises, work)
        val byCatalogId = exercises.filter { it.catalogId != null }.associateBy { it.catalogId!! }
        val historyByExercise = work.groupBy { it.exerciseId }

        val lastTrained = progressions.associate { progress ->
            val dates = progress.chain.steps
                .mapNotNull { byCatalogId[it.id] }
                .flatMap { historyByExercise[it.id].orEmpty() }
                .mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }
            progress.chain.id to dates.maxOrNull()
        }
        // Mobility and balance need no rest day; such a chain is only left out on the day it was trained.
        val restingPatterns = progressions
            .filter { !it.chain.pattern.needsNoRestDay() }
            .filter { lastTrained[it.chain.id]?.let { date -> !date.isBefore(today.minusDays(1)) } == true }
            .map { it.chain.pattern }
            .toSet()
        val trainedToday = { progress: ChainProgress -> lastTrained[progress.chain.id] == today }

        return progressions
            // Training in a chain no longer followed still rests its movement pattern.
            .filter { it.chain.id !in dismissedChains && it.chain.id !in unfollowedChains && it.chain.pattern !in restingPatterns }
            .filter { !it.chain.pattern.needsNoRestDay() || !trainedToday(it) }
            .sortedWith(compareBy(nullsFirst()) { lastTrained[it.chain.id] })
            .map { suggest(it, byCatalogId, historyByExercise, ownedEquipment) }
            // A step to add that needs equipment the user does not have is not offered; steps already in the library always are.
            .filter { it.exercise != null || EquipmentFit.fits(it.step, ownedEquipment) }
    }

    /** One suggestion per followed chain with no day filters, for screens that explain a target at any time. */
    fun all(
        exercises: List<Exercise>,
        history: List<HistorySet>,
        unfollowedChains: Set<String> = emptySet(),
        ownedEquipment: Set<Equipment>? = null,
    ): List<Suggestion> {
        val work = history.filter { it.countsAsWork }
        val byCatalogId = exercises.filter { it.catalogId != null }.associateBy { it.catalogId!! }
        val historyByExercise = work.groupBy { it.exerciseId }
        return Progressions.chains(exercises, work)
            .filter { it.chain.id !in unfollowedChains }
            .map { suggest(it, byCatalogId, historyByExercise, ownedEquipment) }
            .filter { it.exercise != null || EquipmentFit.fits(it.step, ownedEquipment) }
    }

    /**
     * What to aim for in a program's [planned] exercises, by exercise id. One that is not the step its chain suggests,
     * such as an easier push-up kept beside a harder one, is judged by its own sessions. An exercise from outside the
     * catalogue, or one whose standard is met while a harder step follows, has none.
     */
    fun forProgram(
        planned: List<Exercise>,
        exercises: List<Exercise>,
        history: List<HistorySet>,
        unfollowedChains: Set<String> = emptySet(),
        ownedEquipment: Set<Equipment>? = null,
    ): Map<Long, Suggestion> {
        val current = all(exercises, history, unfollowedChains, ownedEquipment)
        return planned.distinctBy { it.id }.mapNotNull { exercise ->
            val own = { list: List<Suggestion> -> list.firstOrNull { it.exercise?.id == exercise.id } }
            own(current) ?: own(all(listOf(exercise), history.filter { it.exerciseId == exercise.id }, unfollowedChains, ownedEquipment))
        }.associateBy { it.exercise!!.id }
    }

    /**
     * The step that follows each of [planned] whose standard is met, by exercise id, judged by the exercise's own sessions.
     * None when that step is in the [program] already, or is not in the library and needs equipment the user does not have.
     * One whose standard is met as well leads on to the step after it.
     */
    fun nextSteps(
        planned: List<Exercise>,
        program: Set<Long>,
        exercises: List<Exercise>,
        history: List<HistorySet>,
        unfollowedChains: Set<String> = emptySet(),
        ownedEquipment: Set<Equipment>? = null,
    ): Map<Long, Suggestion> {
        val work = history.filter { it.countsAsWork }
        val byCatalogId = exercises.filter { it.catalogId != null }.associateBy { it.catalogId!! }
        val historyByExercise = work.groupBy { it.exerciseId }
        fun after(exercise: Exercise): Suggestion? {
            val offer = Progressions.chains(listOf(exercise), work, unfollowedChains).singleOrNull()
                ?.let { suggest(it, byCatalogId, historyByExercise, ownedEquipment) }
                ?.takeIf { it.reason is SuggestionReason.StandardMet } ?: return null
            val next = offer.exercise ?: return offer.takeIf { EquipmentFit.fits(it.step, ownedEquipment) }
            if (next.id in program) return null
            // One trained before goes on from its own last session, or stays at its standard once that is met.
            val target = forProgram(listOf(next), exercises, work, unfollowedChains, ownedEquipment)[next.id]?.target
            return after(next) ?: offer.copy(target = target ?: Progressions.moveOnFor(next, offer.step))
        }
        return planned.distinctBy { it.id }.mapNotNull { exercise -> after(exercise)?.let { exercise.id to it } }.toMap()
    }

    private fun suggest(
        progress: ChainProgress,
        byCatalogId: Map<String, Exercise>,
        historyByExercise: Map<Long, List<HistorySet>>,
        ownedEquipment: Set<Equipment>?,
    ): Suggestion {
        val next = progress.next
        val unilateral = progress.exercise.laterality == "Unilateral"
        val sessions = Progressions.sessions(historyByExercise[progress.exercise.id].orEmpty(), unilateral)
        if (progress.mastered && next != null) {
            val nextExercise = byCatalogId[next.id]
            return Suggestion(
                chain = progress.chain,
                step = next,
                exercise = nextExercise,
                target = next.working,
                reason = SuggestionReason.StandardMet(
                    metStep = progress.step,
                    metName = progress.exercise.name,
                    standard = progress.moveOn,
                    sessions = sessions.count { Progressions.meets(it, progress.moveOn) },
                    added = nextExercise != null,
                ),
                lastSession = null,
            )
        }
        val last = progress.lastSession
        val steps = progress.chain.steps
        val easier = steps.getOrNull(steps.indexOf(progress.step) - 1)
            ?.takeIf { byCatalogId[it.id] != null || EquipmentFit.fits(it, ownedEquipment) }
        val shortTwice = sessions.size >= 2 && sessions.takeLast(2).none { Progressions.meets(it, progress.step.working) }
        val reason: SuggestionReason = when {
            last == null -> SuggestionReason.FirstSession
            progress.mastered -> SuggestionReason.TopOfChain(progress.moveOn)
            shortTwice && easier != null -> SuggestionReason.EasierStep(progress.step.working, easier)
            stalled(sessions, progress.moveOn, progress.step.working) -> SuggestionReason.Stalled(sessions[sessions.size - 3].values.take(progress.moveOn.sets), progress.step.working)
            else -> continueReason(last, progress.moveOn, progress.step.kind)
        }
        return Suggestion(
            chain = progress.chain,
            step = progress.step,
            exercise = progress.exercise,
            target = if (last == null) progress.step.working else nextTarget(last, progress.moveOn, progress.step.kind),
            reason = reason,
            lastSession = last,
        )
    }

    /**
     * Three sessions at the step with no gain: the standard is not met, none of the three used assistance, the
     * later two did not beat the first (sum of the counted sets, each capped at the move-on value), and the last
     * one was above the working standard, so a session at the working standard is genuinely lighter. Added weight is
     * progress too: a session heavier than the one before it is never part of a stall.
     */
    private fun stalled(sessions: List<StepSession>, moveOn: Standard, working: Standard): Boolean {
        if (sessions.size < 3) return false
        val (first, second, third) = sessions.takeLast(3)
        fun score(s: StepSession) = s.values.take(moveOn.sets).sumOf { minOf(it, moveOn.value) }
        if (listOf(first, second, third).any { it.values != it.unassisted }) return false
        if (second.weightG > first.weightG || third.weightG > second.weightG) return false
        if (Progressions.meets(third, moveOn)) return false
        val aboveStart = third.unassisted.count { it > working.value } >= working.sets
        return aboveStart && score(second) <= score(first) && score(third) <= score(first)
    }

    private fun continueReason(last: StepSession, moveOn: Standard, kind: ExerciseKind): SuggestionReason.Continue {
        val counted = last.values.take(moveOn.sets)
        val increment = if (kind == ExerciseKind.ISOMETRIC) holdIncrementSeconds(moveOn.value) else 1
        val rule = when {
            counted.size < moveOn.sets -> TargetRule.FINISH_SETS
            counted.min() >= moveOn.value -> TargetRule.WITHOUT_ASSISTANCE
            counted.min() + increment >= moveOn.value -> TargetRule.REACH
            else -> TargetRule.ADD
        }
        return SuggestionReason.Continue(rule, counted, extraSets = last.values.size > moveOn.sets)
    }

    /**
     * Double progression: the weakest of the sets that count, plus one rep
     * or a few seconds, up to the move-on standard. Every set aims at the same value.
     */
    fun nextTarget(last: StepSession, moveOn: Standard, kind: ExerciseKind): Standard {
        val counted = last.values.take(moveOn.sets)
        val increment = if (kind == ExerciseKind.ISOMETRIC) holdIncrementSeconds(moveOn.value) else 1
        val value = when {
            counted.isEmpty() -> 1
            // Fewer sets than the standard: complete every set at that level first.
            counted.size < moveOn.sets -> counted.min()
            else -> counted.min() + increment
        }
        return Standard(moveOn.sets, value.coerceIn(1, moveOn.value))
    }
}

private fun MovementPattern.needsNoRestDay() = this == MovementPattern.MOBILITY || this == MovementPattern.BALANCE
