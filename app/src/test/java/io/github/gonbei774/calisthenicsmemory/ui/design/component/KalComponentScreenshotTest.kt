package io.github.gonbei774.calisthenicsmemory.ui.design.component

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.TimerDial
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutHeader
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPhaseHost
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutPrimaryButton
import io.github.gonbei774.calisthenicsmemory.ui.components.workout.WorkoutTone
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Golden images of the new design-system components in Light, Dark and AMOLED (docs/ux.md). */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h1700dp-xhdpi")
class KalComponentScreenshotTest(private val theme: Theme) {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val pile = listOf(
        StoneSpec(1, StoneKind.WarmUp, 0.8f), StoneSpec(2, StoneKind.Work, 1f), StoneSpec(3, StoneKind.Work, 0.9f),
        StoneSpec(4, StoneKind.Work, 1f), StoneSpec(5, StoneKind.PersonalBest, 1f),
    )

    @Test fun cairns() = snap("KalCairn") {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Bottom) {
            KalCairn(pile, "5 sets, a personal best", cairnSize = CairnSize.Large)
            KalCairn(pile, "5 sets", cairnSize = CairnSize.Medium)
            KalCairn(pile, "5 sets", cairnSize = CairnSize.Small)
            KalCairn(pile, "5 sets", cairnSize = CairnSize.Mini)
            KalCairn(listOf(StoneSpec(6, StoneKind.Skipped)), "1 skipped set", cairnSize = CairnSize.Medium)
            KalCairn(emptyList(), "No sets yet", cairnSize = CairnSize.Medium)
        }
    }

    @Test fun numerals() = snap("KalNumeral") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KalNumeral("10:00", NumeralRole.Hero, "10 minutes", color = MaterialTheme.colorScheme.primary)
            KalNumeral("12", NumeralRole.Large, "12 reps", color = MaterialTheme.colorScheme.onSurface)
            KalNumeral("57", NumeralRole.Medium, "57 sets", color = MaterialTheme.colorScheme.onSurface)
            KalRollingNumber(88, NumeralRole.Stepper, "88", color = MaterialTheme.colorScheme.onSurface)
        }
    }

    @Test fun stepperAndTile() = snap("KalStepper") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KalStepper(12, {}, 1..99, "12", "reps", "Fewer", "More")
            KalStepper(90, {}, 5..600, "1:30", "rest", "Shorter", "Longer", size = StepperSize.Workout)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                KalStatTile("Sets this week", "42", "42 sets this week", Modifier.weight(1f), delta = "+6 vs last week")
                KalStatTile("Best pull-ups", "12", "Best: 12 pull-ups", Modifier.weight(1f))
            }
        }
    }

    @Test fun fieldsAndLadder() = snap("KalFields") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
            KalLadder(
                listOf(
                    LadderRung("Wall push-up", "3 × 15", RungState.Reached, "Step 1 of 3, Wall push-up. Reached."),
                    LadderRung("Knee push-up", "3 × 8", RungState.Current, "Step 2 of 3, Knee push-up. Current."),
                    LadderRung("Push-up", null, RungState.Ahead, "Step 3 of 3, Push-up."),
                ),
                onRungClick = {},
            )
            KalTextField("12,5", {}, "Weight (kg)", supporting = "Added to your body weight", keyboardType = KeyboardType.Decimal)
            KalListGroup(count = 1) { _, shapes ->
                KalSettingLink("Backups", shapes, {}, supporting = "Automatic, once a day")
            }
        }
    }

    @Test fun glyphs() = snap("KalPatternGlyph") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PatternGlyph.entries.forEach { KalPatternGlyph(it, AppIcons.Check) }
        }
    }

    @Test fun dials() = snap("KalTimerDial") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            val pad = Modifier.padding(horizontal = 40.dp)
            KalTimerDial({ 0.62f }, "0:34", "34 seconds", "Hold", "of 0:45", "34 seconds of 45", DialPhase.Work, pad, level = WaveLevel.Working)
            KalTimerDial({ 0.9f }, "0:05", "5 seconds", "Hold", "of 0:45", "5 seconds left", DialPhase.Work, pad, level = WaveLevel.Push, finalSecond = null)
            KalTimerDial({ 0.3f }, "1:03", "1 minute 3 seconds", "Rest", "of 1:30", "1 minute 3 seconds left", DialPhase.Rest, pad, level = WaveLevel.Calm)
            KalTimerDial({ 0.5f }, "0:21", "21 seconds", "Rest", "Paused, tap to resume", "paused", DialPhase.Rest, pad, paused = true)
            KalTimerDial({ 1f }, "+0:12", "12 seconds over", "Hold", "target 0:45", "12 seconds over the target", DialPhase.Work, pad, overtime = true)
        }
    }

    @Test fun workoutPhases() = snap("KalWorkoutPhases") {
        // Surface reads the host's background, as the workout scaffold does.
        WorkoutPhaseHost {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val work = WorkoutTone.work
                Surface(color = MaterialTheme.colorScheme.background) {
                    Column(Modifier.padding(16.dp)) {
                        WorkoutHeader("Push-up", "Set 3 of 5", 3, 5, work)
                        WorkoutPrimaryButton("Done", {})
                    }
                }
            }
        }
    }

    @Test fun restPhase() = snap("KalRestPhase") {
        WorkoutPhaseHost {
            Surface(color = MaterialTheme.colorScheme.background) {
                TimerDial(
                    progress = 0.6f, value = "1:12",
                    accent = WorkoutTone.rest,
                    paused = false, onToggle = {}, modifier = Modifier.padding(16.dp),
                )
            }
        }
    }

    @Test fun largeTextAndRtl() = snap("KalLargeTextRtl", fontScale = 2f, rtl = true) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KalStepper(12, {}, 1..99, "12", "reps", "Fewer", "More")
            KalConnectedChoice(listOf("Calendar", "List"), 0, {})
            KalListGroup(count = 2) { i, shapes -> KalListRow(listOf("Push day", "Pull day")[i], shapes, {}, supporting = "6 exercises") }
            KalStepline(steps = 5, reached = 2, current = 2, description = "Step 3 of 5")
        }
    }

    @Test fun workoutButtons() = snap("KalWorkoutButton") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KalWorkoutButton("Done", AppIcons.Check, {})
            KalWorkoutButton("Finish", AppIcons.Check, {}, tone = WorkoutButtonTone.Finish)
            KalWorkoutButton("Skip rest", AppIcons.Check, {}, tone = WorkoutButtonTone.Rest)
        }
    }


    @Test fun buttons() = snap("KalButtons") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KalButton("Start", {}, icon = AppIcons.Play)
            KalTonalButton("Edit", {})
            KalOutlinedButton("Cancel", {}, size = ButtonSize.Small)
            Row { KalTextButton("See all", {}); KalDestructiveButton("Delete program", {}) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { KalToggleButton("Warm-up set", true, {}); KalToggleButton("Left", false, {}); KalIconButton(AppIcons.Add, "Add", {}) }
            KalConnectedChoice(listOf("Calendar", "List", "Graph"), 1, {})
            KalChipRow()
        }
    }

    @Composable private fun KalChipRow() = Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        KalChip("Push", true, {}); KalChip("Pull", false, {}); KalChip("Legs", false, {})
    }

    @Test fun listsAndProgress() = snap("KalLists") {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            KalListGroup(count = 3, header = "Due today") { i, shapes ->
                KalListRow(listOf("Push day", "Pull-ups", "Plank")[i], shapes, {}, supporting = listOf("6 exercises, about 35 min", "3 x 8", "3 x 45 s")[i])
            }
            KalSetSegments(total = 5, done = 2, description = "2 of 5 sets done")
            KalStepline(steps = 7, reached = 3, current = 3, description = "Step 4 of 7")
            KalProgressBar({ 0.6f })
        }
    }

    @Test fun emptyState() = snap("KalEmptyState") {
        KalEmptyState("No programs yet", "A program strings exercises into a workout.", "Create a program", {})
    }

    private fun snap(name: String, fontScale: Float = 1f, rtl: Boolean = false, content: @Composable () -> Unit) {
        compose.setContent {
            CalisthenicsMemoryTheme(darkTheme = theme.dark, dynamicColor = false, trueBlack = theme.trueBlack) {
                val density = LocalDensity.current
                CompositionLocalProvider(
                    LocalDensity provides Density(density.density, fontScale),
                    LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    Surface(color = MaterialTheme.colorScheme.background) { Box(Modifier.padding(16.dp)) { content() } }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/${name}_${theme.label}.png")
    }

    enum class Theme(val label: String, val dark: Boolean, val trueBlack: Boolean) {
        LIGHT("light", false, false), DARK("dark", true, false), AMOLED("amoled", true, true),
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun themes() = Theme.entries.map { arrayOf<Any>(it) }
    }
}
