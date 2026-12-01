package io.github.gonbei774.calisthenicsmemory.data.catalogue

import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind

/**
 * Where a first-run answer puts someone on a progression. The rule is the catalogue's own: a step is
 * done when its move-on standard is reached, so the user starts on the first step whose move-on
 * value they have not reached, or on the last one when they have reached them all. It only chooses
 * which step to add; nothing is locked, and every other step stays one tap away.
 */
object Placement {
    /** A question of the first-run guide: the best single set of [kind] work on [chainId]. */
    data class Question(val chainId: String, val kind: ExerciseKind)

    val questions = listOf(
        Question("push", ExerciseKind.DYNAMIC),
        Question("pull", ExerciseKind.DYNAMIC),
        Question("squat", ExerciseKind.DYNAMIC),
        Question("core", ExerciseKind.ISOMETRIC),
    )

    /** The steps to add for the answers given: a question left at 0 (or unanswered) adds nothing. */
    fun steps(answers: Map<String, Int>): List<CatalogueStep> = questions.mapNotNull { q ->
        val best = answers[q.chainId] ?: 0
        if (best <= 0) null else Catalogue.chain(q.chainId)?.let { stepFor(it, q.kind, best) }
    }

    fun stepFor(chain: CatalogueChain, kind: ExerciseKind, best: Int): CatalogueStep? {
        val steps = chain.steps.filter { !it.retired && it.kind == kind }
        return steps.firstOrNull { best < it.moveOn.value } ?: steps.lastOrNull()
    }
}
