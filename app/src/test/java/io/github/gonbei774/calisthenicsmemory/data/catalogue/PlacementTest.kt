package io.github.gonbei774.calisthenicsmemory.data.catalogue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementTest {
    private fun place(q: Placement.Question, best: Int) = Placement.stepFor(Catalogue.chain(q.chainId)!!, q.kind, best)!!

    @Test fun `every question has a step of its kind to start on`() {
        Placement.questions.forEach { q ->
            assertNotNull(q.chainId, Catalogue.chain(q.chainId))
            val step = place(q, 0)
            assertEquals(q.kind, step.kind)
            assertEquals(q.chainId, step.chainId)
        }
    }

    @Test fun `someone who cannot do one yet starts on the easiest step of that kind`() {
        val push = Placement.questions.first { it.chainId == "push" }
        assertEquals("push.wall", place(push, 0).id)
    }

    @Test fun `a higher best never places on an easier step`() {
        Placement.questions.forEach { q ->
            val order = Catalogue.chain(q.chainId)!!.steps.map { it.id }
            val positions = (0..200).map { order.indexOf(place(q, it).id) }
            assertEquals(q.chainId, positions.sorted(), positions)
        }
    }

    @Test fun `reaching every move-on standard lands on the last step of that kind`() {
        Placement.questions.forEach { q ->
            val last = Catalogue.chain(q.chainId)!!.steps.last { !it.retired && it.kind == q.kind }
            assertEquals(last.id, place(q, 10_000).id)
        }
    }

    @Test fun `reaching a step's move-on standard moves on to the next one`() {
        val push = Placement.questions.first { it.chainId == "push" }
        val first = place(push, 0)
        assertTrue(place(push, first.moveOn.value).id != first.id)
    }
}
