package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp

/**
 * What the colours mean in training, on top of the Material roles, so the same state always looks
 * the same: spruce is done, brass is now, a cool stone is rest, and the track is what is still
 * ahead. Crimson is only for destructive actions and warnings, never for a muscle or a state.
 * Every value derives from the colour scheme, so it follows dynamic colour and Light, Dark and AMOLED.
 */
object TrainingColors {
    /** Work that is finished. Also the main action. */
    val done: Color @Composable get() = MaterialTheme.colorScheme.primary

    /** The set, step or countdown that is happening now. */
    val now: Color @Composable get() = MaterialTheme.colorScheme.tertiary

    /** Rest between sets. */
    val rest: Color @Composable get() = MaterialTheme.colorScheme.restTone()

    /** What is still ahead: an unfilled rung. The outline variant shows on the page and on a tinted card alike. */
    val ahead: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant

    /** A muscle shade from 0 (not worked) to 3 (the most), as a spruce ramp over the body colour. */
    @Composable
    fun muscle(level: Int): Color = MaterialTheme.colorScheme.muscleShade(level)
}

/** Slate for rest, in Light and Dark. Mixed with the scheme's secondary so it stays quiet and follows dynamic colour. */
private val RestSlateLight = Color(0xFF3F657D)
private val RestSlateDark = Color(0xFF9CBFD6)

/**
 * Rest is cooler than the secondary stone green, so a rest dial no longer looks like a disabled
 * one, and stays far from brass (now) and spruce (done). Reaches 4.5:1 on every surface (TrainingColorsTest).
 */
internal fun ColorScheme.restTone(): Color {
    val dark = background.luminanceIsLow()
    return lerp(secondary, if (dark) RestSlateDark else RestSlateLight, 0.5f)
}

private fun Color.luminanceIsLow() = (red * 0.2126f + green * 0.7152f + blue * 0.0722f) < 0.5f

/** The fill for a muscle shade 0..3, shared by the body map, the volume map and the legend. */
internal fun ColorScheme.muscleShade(level: Int): Color {
    val body = surfaceContainerHighest
    return when (level.coerceIn(0, 3)) {
        0 -> body
        1 -> primary.copy(alpha = 0.3f).compositeOver(body)
        2 -> primary.copy(alpha = 0.6f).compositeOver(body)
        else -> primary
    }
}
