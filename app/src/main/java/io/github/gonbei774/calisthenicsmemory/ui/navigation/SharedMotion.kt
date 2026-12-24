package io.github.gonbei774.calisthenicsmemory.ui.navigation

import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import io.github.gonbei774.calisthenicsmemory.ui.theme.slowSpatial
import androidx.compose.ui.geometry.Rect
import java.util.UUID
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.staticCompositionLocalOf

/** The activity's shared-transition scope, around every screen change. */
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** The animated scope of the screen being shown or left. */
val LocalScreenAnimationScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

/** The control the last workout was opened from: the workout grows out of it. */
var workoutOrigin by mutableStateOf<String?>(null)

/** Shares [key]'s bounds between two screens. Does nothing outside the app, or with motion off. */
@Composable
fun Modifier.sharedAcross(key: String?, clip: Shape = RectangleShape): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val screen = LocalScreenAnimationScope.current ?: return this
    if (key == null || !motionEnabled()) return this
    val spec = slowSpatial<Rect>()
    return with(shared) {
        this@sharedAcross.sharedBounds(rememberSharedContentState(key), screen, boundsTransform = { _, _ -> spec }, clipInOverlayDuringTransition = OverlayClip(clip))
    }
}

/** On a control that opens a workout. A touch on it makes it the one the workout grows from. */
@Composable
fun Modifier.startsWorkout(): Modifier {
    val id = rememberSaveable { UUID.randomUUID().toString() }
    return sharedAcross(id).pointerInput(id) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            // Only a completed tap: a scroll that starts here opens nothing.
            if (waitForUpOrCancellation(PointerEventPass.Initial) != null) workoutOrigin = id
        }
    }
}

/** Around the whole app: a completed tap clears the origin before the control under it can claim it. */
fun Modifier.forgetsWorkoutOrigin(enabled: () -> Boolean): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        if (waitForUpOrCancellation(PointerEventPass.Initial) != null && enabled()) workoutOrigin = null
    }
}
