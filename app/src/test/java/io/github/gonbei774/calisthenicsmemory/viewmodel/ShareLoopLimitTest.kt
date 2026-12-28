package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.R
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareLoopLimitTest {
    private fun issues(sets: Int, rounds: Int) = validateCommunityShareContent(
        CommunityShareData(
            1, "share", "2026-10-01", "synthetic", "test",
            CommunityShareContent(
                exercises = listOf(ShareExercise("Push-up", "Dynamic")),
                programs = listOf(
                    ShareProgram(
                        "P",
                        listOf(ShareProgramExercise("Push-up", "Dynamic", 0, sets = sets, targetValue = 5, loopId = 1)),
                        listOf(ShareProgramLoop(1, 0, rounds, 60)),
                    ),
                ),
            ),
        ),
    )

    @Test fun `a loop holds at most 99 rounds of 99 sets`() {
        assertEquals(emptyList<Int>(), issues(99, 99).map { it.res })
        assertEquals(listOf(R.string.share_issue_range), issues(100, 99).map { it.res })
        assertEquals(listOf(R.string.share_issue_range), issues(99, 100).map { it.res })
    }

    @Test fun `an interval program may rest up to an hour`() {
        fun issues(rest: Int) = validateCommunityShareContent(
            CommunityShareData(
                1, "share", "2026-10-01", "synthetic", "test",
                CommunityShareContent(intervalPrograms = listOf(ShareIntervalProgram("I", 30, rest, 3, rest))),
            ),
        )
        assertEquals(0, issues(3600).size)
        assertEquals(2, issues(3601).size)
    }
}
