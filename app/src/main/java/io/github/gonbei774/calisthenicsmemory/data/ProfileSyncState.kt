package io.github.gonbei774.calisthenicsmemory.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Device-local folder history, excluded from portable backup snapshots. */
@Entity(tableName = "profile_sync_state")
data class ProfileSyncState(
    val session: String,
    val baseline: String? = null,
    val observedHeads: String = "",
    val pendingRevision: String? = null,
    val pendingLocalHash: String? = null,
    val pendingDocument: String? = null,
    @PrimaryKey val id: Int = 1,
) {
    internal fun withoutPending(): ProfileSyncState = copy(pendingRevision = null, pendingLocalHash = null, pendingDocument = null)

    internal fun withHeads(heads: Set<String>): ProfileSyncState =
        copy(observedHeads = heads.sorted().joinToString(","))
}
