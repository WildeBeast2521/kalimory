package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.ui.design.component.FolderSyncApplyGuard
import kotlinx.coroutines.Job
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodoReorderStateTest {
    @Test fun dropBlocksApplyThroughSettleAndWrite() {
        val reorder = TodoReorderState()
        val guard = FolderSyncApplyGuard()
        guard.register { reorder.blocksApply }
        val write = Job()

        reorder.start(12)
        reorder.drop(12)
        assertTrue(guard.isBlocked)
        reorder.settle(reorder.generation, 12, guard) {
            assertTrue(guard.isBlocked)
            write
        }
        assertTrue(guard.isBlocked)
        write.complete()
        assertFalse(guard.isBlocked)
    }

    @Test fun cancelledReorderIgnoresLateSettleFromOldColumn() {
        val reorder = TodoReorderState()
        val oldGeneration = reorder.generation
        reorder.start(12)
        reorder.drop(12)
        reorder.cancel()
        assertFalse(reorder.blocksApply)

        reorder.start(12)
        reorder.settle(oldGeneration, 12, null) { error("Stale reorder wrote to the database") }
        assertTrue(reorder.blocksApply)
    }
}
