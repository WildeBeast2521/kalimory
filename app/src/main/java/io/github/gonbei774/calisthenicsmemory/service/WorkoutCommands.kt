package io.github.gonbei774.calisthenicsmemory.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * What the notification's buttons ask of the workout screen that is showing. The service and the
 * screens share one process, so a command is a value on a flow; a screen that is not on a rest
 * simply is not collecting, and the command is dropped.
 */
object WorkoutCommands {
    private val skipRestRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** The person tapped "Skip rest" in the notification. */
    val skipRest: SharedFlow<Unit> = skipRestRequests.asSharedFlow()

    fun requestSkipRest() {
        skipRestRequests.tryEmit(Unit)
    }
}
