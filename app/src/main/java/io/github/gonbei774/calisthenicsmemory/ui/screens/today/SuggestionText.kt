package io.github.gonbei774.calisthenicsmemory.ui.screens.today

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.data.progression.Suggestion
import io.github.gonbei774.calisthenicsmemory.data.progression.SuggestionReason
import io.github.gonbei774.calisthenicsmemory.data.progression.TargetRule
import io.github.gonbei774.calisthenicsmemory.data.v2.ExerciseKind
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.standardText

/** One or two plain sentences saying why [s] suggests its target, from the user's own numbers. */
@Composable
internal fun suggestionWhy(s: Suggestion): String {
    val kind = s.step.kind
    val unilateral = s.exercise?.laterality == "Unilateral"
    @Composable fun value(x: Int) =
        if (kind == ExerciseKind.ISOMETRIC) stringResource(R.string.value_with_unit, x, stringResource(R.string.unit_seconds_short)) else "$x"
    @Composable fun list(values: List<Int>): String {
        val text = values.map { value(it) }.joinToString(", ")
        return if (unilateral) stringResource(R.string.suggestion_weaker_side, text) else text
    }
    @Composable fun join(first: String, second: String) = stringResource(R.string.suggestion_why_two, first, second)

    return when (val reason = s.reason) {
        SuggestionReason.FirstSession -> stringResource(R.string.suggestion_why_first)
        is SuggestionReason.Continue -> {
            val evidence = if (reason.extraSets) {
                pluralStringResource(R.plurals.suggestion_why_best, reason.counted.size, reason.counted.size, list(reason.counted))
            } else {
                stringResource(R.string.suggestion_why_last, list(s.lastSession!!.values))
            }
            val target = value(s.target.value)
            val rule = when (reason.rule) {
                TargetRule.ADD -> stringResource(R.string.suggestion_why_add, value(reason.counted.min()), target)
                TargetRule.FINISH_SETS -> pluralStringResource(R.plurals.suggestion_why_finish, s.target.sets, s.target.sets, target)
                TargetRule.REACH -> stringResource(R.string.suggestion_why_reach, target)
                TargetRule.WITHOUT_ASSISTANCE -> stringResource(R.string.suggestion_why_unassisted, target)
            }
            join(evidence, rule)
        }
        is SuggestionReason.StandardMet -> {
            val standard = standardText(reason.standard, reason.metStep.kind)
            val met = if (reason.sessions >= 2) {
                pluralStringResource(R.plurals.suggestion_why_met, reason.sessions, reason.sessions, standard, reason.metName)
            } else {
                stringResource(R.string.suggestion_why_met_once, standard, reason.metName)
            }
            join(met, stringResource(if (reason.added) R.string.suggestion_why_next_in_library else R.string.suggestion_why_next_add))
        }
        is SuggestionReason.TopOfChain -> stringResource(R.string.suggestion_why_top, standardText(reason.standard, kind))
        is SuggestionReason.Stalled -> stringResource(R.string.suggestion_why_stalled, list(reason.since))
        is SuggestionReason.EasierStep ->
            stringResource(R.string.suggestion_why_easier_step, standardText(reason.working, kind), stringResource(reason.easier.name))
    }
}
