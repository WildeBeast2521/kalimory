package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.ui.design.color.LocalKalColors
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import java.time.DayOfWeek
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import java.time.LocalDate
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.icon
import io.github.gonbei774.calisthenicsmemory.ui.screens.catalogue.glyph
import io.github.gonbei774.calisthenicsmemory.data.review.family
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.data.progression.ChainProgress
import io.github.gonbei774.calisthenicsmemory.data.progression.Progressions
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Standard
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Catalogue
import io.github.gonbei774.calisthenicsmemory.ui.components.common.unitFor
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalPatternGlyph
import io.github.gonbei774.calisthenicsmemory.ui.design.component.PatternGlyph

// ========================================
// ========================================

@Composable
fun ChallengeView(
    exercises: List<Exercise>,
    records: List<HistorySet>,
    progressions: List<ChainProgress>,
    onOpenChain: (String) -> Unit,
    onOpenCatalogue: () -> Unit,
    allUnfollowed: Boolean = false,
    selectedExerciseFilter: Exercise?,
    selectedPeriod: Period?,
    onExerciseClick: (Exercise) -> Unit,
    onStartNext: (ChainProgress) -> Unit = {},
) {
    val firstDay = firstDayOfWeek()
    val viewModel: TrainingViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val hierarchicalData by viewModel.hierarchicalExercises.collectAsState()

    val filteredExercises = remember(exercises, records, selectedExerciseFilter, selectedPeriod, progressions) {
        // Only exercises that have a target belong in this list.
        var filtered = exercises.filter { it.targetSets != null && it.targetValue != null }
        // An exercise with a progression card above is already shown there.
        val carded = progressions.map { it.exercise.id }.toSet()
        filtered = filtered.filter { it.id !in carded }

        if (selectedExerciseFilter != null) {
            filtered = listOf(selectedExerciseFilter!!)
        }

        // Period filter (null is all time).
        if (selectedPeriod != null) {
            val today = AppClock.today()
            val cutoffDate = selectedPeriod!!.startDate(today, firstDay)

            // Only exercises with records in the period.
            val exerciseIdsWithRecords = records.filter { record ->
                try {
                    val recordDate = LocalDate.parse(record.date)
                    recordDate >= cutoffDate && recordDate <= today
                } catch (e: Exception) {
                    false
                }
            }.map { it.exerciseId }.toSet()

            filtered = filtered.filter { it.id in exerciseIdsWithRecords }
        }

        filtered
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Padding in the list, not around it, so rows scroll to the navigation bar instead of ending above it.
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Followed chains first; the exercise targets the Challenge tab showed stay below.
        progressionsSection(progressions, onOpenChain, onOpenCatalogue, allUnfollowed, onStartNext)

        if (filteredExercises.isNotEmpty()) {
            item {
                Text(
                    stringResource(R.string.progressions_targets),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                )
            }
            hierarchicalData.forEach { group ->
                // With one exercise chosen, show it only in its real group,
                // not in the favourites group too.
                if (selectedExerciseFilter != null && group.groupName == TrainingViewModel.FAVORITE_GROUP_KEY) {
                    return@forEach
                }

                val groupFilteredExercises = group.exercises.filter { it in filteredExercises }

                if (groupFilteredExercises.isNotEmpty()) {
                    item {
                        Text(
                            text = when (group.groupName) {
                                TrainingViewModel.FAVORITE_GROUP_KEY -> stringResource(R.string.favorite)
                                null -> stringResource(R.string.no_group_display)
                                else -> group.groupName
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }

                    groupFilteredExercises.forEach { exercise ->
                        item {
                            ChallengeExerciseCard(
                                exercise = exercise,
                                records = records,
                                selectedPeriod = selectedPeriod,
                                isSelected = selectedExerciseFilter?.id == exercise.id,
                                onClick = { onExerciseClick(exercise) }
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

data class ChallengeStatus(
    val level: Int,
    val status: ChallengeResult,
    val achievementRate: Int,
    val lastAchievedDate: String?
)

enum class ChallengeResult {
    Perfect,      // 🟢 100 % or more
    Good,         // 🟦 75-99%
    NearlyThere,  // 🟡 50-74%
    NeedWork,     // 🔴 under 50 %
    NoRecord      // - not recorded
}

@Composable
fun ChallengeExerciseCard(
    exercise: Exercise,
    records: List<HistorySet>,
    selectedPeriod: Period?,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val firstDay = firstDayOfWeek()
    val hasChallenge = exercise.targetSets != null && exercise.targetValue != null

    // With a challenge, compute its status (within the period).
    val status = if (hasChallenge) {
        remember(exercise, records, selectedPeriod) {
            calculateChallengeStatus(exercise, records, selectedPeriod, firstDay = firstDay)
        }
    } else null

    // The last record date (over all time).
    val lastRecordDate = remember(exercise, records) {
        records.filter { it.exerciseId == exercise.id }
            .maxByOrNull { "${it.date} ${it.time}" }
            ?.date
    }

    // One quiet row per target (docs/ux.md): the shape glyph, the exercise, best of target, and a wavy bar.
    val family = exercise.catalogId?.let { id ->
        Catalogue.step(id)
            ?.let { Catalogue.chain(it.chainId) }?.pattern?.family()
    }
    val unit = stringResource(if (exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        onClick = onClick
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            KalPatternGlyph(
                family?.glyph() ?: PatternGlyph.Own,
                family?.icon() ?: AppIcons.Exercise,
            )
            Text(exercise.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            val detail = if (hasChallenge && status != null) {
                val best = stringResource(R.string.value_with_unit, calculateActualTotal(exercise, records, selectedPeriod, firstDay = firstDay), unitFor(calculateActualTotal(exercise, records, selectedPeriod, firstDay = firstDay), unit))
                val target = stringResource(R.string.value_with_unit, exercise.targetSets * exercise.targetValue, unit)
                stringResource(R.string.challenge_best_of_target, best, target)
            } else {
                lastRecordDate?.let { stringResource(R.string.last_record_short, it) }
            }
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// Total of the best N results.
fun calculateActualTotal(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period? = null,
    firstDay: DayOfWeek
): Int {
    val targetSets = exercise.targetSets ?: return 0
    // Judged on sets of work; warm-ups are left out.
    var exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (period != null) {
        val today = AppClock.today()
        val cutoffDate = period.startDate(today, firstDay)
        exerciseRecords = exerciseRecords.filter { record ->
            try {
                val recordDate = LocalDate.parse(record.date)
                recordDate >= cutoffDate && recordDate <= today
            } catch (e: Exception) {
                false
            }
        }
    }

    if (exerciseRecords.isEmpty()) return 0

    // Per session, the sum of the top N; take the best session.
    val sessions = exerciseRecords
        .groupBy { "${it.date}-${it.time}" }
        .map { (_, sessionRecords) ->
            if (exercise.laterality == "Unilateral") {
                // One side at a time: the top N of each side, averaged.
                val topRight = sessionRecords
                    .map { it.valueRight }
                    .sortedDescending()
                    .take(targetSets)
                    .sum()
                val topLeft = sessionRecords
                    .mapNotNull { it.valueLeft }
                    .sortedDescending()
                    .take(targetSets)
                    .sum()
                (topRight + topLeft) / 2
            } else {
                // Both sides: the right side's top N.
                sessionRecords
                    .map { it.valueRight }
                    .sortedDescending()
                    .take(targetSets)
                    .sum()
            }
        }

    return sessions.maxOrNull() ?: 0
}

enum class DayClearState {
    Clear,    // Some session that day met the target (100 % or more).
    Trained,  // Trained but short of it.
    Rest      // Not trained.
}

data class ClearDayData(
    val states: List<DayClearState>,  // Each day of the period, oldest first.
    val clearCount: Int,
    val totalDays: Int
)

fun calculateClearDays(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek
): ClearDayData {
    val targetSets = exercise.targetSets
    val targetValue = exercise.targetValue
    val today = AppClock.today()
    val exerciseRecords = records.filter { it.exerciseId == exercise.id }

    if (targetSets == null || targetValue == null || exerciseRecords.isEmpty()) {
        val days = period?.days ?: 0
        return ClearDayData(List(days) { DayClearState.Rest }, 0, days)
    }
    val standard = Standard(targetSets, targetValue)
    val unilateral = exercise.laterality == "Unilateral"

    // Start: the period's start, else the first record.
    val startDate = if (period != null) {
        period.startDate(today, firstDay)
    } else {
        exerciseRecords
            .mapNotNull { try { LocalDate.parse(it.date) } catch (e: Exception) { null } }
            .minOrNull() ?: today
    }
    val totalDays = (java.time.temporal.ChronoUnit.DAYS.between(startDate, today) + 1)
        .toInt().coerceAtLeast(0)

    // Per date, the best session's ratio.
    val recordsByDate = exerciseRecords.groupBy { it.date }

    val states = ArrayList<DayClearState>(totalDays)
    var clearCount = 0
    for (i in 0 until totalDays) {
        val date = startDate.plusDays(i.toLong()).toString()
        val dayRecords = recordsByDate[date]
        if (dayRecords.isNullOrEmpty()) {
            states.add(DayClearState.Rest)
        } else {
            // A day clears the target when one of its sessions meets it, by the chain cards' rule. A day of
            // warm-ups only is a day trained, but warm-ups never reach the target.
            if (Progressions.sessions(dayRecords, unilateral).any { Progressions.meets(it, standard) }) {
                states.add(DayClearState.Clear)
                clearCount++
            } else {
                states.add(DayClearState.Trained)
            }
        }
    }
    return ClearDayData(states, clearCount, totalDays)
}

// Strip of the period's days in three states.
@Composable
fun ChallengeHeatStrip(data: ClearDayData) {
    if (data.totalDays <= 0) return
    val gap = if (data.totalDays > 31) 0.dp else 1.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(gap)
    ) {
        data.states.forEach { state ->
            val color = when (state) {
                DayClearState.Clear -> MaterialTheme.colorScheme.primary
                DayClearState.Trained -> LocalKalColors.current.heat[2]
                DayClearState.Rest -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(color)
            )
        }
    }
}

fun calculateChallengeStatus(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period? = null,
    firstDay: DayOfWeek
): ChallengeStatus {
    val targetSets = exercise.targetSets ?: return ChallengeStatus(
        level = exercise.sortOrder,
        status = ChallengeResult.NoRecord,
        achievementRate = 0,
        lastAchievedDate = null
    )
    val targetValue = exercise.targetValue ?: return ChallengeStatus(
        level = exercise.sortOrder,
        status = ChallengeResult.NoRecord,
        achievementRate = 0,
        lastAchievedDate = null
    )

    // Judged on sets of work; warm-ups are left out.
    var exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (period != null) {
        val today = AppClock.today()
        val cutoffDate = period.startDate(today, firstDay)
        exerciseRecords = exerciseRecords.filter { record ->
            try {
                val recordDate = LocalDate.parse(record.date)
                recordDate >= cutoffDate && recordDate <= today
            } catch (e: Exception) {
                false
            }
        }
    }

    if (exerciseRecords.isEmpty()) {
        return ChallengeStatus(
            level = exercise.sortOrder,
            status = ChallengeResult.NoRecord,
            achievementRate = 0,
            lastAchievedDate = null
        )
    }

    // The chain cards' rule (Progressions): the best sets, each counted up to the target, the weaker
    // side of a one-sided set, warm-ups and assisted sets left out. The old rule summed sets uncapped
    // and averaged the sides, so one set of 30 "cleared" 3 x 10.
    val standard = Standard(targetSets, targetValue)
    val sessions = Progressions.sessions(exerciseRecords, exercise.laterality == "Unilateral")
    if (sessions.isEmpty()) {
        return ChallengeStatus(level = exercise.sortOrder, status = ChallengeResult.NoRecord, achievementRate = 0, lastAchievedDate = null)
    }

    val lastMet = sessions.lastOrNull { Progressions.meets(it, standard) }
    if (lastMet != null) {
        return ChallengeStatus(
            level = exercise.sortOrder,
            status = ChallengeResult.Perfect,
            achievementRate = 100,
            lastAchievedDate = lastMet.date
        )
    }

    val bestRate = sessions.maxOf { Progressions.percentOf(it, standard) }

    val status = when {
        bestRate >= 75 -> ChallengeResult.Good
        bestRate >= 50 -> ChallengeResult.NearlyThere
        else -> ChallengeResult.NeedWork
    }

    return ChallengeStatus(
        level = exercise.sortOrder,
        status = status,
        achievementRate = bestRate,
        lastAchievedDate = null
    )
}
