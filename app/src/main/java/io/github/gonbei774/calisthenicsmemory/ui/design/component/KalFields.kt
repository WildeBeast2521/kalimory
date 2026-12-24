package io.github.gonbei774.calisthenicsmemory.ui.design.component

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import kotlinx.coroutines.delay

/** State of a rung on a [KalLadder]. */
enum class RungState { Reached, Current, Ahead }

/** One step of a progression: its name, a short summary and where the person stands on it. */
data class LadderRung(val name: String, val summary: String?, val state: RungState, val description: String, val inLibrary: Boolean = false, val inLibraryDescription: String? = null, val open: Boolean = false)

/**
 * The vertical form of the stepline (docs/ux.md): one row per step, a tread marker on the
 * left, the current step expanded through [expanded]. Every rung is tappable and none looks disabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalLadder(
    rungs: List<LadderRung>,
    onRungClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    expanded: @Composable (Int) -> Unit = {},
) {
    val colors = LocalKalColors.current
    KalListGroup(count = rungs.size, modifier = modifier) { index, shapes ->
        val rung = rungs[index]
        Column(Modifier.semantics { contentDescription = rung.description }) {
            KalListRow(
                headline = rung.name,
                shapes = shapes,
                onClick = { onRungClick(index) },
                supporting = rung.summary,
                trailing = if (rung.inLibrary) { { Icon(AppIcons.Check, contentDescription = rung.inLibraryDescription, tint = MaterialTheme.colorScheme.primary) } } else null,
                leading = {
                    Box(
                        Modifier.size(24.dp)
                            .then(
                                when (rung.state) {
                                    RungState.Reached -> Modifier.padding(2.dp).background(colors.workNumeral, CircleShape)
                                    RungState.Current -> Modifier.background(colors.workNumeral, CircleShape)
                                    RungState.Ahead -> Modifier.padding(2.dp).border(2.dp, colors.border, CircleShape)
                                },
                            ),
                    )
                },
            )
            if (rung.state == RungState.Current || rung.open) expanded(index)
        }
    }
}

/**
 * The one snackbar: inverse surface, one action, 8 seconds when it offers Undo and 4 otherwise;
 * with a screen reader on, one with an action stays until dismissed.
 */
@Composable
fun KalSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) = SnackbarHost(state, modifier) { data ->
    val context = LocalContext.current
    Snackbar(data)
    LaunchedEffect(data) {
        val withAction = data.visuals.actionLabel != null
        // A screen reader user needs the time it takes to reach Undo, so it stays until swiped away.
        val talkBack = (context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager).isTouchExplorationEnabled
        if (withAction && talkBack) return@LaunchedEffect
        delay(if (withAction) 8_000L else 4_000L)
        data.dismiss()
    }
}

/** Shows [message] with the right length for its kind; returns true when the action was used. */
suspend fun SnackbarHostState.showKal(message: String, actionLabel: String? = null): Boolean =
    showSnackbar(message, actionLabel, duration = SnackbarDuration.Indefinite) == SnackbarResult.ActionPerformed

/**
 * An outlined text field: the label stays above, errors and limits go in the supporting text.
 * A numeric field takes "," as well as "." for the decimal mark.
 */
@Composable
fun KalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
) {
    val numeric = keyboardType == KeyboardType.Decimal
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(if (numeric) it.replace(',', '.') else it) },
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        supportingText = supporting?.let { { Text(it) } },
        isError = isError,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    )
}

/** A setting that leads to another screen. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalSettingLink(label: String, shapes: ListItemShapes, onClick: () -> Unit, modifier: Modifier = Modifier, supporting: String? = null) =
    KalListRow(label, shapes, onClick, modifier, supporting, trailing = { Icon(AppIcons.Forward, contentDescription = null) })

/** "Ready for the next step": a chip that pulses once when it appears, and not at all when animations are off. */
@Composable
fun KalReadyChip(label: String, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(1f) }
    val motion = motionEnabled()
    LaunchedEffect(Unit) {
        if (motion) {
            scale.animateTo(1.1f, tween(180))
            scale.animateTo(1f, spring(dampingRatio = 0.5f))
        }
    }
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value },
    ) {
        Row(Modifier.padding(horizontal = KalSpace.m, vertical = KalSpace.xs), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(KalSpace.xs)) {
            Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
