package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * The app's one bottom sheet. A sheet collects input or offers choices (a dialog only asks yes or
 * no, a screen edits an object). With a [title] it reads as a heading; the content is the caller's, which
 * owns its own padding and scrolling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismissRequest, modifier = modifier, sheetState = sheetState) {
        if (title != null) {
            Text(
                title,
                Modifier.fillMaxWidth().padding(horizontal = Spacing.l).padding(bottom = Spacing.s).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
        }
        content()
    }
}
