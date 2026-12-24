package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListRow
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalListGroup
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The programs, or the interval programs, to start one straight from the Start menu. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun StartPickerSheet(title: String, choices: List<Pair<Long, String>>, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    KalSheet(onDismiss = onDismiss, title = title) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            KalListGroup(choices.size) { index, shapes ->
                val (id, name) = choices[index]
                KalListRow(name, shapes, { onDismiss(); onPick(id) })
            }
        }
    }
}
