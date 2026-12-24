package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StepperPill
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The app's one − / + button beside a number: a tonal circle with an icon, the look of the large
 * buttons on the workout counter. Holding it keeps stepping while [onStep] returns true, so long
 * runs need no tapping. Every stepper in the app uses it, at [size] 40dp unless it sits beside a
 * big number. The circle may be smaller than 48dp but its touch target never is, and a button given no
 * [contentDescription] reads "One more" or "One fewer" to TalkBack instead of just "Button".
 */
@Composable
fun NumberStepButton(
    increment: Boolean,
    contentDescription: String?,
    enabled: Boolean = true,
    size: Dp = 40.dp,
    onStep: () -> Boolean,
) {
    val scope = rememberCoroutineScope()
    val currentOnStep by rememberUpdatedState(onStep)
    val cs = MaterialTheme.colorScheme
    val label = contentDescription ?: stringResource(if (increment) R.string.workout_count_increase else R.string.workout_count_decrease)
    val container = if (enabled) cs.secondaryContainer else cs.onSurface.copy(alpha = 0.12f)
    val content = if (enabled) cs.onSecondaryContainer else cs.onSurface.copy(alpha = 0.38f)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .background(container, CircleShape)
            .semantics {
                role = Role.Button
                this.contentDescription = label
                if (!enabled) disabled()
                onClick { currentOnStep(); true }
            }
            .stepPresses(enabled, scope) { currentOnStep() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (increment) AppIcons.Add else AppIcons.Remove,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/**
 * A tap steps once, on release; holding repeats, faster after two seconds, while [step] returns true. A
 * scroll that starts on the button cancels the press, so it changes nothing.
 */
internal fun Modifier.stepPresses(enabled: Boolean, scope: CoroutineScope, step: () -> Boolean): Modifier = pointerInput(enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        var held = false
        val repeat = scope.launch {
            delay(400)
            held = true
            var elapsed = 0L
            while (step()) {
                val interval = if (elapsed > 2000) 50L else 125L
                delay(interval)
                elapsed += interval
            }
        }
        val up = waitForUpOrCancellation()
        repeat.cancel()
        if (up != null && !held) step()
    }
}

/**
 * − value unit +, the app's number input: the buttons step by [step] within [min]..[max] and the
 * number stays typeable. Used where a dialog asks for one number.
 */
@Composable
fun NumberStepper(
    value: String,
    onValueChange: (String) -> Unit,
    unit: String,
    modifier: Modifier = Modifier,
    step: Int = 1,
    min: Int = 0,
    max: Int = Int.MAX_VALUE,
    // Shown, muted, while the field is empty, so an unset value is not a blank gap between the buttons.
    placeholder: String? = null,
) {
    val current = value.toIntOrNull() ?: min
    fun stepped(delta: Int): Boolean {
        val next = (current + delta).coerceIn(min, max)
        onValueChange(next.toString())
        return next in (min + 1) until max
    }
    StepperPill(
        minHeight = KalSpace.barHeight,
        modifier = modifier,
        minus = { NumberStepButton(increment = false, contentDescription = null, enabled = current > min, size = 48.dp) { stepped(-step) } },
        plus = { NumberStepButton(increment = true, contentDescription = null, enabled = current < max, size = 48.dp) { stepped(step) } },
    ) {
            BasicTextField(
                value = value,
                onValueChange = { text -> if (text.all { it.isDigit() } && (text.toIntOrNull() ?: 0) <= max) onValueChange(text) },
                // As wide as what it holds, so the unit sits beside the number.
                modifier = Modifier.weight(1f, fill = false).widthIn(min = 24.dp, max = 72.dp).width(IntrinsicSize.Min),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { field ->
                    Box(contentAlignment = Alignment.Center) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                placeholder,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        field()
                    }
                },
            )
            Text(
                unitFor(current, unit),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
    }
}
