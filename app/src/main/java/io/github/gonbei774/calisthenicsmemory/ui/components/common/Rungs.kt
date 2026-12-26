package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.theme.Motion
import io.github.gonbei774.calisthenicsmemory.ui.theme.Sizes
import io.github.gonbei774.calisthenicsmemory.ui.theme.TrainingColors
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled

/** Where one unit of work stands. */
enum class RungState { Done, Now, Ahead }

/**
 * The app's one way to show how far work has come, made of discrete marks because training is: a
 * set, a day, a step, an exercise. Spruce is done, brass is happening now, and the track is what is
 * still ahead ([TrainingColors]). A rung fills over [Motion.RUNG_MS], and at once when the system's
 * animations are off. The bar is one item for TalkBack: [description] says where it stands in words,
 * such as "2 of 3 sets done", and the segments themselves are silent. A [nowColor] other than brass
 * shows the same bar during rest.
 */
@Composable
fun Rungs(states: List<RungState>, description: String?, modifier: Modifier = Modifier, nowColor: Color? = null) {
    Row(
        // With no description the bar is decoration: a line beside it already says where the work stands.
        modifier.fillMaxWidth().then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier.clearAndSetSemantics {}),
        horizontalArrangement = Arrangement.spacedBy(Sizes.rungGap),
    ) {
        states.forEach { state -> Rung(state, Modifier.weight(1f), nowColor) }
    }
}

@Composable
private fun Rung(state: RungState, modifier: Modifier, nowColor: Color?) {
    val target = when (state) {
        RungState.Done -> TrainingColors.done
        RungState.Now -> nowColor ?: TrainingColors.now
        RungState.Ahead -> TrainingColors.ahead
    }
    val color = if (motionEnabled()) animateColorAsState(target, tween(Motion.RUNG_MS), label = "rung").value else target
    Box(modifier.height(Sizes.rung).clip(CircleShape).background(color).clearAndSetSemantics {})
}

/**
 * The states of [total] rungs when [done] are finished and, if [now] is true, the next one is
 * happening. More done than total is capped.
 */
fun rungStates(total: Int, done: Int, now: Boolean = false): List<RungState> =
    List(total.coerceAtLeast(0)) { i ->
        when {
            i < done -> RungState.Done
            i == done && now -> RungState.Now
            else -> RungState.Ahead
        }
    }

/**
 * Rungs for a share of something that has no natural units, such as how much of a standard has been
 * reached: [total] marks, filled in proportion to [fraction] (a full bar only at 1), and the next one
 * in brass while the work is not finished and [now] is true.
 */
fun fractionRungs(fraction: Float, total: Int = 10, now: Boolean = false): List<RungState> {
    // Anything done fills a mark: 2 of 21 sets is not nothing.
    val done = when {
        fraction >= 1f -> total
        fraction > 0f -> (fraction * total).toInt().coerceAtLeast(1)
        else -> 0
    }
    return rungStates(total, done, now = now && done < total)
}
