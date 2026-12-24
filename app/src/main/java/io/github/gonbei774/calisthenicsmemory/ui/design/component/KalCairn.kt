package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import androidx.compose.material3.MaterialTheme

/** What one stone stands for (docs/ux.md). */
/** [Next] is the outline of the set still to come, in the live workout's pile. */
enum class StoneKind { Work, WarmUp, PersonalBest, Skipped, Next }

/** One stone: [seed] fixes its shape and lean so a cairn never shuffles; [fill] is value over target, 0.7 to 1. */
@Immutable
data class StoneSpec(val seed: Long, val kind: StoneKind, val fill: Float = 1f)

/** A stone's width by how close its set came to the target: 70 to 100 %, and full without a target. */
fun stoneFill(value: Int, target: Int?): Float = if (target == null || target <= 0) 1f else (value.toFloat() / target).coerceIn(0.7f, 1f)

enum class CairnSize(val stone: Dp) { Mini(6.dp), Small(18.dp), Medium(28.dp), Large(40.dp) }

/** The tallest the pile in a workout's header grows (docs/ux.md); more stones make each smaller. */
val HeaderCairnHeight = 96.dp

/** The height of each of [count] stones: [size]'s own, or less so the pile stays within [maxHeight]. */
fun cairnStone(size: CairnSize, count: Int, maxHeight: Dp): Dp =
    if (maxHeight == Dp.Unspecified) size.stone else minOf(size.stone, maxHeight / (0.84f * (count.coerceAtLeast(1) - 1) + 1.1f))

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val StoneShapes: List<RoundedPolygon> by lazy {
    listOf(MaterialShapes.Cookie4Sided, MaterialShapes.Cookie7Sided, MaterialShapes.Oval, MaterialShapes.Puffy, MaterialShapes.Bun)
        .map { it.normalized() }
}

/** The week strip's and calendar's pebbles keep their first look (docs/ux.md). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val PebbleShapes: List<RoundedPolygon> by lazy {
    listOf(MaterialShapes.Circle, MaterialShapes.Cookie4Sided, MaterialShapes.Pill, MaterialShapes.Bun, MaterialShapes.Circle, MaterialShapes.Pill)
        .map { it.normalized() }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val BurstShape: RoundedPolygon by lazy { MaterialShapes.SoftBurst.normalized() }

/** The unit outline of the stone [seed] stands for, so a stone in flight has the shape it lands with. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun stonePath(seed: Long, personalBest: Boolean): Path =
    (if (personalBest) BurstShape else StoneShapes[Math.floorMod(seed, StoneShapes.size.toLong()).toInt()]).toPath()

/**
 * The signature: every completed set is a stone in a small balanced pile. Work stones are filled,
 * warm-up stones outlined, a personal best is a gold burst, a skipped set no stone but a short dash. The
 * pile is never the only record; [description] is what a screen reader says (it carries the counts).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalCairn(
    stones: List<StoneSpec>,
    description: String,
    modifier: Modifier = Modifier,
    cairnSize: CairnSize = CairnSize.Medium,
    /** A tall pile shrinks to fit this height instead of growing past it. */
    maxHeight: Dp = Dp.Unspecified,
    /** An empty pile draws one outlined stone, unless the caller says nothing should show yet. */
    placeholder: Boolean = true,
    /** How many stones from the bottom give way under one that lands, by 2 dp times [dip]. */
    dipped: Int = 0,
    dip: () -> Float = { 0f },
) {
    val colors = LocalKalColors.current
    // toPath is composable (it remembers), so the unit paths are made here and copied while drawing.
    val pebbles = cairnSize == CairnSize.Mini
    val stonePaths = (if (pebbles) PebbleShapes else StoneShapes).map { it.toPath() }
    val burstPath = BurstShape.toPath()
    val gap = MaterialTheme.colorScheme.background
    val count = stones.size.coerceAtLeast(1)
    val stone = cairnStone(cairnSize, count, maxHeight)
    val canvasWidth = stone * 2.4f
    val canvasHeight = stone * 0.84f * (count - 1) + stone * 1.1f
    Canvas(
        modifier
            .width(canvasWidth)
            .height(canvasHeight)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        val s = stone.toPx()
        val line = (s * 0.07f).coerceAtLeast(1f)
        val shapes = if (placeholder) stones.ifEmpty { listOf(StoneSpec(0, StoneKind.WarmUp)) } else stones
        shapes.forEachIndexed { i, spec ->
            val burst = spec.kind == StoneKind.PersonalBest
            // Stones get narrower as the pile rises; the seed gives each a little character, the same on every draw.
            val variety = 0.92f + (spec.seed % 3).toInt() * 0.06f
            val w = if (burst) s * 1.15f else s * (1.5f - 0.1f * i).coerceAtLeast(0.95f) * variety * spec.fill.coerceIn(0.7f, 1f)
            val h = if (burst) s * 1.15f else s
            val lean = ((spec.seed % 7).toInt() - 3) * s * 0.03f
            val cx = size.width / 2f + lean
            val cy = size.height - s * 0.55f - i * s * 0.84f + if (i < dipped) 2.dp.toPx() * dip() else 0f
            // A few degrees either way, fixed by the seed, so the pile looks placed by hand; a best sits level.
            val turn = if (burst || pebbles) 0f else ((spec.seed % 5).toInt() - 2) * 4f
            val unit = if (burst) burstPath else stonePaths[(spec.seed % stonePaths.size).toInt().coerceAtLeast(0)]
            val path = Path().apply { addPath(unit) }
            path.transform(Matrix().apply { translate(cx, cy); rotateZ(turn); scale(w, h); translate(-0.5f, -0.5f) })
            when (spec.kind) {
                StoneKind.Work, StoneKind.PersonalBest -> {
                    drawPath(path, if (burst) colors.medal else colors.stoneFill)
                    drawPath(path, gap, style = Stroke(line))
                }
                StoneKind.WarmUp -> drawPath(path, colors.stoneWarmUp, style = Stroke(line * 1.4f))
                // No stone, only a dash that keeps its place in the stack, so the count stays honest.
                StoneKind.Skipped -> drawLine(colors.border, Offset(cx - s * 0.3f, cy), Offset(cx + s * 0.3f, cy), strokeWidth = 2.dp.toPx())
                // Dashed, so the set still to come is not taken for a warm-up done.
                StoneKind.Next -> drawPath(path, colors.border, style = Stroke(line * 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.2f, s * 0.15f))))
            }
        }
    }
}
