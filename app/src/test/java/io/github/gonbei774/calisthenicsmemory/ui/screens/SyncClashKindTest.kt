package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.sync.TABLES
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncClashKindTest {
    @Test fun `only the workout history lists are called records`() {
        assertEquals(
            listOf("records", "intervalRecords", "workoutSessions", "sessionExercises", "setEntries"),
            TABLES.map { it.name }.filter { clashKind(it) == R.string.records },
        )
    }
}
