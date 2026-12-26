package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.animation.core.Animatable
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.motion.KalMotion
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled

/** The sets of an exercise as segments: done filled, the current one swept half full, what is ahead outlined. */
@Composable
fun KalSetSegments(total: Int, done: Int, description: String, modifier: Modifier = Modifier) {
    val colors = LocalKalColors.current
    val border = colors.border
    // One sweep into the current segment; it then rests, as nothing but the ring moves for ever.
    val sweep = remember(done) { Animatable(0f) }
    val motion = motionEnabled()
    LaunchedEffect(done) {
        if (motion) sweep.animateTo(0.5f, KalMotion.landing()) else sweep.snapTo(0.5f)
    }
    Row(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }, horizontalArrangement = Arrangement.spacedBy(KalSpace.xxs)) {
        repeat(total) { i ->
            val seg = Modifier.weight(1f).height(8.dp)
            when {
                i < done -> Box(seg.background(colors.workNumeral, CircleShape))
                i == done -> Canvas(seg) {
                    val round = CornerRadius(size.height / 2)
                    drawRoundRect(colors.workTrack, cornerRadius = round)
                    val filled = size.width * sweep.value.coerceIn(0f, 1f)
                    val start = if (layoutDirection == LayoutDirection.Rtl) size.width - filled else 0f
                    drawRoundRect(colors.workNumeral, Offset(start, 0f), Size(filled, size.height), round)
                }
                else -> Canvas(seg) { drawRoundRect(border, cornerRadius = CornerRadius(size.height / 2), style = Stroke(1.dp.toPx())) }
            }
        }
    }
}

/**
 * A horizontal stepline: a line that rises in steps. Steps you have reached are filled, the one you
 * are on is marked, and steps ahead are drawn at full strength with an outline. Nothing is locked,
 * so no step looks disabled. It rises toward the end edge, so it mirrors in right-to-left layouts.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalStepline(
    steps: Int, reached: Int, current: Int, description: String, modifier: Modifier = Modifier,
    /** The next rung is ready to try: its tread fills with ember once, as the card appears. */
    sweep: Boolean = false,
) {
    val motion = motionEnabled()
    val filled = remember { Animatable(if (sweep && motion) 0f else 1f) }
    val spec = MaterialTheme.motionScheme.slowEffectsSpec<Float>()
    LaunchedEffect(sweep) { filled.animateTo(1f, spec) }
    val colors = LocalKalColors.current
    val border = colors.border
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.height(48.dp).fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        if (steps <= 0) return@Canvas
        val stone = Size(14.dp.toPx(), 10.dp.toPx())
        // 6 dp a step, less when a long chain would not leave the stone room above the last tread.
        val rise = minOf(6.dp.toPx(), (size.height - stone.height - 4.dp.toPx()) / steps)
        val tread = size.width / steps
        val climbed = maxOf(reached, current + 1).coerceIn(0, steps)
        fun x(value: Float) = if (rtl) size.width - value else value
        fun y(step: Int) = size.height - 2.dp.toPx() - rise * step
        // While it fills, the tread being swept is drawn as still ahead, with the ember growing along it.
        val solid = if (sweep && filled.value < 1f && climbed > 0) climbed - 1 else climbed
        stepline(0, solid, steps, tread, ::x, ::y, colors.workNumeral, 4.dp.toPx(), rise / 2)
        stepline(solid, steps, steps, tread, ::x, ::y, border, 2.dp.toPx(), rise / 2)
        if (solid < climbed) {
            drawLine(colors.workNumeral, Offset(x(tread * solid), y(solid)), Offset(x(tread * (solid + filled.value)), y(solid)), 4.dp.toPx(), StrokeCap.Round)
        }
        if (current in 0 until steps) {
            val centre = x(tread * (current + 0.5f))
            drawOval(colors.workNumeral, Offset(centre - stone.width / 2, y(current) - stone.height - 2.dp.toPx()), stone)
        }
    }
}

/** Treads [from] until [to] of a line that rises one step at a time, with its corners rounded. */
private fun DrawScope.stepline(
    from: Int, to: Int, steps: Int, tread: Float, x: (Float) -> Float, y: (Int) -> Float, color: Color, width: Float, corner: Float,
) {
    if (from >= to) return
    val path = Path().apply {
        // The riser belongs to the tread it climbs to, so one colour never ends in a nub against the next.
        if (from > 0) {
            moveTo(x(tread * from), y(from - 1))
            lineTo(x(tread * from), y(from))
        } else {
            moveTo(x(0f), y(0))
        }
        for (i in from until to) {
            lineTo(x(tread * (i + 1)), y(i))
            if (i < to - 1) lineTo(x(tread * (i + 1)), y(i + 1))
        }
    }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, pathEffect = PathEffect.cornerPathEffect(corner)))
}

/** The stepline motif as a decorative divider (docs/ux.md): it counts nothing. */
@Composable
fun KalStepDivider(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.outlineVariant
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.height(12.dp).fillMaxWidth()) {
        val treads = 6
        val line = 2.dp.toPx()
        val rise = (size.height - 2 * line) / (treads - 1)
        stepline(0, treads, treads, size.width / treads, { if (rtl) size.width - it else it }, { size.height - line - rise * it }, color, line, rise / 2)
    }
}
