package io.github.gonbei774.calisthenicsmemory.data.sync

import kotlinx.serialization.Serializable

@Serializable
internal data class SyncRevision(
    val id: String,
    val parents: List<String>,
    val contentHash: String,
)

internal class SyncHistory(val revisions: Map<String, SyncRevision>) {
    val heads: Set<String>

    init {
        // Visit the graph iteratively. Missing ancestors can simply be files still in transit.
        val incoming = revisions.mapValuesTo(mutableMapOf()) { 0 }
        revisions.values.forEach { revision ->
            revision.parents.forEach { parent ->
                incoming[parent] = incoming.getValue(parent) + 1
            }
        }
        heads = incoming.filterValues { it == 0 }.keys
        val pending = ArrayDeque(heads)
        var visited = 0
        while (pending.isNotEmpty()) {
            val revision = revisions.getValue(pending.removeFirst())
            visited++
            revision.parents.forEach { parent ->
                val remaining = incoming.getValue(parent) - 1
                incoming[parent] = remaining
                if (remaining == 0) pending.addLast(parent)
            }
        }
        require(visited == revisions.size) { "Folder sync history contains a cycle" }
    }
}

internal sealed interface SyncAction {
    data object NothingToDo : SyncAction
    data object Publish : SyncAction
    data object Conflict : SyncAction
    data object Converge : SyncAction
    data class Adopt(val id: String) : SyncAction
}

internal fun nextSyncAction(
    history: SyncHistory,
    baseline: String?,
    localHash: String,
    localEmpty: Boolean,
): SyncAction {
    val heads = history.heads
    if (baseline == null) {
        if (heads.isEmpty()) return if (localEmpty) SyncAction.NothingToDo else SyncAction.Publish
        if (!localEmpty && heads.none { history.revisions.getValue(it).contentHash == localHash }) {
            return SyncAction.Publish
        }
    } else {
        val previous = history.revisions.getValue(baseline)
        if (previous.contentHash != localHash &&
            heads.none { history.revisions.getValue(it).contentHash == localHash }
        ) {
            return SyncAction.Publish
        }
    }
    return when (val head = heads.singleOrNull()) {
        null -> if (heads.map { history.revisions.getValue(it).contentHash }.distinct().size == 1) {
            SyncAction.Converge
        } else SyncAction.Conflict
        baseline -> SyncAction.NothingToDo
        else -> SyncAction.Adopt(head)
    }
}
