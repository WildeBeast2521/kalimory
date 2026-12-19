package io.github.gonbei774.calisthenicsmemory.data.catalogue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlacementTest {
    private fun place(q: Placement.Question, best: Int) = Placement.stepFor(Catalogue.chain(q.chainId)!!, q.kind, best, q.referenceStepId)!!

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

    @Test fun `a question left at 0 or unanswered adds nothing`() {
        assertEquals(emptyList<String>(), Placement.steps(emptyMap()).map { it.id })
        assertEquals(emptyList<String>(), Placement.steps(mapOf("push" to 0, "pull" to 0)).map { it.id })
    }

    @Test fun `only the answered questions place a step`() {
        val steps = Placement.steps(mapOf("push" to 5, "squat" to 0, "core" to 20))
        assertEquals(listOf("push", "core"), steps.map { it.chainId })
        assertEquals(place(Placement.questions.first { it.chainId == "push" }, 5).id, steps.first().id)
    }

    @Test fun `six push-ups start on the push-up, not the wall push-up`() {
        val push = Placement.questions.first { it.chainId == "push" }
        assertEquals("push.full", place(push, 6).id)
        assertEquals("push.wall", place(push, 2).id)
    }

    @Test fun `every question names a step of its own chain and kind`() {
        Placement.questions.forEach { q ->
            val step = Catalogue.chain(q.chainId)!!.steps.single { it.id == q.referenceStepId }
            assertEquals(q.kind, step.kind)
        }
    }

    @Test fun `not yet adds the easiest step, and a row left at 0 adds nothing`() {
        val steps = Placement.steps(mapOf("push" to Placement.NOT_YET, "pull" to 0, "squat" to 12))
        assertEquals(listOf("push", "squat"), steps.map { it.chainId })
        assertEquals("push.wall", steps.first().id)
        assertTrue(Placement.steps(emptyMap()).isEmpty())
    }
}
