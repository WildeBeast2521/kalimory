package io.github.gonbei774.calisthenicsmemory.data.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class SyncHistoryTest {
    private val first = SyncRevision("first", emptyList(), "original")
    private val phone = SyncRevision("phone", listOf(first.id), "phone edits")
    private val tablet = SyncRevision("tablet", listOf(first.id), "tablet edits")

    @Test fun `an empty second device adopts the only head`() {
        assertEquals(SyncAction.Adopt(phone.id), nextSyncAction(history(first, phone), null, "empty", true))
    }

    @Test fun `an empty device does not publish to a folder still being populated`() {
        assertEquals(SyncAction.NothingToDo, nextSyncAction(history(), null, "empty", true))
    }

    @Test fun `offline edits are published before a newer remote version can be adopted`() {
        assertEquals(
            SyncAction.Publish,
            nextSyncAction(history(first, tablet), first.id, phone.contentHash, false),
        )
        assertEquals(
            SyncAction.Conflict,
            nextSyncAction(history(first, phone, tablet), phone.id, phone.contentHash, false),
        )
    }

    @Test fun `a new device waits for a decision when the folder already has a conflict`() {
        assertEquals(
            SyncAction.Conflict,
            nextSyncAction(history(first, phone, tablet), null, "empty", true),
        )
    }

    @Test fun `identical offline edits converge without asking for a choice`() {
        val identical = tablet.copy(contentHash = phone.contentHash)
        val history = history(first, phone, identical)
        assertEquals(SyncAction.Converge, nextSyncAction(history, phone.id, phone.contentHash, false))
        assertEquals(SyncAction.Publish, nextSyncAction(history, phone.id, "new local edit", false))
    }

    @Test fun `a local profile with data becomes a conflict when joining a different profile`() {
        assertEquals(SyncAction.Publish, nextSyncAction(history(first), null, "existing data", false))
    }

    @Test fun `resolution converges on both devices while keeping both branches`() {
        val resolution = SyncRevision("choice", listOf(phone.id, tablet.id), tablet.contentHash)
        val resolved = history(resolution, phone, first, tablet)
        assertEquals(setOf(resolution.id), resolved.heads)
        assertEquals(SyncAction.Adopt(resolution.id), nextSyncAction(resolved, phone.id, phone.contentHash, false))
        assertEquals(SyncAction.Adopt(resolution.id), nextSyncAction(resolved, tablet.id, tablet.contentHash, false))
        assertEquals(setOf(first.id, phone.id, tablet.id, resolution.id), resolved.revisions.keys)
    }

    @Test fun `a retry after publishing recognizes the already saved edits`() {
        assertEquals(
            SyncAction.Adopt(phone.id),
            nextSyncAction(history(first, phone), first.id, phone.contentHash, false),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `a cyclic history is rejected`() {
        history(first, phone.copy(parents = listOf(tablet.id)), tablet.copy(parents = listOf(phone.id)))
    }

    private fun history(vararg revisions: SyncRevision) = SyncHistory(revisions.associateBy { it.id })
}
