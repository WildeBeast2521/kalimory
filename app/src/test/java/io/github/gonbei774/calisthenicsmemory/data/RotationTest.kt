package io.github.gonbei774.calisthenicsmemory.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The next program in a rotation comes from real runs only. */
class RotationTest {
    private val abc = listOf(1L, 2L, 3L)

    @Test fun `an empty rotation has no next`() = assertNull(Rotation.next(emptyList(), mapOf(1L to 5L)))

    @Test fun `with no runs the first member is next`() = assertEquals(1L, Rotation.next(abc, emptyMap()))

    @Test fun `the member after the last one done is next`() {
        assertEquals(3L, Rotation.next(abc, mapOf(1L to 10L, 2L to 20L)))
    }

    @Test fun `the end wraps to the start`() = assertEquals(1L, Rotation.next(abc, mapOf(1L to 10L, 3L to 30L)))

    @Test fun `a run of a program outside the rotation is ignored`() {
        assertEquals(2L, Rotation.next(abc, mapOf(1L to 10L, 99L to 500L)))
    }

    @Test fun `the later instant wins even across midnight`() {
        // 23:30 on one day then 00:10 the next: order follows the instant, not the date.
        assertEquals(1L, Rotation.next(listOf(1L, 2L), mapOf(1L to 1_000L, 2L to 1_000L + 40 * 60_000L)))
    }

    @Test fun `when the last member leaves, next follows the latest run among the rest`() {
        // Program 2 was done last but left the rotation, so the latest remaining run (1) decides.
        assertEquals(3L, Rotation.next(listOf(1L, 3L), mapOf(1L to 10L, 2L to 99L)))
        assertEquals(3L, Rotation.next(listOf(1L, 3L), mapOf(1L to 10L)))
    }

    @Test fun `members are ordered by their place then id`() {
        val programs = listOf(Program(1, "A", 2), Program(2, "B"), Program(3, "C", 0), Program(4, "D", 2))
        assertEquals(listOf(3L, 1L, 4L), Rotation.members(programs))
    }

    private val utc2 = ZoneOffset.ofHours(2)
    private val utc5 = ZoneOffset.ofHours(-5)
    private val today = LocalDate.of(2026, 12, 10)
    private val run = LocalDateTime.of(2026, 12, 10, 1, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test fun `nothing is offered after a member was done today, and it depends on the zone`() {
        // 01:00 UTC is 03:00 on the 10th at UTC+2 but 20:00 on the 9th at UTC-5.
        assertNull(Rotation.offer(abc, mapOf(1L to run), today, utc2))
        assertEquals(2L, Rotation.offer(abc, mapOf(1L to run), today, utc5))
    }

    @Test fun `the next program is offered on a day with no run`() {
        assertEquals(1L, Rotation.offer(abc, emptyMap(), today, utc2))
        assertNull(Rotation.offer(emptyList(), emptyMap(), today, utc2))
    }
}
