package io.github.gonbei774.calisthenicsmemory.data.catalogue

/**
 * Whether a step can be done with what the user owns. [owned] null means nothing was chosen, so every
 * step fits; an empty set means bodyweight only. It decides only what search and new-step suggestions offer; nothing is locked
 * (ADR 0005), and a step already in the library is never hidden by it.
 */
object EquipmentFit {
    fun fits(step: CatalogueStep, owned: Set<Equipment>?): Boolean = owned == null || owned.containsAll(step.equipment)
}
