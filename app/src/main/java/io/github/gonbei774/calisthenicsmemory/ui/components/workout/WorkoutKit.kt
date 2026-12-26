@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import io.github.gonbei774.calisthenicsmemory.ui.navigation.LocalScreenAnimationScope
import androidx.compose.animation.EnterExitState
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import io.github.gonbei774.calisthenicsmemory.ui.design.color.KalColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.toShape
import androidx.compose.material3.MaterialShapes
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalWindowInfo
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSheet
import io.github.gonbei774.calisthenicsmemory.ui.design.space.KalSpace
import io.github.gonbei774.calisthenicsmemory.ui.design.component.StoneSpec
import io.github.gonbei774.calisthenicsmemory.ui.design.component.cairnStone
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.combinedClickable
import io.github.gonbei774.calisthenicsmemory.ui.design.component.CairnSize
import io.github.gonbei774.calisthenicsmemory.ui.design.type.KalType
import io.github.gonbei774.calisthenicsmemory.ui.theme.TrainingColors
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FitText
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import io.github.gonbei774.calisthenicsmemory.ui.design.component.ButtonSize
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalOutlinedButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalSetSegments
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalWorkoutButton
import io.github.gonbei774.calisthenicsmemory.ui.design.component.WorkoutButtonTone
import io.github.gonbei774.calisthenicsmemory.ui.design.motion.KalMotion
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalmPalette
import io.github.gonbei774.calisthenicsmemory.ui.theme.motionEnabled
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing

/**
 * Shared parts of the in-workout screens. Colour means state, as in [CalmPalette]: the set in
 * progress and getting ready for it use tertiary (brass, active), rest uses a cool stone
 * ([TrainingColors.rest]), and anything done uses primary (spruce).
 */
object WorkoutTone {
    val work: Color @Composable get() = LocalKalColors.current.workNumeral
    val prepare: Color @Composable get() = LocalKalColors.current.workNumeral
    val rest: Color @Composable get() = LocalKalColors.current.restNumeral
    val done: Color @Composable get() = MaterialTheme.colorScheme.primary
}

/** What the workout screen is doing now, so the whole screen can take the colour of that state. */
enum class WorkoutPhase { None, Work, Rest }

private class PhaseState {
    class Claim(val phase: WorkoutPhase)
    val claims = mutableStateListOf<Claim>()
    val phase: WorkoutPhase get() = claims.lastOrNull()?.phase ?: WorkoutPhase.None
    var pausedClaims by mutableIntStateOf(0)
    val paused: Boolean get() = pausedClaims > 0
}

private val LocalWorkoutPhase = staticCompositionLocalOf<PhaseState?> { null }

/** Resting turns the controls cool too: warm buttons and fields read as brown on the blue screen. */
internal fun ColorScheme.forRest(kal: KalColors): ColorScheme {
    fun tone(fraction: Float) = lerp(kal.restSurface, kal.restTrack, fraction)
    return copy(
        primary = kal.restNumeral, onPrimary = kal.restSurface,
        secondary = kal.restNumeral, onSecondary = kal.restSurface,
        primaryContainer = kal.restTrack, onPrimaryContainer = kal.restContent,
        secondaryContainer = kal.restTrack, onSecondaryContainer = kal.restContent,
        surfaceContainerLow = tone(0.2f), surfaceContainer = tone(0.3f), surfaceContainerHigh = tone(0.45f), surfaceContainerHighest = tone(0.6f),
        surfaceVariant = tone(0.6f), outline = lerp(kal.restSurface, kal.restNumeral, 0.7f),
        onSurface = kal.restContent, onSurfaceVariant = kal.restContent,
    )
}

/**
 * Wraps a workout screen. Whatever shows inside it with [WorkoutPhaseEffect] sets the screen's colour: warm
 * while working, cool while resting. It changes the theme's background, so the scaffold and the top bar follow.
 */
/** The colour the app's root paints while a workout phase has one of its own. */
val LocalWorkoutBackdrop = staticCompositionLocalOf<MutableState<Color?>?> { null }

@Composable
fun WorkoutPhaseHost(content: @Composable () -> Unit) {
    val phase = remember { PhaseState() }
    val kal = LocalKalColors.current
    val scheme = MaterialTheme.colorScheme
    val phaseColor = when (phase.phase) {
        WorkoutPhase.Work -> kal.workSurface
        WorkoutPhase.Rest -> kal.restSurface
        WorkoutPhase.None -> scheme.background
    }
    // Paused: the screen desaturates, 40 % of the way to a neutral surface.
    val target = if (phase.paused && phase.phase != WorkoutPhase.None) lerp(phaseColor, scheme.surfaceContainer, 0.4f) else phaseColor
    // The change of temperature carries meaning, so reduced motion shortens it but never removes it.
    val millis = if (motionEnabled()) KalMotion.PhaseColorMillis else 150
    val background by animateColorAsState(target, tween(millis), label = "workout phase")
    val flight = remember { StoneFlight() }
    val entry = remember { SetEntryState() }
    val pauseHost = remember { PauseHost() }
    val shortcuts = remember { Shortcuts() }
    CompositionLocalProvider(LocalWorkoutPhase provides phase, LocalStoneFlight provides flight, LocalSetEntry provides entry, LocalPauseHost provides pauseHost, LocalShortcuts provides shortcuts) {
        val colors = if (phase.phase == WorkoutPhase.Rest) scheme.forRest(kal) else scheme
        // The outlines of the rest screen's buttons turn cool with the rest of it.
        val phaseKal = if (phase.phase == WorkoutPhase.Rest) kal.copy(border = lerp(kal.restSurface, kal.restNumeral, 0.7f)) else kal
        CompositionLocalProvider(LocalKalColors provides phaseKal) { MaterialTheme(colorScheme = colors.copy(background = background)) {
            // The strips behind the system bars belong to the app's root, which takes the phase colour from here.
            val backdrop = LocalWorkoutBackdrop.current
            val leaving = LocalScreenAnimationScope.current?.transition?.targetState == EnterExitState.PostExit
            SideEffect { backdrop?.value = if (leaving || phase.phase == WorkoutPhase.None) null else background }
            DisposableEffect(backdrop) { onDispose { backdrop?.value = null } }
            Box(Modifier.shortcutKeys(shortcuts, pauseHost)) {
                    content()
                    StoneFlightLayer(flight)
                }
        } }
    }
}

/** Tells the enclosing [WorkoutPhaseHost] which phase is on screen; it resets when this leaves. */
@Composable
fun WorkoutPhaseEffect(phase: WorkoutPhase) {
    val holder = LocalWorkoutPhase.current ?: return
    // Several parts of a screen ask at once; one leaving must not take the colour from the others.
    DisposableEffect(phase) {
        val claim = PhaseState.Claim(phase)
        holder.claims.add(claim)
        onDispose { holder.claims.remove(claim) }
    }
}

/** The accent of what is on screen: ember while working, glacier while resting, so a sheet over a workout matches it. */
@Composable
fun workoutAccent(): Color {
    val kal = LocalKalColors.current
    return if (LocalWorkoutPhase.current?.phase == WorkoutPhase.Rest) kal.restNumeral else kal.workNumeral
}

/** Tells the host the workout is paused, so the whole screen goes quiet. */
@Composable
fun WorkoutPausedEffect(paused: Boolean) {
    val holder = LocalWorkoutPhase.current ?: return
    DisposableEffect(paused) {
        if (paused) holder.pausedClaims++
        onDispose { if (paused) holder.pausedClaims-- }
    }
}

/**
 * The exercise, with the set as a quiet line, an optional [caption] (a program's loop round)
 * and one segment per set: done sets filled, the current one in [accent], the rest to come.
 */
@Composable
fun WorkoutHeader(
    exerciseName: String,
    // Null where the hero already says which set this is.
    setLabel: String?,
    setNumber: Int,
    totalSets: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    caption: String? = null,
    /** The set's target and the last result, under the set line. */
    detail: String? = null,
    /** The exercise's own note (its description), shown at every set; it wraps and is never cut. */
    note: String? = null,
    /** What is done so far, for the cairn; null shows the plain segments. */
    stones: List<StoneSpec>? = null,
    /** Words for a screen reader about the cairn, such as "3 sets done". */
    stonesDescription: String = "",
    seed: Long = 0L,
) {
    WorkoutPhaseEffect(if (accent == WorkoutTone.rest) WorkoutPhase.Rest else WorkoutPhase.Work)
    val kal = LocalKalColors.current
    val rest = accent == WorkoutTone.rest
    var cueOpen by remember { mutableStateOf(false) }
    // Name and set line at the start, the cairn at the end of the same row (docs/ux.md).
    // A short or large-text rest keeps its height for the dial: no cairn, no segments.
    val tight = rest && (shortWindow() || isLargeFontScale())
    val cairn = !tight && stones != null && tallEnoughForCairn()
    val contentColor = if (rest) kal.restContent else kal.workContent
    val nameStyle = MaterialTheme.typography.headlineSmall
    val setStyle = MaterialTheme.typography.titleMedium
    val detailStyle = MaterialTheme.typography.titleSmall
    val noteStyle = MaterialTheme.typography.bodyMedium
    val room = LocalContextRoom.current
    // Under a tall stage's header there is room for a longer cue; otherwise it sits beside the cairn.
    val roomy = room != Dp.Unspecified && room >= KalSpace.workoutContextHeight
    // The shortest stage gives this gap to the dial: the top bar above it has air of its own.
    val top = if (room < KalSpace.workoutShortContextHeight) 0.dp else Spacing.s
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // The cue is written out only if it fits the room the stage keeps in every phase, so the dial
        // never moves for it. Elsewhere, and on a short stage, that means one line.
        val folded = !note.isNullOrBlank() && (isLargeFontScale() || shortWindow() || with(LocalDensity.current) {
            val cairnWidth = if (cairn) cairnStone(if (rest) CairnSize.Medium else CairnSize.Small, stones.orEmpty().size + 1, headerCairnHeight()) * 2.4f + Spacing.m else 0.dp
            val textWidth = (this@BoxWithConstraints.maxWidth - if (roomy) 0.dp else cairnWidth).roundToPx().coerceAtLeast(0)
            fun measure(text: String, style: TextStyle, lines: Int = Int.MAX_VALUE) =
                measurer.measure(text, style, maxLines = lines, constraints = Constraints(maxWidth = textWidth))
            val cue = measure(note.orEmpty(), noteStyle)
            if (room == Dp.Unspecified) cue.lineCount > 1 else {
                var words = measure(exerciseName, nameStyle, 2).size.height
                if (setLabel != null) words += Spacing.xs.roundToPx() + measure(setLabel, setStyle).size.height
                if (detail != null) words += measure(detail, detailStyle).size.height
                if (caption != null) words += Spacing.xs.roundToPx() + measure(caption, detailStyle).size.height
                val cueHeight = Spacing.xs.roundToPx() + cue.size.height
                val pile = if (cairn) (Spacing.s + headerCairnHeight()).roundToPx() else 0
                val height = top.roundToPx() + if (roomy) maxOf(words, pile) + cueHeight else maxOf(words + cueHeight, pile)
                // Two pixels for rounding at odd densities.
                (!roomy && cue.lineCount > 1) || height > room.roundToPx() + 2
            }
        })
        val cue: @Composable () -> Unit = {
            Text(note.orEmpty(), style = noteStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Spacing.xs))
        }
        Column(Modifier.fillMaxWidth().padding(top = top)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        exerciseName,
                        style = nameStyle,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (setLabel != null) Text(
                        setLabel,
                        style = setStyle,
                        color = contentColor,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                    if (detail != null) Text(detail, style = detailStyle, color = contentColor)
                    if (caption != null) {
                        Text(caption, style = detailStyle, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = Spacing.xs))
                    }
                    if (!roomy && !note.isNullOrBlank() && !folded) cue()
                }
                // At a large font or on a short phone the cue would take the hero's room, so it folds into a chip.
                if (folded) {
                    AssistChip(
                        onClick = { cueOpen = true },
                        label = { Text(stringResource(R.string.workout_cue), style = MaterialTheme.typography.labelLarge) },
                    )
                    if (cueOpen) {
                        KalSheet(onDismiss = { cueOpen = false }, scrolls = true) {
                            Text(exerciseName, style = MaterialTheme.typography.headlineSmall)
                            Text(note.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
                if (cairn) WorkoutCairn(stones.orEmpty(), stonesDescription, Modifier.padding(top = Spacing.s), seed, if (rest) CairnSize.Medium else CairnSize.Small)
            }
            if (tight || cairn) {
                // Nothing under the set line.
            } else if (totalSets in 2..MAX_SEGMENTS) {
                SetSegments(setNumber, totalSets, accent, Modifier.padding(top = Spacing.m))
            } else if (totalSets > MAX_SEGMENTS) {
                // Too many for one segment each: a plain bar, with the number in the label above.
                LinearProgressIndicator(
                    progress = { (setNumber - 1).toFloat() / totalSets },
                    modifier = Modifier.padding(top = Spacing.m).fillMaxWidth(0.6f),
                    color = if (rest) kal.restNumeral else kal.workNumeral,
                    trackColor = if (rest) kal.restTrack else kal.workTrack,
                )
            }
            if (roomy && !note.isNullOrBlank() && !folded) cue()
        }
    }
}

/** "Target 12 reps · Previous 10": what to aim for and what was done last time (docs/ux.md). */
@Composable
fun setDetail(target: Int, previous: Int?, unit: String): String {
    // A timed exercise may have no target, and "Target 0 s" says nothing.
    val aim = if (target > 0) stringResource(R.string.stat_target_label) + " " + target + " " + unitFor(target, unit) else null
    val last = previous?.let { stringResource(R.string.stat_previous_label) + " " + it }
    return listOfNotNull(aim, last).joinToString(" · ")
}

/** True on a phone under 700 dp tall (docs/ux.md), where the hero needs the room more than an inline cue does. */
@Composable
fun shortWindow(): Boolean = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } < 700.dp

private const val MAX_SEGMENTS = 8

@Composable
private fun SetSegments(setNumber: Int, totalSets: Int, accent: Color, modifier: Modifier = Modifier) {
    // The set line above already says which set this is; the segments show the plan at a glance.
    KalSetSegments(total = totalSets, done = setNumber - 1, description = "", modifier = modifier.widthIn(max = 280.dp))
}

/** "Set 2/5", or "Set 2/5 - Right" for one side of a one-sided exercise. */
@Composable
fun setLabel(setNumber: Int, totalSets: Int, side: String?): String {
    val sideText = when (side) {
        "Right" -> stringResource(R.string.side_right)
        "Left" -> stringResource(R.string.side_left)
        else -> null
    }
    return if (sideText != null) {
        stringResource(R.string.set_format_with_side, setNumber, totalSets, sideText)
    } else {
        stringResource(R.string.set_format, setNumber, totalSets)
    }
}

/** The hero of "Simple" counting: nothing is counted, so it says which set this is and what to aim for. */
@Composable
fun SimpleSetHero(setNumber: Int, totalSets: Int, side: String?, target: Int, previous: Int?) {
    // The value being saved takes this place.
    if (setEntryOpen()) return
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        FitText(
            setLabel(setNumber, totalSets, side),
            style = KalType.numeralMedium,
            textAlign = TextAlign.Center,
        )
        Text(setDetail(target, previous, stringResource(R.string.unit_reps)), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** What is happening now (getting ready, resting), in the colour of that state. */
@Composable
fun WorkoutStatus(text: String, color: Color) {
    Text(text = text, style = MaterialTheme.typography.headlineMedium, color = color)
}

/**
 * A rest's controls as an Expressive floating toolbar at the bottom of the screen: −10 s and
 * +10 s change only this rest, and Skip ends it.
 */
@Composable
fun RestToolbar(onMinus: () -> Unit, onPlus: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    val minus = stringResource(R.string.minus_15sec)
    val plus = stringResource(R.string.plus_15sec)
    val skip = stringResource(R.string.workout_skip_rest)
    // Two small adjustments side by side and the skip full width beneath: no label ever has to wrap.
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            val height = if (LocalCompactStage.current) KalSpace.minTarget else ButtonSize.Medium.height
            KalOutlinedButton(minus, onMinus, Modifier.weight(1f).heightIn(min = height), size = ButtonSize.Small)
            KalOutlinedButton(plus, onPlus, Modifier.weight(1f).heightIn(min = height), size = ButtonSize.Small)
        }
        LocalWorkoutToolbar.current?.let { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { it() } }
        KalWorkoutButton(skip, AppIcons.SkipNext, onSkip, tone = WorkoutButtonTone.Rest)
    }
}

/** A count made by hand: what − and + and, with the setting on, the number itself do to it. */
class Counter(val value: Int, val target: Int, val punch: Boolean, val count: (Int) -> Unit)

@Composable
fun rememberCounter(value: Int, target: Int, key: Any?, onValue: (Int) -> Unit): Counter {
    val buzzer = rememberBuzzer()
    var punch by remember(key) { mutableStateOf(false) }
    val current by rememberUpdatedState(value)
    return Counter(value, target, punch) { delta ->
        val next = (current + delta).coerceAtLeast(0)
        if (next != current) {
            punch = delta > 0
            buzzer.tick()
            onValue(next)
        }
    }
}

/**
 * The count in the hero zone. With "Tap the number to count" on, it is the target: a tap adds, a long
 * press takes one off (docs/ux.md).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CountNumber(counter: Counter) {
    val context = LocalContext.current
    val tapNumber = remember { WorkoutPreferences(context).isTapNumberToCountEnabled() }
    val target = minOf(300.dp, LocalHeroHeight.current.takeIf { it != Dp.Unspecified } ?: 300.dp)
    CountDisplay(
        value = counter.value,
        unit = null,
        reached = counter.value >= counter.target,
        paused = false,
        onToggle = null,
        punch = counter.punch,
        modifier = if (tapNumber) Modifier
            .fillMaxWidth()
            .heightIn(min = target)
            .combinedClickable(
                onClickLabel = stringResource(R.string.workout_count_increase),
                onLongClickLabel = stringResource(R.string.workout_count_decrease),
                onLongClick = { counter.count(-1) },
            ) { counter.count(1) }
        else Modifier,
    )
}

/** − and + at the two ends of the action zone, within reach of either thumb. */
@Composable
fun CountButtons(counter: Counter) {
    if (setEntryOpen()) return
    // At most a phone's width, so a wide pane does not send them to opposite corners.
    Row(Modifier.widthIn(max = 360.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        StepButton(AppIcons.Remove, stringResource(R.string.workout_count_decrease), enabled = counter.value > 0) { counter.count(-1) }
        StepButton(AppIcons.Add, stringResource(R.string.workout_count_increase)) { counter.count(1) }
    }
}

/** A large round step button (− or +) beside a count. */
@Composable
fun StepButton(icon: ImageVector, contentDescription: String, enabled: Boolean = true, onClick: () -> Unit) {
    RegisterShortcut(if (icon == AppIcons.Add) ShortcutKind.Plus else ShortcutKind.Minus, onClick, enabled)
    FilledTonalIconButton(
        onClick = onClick,
        // Pressing squeezes the circle into a rounded square (Material 3 Expressive).
        shapes = IconButtonDefaults.shapes(),
        enabled = enabled,
        modifier = Modifier.size(64.dp),
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(32.dp))
    }
}

/** The one main action at the bottom of an in-workout screen, within thumb reach. */
@Composable
fun WorkoutPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = AppIcons.Check,
    enabled: Boolean = true,
    tone: WorkoutButtonTone = WorkoutButtonTone.Work,
) {
    val flight = LocalStoneFlight.current
    RegisterShortcut(ShortcutKind.Primary, onClick, enabled)
    // With a screen reader on, each new phase starts on its main button (docs/ux.md).
    val focus = remember { FocusRequester() }
    val manager = LocalContext.current.getSystemService(AccessibilityManager::class.java)
    val reading = manager?.isTouchExplorationEnabled == true
    LaunchedEffect(reading, text) { if (reading && enabled) runCatching { focus.requestFocus() } }
    LocalWorkoutToolbar.current?.let { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { it() } }
    KalWorkoutButton(
        label = text, icon = icon, onClick = onClick, enabled = enabled, tone = tone,
        modifier = modifier.focusRequester(focus).androidx_onPositioned { flight?.source = it },
    )
}

private fun Modifier.androidx_onPositioned(report: (Offset) -> Unit): Modifier =
    this.onGloballyPositioned { report(it.boundsInWindow().center) }

@Composable
internal fun PausedMark() {
    Surface(
        shape = MaterialShapes.Cookie9Sided.toShape(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        // Small, so the count still reads around it.
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(AppIcons.Play, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}
