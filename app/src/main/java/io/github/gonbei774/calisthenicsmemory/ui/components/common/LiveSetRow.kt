package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.ui.design.component.rowShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.data.EditableSet
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorSet
import io.github.gonbei774.calisthenicsmemory.util.kgStringToG
import io.github.gonbei774.calisthenicsmemory.util.kgText

/**
 * A set of the workout just done, to check before it is saved. [left] is the other side of a one-sided
 * set, whose right side is [right]. Only what is changed is written back: a cleared load or distance is
 * none, and a mark covers both sides. A cleared count is noted in [empties], which the screen's save
 * button follows.
 */
@Composable
fun LiveSetRow(
    number: Int,
    right: EditableSet?,
    left: EditableSet?,
    fields: SetFields,
    empties: EmptyCounts,
    modifier: Modifier = Modifier,
    onChanged: () -> Unit = {},
) {
    var shown by remember(right, left) { mutableStateOf(editorSet(right, left, fields.unilateral, empties)) }
    val sets = listOfNotNull(right, left)
    val skipped = sets.isNotEmpty() && sets.all { it.isSkipped }
    val previous = if (fields.unilateral) {
        if (right?.previousValue == null && left?.previousValue == null) null
        else "${right?.previousValue ?: "–"}/${left?.previousValue ?: "–"}"
    } else {
        right?.previousValue?.toString()
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = rowShape(),
        color = if (skipped) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(KalSpace.m), verticalArrangement = Arrangement.spacedBy(KalSpace.xs)) {
            SetRow(number, shown, fields, onChange = { new ->
                writeBack(shown, new, right, left, empties)
                shown = new
                onChanged()
            })
            if (skipped) Text(stringResource(R.string.skipped_label), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (previous != null) Text(stringResource(R.string.previous_value_format, previous), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The sets whose count field is empty. It lives above the list, so a row scrolled away stays empty
 * and still holds back saving.
 */
@Stable
class EmptyCounts {
    // By identity: a set is a data class that changes while it is in here.
    private val sets = mutableStateListOf<EditableSet>()
    val none: Boolean get() = sets.isEmpty()
    operator fun contains(set: EditableSet) = sets.any { it === set }

    /** Takes what was typed into [set]'s count: a number is written to it, anything else is empty. */
    fun type(set: EditableSet, text: String) {
        val count = text.toIntOrNull()
        sets.removeAll { it === set }
        if (count == null) sets.add(set) else set.actualValue = count
    }
}

private fun editorSet(right: EditableSet?, left: EditableSet?, unilateral: Boolean, empties: EmptyCounts) = EditorSet(
    value = if (right != null && right in empties) "" else right?.actualValue?.toString() ?: "0",
    valueLeft = when {
        !unilateral || (left != null && left in empties) -> ""
        else -> left?.actualValue?.toString() ?: "0"
    },
    distanceCm = right?.distanceCm?.toString() ?: "",
    weightKg = right?.weightG?.let { kgText(it) } ?: "",
    assistanceKg = right?.assistanceG?.let { kgText(it) } ?: "",
    distanceLeftCm = left?.distanceCm?.toString() ?: "",
    weightLeftKg = left?.weightG?.let { kgText(it) } ?: "",
    assistanceLeftKg = left?.assistanceG?.let { kgText(it) } ?: "",
    warmUp = (right ?: left)?.isWarmUp == true,
    effortLeft = (right ?: left)?.effortLeft,
)

private fun writeBack(old: EditorSet, new: EditorSet, right: EditableSet?, left: EditableSet?, empties: EmptyCounts) {
    if (new.value != old.value) right?.let { empties.type(it, new.value) }
    if (new.valueLeft != old.valueLeft) left?.let { empties.type(it, new.valueLeft) }
    if (new.distanceCm != old.distanceCm) right?.distanceCm = new.distanceCm.trim().toIntOrNull()
    if (new.distanceLeftCm != old.distanceLeftCm) left?.distanceCm = new.distanceLeftCm.trim().toIntOrNull()
    if (new.weightKg != old.weightKg) right?.weightG = kgStringToG(new.weightKg)
    if (new.weightLeftKg != old.weightLeftKg) left?.weightG = kgStringToG(new.weightLeftKg)
    if (new.assistanceKg != old.assistanceKg) right?.assistanceG = kgStringToG(new.assistanceKg)
    if (new.assistanceLeftKg != old.assistanceLeftKg) left?.assistanceG = kgStringToG(new.assistanceLeftKg)
    if (new.warmUp != old.warmUp) listOfNotNull(right, left).forEach { it.isWarmUp = new.warmUp }
    if (new.effortLeft != old.effortLeft) listOfNotNull(right, left).forEach { it.effortLeft = new.effortLeft }
}
