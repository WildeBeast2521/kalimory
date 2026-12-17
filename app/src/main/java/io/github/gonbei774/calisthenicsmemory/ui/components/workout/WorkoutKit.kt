@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import io.github.gonbei774.calisthenicsmemory.ui.components.common.rungStates
import io.github.gonbei774.calisthenicsmemory.ui.components.common.Rungs
import io.github.gonbei774.calisthenicsmemory.ui.theme.TrainingColors
import android.os.VibrationAttributes
import android.os.Build
import android.media.AudioAttributes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.staticCompositionLocalOf
import android.os.Vibrator
import android.os.VibrationEffect
import android.content.Context
import io.github.gonbei774.calisthenicsmemory.ui.components.common.isLargeFontScale
import io.github.gonbei774.calisthenicsmemory.ui.components.common.FitText
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalmPalette
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.ui.theme.WorkoutNumerals

/**
 * Shared parts of the in-workout screens. Colour means state, as in [CalmPalette]: the set in
 * progress and getting ready for it use tertiary (brass, active), rest uses a cool stone
 * ([TrainingColors.rest]), and anything done uses primary (spruce).
 */
object WorkoutTone {
    val work: Color @Composable get() = MaterialTheme.colorScheme.tertiary
    val prepare: Color @Composable get() = MaterialTheme.colorScheme.tertiary
    val rest: Color @Composable get() = TrainingColors.rest
    val done: Color @Composable get() = MaterialTheme.colorScheme.primary
}

/**
 * The exercise, with the set as a quiet line, an optional [caption] (a program's loop round)
 * and one segment per set: done sets filled, the current one in [accent], the rest to come.
 */
@Composable
fun WorkoutHeader(
    exerciseName: String,
    setLabel: String,
    setNumber: Int,
    totalSets: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    caption: String? = null,
    /** The exercise's own note (its description), shown at every set; it wraps and is never cut. */
    note: String? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(top = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            exerciseName,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            setLabel,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = Spacing.xs),
        )
        if (caption != null) {
            Text(
                caption,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
        if (!note.isNullOrBlank()) {
            Text(
                note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
        if (totalSets in 2..MAX_SEGMENTS) {
            SetSegments(setNumber, totalSets, accent, Modifier.padding(top = Spacing.m))
        }
    }
}

private const val MAX_SEGMENTS = 20

@Composable
private fun SetSegments(setNumber: Int, totalSets: Int, accent: Color, modifier: Modifier = Modifier) {
    // Decorative: the set line above already says which set this is. Brass while working, slate in rest.
    Rungs(
        rungStates(total = totalSets, done = setNumber - 1, now = true),
        description = null,
        modifier = modifier.widthIn(max = 280.dp),
        nowColor = accent,
    )
}

/**
 * A countdown ring with the time in the middle. Tapping it pauses or resumes; while paused
 * the ring and number dim and a play symbol shows how to continue.
 *
 * @param progress how much of the ring is left, from 1 (full) to 0.
 */
@Composable
fun TimerDial(
    progress: Float,
    value: String,
    accent: Color,
    paused: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    // A timed set waiting for its tap: the dial reads "Start", not "Resume".
    notStarted: Boolean = false,
    // What a screen reader says; the value itself when there is nothing more to explain, such as "+12".
    description: String = value,
    // Smaller at large text, where the buttons under the dial need the room.
    size: Dp = if (isLargeFontScale()) 208.dp else 264.dp,
) {
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    // In the dark theme a running dial glows faintly in its own colour, so the screen feels lit.
    val glow = MaterialTheme.colorScheme.background.luminance() < 0.5f && !paused
    val toggleLabel = stringResource(if (notStarted) R.string.start_workout else if (paused) R.string.resume_button else R.string.pause_button)
    val pausedLabel = stringResource(R.string.pause_button)
    // The last three seconds of a countdown each give the ring a short pulse, with the beeps.
    val pulse = remember { Animatable(1f) }
    val finalSeconds = !paused && value.firstOrNull()?.isDigit() == true && value.toIntOrNull() in 1..3
    LaunchedEffect(value, finalSeconds) {
        if (finalSeconds) {
            pulse.snapTo(1.35f)
            pulse.animateTo(1f, tween(360))
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(MaterialShapes.Circle.toShape())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = toggleLabel,
                onClick = onToggle,
            )
            .semantics {
                contentDescription = description
                if (paused && !notStarted) stateDescription = pausedLabel
            },
    ) {
        if (glow) {
            Canvas(Modifier.size(size)) {
                drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)), radius = this.size.minDimension / 2)
            }
        }
        // Expressive wavy ring: it ripples while the clock runs and lies flat when paused. The
        // last-seconds pulse scales the drawn ring rather than widening its stroke, so the wave
        // path is not rebuilt every frame (a widening stroke made short countdowns stutter).
        val stroke = with(LocalDensity.current) { Stroke(16.dp.toPx(), cap = StrokeCap.Round) }
        // Kept across frames, so the indicator does not see a new amplitude function each tick.
        // The same full wave at every progress: the default flattens a nearly full ring, so a
        // 60 s rest lay flat while a 5 s "Get ready" rippled. Every countdown now looks alike.
        val amplitude = remember(paused) { { p: Float -> if (paused || p <= 0f || p >= 1f) 0f else 1f } }
        // The stopwatch ticks every 100 ms. Gliding between ticks keeps every countdown smooth: a
        // 5 s "Get ready" moves 2% per tick, which stepped visibly, while a long rest barely moves.
        val shownProgress by animateFloatAsState(
            targetValue = progress.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 110, easing = LinearEasing),
            label = "dial progress",
        )
        CircularWavyProgressIndicator(
            progress = { shownProgress },
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    val scale = 1f + (pulse.value - 1f) * 0.12f
                    scaleX = scale
                    scaleY = scale
                }
                .clearAndSetSemantics {},
            color = accent.copy(alpha = if (paused) 0.35f else 1f),
            trackColor = track,
            stroke = stroke,
            trackStroke = stroke,
            // A long, slow wave keeps the dial calm.
            amplitude = amplitude,
            wavelength = 84.dp,
            waveSpeed = 24.dp,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            RollingNumber(
                value,
                // Three digits (a 240 s rest) would touch the ring at full size, so they step down,
                // scaled with the dial.
                style = if (value.length >= 3) {
                    // Longer still ("+120") steps down once more, so it stays inside the ring.
                    val fit = (size / 264.dp) * (3f / maxOf(3, value.count { it != ':' }))
                    WorkoutNumerals.copy(fontSize = 72.sp * fit, lineHeight = 80.sp * fit)
                } else WorkoutNumerals,
                color = MaterialTheme.colorScheme.onSurface,
                // The dial already announces the value.
                modifier = Modifier.alpha(if (paused) 0.4f else 1f).clearAndSetSemantics {},
            )
            if (paused) PausedMark()
        }
    }
}

/**
 * A number whose changed digits roll up into place, like a mechanical counter. Digits are
 * matched from the right, so "10" to "9" moves only the digits that change.
 */
@Composable
fun RollingNumber(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    // Each digit is its own Text so it can roll. Proportional figures keep "10" and "11" from
    // gaping, and the font's own side bearings space the digits: the style's tight negative
    // tracking made big pairs such as "77" touch once each digit was laid out alone.
    val digitStyle = style.copy(fontFeatureSettings = "pnum", letterSpacing = 0.sp)
    Row(modifier) {
        text.forEachIndexed { index, char ->
            key(text.length - index) {
                AnimatedContent(
                    targetState = char,
                    transitionSpec = {
                        (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(200))) togetherWith
                            (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(150))) using
                            SizeTransform(clip = false)
                    },
                    label = "digit",
                ) { digit ->
                    Text(digit.toString(), style = digitStyle, color = color)
                }
            }
        }
    }
}

/**
 * A big count (reps so far) with its unit. Tapping it pauses or resumes. The number turns
 * [reachedColor] once the target is reached.
 */
@Composable
fun CountDisplay(
    value: Int,
    unit: String?,
    reached: Boolean,
    paused: Boolean,
    onToggle: (() -> Unit)?,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val toggleLabel = stringResource(if (paused) R.string.resume_button else R.string.pause_button)
    val tap = if (onToggle != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClickLabel = toggleLabel,
            onClick = onToggle,
        )
    } else Modifier
    Column(modifier.then(tap), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.alpha(if (paused) 0.4f else 1f)) {
            val countColor by animateColorAsState(
                if (reached) WorkoutTone.done else MaterialTheme.colorScheme.onSurface,
                label = "count",
            )
            RollingNumber(
                "$value",
                style = if (compact) WorkoutNumerals else WorkoutNumerals.copy(fontSize = 120.sp, lineHeight = 124.sp),
                color = countColor,
                // One text node for the whole number, not one per digit.
                modifier = Modifier.clearAndSetSemantics { text = AnnotatedString("$value") },
            )
            if (unit != null) {
                Text(
                    unit,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.s, bottom = 22.dp),
                )
            }
        }
        if (paused) PausedMark()
    }
}

@Composable
private fun PausedMark() {
    Surface(
        shape = MaterialShapes.Cookie9Sided.toShape(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.size(56.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(AppIcons.Play, contentDescription = null, modifier = Modifier.size(28.dp))
        }
    }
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

/** What is happening now (getting ready, resting), in the colour of that state. */
@Composable
fun WorkoutStatus(text: String, color: Color) {
    Text(text = text, style = MaterialTheme.typography.headlineMedium, color = color)
}

/** Skipping the rest of a timer. A screen that is only waiting has no main button, so this one is tonal. */
@Composable
fun WorkoutSkipButton(onSkip: () -> Unit) {
    androidx.compose.material3.FilledTonalButton(onClick = onSkip, modifier = Modifier.heightIn(min = 48.dp)) {
        Icon(AppIcons.SkipNext, contentDescription = null)
        Spacer(Modifier.size(Spacing.s))
        FitText(stringResource(R.string.skip_button), style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * Quiet actions on the running set, under its main button: start it again and, where given, skip it. They
 * are outlined buttons, below the filled one, so the main button stays the one that finishes the set. The
 * row wraps at large text instead of shortening a label.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetActions(
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
    onSkipSet: (() -> Unit)? = null,
    onSkipExercise: (() -> Unit)? = null,
) {
    FlowRow(
        // The gap above keeps the helpers off the main button; the vertical gap keeps wrapped rows apart.
        modifier.fillMaxWidth().padding(top = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        SetActionButton(stringResource(R.string.retry_set_button), onRestart)
        if (onSkipSet != null) SetActionButton(stringResource(R.string.skip_set_button), onSkipSet)
        if (onSkipExercise != null) SetActionButton(stringResource(R.string.skip_exercise_button), onSkipExercise)
    }
}

@Composable
private fun SetActionButton(text: String, onClick: () -> Unit) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = Spacing.m),
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

/**
 * A rest's controls as an Expressive floating toolbar at the bottom of the screen: −10 s and
 * +10 s change only this rest, and Skip ends it.
 */
@Composable
fun RestToolbar(onMinus: () -> Unit, onPlus: () -> Unit, onSkip: () -> Unit, modifier: Modifier = Modifier) {
    // With a large font three buttons cannot share a row, so they stack and their labels may wrap.
    if (isLargeFontScale()) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                androidx.compose.material3.OutlinedButton(onClick = onMinus, modifier = Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = Spacing.m)) {
                    Text(stringResource(R.string.minus_10sec), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
                androidx.compose.material3.OutlinedButton(onClick = onPlus, modifier = Modifier.weight(1f).heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = Spacing.m)) {
                    Text(stringResource(R.string.plus_10sec), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                }
            }
            androidx.compose.material3.FilledTonalButton(
                onClick = onSkip,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Icon(AppIcons.SkipNext, contentDescription = null)
                Spacer(Modifier.size(Spacing.s))
                Text(stringResource(R.string.skip_button), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            }
        }
        return
    }
    HorizontalFloatingToolbar(expanded = true, modifier = modifier) {
        // A gap between the three buttons, so none touches the next.
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.OutlinedButton(onClick = onMinus, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = Spacing.m)) {
                FitText(stringResource(R.string.minus_10sec), style = MaterialTheme.typography.titleMedium)
            }
            androidx.compose.material3.OutlinedButton(onClick = onPlus, modifier = Modifier.heightIn(min = 48.dp), contentPadding = PaddingValues(horizontal = Spacing.m)) {
                FitText(stringResource(R.string.plus_10sec), style = MaterialTheme.typography.titleMedium)
            }
            androidx.compose.material3.FilledTonalButton(
                onClick = onSkip,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Icon(AppIcons.SkipNext, contentDescription = null)
                Spacer(Modifier.size(Spacing.s))
                FitText(stringResource(R.string.skip_button), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** A large round step button (− or +) beside a count. */
@Composable
fun StepButton(icon: ImageVector, contentDescription: String, enabled: Boolean = true, onClick: () -> Unit) {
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
fun WorkoutPrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = AppIcons.Check, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp),
        // Pressing squeezes the corners, so the main action answers the thumb.
        shapes = ButtonShapes(shape = MaterialTheme.shapes.large, pressedShape = MaterialTheme.shapes.small),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.size(Spacing.s))
        }
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** The two vibrations the workout uses: a short tick, and a longer pulse that confirms something. */
interface Buzzer {
    fun tick()
    fun confirm()
}

/**
 * Vibrates the phone's vibrator directly. The touch-feedback haptics the view offers follow the phone's
 * "vibrate on touch" setting and are barely felt, so they did nothing on many phones.
 */
internal class VibratorBuzzer(context: Context) : Buzzer {
    private val vibrator: Vibrator? = (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.takeIf { it.hasVibrator() }

    @Suppress("DEPRECATION") // the AudioAttributes overload is the one that works before Android 13
    private fun pulse(millis: Long) {
        val v = vibrator ?: return
        try {
            val amplitude = if (v.hasAmplitudeControl()) 255 else VibrationEffect.DEFAULT_AMPLITUDE
            val effect = VibrationEffect.createOneShot(millis, amplitude)
            // Alarm usage: a timer cue should be felt even when the phone's touch-feedback or media
            // vibration settings are off, as a clock alarm is.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
            } else {
                v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            }
        } catch (_: RuntimeException) {
            // A phone that refuses the pulse just stays still; the sound and the screen still tell the person.
        }
    }

    override fun tick() = pulse(TICK_MILLIS)
    override fun confirm() = pulse(CONFIRM_MILLIS)

    private companion object {
        const val TICK_MILLIS = 60L
        const val CONFIRM_MILLIS = 220L
    }
}

/** Tests put their own [Buzzer] here; the app uses the phone's vibrator. */
val LocalBuzzer = staticCompositionLocalOf<Buzzer?> { null }

@Composable
fun rememberBuzzer(): Buzzer {
    val override = LocalBuzzer.current
    val context = LocalContext.current
    return override ?: remember(context) { VibratorBuzzer(context.applicationContext) }
}

/**
 * One short vibration that confirms a finished set, unless the user turned it off in Settings. Call it
 * where the set is recorded, so it does not depend on a rest screen following.
 */
@Composable
fun rememberSetDoneHaptic(): () -> Unit {
    val buzzer = rememberBuzzer()
    val context = LocalContext.current
    return remember(buzzer, context) {
        {
            if (WorkoutPreferences(context).isSetDoneVibrationEnabled()) buzzer.confirm()
        }
    }
}

/** The vibrations that go with the countdown sounds: a tick for each beep and a longer one for the go cue. */
class CountdownHaptics internal constructor(private val enabled: () -> Boolean, private val buzzer: Buzzer) {
    fun tick() {
        if (enabled()) buzzer.tick()
    }

    fun go() {
        if (enabled()) buzzer.confirm()
    }
}

/**
 * Call [CountdownHaptics.tick] beside each countdown beep and [CountdownHaptics.go] beside the go cue. They
 * do nothing unless the person turned this on in Settings.
 */
@Composable
fun rememberCountdownHaptics(): CountdownHaptics {
    val buzzer = rememberBuzzer()
    val context = LocalContext.current
    return remember(buzzer, context) { CountdownHaptics({ WorkoutPreferences(context).isCountdownVibrationEnabled() }, buzzer) }
}

/**
 * The expressive moment (ADR 0004): after a completed set, a badge springs in at the start of
 * the rest and its tick draws itself. Animations follow the system "remove animations" setting.
 */
@Composable
fun SetDoneBadge(label: String, modifier: Modifier = Modifier) {
    val scale = remember { Animatable(0.4f) }
    val tick = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(Unit) {
        tick.animateTo(1f, tween(360, delayMillis = 120))
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Surface(
            shape = MaterialShapes.Cookie9Sided.toShape(),
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(56.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
        ) {
            val tickColor = MaterialTheme.colorScheme.onPrimaryContainer
            Canvas(Modifier.size(28.dp)) {
                val path = Path().apply {
                    moveTo(size.width * 0.2f, size.height * 0.53f)
                    lineTo(size.width * 0.4f, size.height * 0.72f)
                    lineTo(size.width * 0.8f, size.height * 0.3f)
                }
                val measure = PathMeasure().apply { setPath(path, false) }
                val drawn = Path()
                measure.getSegment(0f, measure.length * tick.value, drawn, true)
                drawPath(drawn, tickColor, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
        }
        Text(label, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
