package io.github.gonbei774.calisthenicsmemory.ui.design.haptics

import android.annotation.SuppressLint
import android.os.Build
import android.os.VibrationEffect
import androidx.annotation.RequiresApi

/** The cues a workout can make with the vibrator, one pattern each (docs/ux.md). */
enum class HapticCue { Tick, Confirm, PersonalBest, Go, HoldTarget, Finished }

/** One pulse: wait [delayMs] after the previous one, then vibrate [durationMs] (or play [primitive] at [scale]). */
data class Pulse(val delayMs: Long, val durationMs: Long, val primitive: Int, val scale: Float)

/**
 * Chooses the pattern for a cue. It is pure, so a test can check the routing for every API level: primitives
 * from API 30 when the phone supports all of them, plain waveforms otherwise.
 */
@SuppressLint("InlinedApi") // the primitive ids are plain ints; every use is behind a Build.VERSION check
object HapticPlan {
    /** The primitive each cue needs, as (primitive, scale, delay before it in ms). */
    private fun primitives(cue: HapticCue, sdk: Int): List<Triple<Int, Float, Long>> {
        val click = VibrationEffect.Composition.PRIMITIVE_CLICK
        val tick = VibrationEffect.Composition.PRIMITIVE_TICK
        return when (cue) {
            HapticCue.Tick -> listOf(Triple(tick, 0.7f, 0L))
            HapticCue.Confirm -> listOf(Triple(click, 1f, 0L))
            HapticCue.PersonalBest -> listOf(Triple(click, 1f, 0L), Triple(click, 1f, 120L))
            HapticCue.Go -> listOf(Triple(if (sdk >= Build.VERSION_CODES.S) VibrationEffect.Composition.PRIMITIVE_THUD else click, 1f, 0L))
            HapticCue.HoldTarget -> listOf(Triple(click, 1f, 0L), Triple(click, 1f, 80L))
            HapticCue.Finished -> listOf(Triple(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, 1f, 0L), Triple(click, 1f, 0L))
        }
    }

    /** The waveform below API 30, or when a primitive is missing: (gap, buzz) pairs in ms. */
    fun waveform(cue: HapticCue): List<Pair<Long, Long>> = when (cue) {
        HapticCue.Tick -> listOf(0L to 20L)
        HapticCue.Confirm -> listOf(0L to 40L)
        HapticCue.PersonalBest -> listOf(0L to 40L, 120L to 40L)
        HapticCue.Go -> listOf(0L to 80L)
        HapticCue.HoldTarget -> listOf(0L to 40L, 80L to 40L)
        HapticCue.Finished -> listOf(0L to 40L)
    }

    /** True when this API level and phone can play the cue's primitives. */
    fun usesPrimitives(sdk: Int, supports: (Int) -> Boolean, cue: HapticCue): Boolean =
        sdk >= Build.VERSION_CODES.R && primitives(cue, sdk).all { supports(it.first) }

    @SuppressLint("InlinedApi") // THUD is chosen only on API 31+, and an inlined constant is harmless anyway
    @RequiresApi(Build.VERSION_CODES.R)
    fun primitivePulses(cue: HapticCue, sdk: Int): List<Pulse> = primitives(cue, sdk).map { (p, scale, delay) -> Pulse(delay, 0L, p, scale) }
}
