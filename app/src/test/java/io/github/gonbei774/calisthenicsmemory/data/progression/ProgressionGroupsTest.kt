package io.github.gonbei774.calisthenicsmemory.data.progression

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.catalogue.CatalogueChain
import io.github.gonbei774.calisthenicsmemory.data.catalogue.MovementPattern
import org.junit.Assert.assertEquals
import org.junit.Test

/** A group (a warm-up, a stretching routine) is a list to use, not a ladder to climb. */
class ProgressionGroupsTest {
    private val push = Catalogue.chain("push")!!
    private val asLadder = push
    private val asGroup = CatalogueChain(push.id, push.name, MovementPattern.MOBILITY, push.steps, progression = false)
    private val exercises = listOf(Exercise(id = 1, name = "Wall push-up", type = "Dynamic", catalogId = "push.wall"))

    @Test fun `a chain with a step in the library is a progression`() {
        assertEquals(listOf("push"), Progressions.chains(exercises, emptyList(), catalogue = listOf(asLadder)).map { it.chain.id })
    }

    @Test fun `a group is never a progression, so it gets no ladder, climb or suggestion`() {
        // Climb, Today's suggestions and the progress cards all start from Progressions.chains.
        assertEquals(emptyList<ChainProgress>(), Progressions.chains(exercises, emptyList(), catalogue = listOf(asGroup)))
    }
}
