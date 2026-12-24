package io.github.gonbei774.calisthenicsmemory.ui.components.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.motion.KalMotion
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import kotlin.math.abs

/** How a series is drawn, so that two of them never differ by colour alone (docs/ux.md). */
internal enum class ChartInk { Solid, Dashed, Faded, Outlined, Hatched }

/** What sits on a point: nothing, a dot, a dot with the medal ring of a personal best, a hollow ring or a large dot. */
internal enum class ChartMark { None, Dot, Best, Hollow, Filled }

internal enum class ChartPath { None, Step, Straight }

/** A point; [x] runs from the start edge and [y] from the baseline, both 0 to 1. One with a [label] can be read by touch. */
internal class ChartPoint(val x: Float, val y: Float, val label: String? = null, val mark: ChartMark = ChartMark.Dot)

internal class ChartLine(
    val points: List<ChartPoint>,
    val color: Color,
    val path: ChartPath = ChartPath.Step,
    val ink: ChartInk = ChartInk.Solid,
)

/** A bar [y] high, 0 to 1. */
internal class ChartBar(val y: Float, val color: Color, val ink: ChartInk = ChartInk.Solid, val best: Boolean = false)

/** The bars that stand together, and what touching them reads. Slots share the width evenly. */
internal class ChartSlot(val bars: List<ChartBar>, val label: String? = null)

/** A text on an axis, [at] 0 to 1 of the way along it. */
internal class ChartLabel(val at: Float, val text: String)

internal class ChartKey(val label: String, val color: Color, val ink: ChartInk = ChartInk.Solid)

/** The plot's height inside a [ChartCard]. */
internal val ChartHeight = 240.dp

/** A chart's question, its newest value in words, the chart, and its key (docs/ux.md). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChartCard(title: String, latest: String?, keys: List<ChartKey> = emptyList(), chart: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = cs.surfaceContainerLow) {
        Column(Modifier.padding(Spacing.l), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = cs.onSurface)
                if (latest != null) Text(latest, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
            chart()
            if (keys.isNotEmpty()) {
                FlowRow(Modifier.align(Alignment.CenterHorizontally), horizontalArrangement = Arrangement.spacedBy(Spacing.l)) {
                    keys.forEach { key ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                            Canvas(Modifier.size(Spacing.m)) {
                                if (key.ink == ChartInk.Dashed) {
                                    drawLine(key.color, Offset(0f, center.y), Offset(size.width, center.y), 3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 2.dp.toPx())))
                                } else {
                                    drawInk(Path().apply { addRect(Rect(Offset.Zero, size)) }, key.color, key.ink)
                                }
                            }
                            Text(key.label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The one chart of the app (docs/ux.md): lines, bars or both on the same axes. The caller scales its
 * values to 0..1, writes the labels and says in [modifier] what a screen reader hears; this gives every chart
 * the same look, the mirrored axes of a right-to-left language, the draw-in on first appearance, and tap or
 * drag for the nearest value. Bars scroll sideways when they would be thinner than 8 dp, newest first in view.
 */
@Composable
internal fun Chart(
    modifier: Modifier = Modifier,
    lines: List<ChartLine> = emptyList(),
    slots: List<ChartSlot> = emptyList(),
    xLabels: List<ChartLabel> = emptyList(),
    yLabels: List<ChartLabel> = emptyList(),
    /** A second scale at the end edge. */
    endLabels: List<ChartLabel> = emptyList(),
    /** Names the start scale once, above its labels. */
    unit: String? = null,
    /** A line across the plot at this height. */
    reference: Float? = null,
) {
    val cs = MaterialTheme.colorScheme
    val medal = LocalKalColors.current.medal
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val style = MaterialTheme.typography.bodySmall.copy(color = cs.onSurfaceVariant)
    val chipStyle = MaterialTheme.typography.bodySmall.copy(color = cs.inverseOnSurface)
    val measurer = rememberTextMeasurer()
    fun measured(labels: List<ChartLabel>) = labels.map { it.at to measurer.measure(it.text, style) }
    val along = measured(xLabels)
    val start = measured(yLabels)
    val end = measured(endLabels)
    val unitText = unit?.let { measurer.measure(it, style) }

    val inset = with(density) { INSET.toPx() }
    val halfLine = (start + end).maxOfOrNull { it.second.size.height / 2f } ?: 0f
    val top = maxOf(inset, halfLine) + (unitText?.size?.height ?: 0)
    val bottom = maxOf(inset, halfLine) + (along.maxOfOrNull { it.second.size.height } ?: 0)

    val targets = lines.flatMap { it.points }.filter { it.label != null } + slots.mapIndexedNotNull { i, slot ->
        slot.label?.let { ChartPoint((i + 0.5f) / slots.size, slot.bars.maxOfOrNull { bar -> bar.y } ?: 0f, it) }
    }
    val currentTargets by rememberUpdatedState(targets)
    // Other data on the chart: what was being read is gone.
    val selected = remember(targets.map { it.label }) { mutableStateOf<Int?>(null) }
    val haptic = LocalHapticFeedback.current // design-guard: allow haptics because this is the one tick of every chart

    // Drawn on once, when the chart first appears; not again for new data or after scrolling back to it.
    val motion = motionEnabled()
    var appeared by rememberSaveable { mutableStateOf(false) }
    val reveal = remember { Animatable(if (appeared || !motion) 1f else 0f) }
    val revealMillis = DRAW_MILLIS + STAGGER_MILLIS * (slots.size - 1).coerceIn(0, STAGGERED - 1)
    LaunchedEffect(Unit) {
        appeared = true
        if (reveal.value < 1f) reveal.animateTo(1f, tween(revealMillis, easing = LinearEasing)) // design-guard: allow motion because 16.2 sets this duration
    }
    // The last bars follow one another; those before them, usually scrolled out of view, start together.
    fun drawn(slot: Int = 0): Float {
        if (reveal.value >= 1f) return 1f
        val wait = STAGGER_MILLIS * (slot - (slots.size - STAGGERED).coerceAtLeast(0)).coerceAtLeast(0)
        return KalMotion.Emphasized.transform(((reveal.value * revealMillis - wait) / DRAW_MILLIS).coerceIn(0f, 1f))
    }

    Row(modifier) {
        if (start.isNotEmpty()) ChartScale(start, unitText, top, bottom, beforePlot = true)
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            val thinnest = MIN_BAR * (slots.maxOfOrNull { it.bars.size } ?: 0) + Spacing.s
            val needed = thinnest * slots.size + INSET * 2
            val scrolls = slots.isNotEmpty() && needed > maxWidth
            val scroll = rememberScrollState()
            if (scrolls) LaunchedEffect(scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
            fun x(at: Float, width: Float): Float = (inset + at * (width - 2 * inset)).let { if (rtl) width - it else it }
            fun select(px: Float, width: Float) {
                val nearest = currentTargets.indices.minByOrNull { abs(x(currentTargets[it].x, width) - px) } ?: return
                if (nearest != selected.value) {
                    selected.value = nearest
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }
            }
            Canvas(
                Modifier
                    .then(if (scrolls) Modifier.horizontalScroll(scroll) else Modifier)
                    .width(if (scrolls) needed else maxWidth)
                    .fillMaxHeight()
                    .pointerInput(rtl, selected) { detectTapGestures { select(it.x, size.width.toFloat()) } }
                    .then(if (scrolls) Modifier else Modifier.pointerInput(rtl, selected) { detectHorizontalDragGestures { change, _ -> select(change.position.x, size.width.toFloat()) } }),
            ) {
                val base = size.height - bottom
                val height = base - top
                fun at(point: ChartPoint) = Offset(x(point.x, size.width), base - point.y * height)

                start.forEach { (at, _) -> drawLine(cs.outline, Offset(0f, base - at * height), Offset(size.width, base - at * height), 1.dp.toPx(), alpha = 0.3f) }
                drawLine(cs.outline, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
                reference?.let { drawLine(cs.outline, Offset(0f, base - it * height), Offset(size.width, base - it * height), 2.dp.toPx()) }

                val slotWidth = (size.width - 2 * inset) / slots.size.coerceAtLeast(1)
                slots.forEachIndexed { i, slot ->
                    val count = slot.bars.size.coerceAtLeast(1)
                    val width = ((slotWidth - Spacing.s.toPx()) / count).coerceIn(MIN_BAR.toPx(), MAX_BAR.toPx())
                    val first = x((i + 0.5f) / slots.size, size.width) - width * count / 2
                    slot.bars.forEachIndexed { b, bar ->
                        if (bar.y <= 0f) return@forEachIndexed
                        val left = first + width * (if (rtl) count - 1 - b else b)
                        val y = base - bar.y * height * drawn(i)
                        val r = CornerRadius((width / 2).coerceAtMost(Spacing.s.toPx()))
                        drawInk(Path().apply { addRoundRect(RoundRect(left, y, left + width, base, r, r, CornerRadius.Zero, CornerRadius.Zero)) }, bar.color, bar.ink)
                        if (bar.best) drawChartMark(Offset(left + width / 2, y), ChartMark.Best, bar.color, cs.surfaceContainerLow, medal)
                    }
                }

                val seen = size.width * drawn()
                clipRect(left = if (rtl) size.width - seen else 0f, right = if (rtl) size.width else seen) {
                    lines.forEach { line ->
                        if (line.path != ChartPath.None && line.points.isNotEmpty()) {
                            val path = Path()
                            line.points.forEachIndexed { i, point ->
                                val to = at(point)
                                when {
                                    i == 0 -> path.moveTo(to.x, to.y)
                                    // A step line holds the last value across the gap, then rises.
                                    line.path == ChartPath.Step -> { path.lineTo(to.x, at(line.points[i - 1]).y); path.lineTo(to.x, to.y) }
                                    else -> path.lineTo(to.x, to.y)
                                }
                            }
                            val dash = if (line.ink == ChartInk.Dashed) PathEffect.dashPathEffect(floatArrayOf(12.dp.toPx(), 8.dp.toPx())) else null
                            drawPath(path, line.color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash))
                        }
                        line.points.forEach { drawChartMark(at(it), it.mark, line.color, cs.surfaceContainerLow, medal) }
                    }
                }

                // A label that would touch one already there is left out.
                var free = 0f
                along.sortedBy { x(it.first, size.width) }.forEach { (at, text) ->
                    val left = (x(at, size.width) - text.size.width / 2f).coerceIn(0f, (size.width - text.size.width).coerceAtLeast(0f))
                    if (left >= free) {
                        drawText(text, topLeft = Offset(left, size.height - text.size.height))
                        free = left + text.size.width + Spacing.s.toPx()
                    }
                }

                selected.value?.let { targets.getOrNull(it) }?.let { point ->
                    val dot = at(point)
                    drawCircle(cs.primary, 7.dp.toPx(), dot)
                    val pad = Spacing.s.toPx()
                    val text = measurer.measure(point.label.orEmpty(), chipStyle, constraints = Constraints(maxWidth = (size.width - 2 * pad).toInt().coerceAtLeast(1)))
                    val chip = Size(text.size.width + 2 * pad, text.size.height + pad)
                    val corner = Offset((dot.x - chip.width / 2).coerceIn(0f, (size.width - chip.width).coerceAtLeast(0f)), (dot.y - chip.height - Spacing.m.toPx()).coerceAtLeast(0f))
                    drawRoundRect(cs.inverseSurface, corner, chip, CornerRadius(Spacing.m.toPx()))
                    drawText(text, topLeft = corner + Offset(pad, pad / 2))
                }
            }
        }
        if (end.isNotEmpty()) ChartScale(end, null, top, bottom, beforePlot = false)
    }
}

/** The values beside the plot; they stay put while bars scroll. */
@Composable
private fun ChartScale(labels: List<Pair<Float, TextLayoutResult>>, unit: TextLayoutResult?, top: Float, bottom: Float, beforePlot: Boolean) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val widest = maxOf(labels.maxOf { it.second.size.width }, unit?.size?.width ?: 0)
    Canvas(Modifier.width(with(LocalDensity.current) { widest.toDp() } + Spacing.xs).fillMaxHeight()) {
        // The texts end at the plot, whichever side of it they are on.
        fun left(text: TextLayoutResult) = if (beforePlot != rtl) size.width - Spacing.xs.toPx() - text.size.width else Spacing.xs.toPx()
        unit?.let { drawText(it, topLeft = Offset(left(it), 0f)) }
        val base = size.height - bottom
        var free = Float.MAX_VALUE
        labels.sortedBy { it.first }.forEach { (at, text) ->
            val y = base - at * (base - top) - text.size.height / 2f
            if (y + text.size.height <= free) {
                drawText(text, topLeft = Offset(left(text), y))
                free = y
            }
        }
    }
}

/** 45 degree lines filling [path]; a caller that draws scaled divides [width] and [step] back. */
internal fun DrawScope.hatch(path: Path, color: Color, width: Float, step: Float) {
    val bounds = path.getBounds()
    clipPath(path) {
        var x = bounds.left - bounds.height
        while (x < bounds.right) {
            drawLine(color, Offset(x, bounds.bottom), Offset(x + bounds.height, bounds.top), strokeWidth = width)
            x += step
        }
    }
}

private fun DrawScope.drawInk(path: Path, color: Color, ink: ChartInk) {
    when (ink) {
        ChartInk.Solid, ChartInk.Dashed -> drawPath(path, color)
        ChartInk.Faded -> drawPath(path, color, alpha = 0.5f)
        ChartInk.Outlined -> drawPath(path, color, style = Stroke(2.dp.toPx()))
        ChartInk.Hatched -> {
            hatch(path, color, width = 1.dp.toPx(), step = 6.dp.toPx())
            drawPath(path, color, style = Stroke(1.5.dp.toPx()))
        }
    }
}

/** One [mark], for the chart and for a legend beside it. */
internal fun DrawScope.drawChartMark(at: Offset, mark: ChartMark, color: Color, surface: Color, medal: Color) {
    when (mark) {
        ChartMark.None -> Unit
        ChartMark.Dot -> drawCircle(color, 4.dp.toPx(), at)
        ChartMark.Best -> {
            drawCircle(color, 4.dp.toPx(), at)
            drawCircle(medal, 9.dp.toPx(), at, style = Stroke(2.dp.toPx()))
        }
        ChartMark.Hollow -> {
            drawCircle(surface, 5.dp.toPx(), at)
            drawCircle(color, 4.dp.toPx(), at, style = Stroke(2.dp.toPx()))
        }
        ChartMark.Filled -> drawCircle(color, 5.dp.toPx(), at)
    }
}

/** Room round the plot, so a mark at its edge is whole. */
private val INSET = 10.dp
private val MIN_BAR = 8.dp
private val MAX_BAR = 24.dp
private const val DRAW_MILLIS = 500
private const val STAGGER_MILLIS = 20
private const val STAGGERED = 12
