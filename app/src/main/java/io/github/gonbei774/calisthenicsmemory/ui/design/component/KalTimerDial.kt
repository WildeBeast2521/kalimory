package io.github.gonbei774.calisthenicsmemory.ui.design.component

import kotlin.math.hypot
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalCompactStage
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FitText
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.shortWindow
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.motion.KalMotion
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled

/** Warm while you work, cool while you rest; the phase name is always written as well (docs/ux.md). */
enum class DialPhase { Work, Rest }

/**
 * How lively the ring's wave is: it is full while a clock runs and flat when it stops, and its
 * drift speed carries the state, so "nearly there" is speed, not depth (docs/ux.md).
 */
enum class WaveLevel(val amplitude: Float, val speed: Dp) {
    Calm(1f, 30.dp), Ready(1f, 56.dp), Working(1f, 56.dp), Push(1f, 88.dp), Flat(0f, 0.dp),
}

/** The widest a ring grows, on a tablet; on a phone its share of the screen decides (see dialSize). */
val DialMaxSize = 440.dp

/** The least share of the ring worth drawing as unfilled track: about two stroke widths. */
private const val SHORTEST_TRACK = 0.07f

/** The breathing guide's glow: how faint it gets on the out-breath, and its least strength on the in-breath. */
private const val BREATH_REST = 0.15f
private const val BREATH_PEAK = 0.5f

/** Where a dial puts its words: above and under it, in one line under it, or in one line kept even when empty, so its ring sits at one height from phase to phase. */
enum class DialSlots { AsNeeded, Below, KeptBelow }

val LocalDialSlots = compositionLocalOf { DialSlots.AsNeeded }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun dialWordsStyle(): TextStyle =
    if (LocalCompactStage.current) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLargeEmphasized

/** The height of the line of words kept under a dial. */
@Composable
fun dialWordsHeight(): Dp = with(LocalDensity.current) { dialWordsStyle().lineHeight.toDp() }

/**
 * The type size at which [text] fills a ring this wide without touching its wave: the diagonal of the
 * digits, in ems of the hero numeral, is 70 % of the ring. One digit is sized as two, so 10 to 9 does not jump.
 */
fun dialNumeralSize(ring: Dp, text: String): Dp {
    val colons = text.count { it == ':' }
    val width = maxOf(2, text.length - colons) * 0.46f + colons * 0.24f
    return ring * (0.7f / hypot(width, 0.74f))
}

/**
 * The living ring: a thick wavy ring that ripples while the clock runs, with a soft glow in the phase
 * colour on dark screens. The wave and glow only add to what the numeral and the words already say.
 *
 * [progress] is read only while drawing, so a running clock redraws without recomposing. [finalSecond]
 * is 3, 2, 1 in the last seconds and gives each a small swell. Paused, finished and overtime states
 * are flat and still; tapping the dial calls [onClick] (pause or resume).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KalTimerDial(
    progress: () -> Float,
    numeral: String,
    numeralSpokenAs: String,
    phaseLabel: String?,
    targetLabel: String?,
    spokenState: String,
    phase: DialPhase,
    modifier: Modifier = Modifier,
    maxRing: Dp = DialMaxSize,
    level: WaveLevel = WaveLevel.Working,
    paused: Boolean = false,
    overtime: Boolean = false,
    finalSecond: Int? = null,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    /** The breathing guide: the glow slowly swells and settles, a 10 s breath, instead of a separate ring. */
    breathing: Boolean = false,
) {
    val colors = LocalKalColors.current
    val scheme = MaterialTheme.colorScheme
    val motion = motionEnabled()
    val work = phase == DialPhase.Work
    val arc = when { paused -> scheme.outline; work -> colors.workNumeral; else -> colors.restNumeral }
    val track = if (work) colors.workTrack else colors.restTrack
    val content = if (work) colors.workContent else colors.restContent
    val wave = if (paused || overtime) WaveLevel.Flat else level
    // The library compares this lambda by identity, so it is remembered per level. It must not depend on
    // the progress: the wave starts travelling only if it has a height when the ring first appears, and a
    // countdown first appears full.
    val amplitude = remember(wave) { { _: Float -> wave.amplitude } }
    val pulse = remember { Animatable(1f) }
    val breathTransition = rememberInfiniteTransition(label = "breath")
    val breath: State<Float> = if (breathing && motion) breathTransition.animateFloat(
        initialValue = BREATH_REST, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = 10_000
                BREATH_REST at 0
                1f at 5_000 using FastOutSlowInEasing
                BREATH_REST at 10_000 using FastOutSlowInEasing
            },
        ),
        label = "breath glow",
    ) else remember { mutableFloatStateOf(1f) }
    LaunchedEffect(finalSecond) {
        if (finalSecond != null && motion) {
            pulse.snapTo(1.04f)
            pulse.animateTo(1f, tween(KalMotion.PulseMillis, easing = KalMotion.EmphasizedDecelerate))
        }
    }
    // The breathing guide was asked for, so it shows in Light and at raised contrast too, which have no glow of their own.
    val peak = if (breathing && motion) maxOf(colors.bloomPeakAlpha, BREATH_PEAK) else colors.bloomPeakAlpha
    val bloomPeak = peak * when { paused -> 0f; overtime -> 0.5f; else -> 1f }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(KalSpace.xs)) {
        // On a short phone the two labels share one line under the ring, so the ring gets the height.
        val slots = LocalDialSlots.current
        val oneLine = phaseLabel != null && targetLabel != null && shortWindow()
        if (slots == DialSlots.AsNeeded && !oneLine && phaseLabel != null) Text(phaseLabel, style = MaterialTheme.typography.titleLargeEmphasized, color = content, textAlign = TextAlign.Center)
        BoxWithConstraints(
            Modifier
                .widthIn(max = maxRing)
                .fillMaxWidth()
                .aspectRatio(1f)
                .semantics(mergeDescendants = true) {
                    contentDescription = spokenState
                    stateDescription = spokenState
                    progressBarRangeInfo = ProgressBarRangeInfo(progress().coerceIn(0f, 1f), 0f..1f)
                }
                .then(if (onClick != null) Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else Modifier)
                .drawWithCache {
                    val r = size.minDimension / 2f
                    // The same soft glow as ever, but it ends at the ring's centre line, so nothing glows outside the squiggle.
                    val stroke = (size.minDimension * 0.07f).coerceIn(9.dp.toPx(), 16.dp.toPx())
                    val edge = ((r - stroke) / r).coerceIn(0.5f, 0.95f)
                    val fade = stroke / r
                    val end = (edge + 0.6f * fade).coerceAtMost(1f)
                    val brush = Brush.radialGradient(0.6f * edge to Color.Transparent, (edge - 0.4f * fade) to arc, end to Color.Transparent, center = Offset(size.width / 2f, size.height / 2f), radius = r)
                    onDrawBehind {
                        // The pulse is read here, in draw, so the last seconds never recompose the screen.
                        val alpha = 0.8f * breath.value * (bloomPeak + (pulse.value - 1f) / 0.04f * 0.08f * (if (bloomPeak > 0f) 1f else 0f)).coerceIn(0f, 1f)
                        if (alpha > 0f) drawCircle(brush, radius = r * end, alpha = alpha)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val ring = minOf(maxWidth, maxHeight)
            // The stroke thins only on a very small dial; a dial under 260 dp shortens the
            // wavelength so it keeps its nine lobes instead of turning into a blob.
            val strokeDp = (ring * 0.07f).coerceIn(9.dp, 16.dp)
            // Just after the start the unfilled piece is shorter than the ring is thick and shows as a lump,
            // so it is not drawn until it reads as an arc.
            val stub by remember(progress) { derivedStateOf { progress() > 1f - SHORTEST_TRACK && progress() < 1f } }
            CircularWavyProgressIndicator(
                progress = progress,
                modifier = Modifier.size(ring).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }.clearAndSetSemantics { testTag = "dialRing" },
                color = arc,
                trackColor = if (stub) Color.Transparent else track,
                stroke = Stroke(with(LocalDensity.current) { strokeDp.toPx() }, cap = StrokeCap.Round),
                trackStroke = Stroke(with(LocalDensity.current) { strokeDp.toPx() }, cap = StrokeCap.Round),
                amplitude = amplitude,
                wavelength = minOf(88.dp, ring * 0.34f),
                waveSpeed = if (motion) wave.speed else 0.dp,
            )
            if (overtime) Box(Modifier.align(Alignment.TopCenter).size(width = 4.dp, height = 24.dp).background(content))
            // The numeral rolls like every other one; it sizes to the ring and to how many characters it has.
            val rollSize = with(LocalDensity.current) { dialNumeralSize(ring, numeral).toSp() }
            KalRollingText(
                digits = numeral,
                role = NumeralRole.Hero,
                spokenAs = numeralSpokenAs,
                modifier = Modifier.testTag("dialNumeral").alpha(if (paused) 0.55f else 1f),
                color = if (paused || overtime) content else arc,
                fontSize = rollSize,
            )
            // Paused: a small play badge between the dimmed number and the ring, so it covers no digit.
            if (paused) Box(
                Modifier.align(Alignment.Center).offset(y = ring * 0.335f).size((ring * 0.12f).coerceAtMost(40.dp)).testTag("dialPaused").background(arc, MaterialShapes.Cookie9Sided.toShape()),
                contentAlignment = Alignment.Center,
            ) { Icon(AppIcons.Play, contentDescription = null, tint = scheme.surface, modifier = Modifier.size((ring * 0.07f).coerceAtMost(20.dp))) }
        }
        // Exactly one line high whatever it says: a taller script draws past it, uncut, and a long line shrinks to fit.
        if (slots == DialSlots.KeptBelow || slots == DialSlots.Below && (phaseLabel ?: targetLabel) != null) Box(Modifier.fillMaxWidth().height(dialWordsHeight()), contentAlignment = Alignment.Center) {
            FitText(listOfNotNull(phaseLabel, targetLabel).joinToString(" · "), Modifier.wrapContentHeight(unbounded = true), style = dialWordsStyle(), color = content, textAlign = TextAlign.Center)
        }
        else if (slots != DialSlots.AsNeeded) Unit
        else if (oneLine) Text(listOfNotNull(phaseLabel, targetLabel).joinToString(" · "), style = MaterialTheme.typography.titleMedium, color = content, textAlign = TextAlign.Center)
        else if (targetLabel != null) Text(targetLabel, style = MaterialTheme.typography.titleMedium, color = content, textAlign = TextAlign.Center)
    }
}
