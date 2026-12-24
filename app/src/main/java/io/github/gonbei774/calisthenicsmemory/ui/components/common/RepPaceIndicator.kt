package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.ui.components.workout.setEntryOpen
import io.github.gonbei774.calisthenicsmemory.ui.design.component.LocalDialSlots
import io.github.gonbei774.calisthenicsmemory.ui.design.component.DialSlots
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.dialLabelRoom
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPausedEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.dialSize
import io.github.gonbei774.calisthenicsmemory.ui.design.component.DialPhase
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTimerDial
import io.github.gonbei774.calisthenicsmemory.ui.design.component.WaveLevel
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled

/**
 * The living ring around the rep count (docs/ux.md): it fills once per rep, in time with
 * the beat, and lies flat once the target is [reached]. [secondsInRep] is 0..repDuration-1.
 */
@Composable
fun RepPaceRing(repDuration: Int, secondsInRep: Int, paused: Boolean, count: Int, reached: Boolean, onToggle: () -> Unit) {
    if (setEntryOpen()) return
    val fill = remember { Animatable(0f) }
    val motion = motionEnabled()
    LaunchedEffect(secondsInRep, paused) {
        if (secondsInRep == 0) fill.snapTo(0f)
        val end = (secondsInRep + 1f) / repDuration
        if (paused) return@LaunchedEffect
        if (motion) fill.animateTo(end, tween(1000, easing = LinearEasing)) else fill.snapTo(end)
    }
    WorkoutPausedEffect(paused)
    val spoken = count.toString() + " " + unitFor(count, stringResource(R.string.unit_reps))
    BoxWithConstraints {
        // The same room for words as every other dial; on its own, just the pace line under it.
        val slots = LocalDialSlots.current
        val words = if (slots == DialSlots.AsNeeded) (if (isLargeFontScale()) 72.dp else 32.dp) else dialLabelRoom(false)
        KalTimerDial(
            progress = { if (reached) 1f else fill.value },
            numeral = count.toString(),
            numeralSpokenAs = spoken,
            phaseLabel = null,
            targetLabel = stringResource(R.string.rep_pace_format, repDuration),
            spokenState = spoken,
            phase = DialPhase.Work,
            // The same size as every other dial.
            modifier = Modifier.widthIn(max = min(min(maxWidth, dialSize()), (maxHeight - words).coerceAtLeast(96.dp))),
            level = WaveLevel.Working,
            paused = paused,
            overtime = reached,
            onClick = onToggle,
            onClickLabel = stringResource(if (paused) R.string.resume_button else R.string.pause_button),
        )
    }
}
