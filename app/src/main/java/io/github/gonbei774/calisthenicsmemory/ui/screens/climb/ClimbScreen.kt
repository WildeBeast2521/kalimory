package io.github.gonbei774.calisthenicsmemory.ui.screens.climb

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.progression.Progressions
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.ChallengeView
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel

/**
 * Climb (ADR 0017): the progressions you follow, each with the step you are on and how close you are to
 * the next, and a way into the catalogue. It is the part of the app that no other app has, so it has a
 * tab of its own instead of a sub-tab under history. Nothing here is locked: every step can be started.
 */
@Composable
fun ClimbScreen(
    viewModel: TrainingViewModel,
    onOpenChain: (String) -> Unit,
    onOpenCatalogue: () -> Unit,
    onOpenExercise: (Long) -> Unit,
) {
    val exercises by viewModel.exercises.collectAsState()
    val records by viewModel.history.collectAsState()
    val unfollowed by viewModel.unfollowedChains.collectAsState()
    val progressions = remember(exercises, records, unfollowed) { Progressions.chains(exercises, records, unfollowed) }
    val allUnfollowed = progressions.isEmpty() && exercises.any { it.catalogId != null }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Text(
            stringResource(R.string.nav_climb),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier
                .semantics { heading() }
                .padding(start = Spacing.l, end = Spacing.l, top = Spacing.xl, bottom = Spacing.s),
        )
        ChallengeView(
            exercises = exercises,
            records = records,
            progressions = progressions,
            onOpenChain = onOpenChain,
            onOpenCatalogue = onOpenCatalogue,
            allUnfollowed = allUnfollowed,
            selectedExerciseFilter = null,
            selectedPeriod = null,
            onExerciseClick = { onOpenExercise(it.id) },
        )
    }
}
