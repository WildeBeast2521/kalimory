package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult

/**
 * Tells what was just removed and offers to take it back. Returns true when Undo was tapped. The
 * caller hides the item at once, calls this, and deletes for real only when it returns false (the
 * snackbar timed out or was dismissed); a crash inside that window keeps the item, the safe side.
 */
suspend fun SnackbarHostState.showUndo(message: String, undoLabel: String): Boolean {
    currentSnackbarData?.dismiss()
    return showSnackbar(message = message, actionLabel = undoLabel, duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed
}
