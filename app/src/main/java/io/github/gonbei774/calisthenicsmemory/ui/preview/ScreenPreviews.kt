package io.github.gonbei774.calisthenicsmemory.ui.preview

import android.content.res.Configuration
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import io.github.gonbei774.calisthenicsmemory.data.review.FamilySets
import io.github.gonbei774.calisthenicsmemory.data.review.MovementFamily
import io.github.gonbei774.calisthenicsmemory.data.review.MuscleVolumeSummary
import io.github.gonbei774.calisthenicsmemory.data.review.WeekReview
import io.github.gonbei774.calisthenicsmemory.ui.design.theme.KalTheme
import io.github.gonbei774.calisthenicsmemory.ui.screens.IntervalExerciseInfo
import io.github.gonbei774.calisthenicsmemory.ui.screens.IntervalPrepareContent
import io.github.gonbei774.calisthenicsmemory.ui.screens.review.BodyMapContent
import io.github.gonbei774.calisthenicsmemory.ui.screens.review.WeeklyReviewContent
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.BodyWeightContent
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorContent
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorExercise
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorSet
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.EditorState
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.Period
import java.time.LocalDate
import java.time.LocalTime

/** Light, Dark, 200 % text and right to left. */
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Preview(name = "Large text", showBackground = true, fontScale = 2f)
@Preview(name = "Arabic", showBackground = true, locale = "ar")
internal annotation class KalPreviews

private val Monday = LocalDate.of(2026, 1, 5)

@KalPreviews
@Composable
internal fun WeeklyReviewPreview() = KalTheme {
    val review = WeekReview(
        Monday, daysTrained = 3, totalSets = 24,
        families = listOf(FamilySets(MovementFamily.PUSH, 12), FamilySets(MovementFamily.PULL, 8), FamilySets(MovementFamily.LEGS, 4)),
        otherSets = 0, intervalSets = 0,
    )
    WeeklyReviewContent(
        review, heading = null, range = "5 – 11 January", goal = 4,
        canGoBack = true, canGoForward = false, onPrevious = {}, onNext = {}, onOpenChain = {},
    )
}

@KalPreviews
@Composable
internal fun BodyMapPreview() = KalTheme {
    val summary = MuscleVolumeSummary(Monday, Monday.plusDays(6), emptyList(), mappedSets = 0, mobilitySets = 0, otherSets = 0, intervalSets = 0)
    BodyMapContent(summary, weeks = 1.0, period = Period.OneWeek, onPeriod = {})
}

@KalPreviews
@Composable
internal fun BodyWeightPreview() = KalTheme {
    BodyWeightContent(listOf(BodyWeight(2, "2026-01-05", 70_200), BodyWeight(1, "2025-12-29", 70_800)), today = Monday, onSave = { _, _, _ -> }, onDelete = {}, onRestore = {}, onNavigateBack = {})
}

@KalPreviews
@Composable
internal fun WorkoutEditorPreview() = KalTheme {
    val pushUps = EditorExercise(
        key = 1, exerciseId = 1, name = "Push-up", unilateral = false, dynamic = true,
        showDistance = false, showWeight = false, showAssistance = false,
        sets = listOf(EditorSet(value = "12"), EditorSet(value = "10")),
    )
    val state = EditorState(Monday, LocalTime.of(18, 0), comment = "", exercises = listOf(pushUps))
    EditorContent(state, PaddingValues(), onChange = {}, onAddExercise = {})
}

@KalPreviews
@Composable
internal fun IntervalPreparePreview() = KalTheme {
    IntervalPrepareContent(
        exercises = listOf(IntervalExerciseInfo(1, "Push-up", null)),
        remainingSeconds = 3, totalSeconds = 5, dialProgress = 0.6f,
        isPaused = false, onPauseToggle = {}, onSkip = {},
    )
}
