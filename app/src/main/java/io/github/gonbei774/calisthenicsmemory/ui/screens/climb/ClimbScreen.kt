package io.github.gonbei774.calisthenicsmemory.ui.screens.climb

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.progression.Progressions
import io.github.gonbei774.calisthenicsmemory.ui.screens.view.ChallengeView
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalLargeTopBar

/**
 * Climb: the progressions you follow, each with the step you are on and how close you are to
 * the next, and a way into the catalogue. It is the part of the app that no other app has, so it has a
 * tab of its own instead of a sub-tab under history. Nothing here is locked: every step can be started.
 */
@Composable
fun ClimbScreen(
    viewModel: TrainingViewModel,
    onOpenChain: (String) -> Unit,
    onOpenCatalogue: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onStartExercise: (Long) -> Unit = {},
) {
    val exercises by viewModel.exercises.collectAsState()
    val records by viewModel.history.collectAsState()
    val unfollowed by viewModel.unfollowedChains.collectAsState()
    val progressions = remember(exercises, records, unfollowed) { Progressions.chains(exercises, records, unfollowed) }
    val allUnfollowed = progressions.isEmpty() && exercises.any { it.catalogId != null }
    val topBar = androidx.compose.material3.TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).nestedScroll(topBar.nestedScrollConnection)) {
        KalLargeTopBar(stringResource(R.string.nav_climb), topBar)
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
            // The next step starts at once when it is in the library; else its chain offers to add it.
            onStartNext = { progress ->
                val next = exercises.firstOrNull { it.catalogId == progress.next?.id }
                if (next != null) onStartExercise(next.id) else onOpenChain(progress.chain.id)
            },
        )
    }
}
