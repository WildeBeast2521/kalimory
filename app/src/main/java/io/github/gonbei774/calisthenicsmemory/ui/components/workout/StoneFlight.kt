package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import io.github.gonbei774.calisthenicsmemory.ui.design.component.stonePath
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Matrix
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Set complete (docs/ux.md): a stone leaves the Done button and drops into the cairn. The
 * cairn registers its slot as [target]; a screen calls [launch] where the set is saved. The layer lives
 * in [WorkoutPhaseHost], so the flight carries on across the step change that follows the save. A personal
 * best lands as its own stone and then turns into the medal burst, drawn by [StoneBurst] in the cairn.
 */
@Stable
class StoneFlight {
    var target by mutableStateOf<Offset?>(null)
    var inFlight by mutableStateOf(false)
        private set
    var personalBest by mutableStateOf(false)
        private set
    /** Counts arrivals: the cairn squashes once for each. */
    var landings by mutableIntStateOf(0)
        private set
    /** Where the main button last was, in window coordinates; the stone leaves from there. */
    var source: Offset = Offset.Zero
    /** Which stone is coming, set by the cairn it flies to. */
    var stoneSeed by mutableLongStateOf(0L)
    /** The height of a stone in the cairn it flies to. */
    var stoneSize by mutableStateOf(0.dp)
    /** True from a personal best's landing until the cairn draws the finished burst itself. */
    var bursting by mutableStateOf(false)
        private set
    internal val burst = Animatable(0f)
    internal var from by mutableStateOf(Offset.Zero)
    internal var token by mutableIntStateOf(0)

    /** [from] is the button's centre in window coordinates. */
    fun launch(from: Offset, personalBest: Boolean = false) {
        if (target == null) return
        this.from = from
        this.personalBest = personalBest
        bursting = false
        inFlight = true
        token++
    }

    /** The stone touches the pile, which squashes; a best stays held back while it turns into the burst. */
    internal suspend fun land(burstSpec: FiniteAnimationSpec<Float>?) {
        landings++
        if (personalBest && burstSpec != null) {
            burst.snapTo(0f)
            bursting = true
            burst.animateTo(1f, burstSpec)
            bursting = false
        }
        inFlight = false
    }
}

val LocalStoneFlight = staticCompositionLocalOf<StoneFlight?> { null }

/** The stone in the air. It is only drawn while [StoneFlight.inFlight]. */
@Composable
internal fun StoneFlightLayer(flight: StoneFlight) {
    val progress = remember { Animatable(0f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val motion = motionEnabled()
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val burstSpec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(flight.token) {
        if (flight.token == 0) return@LaunchedEffect
        if (!motion) { flight.land(null); return@LaunchedEffect }
        progress.snapTo(0f)
        progress.animateTo(1f, spec)
        flight.land(burstSpec)
    }
    val colors = LocalKalColors.current
    val shape = stonePath(flight.stoneSeed, personalBest = false)
    Canvas(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInWindow() }) {
        val to = flight.target
        if (!flight.inFlight || flight.bursting || to == null) return@Canvas
        val start = flight.from - origin
        val end = to - origin
        // A quadratic curve whose apex is 64 dp above the straight line.
        val control = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f - 128.dp.toPx())
        val t = progress.value.coerceIn(0f, 1f)
        val u = 1f - t
        val p = Offset(u * u * start.x + 2f * u * t * control.x + t * t * end.x, u * u * start.y + 2f * u * t * control.y + t * t * end.y)
        val size = u * 48.dp.toPx() + t * STONE_WIDTH * flight.stoneSize.toPx()
        // A best leans on the way, and turns back level while it becomes the burst.
        val turn = if (flight.personalBest) BURST_TURN * t else 0f
        val stone = Path().apply { addPath(shape) }
        stone.transform(Matrix().apply { translate(p.x, p.y); rotateZ(turn); scale(size, size / STONE_WIDTH); translate(-0.5f, -0.5f) })
        drawPath(stone, colors.workNumeral)
    }
}

/**
 * The landed stone turns into the medal burst on top of the pile, shape, colour and
 * a 30° turn together, and ends exactly as KalCairn draws a best.
 */
@Composable
internal fun StoneBurst(flight: StoneFlight, stone: Dp, modifier: Modifier = Modifier) {
    val plain = stonePath(flight.stoneSeed, personalBest = false)
    val best = stonePath(flight.stoneSeed, personalBest = true)
    val from = remember(plain) { stoneOutline(plain) }
    val to = remember(best) { stoneOutline(best) }
    val colors = LocalKalColors.current
    val edge = MaterialTheme.colorScheme.background
    Canvas(modifier) {
        // The spring overshoots: that may swing the turn, never the shape or the colour.
        val t = flight.burst.value.coerceIn(0f, 1f)
        val s = stone.toPx()
        val at = topStoneCentre(size.width, s, flight.stoneSeed)
        val path = blendedOutline(from, to, t)
        path.transform(
            Matrix().apply {
                translate(at.x, at.y)
                rotateZ(BURST_TURN * (1f - flight.burst.value))
                scale(s * ((1f - t) * STONE_WIDTH + t * BURST_SIZE), s * ((1f - t) + t * BURST_SIZE))
            },
        )
        drawPath(path, lerp(colors.workNumeral, colors.medal, t))
        drawPath(path, edge, style = Stroke((s * 0.07f).coerceAtLeast(1f) * t))
    }
}

/** Where KalCairn draws the middle of its top stone, from the pile's top left corner. */
internal fun topStoneCentre(width: Float, stone: Float, seed: Long): Offset =
    Offset(width / 2f + ((seed % 7).toInt() - 3) * stone * 0.03f, stone * 0.55f)

/** How far a unit outline is from its middle, at even angles all the way round. */
internal fun stoneOutline(path: Path): FloatArray {
    // Measured large: a curve only one pixel wide counts as a few straight lines.
    val large = Path().apply { addPath(path); transform(Matrix().apply { scale(MEASURED_AT, MEASURED_AT) }) }
    val measure = PathMeasure().apply { setPath(large, forceClosed = true) }
    val radii = FloatArray(OUTLINE_POINTS)
    // Many more samples than angles, so no angle is skipped.
    val samples = OUTLINE_POINTS * 8
    for (i in 0 until samples) {
        val p = measure.getPosition(measure.length * i / samples) / MEASURED_AT - Offset(0.5f, 0.5f)
        val turn = atan2(p.y, p.x) / (2 * PI) + 1.0
        radii[(turn * OUTLINE_POINTS).roundToInt() % OUTLINE_POINTS] = p.getDistance()
    }
    return radii
}

/** The outline [t] of the way between two of [stoneOutline]'s, around the origin. */
internal fun blendedOutline(from: FloatArray, to: FloatArray, t: Float): Path = Path().apply {
    for (i in from.indices) {
        val radius = from[i] + (to[i] - from[i]) * t
        val angle = 2 * PI * i / from.size
        val x = radius * cos(angle).toFloat()
        val y = radius * sin(angle).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

private const val OUTLINE_POINTS = 160
private const val MEASURED_AT = 200f
private const val BURST_TURN = -30f
/** A stone's width and a burst's size in the pile, in stone heights. */
private const val STONE_WIDTH = 4f / 3f
private const val BURST_SIZE = 1.15f
