package io.github.gonbei774.calisthenicsmemory.ui.design.color

import androidx.compose.material3.ColorScheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.MIN_TEXT_CONTRAST
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.github.gonbei774.calisthenicsmemory.ui.theme.contrastRatio

private const val MIN_MARK_CONTRAST = 3.0

/** Whether every text colour reads on what it sits on and [ColorScheme.primary] shows on the page. */
internal fun ColorScheme.isLegible(): Boolean = listOf(
    onPrimary to primary, onPrimaryContainer to primaryContainer,
    onSecondary to secondary, onSecondaryContainer to secondaryContainer,
    onTertiary to tertiary, onTertiaryContainer to tertiaryContainer,
    onError to error, onErrorContainer to errorContainer,
    onBackground to background, inverseOnSurface to inverseSurface,
    onSurface to surface, onSurface to surfaceContainerHighest,
    onSurfaceVariant to surface, onSurfaceVariant to surfaceContainerHighest,
).all { (text, back) -> contrastRatio(text, back) >= MIN_TEXT_CONTRAST } && contrastRatio(primary, surface) >= MIN_MARK_CONTRAST

/** This text colour if it reads on [back], else black or white, whichever reads better. */
private fun Color.readableOn(back: Color): Color = when {
    contrastRatio(this, back) >= MIN_TEXT_CONTRAST -> this
    contrastRatio(Color.Black, back) >= contrastRatio(Color.White, back) -> Color.Black
    else -> Color.White
}

/**
 * Wallpaper colours with whatever cannot be read put right (docs/ux.md): some phones make a pair or two too
 * faint. Only those colours change, so one weak pair does not cost the person their wallpaper colours.
 */
internal fun ColorScheme.withReadableColors(): ColorScheme {
    // An accent as pale as the page is pulled towards the page's text colour until it shows.
    var accent = primary
    var step = 0
    while (contrastRatio(accent, surface) < MIN_MARK_CONTRAST && step < 10) accent = lerp(primary, onSurface.readableOn(surface), ++step / 10f)
    return copy(
        primary = accent,
        onPrimary = onPrimary.readableOn(accent),
        onPrimaryContainer = onPrimaryContainer.readableOn(primaryContainer),
        onSecondary = onSecondary.readableOn(secondary),
        onSecondaryContainer = onSecondaryContainer.readableOn(secondaryContainer),
        onTertiary = onTertiary.readableOn(tertiary),
        onTertiaryContainer = onTertiaryContainer.readableOn(tertiaryContainer),
        onError = onError.readableOn(error),
        onErrorContainer = onErrorContainer.readableOn(errorContainer),
        onBackground = onBackground.readableOn(background),
        inverseOnSurface = inverseOnSurface.readableOn(inverseSurface),
        onSurface = onSurface.readableOn(surface).readableOn(surfaceContainerHighest),
        onSurfaceVariant = onSurfaceVariant.readableOn(surfaceContainerHighest).readableOn(surface),
    )
}
