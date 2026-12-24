package io.github.gonbei774.calisthenicsmemory.ui.components.workout

import androidx.annotation.RequiresApi
import android.os.VibrationAttributes
import android.os.Build
import android.media.AudioAttributes
import androidx.compose.runtime.staticCompositionLocalOf
import android.os.Vibrator
import android.os.VibrationEffect
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.design.haptics.HapticCue
import io.github.gonbei774.calisthenicsmemory.ui.design.haptics.HapticPlan

/**
 * What the workout can feel. Everything goes through here, so a screen never talks to the vibrator itself
 * (docs/ux.md). [tick] and [confirm] are the two everyday ones; [play] adds the rest of the map.
 */
interface Buzzer {
    fun tick()
    fun confirm()
    fun play(cue: HapticCue) = if (cue == HapticCue.Tick) tick() else confirm()
}

/**
 * Vibrates the phone's vibrator directly. The touch-feedback haptics the view offers follow the phone's
 * "vibrate on touch" setting and are barely felt, so they did nothing on many phones.
 */
internal class VibratorBuzzer(context: Context) : Buzzer {
    private val vibrator: Vibrator? = (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)?.takeIf { it.hasVibrator() }

    @Suppress("DEPRECATION") // the AudioAttributes overload is the one that works before Android 13
    private fun vibrate(effect: VibrationEffect) {
        val v = vibrator ?: return
        try {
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

    @RequiresApi(Build.VERSION_CODES.R)
    private fun playPrimitives(v: Vibrator, cue: HapticCue): Boolean {
        val sdk = Build.VERSION.SDK_INT
        if (!HapticPlan.usesPrimitives(sdk, { v.areAllPrimitivesSupported(it) }, cue)) return false
        val composition = VibrationEffect.startComposition()
        HapticPlan.primitivePulses(cue, sdk).forEach { composition.addPrimitive(it.primitive, it.scale, it.delayMs.toInt()) }
        vibrate(composition.compose())
        return true
    }

    override fun play(cue: HapticCue) {
        val v = vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && playPrimitives(v, cue)) return
        val steps = HapticPlan.waveform(cue)
        val timings = LongArray(steps.size * 2) { if (it % 2 == 0) steps[it / 2].first else steps[it / 2].second }
        val amplitudes = IntArray(timings.size) { if (it % 2 == 0) 0 else if (v.hasAmplitudeControl()) 255 else VibrationEffect.DEFAULT_AMPLITUDE }
        vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
    }

    override fun tick() = play(HapticCue.Tick)
    override fun confirm() = play(HapticCue.Confirm)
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
        if (enabled()) buzzer.play(HapticCue.Go)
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
