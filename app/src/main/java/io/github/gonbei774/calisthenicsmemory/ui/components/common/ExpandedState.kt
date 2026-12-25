package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.gonbei774.calisthenicsmemory.R

/** Says whether a row that opens and closes is open: its arrow alone tells a screen reader nothing. */
@Composable
fun Modifier.expandedState(expanded: Boolean): Modifier {
    val state = stringResource(if (expanded) R.string.whats_new_expanded else R.string.whats_new_collapsed)
    return semantics { stateDescription = state }
}
