package io.github.gonbei774.calisthenicsmemory.ui.design.color

import androidx.compose.material3.ColorScheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.MIN_TEXT_CONTRAST
import io.github.gonbei774.calisthenicsmemory.ui.theme.contrastRatio

private const val MIN_MARK_CONTRAST = 3.0

/**
 * Whether every text colour reads on what it sits on and [ColorScheme.primary] shows on the page. Some phones
 * make wallpaper schemes that fail this; the theme then keeps the brand colours (docs/ux.md).
 */
internal fun ColorScheme.isLegible(): Boolean = listOf(
    onPrimary to primary, onPrimaryContainer to primaryContainer,
    onSecondary to secondary, onSecondaryContainer to secondaryContainer,
    onTertiary to tertiary, onTertiaryContainer to tertiaryContainer,
    onError to error, onErrorContainer to errorContainer,
    onBackground to background, inverseOnSurface to inverseSurface,
    onSurface to surface, onSurface to surfaceContainerHighest,
    onSurfaceVariant to surface, onSurfaceVariant to surfaceContainerHighest,
).all { (text, back) -> contrastRatio(text, back) >= MIN_TEXT_CONTRAST } && contrastRatio(primary, surface) >= MIN_MARK_CONTRAST
