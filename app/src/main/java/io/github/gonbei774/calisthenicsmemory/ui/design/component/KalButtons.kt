package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons

enum class ButtonSize(val height: Dp) { Small(40.dp), Medium(56.dp) }

@Composable
private fun ButtonContent(label: String, icon: ImageVector?) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(KalSpace.xs))
    }
    Text(label, style = MaterialTheme.typography.labelLarge)
}

private fun ButtonSize.padding(): PaddingValues = PaddingValues(horizontal = if (this == ButtonSize.Small) KalSpace.m else KalSpace.l)

/** The one primary action of a view. Presses morph the shape (Material 3 Expressive). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, size: ButtonSize = ButtonSize.Medium, enabled: Boolean = true) =
    Button(onClick = onClick, modifier = modifier.heightIn(min = size.height), enabled = enabled, shapes = ButtonDefaults.shapes(), contentPadding = size.padding()) { ButtonContent(label, icon) }

/** A secondary action beside a primary. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalTonalButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, size: ButtonSize = ButtonSize.Medium, enabled: Boolean = true) =
    FilledTonalButton(onClick = onClick, modifier = modifier.heightIn(min = size.height), enabled = enabled, shapes = ButtonDefaults.shapes(), contentPadding = size.padding()) { ButtonContent(label, icon) }

/** A low-emphasis action with a visible boundary: Material's own outline is only a divider colour. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalOutlinedButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, size: ButtonSize = ButtonSize.Medium, enabled: Boolean = true) =
    OutlinedButton(
        onClick = onClick, modifier = modifier.heightIn(min = size.height), enabled = enabled, shapes = ButtonDefaults.shapes(),
        border = if (enabled) ButtonDefaults.outlinedButtonBorder(true).copy(brush = SolidColor(LocalKalColors.current.border)) else ButtonDefaults.outlinedButtonBorder(false),
        contentPadding = size.padding(),
    ) { ButtonContent(label, icon) }

/** Dialog actions and "See all". */
@Composable
fun KalTextButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) =
    TextButton(onClick, modifier.heightIn(min = ButtonSize.Small.height), enabled) { ButtonContent(label, icon) }

/** Delete and discard. The label always names the object ("Delete program") and a confirmation or undo follows. Never filled with the primary colour. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalDestructiveButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    val scheme = MaterialTheme.colorScheme
    // On a light page the pale error container is no darker than the surfaces around it.
    val light = scheme.surface.luminance() > 0.5f
    Button(
        onClick = onClick, modifier = modifier.heightIn(min = ButtonSize.Medium.height), enabled = enabled, shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(containerColor = if (light) scheme.error else scheme.errorContainer, contentColor = if (light) scheme.onError else scheme.onErrorContainer),
        contentPadding = ButtonSize.Medium.padding(),
    ) { ButtonContent(label, icon) }
}

/** A 48 dp target with a 40 dp look; [description] is required because an icon alone says nothing to a screen reader. */
@Composable
fun KalIconButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    IconButton(onClick, modifier.size(KalSpace.minTarget).semantics { contentDescription = description }, enabled) { Icon(icon, contentDescription = null) }

/** An on/off action that is not a setting, such as "Warm-up set". Checked shows a check and a squarer shape: never colour alone. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalToggleButton(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    ToggleButton(checked = checked, onCheckedChange = onCheckedChange, modifier = modifier.heightIn(min = ButtonSize.Small.height), enabled = enabled, shapes = ToggleButtonDefaults.shapesFor(ButtonSize.Small.height)) {
        if (checked) { Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.size(KalSpace.xs)) }
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
