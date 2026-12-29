package io.github.gonbei774.calisthenicsmemory.ui.components.common

import io.github.gonbei774.calisthenicsmemory.ui.screens.SyncAwareAlertDialog
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalDestructiveButton

import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R

/**
 * Asks before throwing something away that cannot come back cheaply: a program, an exercise with
 * history, a group. Say what is lost in [message]. Low-stakes deletes (a to-do, one weight, one set)
 * do not ask: they delete at once and offer Undo ([showUndo]). A dialog asks yes or no and holds no form.
 */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmLabel: String = stringResource(R.string.delete),
) {
    SyncAwareAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            KalDestructiveButton(confirmLabel, onConfirm)
        },
        dismissButton = { KalOutlinedButton(stringResource(R.string.cancel), onDismiss) },
    )
}

/** Leaving an editor with changes: Discard is the destructive choice, Keep editing the way back. */
@Composable
fun DiscardDialog(onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    SyncAwareAlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(stringResource(R.string.discard_changes_title)) },
        text = { Text(stringResource(R.string.discard_changes_message)) },
        confirmButton = {
            KalDestructiveButton(stringResource(R.string.discard), onDiscard)
        },
        dismissButton = { KalOutlinedButton(stringResource(R.string.keep_editing), onKeepEditing) },
    )
}
