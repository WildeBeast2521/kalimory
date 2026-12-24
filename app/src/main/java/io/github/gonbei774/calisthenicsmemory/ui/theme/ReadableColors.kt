package io.github.gonbei774.calisthenicsmemory.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** WCAG's floor for normal text. */
const val MIN_TEXT_CONTRAST = 4.5

/** WCAG contrast ratio between two colours, from 1 (none) to 21 (black on white). */
fun contrastRatio(a: Color, b: Color): Double {
    val la = a.luminance() + 0.05
    val lb = b.luminance() + 0.05
    return (maxOf(la, lb) / minOf(la, lb)).toDouble()
}
