package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.v2.linkedLeft
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalIconButton
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorSet

/** What a set table asks for, the same for every set of one exercise. */
data class SetFields(
    val dynamic: Boolean,
    val unilateral: Boolean = false,
    /** A load and a distance for each side of a one-sided set; off where the record holds one for both. */
    val perSideLoads: Boolean = unilateral,
    /** A one-sided set with one count for both sides, as a plan has; its loads can still differ. */
    val oneCount: Boolean = false,
    val distance: Boolean = false,
    val weight: Boolean = false,
    val assistance: Boolean = false,
    val warmUp: Boolean = false,
    val effort: Boolean = false,
    /** Marks can be shown at all; an older-format workout cannot hold one. */
    val marks: Boolean = true,
)

/**
 * One set of a set table (docs/ux.md): its number, the count, what is tracked and the marks.
 * It holds what was typed, as text; reading and saving it is the screen's business.
 */
@Composable
fun SetRow(number: Int, set: EditorSet, fields: SetFields, onChange: (EditorSet) -> Unit, onRemove: (() -> Unit)? = null) {
    val unit = stringResource(if (fields.dynamic) R.string.unit_reps else R.string.unit_seconds)
    val name = stringResource(R.string.set_number_format, number)
    Column(verticalArrangement = Arrangement.spacedBy(KalSpace.s)) {
        // The number heads the set, so every field below takes the full width and lines up.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f).semantics { contentDescription = name },
            )
            if (onRemove != null) KalIconButton(AppIcons.Close, stringResource(R.string.workout_edit_remove_set, number), onRemove)
        }
        Column(verticalArrangement = Arrangement.spacedBy(KalSpace.xs)) {
            if (fields.unilateral) {
                Text(stringResource(R.string.right_value_label), style = MaterialTheme.typography.bodyMedium)
                NumberStepper(set.value, { onChange(set.copy(value = halfWidth(it))) }, unit = unit, placeholder = "–")
                Text(stringResource(R.string.left_value_label), style = MaterialTheme.typography.bodyMedium)
                NumberStepper(set.valueLeft, { onChange(set.copy(valueLeft = halfWidth(it))) }, unit = unit, placeholder = "–")
            } else {
                NumberStepper(set.value, { onChange(set.copy(value = halfWidth(it))) }, unit = unit, placeholder = "–")
            }
        }
        val perSide = (fields.unilateral || fields.oneCount) && fields.perSideLoads
        val right = if (perSide) stringResource(R.string.right_colon) + " " else ""
        val left = if (perSide) stringResource(R.string.left_colon) + " " else ""
        if (fields.distance) {
            MetricField(right + stringResource(R.string.distance_input_label), set.distanceCm, KeyboardType.Number, signed = true) {
                onChange(set.copy(distanceCm = it, distanceLeftCm = linkedLeft(set.distanceCm, it, set.distanceLeftCm)))
            }
            if (perSide) {
                MetricField(left + stringResource(R.string.distance_input_label), set.distanceLeftCm, KeyboardType.Number, signed = true) {
                    onChange(set.copy(distanceLeftCm = it))
                }
            }
        }
        if (fields.weight) {
            MetricField(right + stringResource(R.string.weight_input_label), set.weightKg, KeyboardType.Decimal) {
                onChange(set.copy(weightKg = it, weightLeftKg = linkedLeft(set.weightKg, it, set.weightLeftKg)))
            }
            if (perSide) {
                MetricField(left + stringResource(R.string.weight_input_label), set.weightLeftKg, KeyboardType.Decimal) {
                    onChange(set.copy(weightLeftKg = it))
                }
            }
        }
        if (fields.assistance) {
            MetricField(right + stringResource(R.string.assistance_input_label), set.assistanceKg, KeyboardType.Decimal) {
                onChange(set.copy(assistanceKg = it, assistanceLeftKg = linkedLeft(set.assistanceKg, it, set.assistanceLeftKg)))
            }
            if (perSide) {
                MetricField(left + stringResource(R.string.assistance_input_label), set.assistanceLeftKg, KeyboardType.Decimal) {
                    onChange(set.copy(assistanceLeftKg = it))
                }
            }
        }
        // Shown while a setting is on, and always for a marked or rated set, so it can be removed.
        val warmUpShown = fields.marks && (fields.warmUp || set.warmUp)
        val effortShown = fields.marks && (fields.effort || set.effortLeft != null)
        if (warmUpShown || effortShown) {
            SetMarks(
                set.warmUp,
                onWarmUp = { onChange(set.copy(warmUp = it)) },
                showWarmUp = warmUpShown,
                effortLeft = set.effortLeft,
                dynamic = fields.dynamic,
                onEffort = if (effortShown) { rating -> onChange(set.copy(effortLeft = rating)) } else null,
            )
        }
    }
}

/** A distance (whole centimetres, may be negative) or a load (kilograms with up to three decimals). */
@Composable
internal fun MetricField(label: String, value: String, keyboard: KeyboardType, signed: Boolean = false, step: Double = 1.0, onValueChange: (String) -> Unit) {
    MetricStepper(
        label = label,
        value = value,
        onValueChange = { typed ->
            val text = halfWidth(typed)
            val allowed = if (signed) Regex("""-?\d*""") else Regex("""\d*([.,]\d{0,3})?""")
            if (text.matches(allowed)) onValueChange(text)
        },
        keyboardType = keyboard,
        decimals = !signed,
        step = step,
        // A distance may go below zero; a load may not.
        min = if (signed) null else 0.0,
        modifier = Modifier.fillMaxWidth().padding(top = KalSpace.s),
    )
}

/** Full-width digits, point and minus, as typed on a Japanese or Chinese keyboard, as the plain ones. */
private fun halfWidth(text: String): String =
    text.map { if (it in '０'..'９') '0' + (it - '０') else if (it == '．') '.' else if (it == '－') '-' else it }.joinToString("")
