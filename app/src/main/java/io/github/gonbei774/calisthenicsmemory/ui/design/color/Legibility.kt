package io.github.gonbei774.calisthenicsmemory.ui.design.color

import androidx.compose.material3.ColorScheme
import io.github.gonbei774.calisthenicsmemory.ui.theme.MIN_TEXT_CONTRAST
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.ContrastLevel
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

/** This colour, pulled towards black or white until it reaches [ratio] on [back]. */
private fun Color.pushedOn(back: Color, ratio: Double): Color {
    val end = if (contrastRatio(Color.Black, back) >= contrastRatio(Color.White, back)) Color.Black else Color.White
    var colour = this
    var step = 0
    while (contrastRatio(colour, back) < ratio && step < 20) colour = lerp(this, end, ++step / 20f)
    return colour
}

/**
 * Wallpaper colours at the chosen contrast (docs/ux.md). Android makes them at one level (before 14) or at
 * the system's, so the app's own Medium and High push text, accents and lines further from the page.
 */
internal fun ColorScheme.withContrast(level: ContrastLevel): ColorScheme {
    if (level == ContrastLevel.Standard) return this
    val high = level == ContrastLevel.High
    val text = if (high) 11.0 else 7.0
    val line = if (high) 7.0 else 4.5
    // The surface nearest in tone to what is drawn on it, so the others only do better.
    val page = surfaceContainerHighest
    val accent = primary.pushedOn(page, text)
    val second = secondary.pushedOn(page, text)
    val third = tertiary.pushedOn(page, text)
    val wrong = error.pushedOn(page, text)
    // A filled container's text is pushed first; where even black or white falls short, the fill moves away too.
    fun filled(fill: Color, on: Color): Pair<Color, Color> {
        val ink = on.pushedOn(fill, text)
        return fill.pushedOn(ink, text) to ink
    }
    val (firstFill, onFirstFill) = filled(primaryContainer, onPrimaryContainer)
    val (secondFill, onSecondFill) = filled(secondaryContainer, onSecondaryContainer)
    val (thirdFill, onThirdFill) = filled(tertiaryContainer, onTertiaryContainer)
    val (wrongFill, onWrongFill) = filled(errorContainer, onErrorContainer)
    return copy(
        primary = accent,
        onPrimary = onPrimary.pushedOn(accent, text),
        secondary = second,
        onSecondary = onSecondary.pushedOn(second, text),
        tertiary = third,
        onTertiary = onTertiary.pushedOn(third, text),
        error = wrong,
        onError = onError.pushedOn(wrong, text),
        primaryContainer = firstFill,
        onPrimaryContainer = onFirstFill,
        secondaryContainer = secondFill,
        onSecondaryContainer = onSecondFill,
        tertiaryContainer = thirdFill,
        onTertiaryContainer = onThirdFill,
        errorContainer = wrongFill,
        onErrorContainer = onWrongFill,
        onBackground = onBackground.pushedOn(background, text),
        onSurface = onSurface.pushedOn(page, if (high) 15.0 else 11.0),
        onSurfaceVariant = onSurfaceVariant.pushedOn(page, text),
        outline = outline.pushedOn(page, line),
        outlineVariant = outlineVariant.pushedOn(page, if (high) 4.5 else 3.0),
    )
}
