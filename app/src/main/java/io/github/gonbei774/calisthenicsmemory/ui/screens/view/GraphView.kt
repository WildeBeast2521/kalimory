package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.data.v2.leftDistanceCm
import io.github.gonbei774.calisthenicsmemory.data.v2.leftValue
import io.github.gonbei774.calisthenicsmemory.util.kgRoundedText
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalConnectedChoice
import io.github.gonbei774.calisthenicsmemory.ui.design.component.KalEmptyState
import io.github.gonbei774.calisthenicsmemory.ui.theme.Spacing
import androidx.compose.ui.platform.LocalConfiguration
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraphView(
    exercises: List<Exercise>,
    records: List<HistorySet>,
    selectedExerciseFilter: Exercise?,
    selectedPeriod: Period?,
    onOpenLibrary: () -> Unit = {},
    /** The body weight list: an exercise with a share of body weight counts it in its volume. */
    bodyWeights: List<BodyWeight> = emptyList(),
    onOpenBodyWeight: () -> Unit = {},
    /** What sits above the charts and scrolls with them. */
    header: @Composable () -> Unit = {},
) {
    val firstDay = firstDayOfWeek()
    val cs = MaterialTheme.colorScheme
    val kg = stringResource(R.string.unit_kg)
    // The app's language: numbers use its decimal mark, and the text updates if it changes.
    val numberLocale = LocalConfiguration.current.locales[0]
    var selectedGraphType by remember { mutableStateOf(GraphType.Average) }
    var isDistanceInverted by remember { mutableStateOf(false) }

    if (exercises.isEmpty()) {
        KalEmptyState(
            title = stringResource(R.string.no_exercises_yet_workout),
            body = stringResource(R.string.add_exercises_in_library),
            actionLabel = stringResource(R.string.open_library),
            onAction = onOpenLibrary,
        )
        return
    }

    if (selectedExerciseFilter == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.select_exercise_please),
                    fontSize = 18.sp,
                    color = cs.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.select_from_top),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // Padding in the list, not around it, so rows scroll to the navigation bar instead of ending above it.
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { header() }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically
            ) {
                KalConnectedChoice(
                    options = GraphType.entries,
                    selected = selectedGraphType,
                    onSelect = { type -> type?.let { selectedGraphType = it } },
                    label = { stringResource(it.displayNameResId) },
                    fill = false,
                )

                // The invert toggle only with distance tracking.
                if (selectedExerciseFilter.distanceTrackingEnabled) {
                    FilterChip(
                        selected = isDistanceInverted,
                        onClick = { isDistanceInverted = !isDistanceInverted },
                        label = {
                            Icon(
                                AppIcons.Invert,
                                contentDescription = stringResource(R.string.invert),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.secondaryContainer,
                            selectedLabelColor = cs.onSecondaryContainer,
                            containerColor = cs.surfaceContainerHigh,
                            labelColor = cs.onSurfaceVariant
                        )
                    )
                }
            }
        }

        item {
            val unit = unitSuffix(stringResource(if (selectedExerciseFilter!!.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds))
            val graphData = remember(selectedExerciseFilter, records, selectedPeriod, selectedGraphType, unit) {
                prepareGraphData(
                    exercise = selectedExerciseFilter!!,
                    records = records,
                    period = selectedPeriod,
                    graphType = selectedGraphType,
                    unit = unit,
                    firstDay = firstDay
                )
            }

            val allGraphData = remember(selectedExerciseFilter, records, selectedGraphType, unit) {
                prepareGraphData(selectedExerciseFilter!!, records, null, selectedGraphType, unit, firstDay)
            }

            // Distance min and max over all time, so the scale stays put whatever the period.
            val allTimeDistanceRange = remember(selectedExerciseFilter, records) {
                if (selectedExerciseFilter!!.distanceTrackingEnabled) {
                    val allDistances = records
                        .filter { it.exerciseId == selectedExerciseFilter!!.id }
                        .flatMap { listOfNotNull(it.distanceCm, it.leftDistanceCm) }
                        .map { it.toFloat() }
                    if (allDistances.isNotEmpty()) {
                        Pair(allDistances.minOrNull() ?: 0f, allDistances.maxOrNull() ?: 0f)
                    } else null
                } else null
            }

            val holds = selectedExerciseFilter!!.type != "Dynamic"
            DayChart(
                title = stringResource(if (holds) R.string.chart_title_hold else R.string.chart_title_reps),
                data = graphData,
                all = allGraphData,
                period = selectedPeriod,
                scale = { calculateYAxisLabels(0f, yAxisTop(it)) },
                format = { "${it.roundToInt()}$unit" },
                emptyHint = stringResource(R.string.record_training_for_exercise),
                // Numbers only on the scale; the unit is named once above it, so "1 reps" never appears.
                axisFormat = { "${it.toInt()}" },
                unit = unit.trim(),
                isDistanceInverted = isDistanceInverted,
                allTimeDistanceRange = allTimeDistanceRange,
            )
        }

        // Volume graph (only with weight tracking). A share of body weight gives a rep exercise a load too.
        if (selectedExerciseFilter.weightTrackingEnabled || selectedExerciseFilter.bodyWeightPercent != null) {
            // Volume (reps x kg) only means something for rep exercises; a hold has the max weight chart alone.
            if (selectedExerciseFilter.type == "Dynamic") item {
                val volumeData = remember(selectedExerciseFilter, records, selectedPeriod, bodyWeights) {
                    prepareVolumeData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = selectedPeriod,
                        firstDay = firstDay,
                        bodyWeights = bodyWeights
                    )
                }

                val allVolumeData = remember(selectedExerciseFilter, records, bodyWeights) {
                    prepareVolumeData(selectedExerciseFilter, records, null, firstDay, bodyWeights)
                }

                VolumeChart(
                    data = volumeData,
                    period = selectedPeriod,
                    all = allVolumeData
                )
            }

            // What the body weight leaves out, and the heaviest load per body weight.
            if (selectedExerciseFilter.bodyWeightPercent != null && selectedExerciseFilter.type == "Dynamic") {
                item {
                    val allLoadPercent = remember(selectedExerciseFilter, records, bodyWeights) {
                        prepareLoadPercentData(selectedExerciseFilter, records, null, firstDay, bodyWeights)
                    }
                    val loadPercent = remember(selectedExerciseFilter, records, selectedPeriod, bodyWeights) {
                        prepareLoadPercentData(selectedExerciseFilter, records, selectedPeriod, firstDay, bodyWeights)
                    }
                    val missing = remember(selectedExerciseFilter, records, selectedPeriod, bodyWeights) {
                        daysWithoutBodyWeight(selectedExerciseFilter, records, selectedPeriod, firstDay, bodyWeights)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BodyWeightNote(missing, hasEntries = bodyWeights.isNotEmpty(), onOpenBodyWeight)
                        if (loadPercent.isNotEmpty()) {
                            DayChart(
                                title = stringResource(R.string.heaviest_load_per_body_weight),
                                data = loadPercent.map { GraphDataPoint(it.date, it.maxWeightKg) },
                                all = allLoadPercent.map { GraphDataPoint(it.date, it.maxWeightKg) },
                                period = selectedPeriod,
                                scale = { calculateWeightYAxisLabels(0f, it) },
                                format = { String.format(numberLocale, "%.0f%%", it) },
                                emptyHint = stringResource(R.string.record_weight_for_graph),
                            )
                        }
                    }
                }
            }

            // Max weight graph (only with weight tracking).
            item {
                val weightData = remember(selectedExerciseFilter, records, selectedPeriod) {
                    prepareWeightData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = selectedPeriod,
                        firstDay = firstDay
                    )
                }

                val allWeightData = remember(selectedExerciseFilter, records) {
                    prepareWeightData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = null,
                        firstDay = firstDay
                    )
                }

                // Date range of all records, to share the main chart's x axis.
                val allRecordsDateRange = remember(selectedExerciseFilter, records) {
                    val exerciseRecords = records.filter { it.exerciseId == selectedExerciseFilter.id }
                    if (exerciseRecords.isNotEmpty()) {
                        val dates = exerciseRecords.mapNotNull {
                            try { LocalDate.parse(it.date) } catch (e: Exception) { null }
                        }
                        if (dates.isNotEmpty()) {
                            Pair(dates.minOrNull()!!, dates.maxOrNull()!!)
                        } else null
                    } else null
                }

                DayChart(
                    title = stringResource(R.string.chart_title_weight),
                    data = weightData.map { GraphDataPoint(it.date, it.maxWeightKg) },
                    all = allWeightData.map { GraphDataPoint(it.date, it.maxWeightKg) },
                    period = selectedPeriod,
                    scale = { calculateWeightYAxisLabels(0f, it) },
                    format = { "${kgRoundedText(it, numberLocale)} $kg" },
                    emptyHint = stringResource(R.string.record_weight_for_graph),
                    allTimeMax = allWeightData.maxOfOrNull { it.maxWeightKg } ?: 0f,
                    allRecordsDateRange = allRecordsDateRange,
                )
            }
        }

        // Assistance graph (only with assistance tracking).
        if (selectedExerciseFilter.assistanceTrackingEnabled) {
            item {
                val assistanceData = remember(selectedExerciseFilter, records, selectedPeriod) {
                    prepareAssistanceData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = selectedPeriod,
                        firstDay = firstDay
                    )
                }

                val allTimeAssistance = remember(selectedExerciseFilter, records) {
                    val allAssistanceData = prepareAssistanceData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = null,
                        firstDay = firstDay
                    )
                    allAssistanceData.maxOfOrNull { it.assistanceKg } ?: 0f
                }

                // Date range of all records, to share the main chart's x axis.
                val allRecordsDateRange = remember(selectedExerciseFilter, records) {
                    val exerciseRecords = records.filter { it.exerciseId == selectedExerciseFilter.id }
                    if (exerciseRecords.isNotEmpty()) {
                        val dates = exerciseRecords.mapNotNull {
                            try { LocalDate.parse(it.date) } catch (e: Exception) { null }
                        }
                        if (dates.isNotEmpty()) {
                            Pair(dates.minOrNull()!!, dates.maxOrNull()!!)
                        } else null
                    } else null
                }

                DayChart(
                    title = stringResource(R.string.chart_title_assistance),
                    data = assistanceData.map { GraphDataPoint(it.date, it.assistanceKg) },
                    period = selectedPeriod,
                    scale = { calculateAssistanceYAxisLabels(0f, it) },
                    format = { "${kgRoundedText(it, numberLocale)} $kg" },
                    emptyHint = stringResource(R.string.record_assistance_for_graph),
                    allTimeMax = allTimeAssistance,
                    // Less help is the goal.
                    marksBests = false,
                    allRecordsDateRange = allRecordsDateRange,
                )
            }
        }

        item {
            val stats = remember(selectedExerciseFilter, records, selectedPeriod, bodyWeights) {
                calculateStatistics(
                    exercise = selectedExerciseFilter!!,
                    records = records,
                    period = selectedPeriod,
                    firstDay = firstDay,
                    bodyWeights = bodyWeights
                )
            }

            StatisticsSummary(
                statistics = stats,
                exercise = selectedExerciseFilter!!
            )
        }
    }
}

/**
 * Whether a day's sets are charted as right and left: the exercise is one-sided, or a set that day has a
 * left value. Deciding from the first set alone drew a one-sided day as two-sided when that set had no left.
 */
internal fun isOneSided(exercise: Exercise, sets: List<HistorySet>): Boolean =
    exercise.laterality == "Unilateral" || sets.any { it.leftValue != null }
