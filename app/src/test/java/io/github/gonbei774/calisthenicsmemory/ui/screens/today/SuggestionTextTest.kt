package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.data.progression.StepSession
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestion
import io.github.gonbei774.calisthenicsmemory.data.progression.SuggestionReason
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestions
import io.github.gonbei774.calisthenicsmemory.data.progression.TargetRule
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.ui.theme.CalisthenicsMemoryTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The sentences under a suggested target, in English, for each reason (ADR 0005, decision 5). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "en")
class SuggestionTextTest {
    @get:Rule
    val compose = createComposeRule()

    private fun suggestion(
        stepId: String,
        reason: SuggestionReason,
        target: Standard,
        last: List<Int>? = null,
        laterality: String = "Bilateral",
        type: String = "Dynamic",
    ): Suggestion {
        val chain = Catalogue.chains.first { chain -> chain.steps.any { it.id == stepId } }
        return Suggestion(
            chain = chain,
            step = Catalogue.step(stepId)!!,
            exercise = Exercise(id = 1, name = "Exercise 1", type = type, laterality = laterality, catalogId = stepId),
            target = target,
            reason = reason,
            lastSession = last?.let { StepSession("2026-09-28", "08:00", it) },
        )
    }

    private fun assertSays(expected: String, s: Suggestion) {
        compose.setContent { CalisthenicsMemoryTheme { androidx.compose.material3.Text(suggestionWhy(s)) } }
        compose.onNodeWithText(expected).assertExists()
    }

    @Test fun `first session`() =
        assertSays("First session at this step, so start where it begins.", suggestion("push.incline", SuggestionReason.FirstSession, Standard(3, 8)))

    @Test fun `add one to the weakest set`() = assertSays(
        "Last time: 8, 8, 8. The weakest was 8, so aim for 9 on every set.",
        suggestion("push.incline", SuggestionReason.Continue(TargetRule.ADD, listOf(8, 8, 8), false), Standard(3, 9), last = listOf(8, 8, 8)),
    )

    @Test fun `extra sets name the best ones`() = assertSays(
        "Your best 3 sets last time: 7, 6, 6. The weakest was 6, so aim for 7 on every set.",
        suggestion("pull.chin", SuggestionReason.Continue(TargetRule.ADD, listOf(7, 6, 6), true), Standard(3, 7), last = listOf(7, 6, 6, 3)),
    )

    @Test fun `missing sets are finished first`() = assertSays(
        "Last time: 6, 5. Do all 3 sets at 5 before adding more.",
        suggestion("pull.chin", SuggestionReason.Continue(TargetRule.FINISH_SETS, listOf(6, 5), false), Standard(3, 5), last = listOf(6, 5)),
    )

    @Test fun `holds read in seconds and a weaker side is named`() = assertSays(
        "Last time: 30 s, 25 s, 25 s (weaker side). The weakest was 25 s, so aim for 30 s on every set.",
        suggestion("core.plank", SuggestionReason.Continue(TargetRule.ADD, listOf(25, 25, 30).sortedDescending().let { listOf(30, 25, 25) }, false), Standard(3, 30), last = listOf(30, 25, 25), laterality = "Unilateral"),
    )

    @Test fun `a standard met twice names the sessions`() {
        val s = suggestion(
            "pull.full",
            SuggestionReason.StandardMet(Catalogue.step("pull.chin")!!, "Exercise 1", Standard(3, 8), 2, added = true),
            Standard(3, 4),
        )
        assertSays("You met 3 × 8 at Exercise 1 in 2 sessions. This is your next step.", s)
    }

    @Test fun `a standard met once whose next step is not added`() = assertSays(
        "You met 3 × 8 at Exercise 1. Add it from the catalogue to start it.",
        suggestion(
            "pull.full",
            SuggestionReason.StandardMet(Catalogue.step("pull.chin")!!, "Exercise 1", Standard(3, 8), 1, added = false),
            Standard(3, 4),
        ),
    )

    @Test fun `an easier step is named`() {
        val chin = Catalogue.step("pull.chin")!!
        val band = Catalogue.step("pull.band")!!
        val text = Suggestions.nextTarget(StepSession("d", "t", listOf(3, 2, 2)), chin.working, chin.kind)
        assertSays(
            "Your last two sessions were short of 3 × 4, where this step starts. Band-assisted pull-up is an easier step.",
            suggestion("pull.chin", SuggestionReason.EasierStep(chin.working, band), text, last = listOf(3, 2, 2)),
        )
    }

    @Test fun `a stall names the sets and offers a lighter session at the working standard`() {
        val chin = Catalogue.step("pull.chin")!!
        val s = suggestion("pull.chin", SuggestionReason.Stalled(listOf(7, 6, 6), chin.working), Standard(3, 7), last = listOf(6, 6, 6))
        var started: Standard? = null
        compose.setContent { CalisthenicsMemoryTheme { SuggestionRow(s, onStart = {}, onDismiss = {}, onStartLighter = { started = it }) } }
        compose.onNodeWithText("No gain in your last three sessions here (the first was 7, 6, 6). Keep this target, or take a lighter session.").assertExists()
        compose.onNodeWithText("Lighter session: 3\u00a0×\u00a04").assertHasClickAction().performClick()
        assertEquals(chin.working, started)
    }
}
