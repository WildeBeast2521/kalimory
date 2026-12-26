package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.setProgress
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import io.github.gonbei774.calisthenicsmemory.ui.components.common.stepPresses
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

enum class StepperSize(val height: Dp, val button: Dp) { Planning(56.dp, 48.dp), Workout(72.dp, 64.dp) }

/**
 * Sets a number: a pill with a minus button, the value and a plus button. Tapping steps by [step];
 * holding repeats after 400 ms, speeding up after 2 s. Each step ticks, and pushing past the range
 * gives a reject buzz. It is one adjustable node for TalkBack (swipe up or down to change it).
 */
@Composable
fun KalStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    valueText: String,
    unit: String,
    decreaseLabel: String,
    increaseLabel: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    size: StepperSize = StepperSize.Planning,
    /** What the number is, for a screen reader. */
    label: String? = null,
) {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    fun apply(direction: Int): Boolean {
        val next = (current + direction * step).coerceIn(range)
        if (next == current) { haptics.performHapticFeedback(HapticFeedbackType.Reject); return false }
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        change(next)
        return true
    }
    StepperPill(
        minHeight = if (size == StepperSize.Planning) KalSpace.barHeight else size.height,
        modifier = modifier
            .clearAndSetSemantics {
                val spoken = "$valueText $unit"
                contentDescription = label ?: spoken
                if (label != null) stateDescription = spoken
                progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), range.first.toFloat()..range.last.toFloat(), (range.last - range.first - 1).coerceAtLeast(0))
                // TalkBack's swipe up or down: one step each way, whatever the step size.
                setProgress { target -> if (target == value.toFloat()) false else apply(if (target > value) 1 else -1) }
                customActions = listOf(
                    CustomAccessibilityAction(increaseLabel) { apply(1) },
                    CustomAccessibilityAction(decreaseLabel) { apply(-1) },
                )
            },
        minus = { StepButton(AppIcons.Remove, size.button, enabled = value > range.first) { apply(-1) } },
        plus = { StepButton(AppIcons.Add, size.button, enabled = value < range.last) { apply(1) } },
    ) {
        // A planning value reads in the type of the typed number inputs beside it; a workout's is a numeral.
        if (size == StepperSize.Planning) Text(valueText, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
        else KalNumeral(valueText, NumeralRole.Stepper, "$valueText $unit", color = MaterialTheme.colorScheme.onSurface)
        Text(unitFor(valueText.toIntOrNull() ?: 0, unit), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = KalSpace.xxs))
    }
}

/**
 * The one look of every number input: a pill with "-" and "+" at its ends and the value between.
 * It grows with large text instead of cutting the value.
 */
@Composable
fun StepperPill(
    minHeight: Dp,
    modifier: Modifier = Modifier,
    minus: @Composable () -> Unit,
    plus: @Composable () -> Unit,
    value: @Composable RowScope.() -> Unit,
) {
    Surface(modifier.fillMaxWidth().heightIn(min = minHeight), color = MaterialTheme.colorScheme.surfaceContainerHighest, shape = CircleShape) {
        Row(Modifier.padding(horizontal = KalSpace.xs), verticalAlignment = Alignment.CenterVertically) {
            minus()
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(KalSpace.xs, Alignment.CenterHorizontally), verticalAlignment = Alignment.Bottom, content = value)
            plus()
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, size: Dp, enabled: Boolean, onStep: () -> Boolean) {
    val step by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer.let { if (enabled) it else it.copy(alpha = 0.38f) })
            .clickable(enabled = enabled, role = Role.Button) { step() }
            .stepPresses(enabled, scope) { step() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer.let { if (enabled) it else it.copy(alpha = 0.38f) }, modifier = Modifier.size(size / 2))
    }
}
