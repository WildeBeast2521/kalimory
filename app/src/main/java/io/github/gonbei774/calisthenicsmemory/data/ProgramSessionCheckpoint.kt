package io.github.gonbei774.calisthenicsmemory.data

import io.github.gonbei774.calisthenicsmemory.workout.JsonCheckpointFile
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

/**
 * An automatic checkpoint of a running program workout, kept apart from the
 * user's explicit "Save & Exit" slot ([SavedWorkoutState]) so neither overwrites
 * the other. It survives process death; a resume restarts the interrupted set.
 */
@Serializable
data class ProgramSessionCheckpoint(
    val version: Int = CURRENT_VERSION,
    val programId: Long,
    val currentSetIndex: Int,
    /** True once the result screen was reached, so finished sets are not lost before they are recorded. */
    val atResult: Boolean,
    val sets: List<ProgramWorkoutSet>,
    val comment: String,
    val savedAtWallMillis: Long,
    /** When the run began; absent in checkpoints written before it was recorded. */
    val startedAtWallMillis: Long? = null,
    /** The exercise at each `exerciseIndex` of [sets]; absent in checkpoints written before it was recorded. */
    val exerciseIds: List<Long>? = null,
    val loopLimits: Map<Long, ProgramLoopLimit> = emptyMap(),
    /** Started from a To Do entry, which saving the run completes. */
    val fromToDo: Boolean = false,
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

class ProgramSessionCheckpointStore(file: File) {
    private val checkpoint = JsonCheckpointFile(file, ProgramSessionCheckpoint.serializer(), ProgramSessionCheckpoint.CURRENT_VERSION)

    @Throws(IOException::class)
    fun save(value: ProgramSessionCheckpoint) = checkpoint.save(value)

    /** The checkpoint, or null when there is none or it cannot be used; an unusable file is left in place. */
    fun load(): ProgramSessionCheckpoint? = checkpoint.load()

    internal suspend fun loadOrdered(): ProgramSessionCheckpoint? = withContext(dispatcher) { load() }

    fun clear() = checkpoint.clear()

    companion object {
        // Shared by successive screens, so a read cannot overtake the previous screen's deletion.
        internal val queue = Executors.newSingleThreadExecutor()
        private val dispatcher = queue.asCoroutineDispatcher()

        const val FILE_NAME = "program-session-checkpoint.json"
    }
}
