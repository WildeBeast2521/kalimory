package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import io.github.gonbei774.calisthenicsmemory.ui.design.component.dialWordsHeight
import io.github.gonbei774.calisthenicsmemory.ui.design.component.dialNumeralSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalRollingNumber
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import io.github.gonbei774.calisthenicsmemory.ui.design.component.DialMaxSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.DialSlots
import io.github.gonbei774.calisthenicsmemory.ui.design.component.LocalDialSlots
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.res.pluralStringResource
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.design.component.DialPhase
import io.github.gonbei774.calisthenicsmemory.ui.design.component.NumeralRole
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTimerDial
import io.github.gonbei774.calisthenicsmemory.ui.design.component.WaveLevel
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * A countdown ring with the time in the middle. Tapping it pauses or resumes; while paused
 * the ring and number dim and a play symbol shows how to continue.
 *
 * @param progress how much of the ring is left, from 1 (full) to 0.
 */
@Composable
fun TimerDial(
    progress: Float,
    value: String,
    accent: Color,
    paused: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    // A timed set waiting for its tap: the dial reads "Start", not "Resume".
    notStarted: Boolean = false,
    // What a screen reader says; the value itself when there is nothing more to explain, such as "+12".
    description: String = value,
    // The widest the ring may be; the height the hero zone has can make it smaller.
    size: Dp = dialSize(),
    phaseLabel: String? = null,
    targetLabel: String? = null,
    // The seconds left in a rest: the last ten give the ring its quicker "ready" wave.
    ready: Boolean = false,
    breathing: Boolean = false,
    // A timed hold's length, so its final push lasts at least five seconds.
    holdSeconds: Int = 0,
) {
    if (setEntryOpen()) return
    val toggleLabel = stringResource(if (notStarted) R.string.start_workout else if (paused) R.string.resume_button else R.string.pause_button)
    // The stopwatch ticks every 100 ms. Gliding between ticks keeps every countdown smooth: a
    // 5 s "Get ready" moves 2% per tick, which stepped visibly, while a long rest barely moves.
    val shown = animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 110, easing = LinearEasing),
        label = "dial progress",
    )
    val rest = accent == WorkoutTone.rest
    WorkoutPhaseEffect(if (rest) WorkoutPhase.Rest else WorkoutPhase.Work)
    WorkoutPausedEffect(paused)
    // Derived, so the dial is rebuilt when the push starts and not on every frame of the glide.
    val pushing by remember(holdSeconds) { derivedStateOf { shown.value < finalPushShare(holdSeconds) } }
    val finalSecond = if (!paused) value.toIntOrNull()?.takeIf { it in 1..3 && !value.contains(':') } else null
    val overtime = value.startsWith("+")
    KalTimerDial(
        progress = { shown.value },
        numeral = value,
        numeralSpokenAs = description,
        phaseLabel = phaseLabel,
        targetLabel = targetLabel,
        spokenState = description,
        phase = if (rest) DialPhase.Rest else DialPhase.Work,
        modifier = modifier,
        maxRing = heroRing(size, words = phaseLabel != null || targetLabel != null),
        level = if (rest) (if (ready) WaveLevel.Ready else WaveLevel.Calm) else if (pushing) WaveLevel.Push else WaveLevel.Working,
        paused = paused,
        overtime = overtime,
        finalSecond = finalSecond,
        onClick = onToggle,
        onClickLabel = toggleLabel,
        breathing = breathing,
    )
}

/** The share of a hold left when its quick wave starts: the last fifth, and never less than five seconds. */
internal fun finalPushShare(holdSeconds: Int): Float = if (holdSeconds > 0) maxOf(0.2f, 5f / holdSeconds) else 0.2f

/** The ring that fits the hero zone, with its line of words if it has [words] or keeps their place, never wider than [size]. */
@Composable
fun heroRing(size: Dp = dialSize(), words: Boolean = true): Dp {
    val room = LocalHeroHeight.current
    val line = if (words || LocalDialSlots.current == DialSlots.KeptBelow) KalSpace.xs + dialWordsHeight() else 0.dp
    return if (room == Dp.Unspecified) size else minOf(size, (room - line).coerceAtLeast(96.dp))
}

/** The size of a number that stands in the hero zone without a ring: as in the widest ring, if the height allows. [below] is kept free under it. */
@Composable
internal fun heroNumeralSize(text: String, below: Dp = 0.dp): TextUnit {
    val room = LocalHeroHeight.current
    val size = dialNumeralSize(dialSize(), text)
    // The numeral's line is not quite 1.2 times its type size.
    return with(LocalDensity.current) { (if (room == Dp.Unspecified) size else minOf(size, ((room - below) / 1.2f).coerceAtLeast(KalSpace.l))).toSp() }
}

/**
 * The countdown before a set, the same in single, program and interval workouts (docs/ux.md):
 * the seconds in the dial and "Skip countdown" where Done will be.
 */
@Composable
fun GetReady(
    remainingSeconds: Int,
    progress: Float,
    paused: Boolean,
    onPauseToggle: () -> Unit,
    onSkip: () -> Unit,
    context: @Composable ColumnScope.() -> Unit,
) = WorkoutStage(
    context = context,
    hero = {
        TimerDial(
            progress = progress,
            value = "$remainingSeconds",
            description = pluralStringResource(R.plurals.spoken_seconds, remainingSeconds, remainingSeconds),
            accent = WorkoutTone.prepare,
            paused = paused,
            onToggle = onPauseToggle,
            phaseLabel = stringResource(R.string.interval_get_ready),
        )
    },
    actions = { WorkoutPrimaryButton(stringResource(R.string.workout_skip_countdown), onSkip, icon = AppIcons.SkipNext) },
)

/**
 * A big count (reps so far) with its unit. Tapping it pauses or resumes. The number turns
 * [reachedColor] once the target is reached.
 */
@Composable
fun CountDisplay(
    value: Int,
    unit: String?,
    reached: Boolean,
    paused: Boolean,
    onToggle: (() -> Unit)?,
    modifier: Modifier = Modifier,
    // The last change was a rep counted by hand: the numeral punches.
    punch: Boolean = false,
) {
    if (setEntryOpen()) return
    val toggleLabel = stringResource(if (paused) R.string.resume_button else R.string.pause_button)
    val tap = if (onToggle != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClickLabel = toggleLabel,
            onClick = onToggle,
        )
    } else Modifier
    // Paused: the play badge lies over the count, which dims beneath it (as on the dials).
    Box(modifier.then(tap), contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.alpha(if (paused) 0.55f else 1f)) {
            val countColor by animateColorAsState(
                if (reached) WorkoutTone.done else WorkoutTone.work,
                label = "count",
            )
            KalRollingNumber(
                value = value,
                role = NumeralRole.Hero,
                spokenAs = value.toString(),
                color = countColor,
                punch = punch,
                fontSize = heroNumeralSize(value.toString()),
            )
            if (unit != null) {
                Text(
                    unitFor(value, unit),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.s, bottom = 22.dp),
                )
            }
        }
        if (paused) PausedMark()
    }
}

/**
 * The widest a dial gets: the whole short side of the screen between its margins. The height the hero
 * zone leaves can only make it smaller (docs/ux.md).
 */
@Composable
fun dialSize(): Dp = with(LocalDensity.current) {
    minOf(LocalWindowInfo.current.containerSize.run { minOf(width, height) }.toDp() - KalSpace.m * 2, DialMaxSize)
}
