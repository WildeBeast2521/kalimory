package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A row of chips that scrolls sideways. Its far edge fades into [fade] while more lie beyond it, so a chip
 * cut by the screen reads as "scroll for more" and not as a fault.
 */
fun Modifier.fadingHorizontalScroll(state: ScrollState, fade: Color): Modifier =
    drawWithContent {
        drawContent()
        if (!state.canScrollForward) return@drawWithContent
        val width = 32.dp.toPx()
        val rtl = layoutDirection == LayoutDirection.Rtl
        val start = if (rtl) width else size.width - width
        val end = if (rtl) 0f else size.width
        drawRect(
            Brush.horizontalGradient(listOf(fade.copy(alpha = 0f), fade), startX = start, endX = end),
            topLeft = Offset(if (rtl) 0f else size.width - width, 0f),
            size = Size(width, size.height),
        )
    }.horizontalScroll(state)
