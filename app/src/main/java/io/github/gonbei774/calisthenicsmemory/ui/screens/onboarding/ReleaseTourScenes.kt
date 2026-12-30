package io.github.gonbei774.calisthenicsmemory.ui.screens.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.gonbei774.calisthenicsmemory.data.TourVisual
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

private class ScenePalette(val base: Color, val soft: Color, val accent: Color, val cool: Color = Color.Unspecified)

/**
 * A miniature of a feature, drawn in the theme's colours so it follows Light, Dark, AMOLED and right
 * to left. [progress] runs 0 to 1: the tour loops it, and a static page (reduced motion, tests)
 * passes 1. It carries no text and is hidden from TalkBack: the page's words say everything.
 */
@Composable
internal fun TourScene(visual: TourVisual, progress: Float, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val palette = ScenePalette(colors.outlineVariant, colors.primaryContainer, colors.primary, colors.tertiary)
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(2.4f)
            .clip(MaterialTheme.shapes.large)
            .background(colors.surfaceContainerHigh)
            .clearAndSetSemantics {},
    ) {
        Canvas(Modifier.fillMaxSize().padding(Spacing.l)) {
            when (visual) {
                TourVisual.SUPERSET -> superset(palette, progress)
                TourVisual.TARGET_WHY -> targetWhy(palette, progress)
                TourVisual.CLIMB -> climb(palette, progress)
                TourVisual.EXERCISE_PAGE -> tiles(palette, progress)
                TourVisual.WEEKLY_REVIEW -> bars(palette, progress)
                TourVisual.BODY_MAP -> body(palette, progress)
                TourVisual.YEAR -> year(palette, progress)
                TourVisual.EQUIPMENT -> equipment(palette, progress)
                TourVisual.BODY_WEIGHT -> weight(palette, progress)
                TourVisual.EFFORT -> effort(palette, progress)
                TourVisual.NEW_LOOK -> newLook(palette, progress)
                TourVisual.FOLDER_SYNC -> folderSync(palette, progress)
            }
        }
    }
}

private fun DrawScope.round(color: Color, x: Float, y: Float, w: Float, h: Float) =
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(minOf(w, h) * 0.3f))

/** Rungs of a ladder fill one after another, from the bottom left up. */
/** Two exercises taking turns: A, B, A, B, appearing one after the other. */
private fun DrawScope.superset(p: ScenePalette, t: Float) {
    repeat(4) { i ->
        val fill = (t * 4.5f - i).coerceIn(0f, 1f)
        val high = i % 2 == 0
        round(lerp(p.base, if (high) p.accent else p.soft, fill), size.width * (0.04f + 0.24f * i), size.height * if (high) 0.15f else 0.5f, size.width * 0.2f, size.height * 0.35f)
    }
}

/** A target bar, then the lines that say why it was suggested. */
private fun DrawScope.targetWhy(p: ScenePalette, t: Float) {
    round(p.accent, 0f, 0f, size.width * 0.45f * t.coerceAtLeast(0.2f), size.height * 0.3f)
    listOf(0.75f, 0.55f).forEachIndexed { i, w ->
        val fill = (t * 3f - 1f - i).coerceIn(0f, 1f)
        round(lerp(p.base, p.soft, fill), 0f, size.height * (0.5f + 0.25f * i), size.width * w, size.height * 0.14f)
    }
}

private fun DrawScope.climb(p: ScenePalette, t: Float) {
    repeat(5) { i ->
        val fill = (t * 5.5f - i).coerceIn(0f, 1f)
        round(lerp(p.base, p.accent, fill), size.width * (0.04f + 0.17f * i), size.height * (0.78f - 0.17f * i), size.width * 0.28f, size.height * 0.16f)
    }
}

/** Three tiles whose bars rise: a best, a count, a recent day. */
private fun DrawScope.tiles(p: ScenePalette, t: Float) {
    val heights = floatArrayOf(0.5f, 0.85f, 0.65f)
    heights.forEachIndexed { i, high ->
        val x = size.width * (0.02f + 0.33f * i)
        val w = size.width * 0.29f
        round(p.soft, x, 0f, w, size.height)
        val bar = size.height * 0.7f * high * t
        round(p.accent, x + w * 0.25f, size.height * 0.85f - bar, w * 0.5f, bar)
    }
}

/** A week of bars growing, Monday to Sunday. */
private fun DrawScope.bars(p: ScenePalette, t: Float) {
    val heights = floatArrayOf(0.45f, 0.75f, 0.1f, 0.6f, 0.9f, 0.3f, 0.65f)
    val slot = size.width / heights.size
    heights.forEachIndexed { i, high ->
        val bar = (size.height * high * t).coerceAtLeast(size.height * 0.04f)
        round(if (high < 0.2f) p.base else p.accent, slot * i + slot * 0.2f, size.height - bar, slot * 0.6f, bar)
    }
}

/** A plain figure whose regions fill in: worked, recovering, untouched. */
private fun DrawScope.body(p: ScenePalette, t: Float) {
    val cx = size.width / 2
    val unit = size.height / 10
    fun region(from: Float, to: Float) = lerp(p.base, p.accent, ((t - from) / (to - from)).coerceIn(0f, 1f))
    drawCircle(p.base, unit * 0.9f, Offset(cx, unit * 1f))
    round(region(0f, 0.4f), cx - unit * 1.2f, unit * 2.2f, unit * 2.4f, unit * 3.2f)
    round(region(0.3f, 0.7f), cx - unit * 2.6f, unit * 2.3f, unit * 1.0f, unit * 3f)
    round(region(0.3f, 0.7f), cx + unit * 1.6f, unit * 2.3f, unit * 1.0f, unit * 3f)
    round(region(0.6f, 1f), cx - unit * 1.2f, unit * 5.6f, unit * 1.1f, unit * 4.2f)
    round(region(0.6f, 1f), cx + unit * 0.1f, unit * 5.6f, unit * 1.1f, unit * 4.2f)
}

/** One square per day, darker for more sets, appearing from the left. */
private fun DrawScope.year(p: ScenePalette, t: Float) {
    val cols = 16
    val rows = 7
    val cell = minOf(size.width / cols, size.height / rows)
    val left = (size.width - cell * cols) / 2
    for (c in 0 until cols) for (r in 0 until rows) {
        val level = ((c * 7 + r) * 37 % 5) / 4f
        val shown = c.toFloat() / cols < t * 1.05f
        val color = if (shown) lerp(p.base, p.accent, level) else p.base
        round(color, left + c * cell + cell * 0.08f, r * cell + cell * 0.08f, cell * 0.84f, cell * 0.84f)
    }
}

/** Boxes get ticked, and the rows that need other things fade away. */
private fun DrawScope.equipment(p: ScenePalette, t: Float) {
    val row = size.height / 4
    repeat(4) { i ->
        val owned = i < 2
        val ticked = owned && t > 0.15f * (i + 1)
        val fade = if (owned) 0f else t
        val tone = lerp(p.base, Color.Transparent, fade * 0.8f)
        round(if (ticked) p.accent else tone, 0f, row * i + row * 0.15f, row * 0.7f, row * 0.7f)
        round(if (owned) p.soft else tone, row, row * i + row * 0.25f, size.width * (0.7f - 0.1f * i), row * 0.5f)
    }
}

/** A line of weigh-ins draws itself left to right. */
private fun DrawScope.weight(p: ScenePalette, t: Float) {
    val ys = floatArrayOf(0.7f, 0.62f, 0.66f, 0.5f, 0.55f, 0.4f)
    val pts = ys.mapIndexed { i, y -> Offset(size.width * i / (ys.size - 1), size.height * y) }
    drawLine(p.base, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = size.height * 0.02f)
    val reach = t * (pts.size - 1)
    for (i in 0 until pts.size - 1) {
        val part = (reach - i).coerceIn(0f, 1f)
        if (part > 0f) {
            val end = Offset(pts[i].x + (pts[i + 1].x - pts[i].x) * part, pts[i].y + (pts[i + 1].y - pts[i].y) * part)
            drawLine(p.accent, pts[i], end, strokeWidth = size.height * 0.05f, cap = StrokeCap.Round)
        }
    }
    pts.forEachIndexed { i, o -> if (reach >= i) drawCircle(p.accent, size.height * 0.05f, o) }
}

/** Five choices with the chosen one moving along. */
private fun DrawScope.effort(p: ScenePalette, t: Float) {
    val chosen = (t * 4.99f).toInt()
    val slot = size.width / 5
    repeat(5) { i ->
        val on = i == chosen
        drawCircle(if (on) p.accent else p.base, size.height * if (on) 0.2f else 0.12f, Offset(slot * i + slot / 2, size.height / 2))
    }
}

/** The work ring in ember beside the rest ring in glacier, the second filling as the first empties. */
private fun DrawScope.newLook(p: ScenePalette, t: Float) {
    val radius = size.height * 0.36f
    val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = radius * 0.22f, cap = StrokeCap.Round)
    fun ring(cx: Float, color: Color, share: Float) {
        drawCircle(p.base, radius, Offset(cx, size.height / 2), style = stroke)
        drawArc(color, -90f, 360f * share, false, Offset(cx - radius, size.height / 2 - radius), Size(radius * 2, radius * 2), style = stroke)
    }
    // The ember ring keeps an arc at the end, the frame reduced motion shows.
    ring(size.width * 0.3f, p.accent, 1f - 0.65f * t)
    ring(size.width * 0.7f, p.cool, t)
}

/** Two phones and the folder between them: a set made on either one reaches the other. */
private fun DrawScope.folderSync(p: ScenePalette, t: Float) {
    val w = size.width * 0.18f
    listOf(0f to p.accent, size.width - w to p.cool).forEach { (x, own) ->
        round(p.soft, x, 0f, w, size.height)
        round(own, x + w * 0.18f, size.height * 0.18f, w * 0.64f, size.height * 0.16f)
    }
    round(p.base, size.width * 0.38f, size.height * 0.24f, size.width * 0.1f, size.height * 0.18f)
    round(p.base, size.width * 0.38f, size.height * 0.34f, size.width * 0.24f, size.height * 0.44f)
    // Each phone's set crosses to the other one.
    round(p.accent, size.width * 0.02f * 1.6f + (size.width - w) * t, size.height * 0.46f, w * 0.64f, size.height * 0.16f)
    round(p.cool, size.width - w * 0.82f - (size.width - w) * t, size.height * 0.68f, w * 0.64f, size.height * 0.16f)
}
