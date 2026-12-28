package io.github.gonbei774.calisthenicsmemory.ui.screens

import kotlin.math.hypot
import android.app.Application
import android.os.Looper
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgram
import io.github.gonbei774.calisthenicsmemory.data.IntervalProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.Program
import io.github.gonbei774.calisthenicsmemory.data.ProgramExecutionSession
import io.github.gonbei774.calisthenicsmemory.data.ProgramExercise
import io.github.gonbei774.calisthenicsmemory.data.ProgramWorkoutSet
import io.github.gonbei774.calisthenicsmemory.data.WorkoutPreferences
import io.github.gonbei774.calisthenicsmemory.ui.components.common.RecordAdjustPanel
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepDynamicAuto
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepDynamicManual
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepDynamicSimple
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepIsometricAuto
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramExecutingStepIsometricManual
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramIntervalStep
import io.github.gonbei774.calisthenicsmemory.ui.components.program.ProgramStartIntervalStep
import io.github.gonbei774.calisthenicsmemory.ui.components.single.SingleExecutingStepDynamicAuto
import io.github.gonbei774.calisthenicsmemory.ui.components.single.SingleExecutingStepDynamicManual
import io.github.gonbei774.calisthenicsmemory.ui.components.single.SingleExecutingStepDynamicSimple
import io.github.gonbei774.calisthenicsmemory.ui.components.single.SingleExecutingStepIsometricAuto
import io.github.gonbei774.calisthenicsmemory.ui.components.single.SingleExecutingStepIsometricManual
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalEffortAsked
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalSetEntry
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.LocalWorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.SetEntryEffect
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.SetEntryState
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhaseHost
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutStage
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutToolbar
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import io.github.gonbei774.calisthenicsmemory.util.FlashController
import io.github.gonbei774.calisthenicsmemory.util.SoundPlayer
import io.github.gonbei774.calisthenicsmemory.util.withAppLanguage
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.forgetDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume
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
 * Every set screen as it sits on a phone: under a top bar, between a 24 dp status bar and a 48 dp
 * navigation bar. Everything that can be tapped must be whole: not squeezed, not cut and not behind
 * the navigation bar (docs/ux.md). The rep count must lie inside its ring.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class WorkoutOnRealPhoneTest(private val width: Int, private val height: Int, private val font: Float, private val language: String) {

    @get:Rule(order = 0)
    val phone = object : ExternalResource() {
        override fun before() {
            RuntimeEnvironment.setQualifiers("$language-w${width}dp-h${height}dp-xhdpi")
            RuntimeEnvironment.setFontScale(font)
        }
        override fun after() {
            forgetDatabase()
            RuntimeEnvironment.setFontScale(1f)
        }
    }

    @get:Rule(order = 1)
    val compose = createComposeRule()

    // As the app shows it: Arabic is written with Western digits (withAppLanguage).
    private val context by lazy {
        withAppLanguage(ApplicationProvider.getApplicationContext<Application>())
    }
    private val sound by lazy { SoundPlayer(context) }
    private val flash by lazy { FlashController(context) }

    private fun single(type: String) = WorkoutSession(
        exercise = Exercise(id = 1, name = "Bodyweight squat", type = type, description = "A full squat with no support, hips going down to at least knee height."),
        totalSets = 3, targetValue = 12, repDuration = 5, startInterval = 5, intervalDuration = 60,
        sets = MutableList(3) { WorkoutSet(setNumber = it + 1, side = null, targetValue = 12, previousValue = 10) },
    )

    private fun program(type: String) = ProgramExecutionSession(
        program = Program(id = 1, name = "Upper body"),
        exercises = listOf(
            ProgramExercise(id = 1, programId = 1, exerciseId = 1, sortOrder = 0, targetValue = 12) to
                Exercise(id = 1, name = "Bodyweight squat", type = type, repDuration = 5, description = "A full squat with no support."),
        ),
        sets = MutableList(3) { ProgramWorkoutSet(exerciseIndex = 0, setNumber = it + 1, side = null, targetValue = 12, intervalSeconds = 60, previousValue = 10) },
    )

    private val screens: Map<String, @Composable () -> Unit> = mapOf(
        "reps manual" to { SingleExecutingStepDynamicManual(single("Dynamic"), 0, sound, flash, false, false, onSetComplete = {}, onSkip = {}, onAbort = {}, onRetry = {}) },
        "reps auto" to { SingleExecutingStepDynamicAuto(single("Dynamic"), 0, sound, flash, false, false, onSetComplete = {}, onSkip = {}, onAbort = {}, onRetry = {}) },
        "reps counter" to { SingleExecutingStepDynamicSimple(single("Dynamic"), 0, sound, flash, false, onSetComplete = {}, onSkip = {}, onAbort = {}, onRetry = {}) },
        "hold manual" to { SingleExecutingStepIsometricManual(single("Isometric"), 0, sound, flash, false, false, 0, onSetComplete = {}, onSkip = {}, onAbort = {}, onRetry = {}) },
        "hold auto" to { SingleExecutingStepIsometricAuto(single("Isometric"), 0, sound, flash, false, false, 0, onSetComplete = {}, onSkip = {}, onAbort = {}, onRetry = {}) },
        "program reps manual" to { ProgramExecutingStepDynamicManual(program("Dynamic"), 0, sound, flash, false, false, onSetComplete = {}, onAbort = {}, onRetry = {}, onSkipSet = {}, onSkipExercise = {}) },
        "program reps auto" to { ProgramExecutingStepDynamicAuto(program("Dynamic"), 0, sound, flash, false, false, onSetComplete = {}, onAbort = {}, onRetry = {}, onSkipSet = {}, onSkipExercise = {}) },
        "program reps counter" to { ProgramExecutingStepDynamicSimple(program("Dynamic"), 0, onSetComplete = {}, onAbort = {}, onRetry = {}, onSkipSet = {}, onSkipExercise = {}) },
        "program hold manual" to { ProgramExecutingStepIsometricManual(program("Isometric"), 0, sound, flash, false, false, 0, onSetComplete = {}, onAbort = {}, onRetry = {}, onSkipSet = {}, onSkipExercise = {}) },
        "program hold auto" to { ProgramExecutingStepIsometricAuto(program("Isometric"), 0, sound, flash, false, false, 0, onSetComplete = {}, onAbort = {}, onRetry = {}, onSkipSet = {}, onSkipExercise = {}) },
        "get ready" to { StartIntervalStep(single("Dynamic"), 0, sound, flash, false, onIntervalComplete = {}, onSkip = {}) },
        "program get ready" to {
            ProgramStartIntervalStep(
                program("Dynamic"), 0, 5, sound, flash, false, onComplete = {}, onSkip = {},
            )
        },
        "value entry" to {
            val entry = remember { SetEntryState() }
            CompositionLocalProvider(LocalSetEntry provides entry) {
            WorkoutStage(
                context = { Text("Archer push-up") },
                hero = {},
                actions = {
                    SetEntryEffect(true)
                    RecordAdjustPanel(
                        initialValue = 8, unit = context.getString(R.string.unit_reps), weightTrackingEnabled = true,
                        onConfirm = { _, _, _, _, _ -> }, onCancel = {},
                    )
                },
            )
            }
        },
        "rest" to { IntervalStep(rested(), 1, sound, flash, false, onIntervalComplete = {}, onSkip = {}, onUpdateInterval = {}, showEffort = true) },
        "rest, no question" to { IntervalStep(rested(), 1, sound, flash, false, onIntervalComplete = {}, onSkip = {}, onUpdateInterval = {}) },
        "program rest, no question" to {
            ProgramIntervalStep(
                program("Dynamic").also { it.sets[0].isCompleted = true }, 0, sound, flash, false, onComplete = {}, onSkip = {},
            )
        },
        "program rest" to {
            ProgramIntervalStep(
                program("Dynamic").also { it.sets[0].isCompleted = true }, 0, sound, flash, false, onComplete = {}, onSkip = {}, showEffort = true,
            )
        },
    )

    private fun rested() = single("Dynamic").also { it.sets[0].isCompleted = true }

    @Test
    fun everyControlIsWholeAndAboveTheNavigationBar() = check(effortAsked = false)

    /** With the effort question on, a tall phone keeps its room in every phase, so nothing moves for it. */
    @Test
    fun theEffortQuestionMovesNothingOnATallPhone() {
        Assume.assumeTrue(height >= 900 && font == 1f)
        check(effortAsked = true)
    }

    private fun check(effortAsked: Boolean) {
        WorkoutPreferences(context).setWarmUpMarkingEnabled(true)
        var shown by mutableStateOf(screens.keys.first())
        compose.setContent {
            CalisthenicsMemoryTheme {
                Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.height(24.dp))
                    if (width < height) Spacer(Modifier.height(64.dp)) // the workout's top bar, which a landscape phone does not show
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        CompositionLocalProvider(
                            LocalContext provides context,
                            LocalConfiguration provides context.resources.configuration,
                            LocalResources provides context.resources,
                            LocalEffortAsked provides effortAsked,
                            LocalWorkoutToolbar provides {
                                WorkoutToolbar(paused = false, onTogglePause = {}, onMore = {}, onOverview = {})
                            },
                        ) { key(shown) { screens.getValue(shown)() } }
                    }
                    Spacer(Modifier.height(48.dp))
                }
            }
        }
        val problems = mutableListOf<String>()
        // At normal text the name, the dial and the main button stay put from phase to phase.
        val places = mutableMapOf<String, Triple<Float, Int, Int>>()
        screens.keys.forEach { name ->
            shown = name
            compose.mainClock.advanceTimeBy(500)
            val d = compose.density.density
            val controls = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
            problems += controlProblems(name, controls)
            if (name == "value entry") {
                val reps = context.getString(R.string.unit_reps)
                val caption = compose.onNodeWithText(reps).fetchSemanticsNode().boundsInRoot
                val title = compose.onNodeWithText("Archer push-up").fetchSemanticsNode().boundsInRoot
                val number = compose.onAllNodesWithContentDescription("8 $reps").fetchSemanticsNodes().first().boundsInRoot
                if (width < height && (number.top < title.bottom - 1 || caption.bottom > controls.minOf { it.boundsInRoot.top } + 1)) {
                    problems += "$name: the number overlaps its neighbours: title ${title.bottom / d}, number ${number.top / d}..${number.bottom / d}, caption ${caption.bottom / d}"
                }
            }
            if (height >= 731 && font == 1f) {
                val dial = compose.onAllNodes(hasTestTag("dialRing"), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.boundsInRoot
                if (dial != null && name != "value entry" && (effortAsked || name != "rest" && name != "program rest")) places[name] = Triple(dial.center.y / d, (dial.height / d).toInt(), (controls.maxOf { it.boundsInRoot.bottom } / d).toInt())
            }
            val pause = compose.onAllNodes(hasContentDescription(context.getString(R.string.pause_button)) and hasClickAction())
                .fetchSemanticsNodes().count { !it.config.toString().contains("dial", ignoreCase = true) }
            if (pause < 1 && name != "value entry") problems += "$name: no toolbar"
            // The dial's own words: all of the target line is on the screen.
            val target = compose.onAllNodes(hasText(context.getString(R.string.workout_of_target, "1:00"), substring = true), useUnmergedTree = true).fetchSemanticsNodes()
            if (name.contains("rest") && target.isEmpty()) problems += "$name: no target line"
            target.forEach {
                if (it.boundsInRoot.height < it.size.height - 1) problems += "$name: the target line is cut"
            }
            if (name.contains("hold") || name.contains("rest") || name.contains("ready") || name.endsWith("auto") || name.endsWith("manual")) {
                problems += ringProblems(name)
            }
            // The effort question belongs to the check that keeps room for it.
            if (font == 1f && name != "value entry" && (effortAsked || name != "rest" && name != "program rest")) problems += sizeProblems(name, ring = if (effortAsked) 290 else dialFloor)
        }
        // A dp or two is a line of another script being taller, not a jump anyone sees.
        val all = places.values
        if (all.isNotEmpty() && (all.maxOf { it.first } - all.minOf { it.first } > 2.5f || all.map { it.second to it.third }.toSet().size > 1)) {
            problems += places.entries.joinToString("\n", "the screen jumps between phases (dial centre, dial height, main button end):\n")
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** An interval workout, the whole screen with its own top bar: its steps are private, so its clock is moved on instead. */
    @Test
    fun everyIntervalControlIsWholeAndAboveTheNavigationBar() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val db = AppDatabase.getDatabase(app)
        val id = runBlocking {
            val squat = db.exerciseDao().insertExercise(Exercise(name = "Bodyweight squat", type = "Dynamic"))
            val climber = db.exerciseDao().insertExercise(Exercise(name = "Mountain climber", type = "Dynamic"))
            val program = db.intervalProgramDao().insert(IntervalProgram(name = "Park sprints", workSeconds = 20, restSeconds = 10, rounds = 3, roundRestSeconds = 15))
            db.intervalProgramExerciseDao().insertAll(listOf(squat, climber).mapIndexed { i, exercise -> IntervalProgramExercise(programId = program, exerciseId = exercise, sortOrder = i) })
            program
        }
        val vm = TrainingViewModel(app)
        compose.setContent {
            CalisthenicsMemoryTheme {
                Column(Modifier.fillMaxSize()) {
                    Spacer(Modifier.height(24.dp))
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        CompositionLocalProvider(
                            LocalContext provides context,
                            LocalConfiguration provides context.resources.configuration,
                            LocalResources provides context.resources,
                        ) {
                            // The screen reads the exercises once, when it opens.
                            val exercises by vm.exercises.collectAsState()
                            if (exercises.isNotEmpty()) WorkoutPhaseHost { IntervalExecutionScreen(vm, id, onNavigateBack = {}, onComplete = {}) }
                        }
                    }
                    Spacer(Modifier.height(48.dp))
                }
            }
        }
        fun string(res: Int) = context.getString(res)
        fun shows(text: String) = compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
        val start = string(R.string.start_workout)
        compose.waitUntil(MainScreenFixture.STARTUP_TIMEOUT_MS) { compose.onAllNodes(hasText(start) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasText(start) and hasClickAction()).performClick()

        // Each phase, the seconds from the one before to a moment inside it, and what only it shows.
        val phases = listOf(
            Triple("interval get ready", 0L, string(R.string.workout_skip_countdown)),
            Triple("interval work", 6L, context.getString(R.string.interval_exercise_format, 1, 2)),
            Triple("interval rest", 20L, string(R.string.workout_skip_rest)),
            Triple("interval round rest", 31L, context.getString(R.string.interval_round_complete_format, 1)),
        )
        val problems = mutableListOf<String>()
        phases.forEach { (name, seconds, shown) ->
            // The workout reads SystemClock, which Robolectric moves with the main looper.
            if (seconds > 0) shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))
            compose.mainClock.advanceTimeBy(500)
            if (!shows(shown)) problems += "$name: not on screen, no \"$shown\""
            if (font == 1f) problems += sizeProblems(name, dialFloor)
            problems += controlProblems(name, compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()) + ringProblems(name)
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** Every control is at least 48 dp high, whole, and above the navigation bar. */
    private fun controlProblems(name: String, controls: List<SemanticsNode>): List<String> {
        val d = compose.density.density
        val bottom = (height - 48) * d
        val problems = mutableListOf<String>()
        if (controls.isEmpty()) problems += "$name: nothing to tap"
        controls.forEach { found ->
            // Landscape may scroll its action column; every control must be whole once scrolled to.
            var node = found
            if (width > height) {
                val same = compose.onNode(SemanticsMatcher("node ${found.id}") { it.id == found.id })
                if (runCatching { same.performScrollTo() }.isSuccess) node = same.fetchSemanticsNode()
            }
            val seen = node.boundsInRoot
            val label = node.config.toString().take(80)
            if (node.touchBoundsInRoot.height < 48 * d - 1 || seen.height < node.size.height - 1 || seen.width < node.size.width - 1) {
                problems += "$name: cut or squeezed, ${seen.height / d} of ${node.size.height / d} dp: $label"
            }
            if (seen.bottom > bottom + 1) problems += "$name: behind the navigation bar: ${node.boundsInRoot} ${(node.config.toString().substringAfter("ContentDescription : ").take(30))} "
        }
        return problems
    }

    /**
     * The least a ring may measure here, in dp. Version 1.5.0 drew every ring 264 dp wide; only the shortest
     * phone, whose controls leave less than that, may go below it.
     */
    private val dialFloor = when {
        width > height -> 285
        height >= 800 -> 305
        height >= 731 -> 264
        else -> 173
    }

    /** The dial and its number can be read from two metres away: both as large as intended, neither smaller than in 1.5.0. */
    private fun sizeProblems(name: String, ring: Int): List<String> {
        val d = compose.density.density
        val measured = bounds("dialRing")?.let { it.height / d }
        // The numeral's line is 1.17 times its type size.
        val counted = compose.onAllNodesWithContentDescription(if (name.endsWith("counter")) "0" else "12").fetchSemanticsNodes().firstOrNull()?.boundsInRoot
        val type = (bounds("dialNumeral") ?: counted)?.let { it.height / d / 1.17f }
        return listOfNotNull(
            "$name: the ring is $measured dp, not $ring".takeIf { measured != null && measured < ring },
            // 1.5.0 used 120 sp for a count, 96 sp for one or two digits in a dial and at most 72 sp for more.
            "$name: the number is set in $type dp".takeIf { type == null || type < if (name.contains("reps")) 117 else if (name == "rest, no question" || name == "program rest, no question") (if (height == 640) 69 else 100) else 96 },
        )
    }

    private fun bounds(tag: String) = compose.onAllNodes(hasTestTag(tag), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.boundsInRoot

    /** The dial's number lies inside its ring, on all four sides and at its corners. */
    private fun ringProblems(name: String): List<String> {
        val ring = bounds("dialRing")
        val number = bounds("dialNumeral")
        return when {
            ring == null || number == null -> listOf("$name: no living ring around the number")
            number.left < ring.left || number.right > ring.right -> listOf("$name: the number is wider than its ring")
            number.top < ring.top || number.bottom > ring.bottom -> listOf("$name: the number is taller than its ring")
            // The digits are 0.63 of their line high; the wave's inner edge leaves 0.77 of the ring free.
            hypot(number.width, number.height * 0.63f) > ring.width * 0.77f -> listOf("$name: the number touches its ring")
            else -> emptyList()
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}x{1} dp, text {2}, {3}")
        fun phones(): List<Array<Any>> = listOf(360 to 640, 360 to 800, 411 to 731, 412 to 915, 731 to 411)
            .flatMap { (w, h) -> listOf(1f, 1.5f, 2f).map { arrayOf<Any>(w, h, it, "en") } } +
            // German is the longest, Arabic runs right to left: on every upright phone the design names.
            listOf("de", "ar").flatMap { language ->
                listOf(360 to 640, 411 to 731, 412 to 915).flatMap { (w, h) -> listOf(1f, 1.5f, 2f).map { arrayOf<Any>(w, h, it, language) } }
            }
    }
}
