package io.github.gonbei774.calisthenicsmemory.ui.screens

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.components.SharedComponentScreenshotTest.ScreenshotTheme
import io.github.gonbei774.calisthenicsmemory.ui.components.single.SingleExecutingStepDynamicManual
import io.github.gonbei774.calisthenicsmemory.ui.components.single.SingleExecutingStepIsometricManual
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalWorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhaseHost
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalTopBar
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.util.withAppLanguage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/**
 * Golden images of a workout's phases (docs/ux.md), drawn by the real set and rest screens
 * under the real top bar and toolbar, some way into the third set of four, with made-up data.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class WorkoutScreenshotTest(private val shot: Shot, private val theme: ScreenshotTheme) {

    /** [seconds] into the phase, chosen so that the number has two different digits: reversed ones would show. */
    enum class Shot(val phase: String, val seconds: Long, val font: Float = 1f, val language: String = "en") {
        Reps("reps", 61), Hold("hold", 18), Rest("rest", 18),
        RepsLarge("reps", 61, font = 2f), RestLarge("rest", 18, font = 2f),
        RepsArabic("reps", 61, language = "ar"), RestArabic("rest", 18, language = "ar"),
    }

    @get:Rule(order = 0)
    val phone = object : ExternalResource() {
        override fun before() {
            RuntimeEnvironment.setQualifiers("${shot.language}-w411dp-h731dp-xhdpi")
            RuntimeEnvironment.setFontScale(shot.font)
        }
        override fun after() = RuntimeEnvironment.setFontScale(1f)
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private fun session(type: String, target: Int) = WorkoutSession(
        exercise = Exercise(id = 1, name = "Push-up", type = type),
        totalSets = 4, targetValue = target, repDuration = 5, startInterval = 5, intervalDuration = 60,
        sets = MutableList(4) { WorkoutSet(setNumber = it + 1, side = null, targetValue = target, previousValue = 10, isCompleted = it < 2) },
    )

    @Composable
    private fun Phase(sound: SoundPlayer, flash: FlashController) = when (shot.phase) {
        "reps" -> SingleExecutingStepDynamicManual(session("Dynamic", 15), 2, sound, flash, isFlashEnabled = false, isCountSoundEnabled = false, onSetComplete = {}, onSkip = {}, onAbort = {}, onRetry = {})
        "hold" -> SingleExecutingStepIsometricManual(session("Isometric", 45), 2, sound, flash, isFlashEnabled = false, isIntervalSoundEnabled = false, intervalSeconds = 0, onSetComplete = {}, onSkip = {}, onAbort = {}, onRetry = {})
        else -> IntervalStep(session("Dynamic", 15), 2, sound, flash, isFlashEnabled = false, onIntervalComplete = {}, onSkip = {}, onUpdateInterval = {})
    }

    @Test
    fun phase() {
        // As the app shows it: Arabic is written with Western digits.
        val context = withAppLanguage(ApplicationProvider.getApplicationContext<Application>())
        val sound = SoundPlayer(context)
        val flash = FlashController(context)
        // The plain rest, which the README shows, has the breathing guide on, caught at the top of the in-breath.
        val breathing = shot == Shot.Rest
        WorkoutPreferences(context).setBreathingGuideEnabled(breathing)
        // The ring's wave drifts forever, so the clock is moved by hand.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CalisthenicsMemoryTheme(darkTheme = theme.dark, dynamicColor = false, trueBlack = theme.trueBlack) {
                CompositionLocalProvider(
                    LocalContext provides context,
                    LocalConfiguration provides context.resources.configuration,
                    LocalResources provides context.resources,
                    LocalWorkoutToolbar provides { WorkoutToolbar(paused = false, onTogglePause = {}, onMore = {}, onUndo = {}) },
                ) {
                    WorkoutPhaseHost {
                        Scaffold(topBar = { KalTopBar(title = context.getString(R.string.workout_title), onBack = {}) }) { padding ->
                            Box(Modifier.padding(padding)) { Phase(sound, flash) }
                        }
                    }
                }
            }
        }
        // The stopwatch reads SystemClock, which Robolectric moves with the main looper.
        compose.mainClock.advanceTimeBy(500)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(shot.seconds))
        // Long enough for the digits, the wave and the phase colour to settle.
        compose.mainClock.advanceTimeBy(if (breathing) 4_500 else 2_000)
        compose.onRoot().captureRoboImage("src/test/screenshots/Workout${shot.name}_${theme.label}.png")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} {1}")
        fun shots() = Shot.entries.flatMap { shot -> ScreenshotTheme.entries.map { arrayOf<Any>(shot, it) } }
    }
}
