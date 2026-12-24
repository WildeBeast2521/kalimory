package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice

/** Progress's view switch (Calendar, List, Graph). ProgressTabRowTest checks every language. */
@Composable
internal fun ProgressTabRow(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    KalConnectedChoice(titles, selected, onSelect, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
}
