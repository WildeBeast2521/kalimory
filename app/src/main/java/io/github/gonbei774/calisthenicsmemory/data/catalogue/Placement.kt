package io.github.gonbei774.calisthenicsmemory.data.catalogue

import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind

/**
 * Where a first-run answer puts someone on a progression. The rule is the catalogue's own: a step is
 * done when its move-on standard is reached, so the user starts on the first step whose move-on
 * value they have not reached, or on the last one when they have reached them all. A question names one
 * exercise ("push-ups"), so an answer at or above that exercise's starting standard is placed from that
 * step on instead of from the easiest step: six push-ups start on the push-up, not the wall push-up.
 * Below it the rule runs over the whole chain, which errs towards the easier step. It only chooses
 * which step to add; nothing is locked, and every other step stays one tap away.
 */
object Placement {
    /** A question of the first-run guide: the best single set of [kind] work on [chainId]. */
    data class Question(val chainId: String, val kind: ExerciseKind, val referenceStepId: String)

    val questions = listOf(
        Question("push", ExerciseKind.DYNAMIC, "push.full"),
        Question("pull", ExerciseKind.DYNAMIC, "pull.full"),
        Question("squat", ExerciseKind.DYNAMIC, "squat.full"),
        Question("core", ExerciseKind.ISOMETRIC, "core.plank"),
    )

    /** The answer "not yet": the person cannot do one, so the chain's easiest step is added. */
    const val NOT_YET = -1

    /**
     * The steps to add for the answers given: a question left at 0 (or unanswered) adds nothing, and
     * [NOT_YET] adds the easiest step.
     */
    fun steps(answers: Map<String, Int>): List<CatalogueStep> = questions.mapNotNull { q ->
        val best = answers[q.chainId] ?: 0
        if (best == 0) null else Catalogue.chain(q.chainId)?.let { stepFor(it, q.kind, best.coerceAtLeast(0), q.referenceStepId) }
    }

    fun stepFor(chain: CatalogueChain, kind: ExerciseKind, best: Int, referenceStepId: String? = null): CatalogueStep? {
        val steps = chain.steps.filter { !it.retired && it.kind == kind }
        val reference = steps.indexOfFirst { it.id == referenceStepId }
        val from = if (reference >= 0 && best >= steps[reference].working.value) reference else 0
        return steps.drop(from).firstOrNull { best < it.moveOn.value } ?: steps.lastOrNull()
    }
}
