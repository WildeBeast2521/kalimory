package io.github.gonbei774.calisthenicsmemory.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import io.github.gonbei774.calisthenicsmemory.Screen
import io.github.gonbei774.calisthenicsmemory.ui.theme.Motion

private val EmphasizedDecelerate = Motion.EmphasizedDecelerate
private val EmphasizedAccelerate = Motion.EmphasizedAccelerate

/** Forward slides the new screen in from the end; back reverses it. */
internal fun screenTransition(forward: Boolean): ContentTransform {
    val sign = if (forward) 1 else -1
    val enter = slideInHorizontally(tween(Motion.PAGE_ENTER_MS, easing = EmphasizedDecelerate)) { width -> sign * width * 3 / 10 } +
        fadeIn(tween(Motion.PAGE_FADE_IN_MS, delayMillis = Motion.PAGE_FADE_IN_DELAY_MS, easing = EmphasizedDecelerate))
    val exit = slideOutHorizontally(tween(Motion.PAGE_EXIT_MS, easing = EmphasizedAccelerate)) { width -> -sign * width / 5 } +
        fadeOut(tween(Motion.PAGE_FADE_OUT_MS, easing = EmphasizedAccelerate))
    return enter togetherWith exit
}

/** Tabs are peers, so they fade through instead of sliding. */
internal fun tabTransition(): ContentTransform =
    (fadeIn(tween(Motion.TAB_IN_MS, delayMillis = Motion.TAB_IN_DELAY_MS, easing = EmphasizedDecelerate)) +
        scaleIn(tween(Motion.TAB_IN_MS, delayMillis = Motion.TAB_IN_DELAY_MS, easing = EmphasizedDecelerate), initialScale = 0.96f)) togetherWith
        fadeOut(tween(Motion.TAB_OUT_MS, easing = EmphasizedAccelerate))

/** Identifies a screen and its arguments, for keeping its saved state while it is on the way back. */
internal fun Screen.stateKey(): String = toString()

/**
 * Stops taps from reaching a screen once it has started to leave. [AnimatedContent] keeps the old
 * screen on display while it animates out, and it would still take input: a double tap on
 * "Record workout" would save the workout twice. Read in composition, so it follows the transition.
 */
internal fun Modifier.ignoreInputWhileLeaving(scope: AnimatedVisibilityScope): Modifier =
    if (scope.transition.targetState != EnterExitState.PostExit) this
    else pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                // The first pass runs parent first, so no child sees an unconsumed tap.
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    }
