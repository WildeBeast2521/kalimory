package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import java.util.Locale
import androidx.compose.ui.platform.LocalConfiguration
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import kotlin.math.abs
import androidx.compose.ui.graphics.toArgb
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.weekOf
import io.github.gonbei774.calisthenicsmemory.ui.theme.firstDayOfWeek
import java.time.DayOfWeek
import io.github.gonbei774.calisthenicsmemory.ui.icons.AppIcons
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.gonbei774.calisthenicsmemory.R
import androidx.compose.material3.OutlinedButton
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import io.github.gonbei774.calisthenicsmemory.ui.components.common.EmptyState
import io.github.gonbei774.calisthenicsmemory.ui.components.common.ConnectedChoices
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.gonbei774.calisthenicsmemory.data.v2.leftWeightG
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import io.github.gonbei774.calisthenicsmemory.ui.theme.*
import io.github.gonbei774.calisthenicsmemory.viewmodel.TrainingViewModel
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

// データクラス
data class GraphDataPoint(
    val date: String,
    val value: Float,
    val label: String = "",
    val valueLeft: Float? = null,  // Unilateral用の左側の値
    val distanceCm: Float? = null  // 距離トラッキング用
)

// ボリュームグラフ用データクラス
data class VolumeDataPoint(
    val date: String,
    val volumeRight: Float,        // kg（Bilateral時はこれのみ使用）
    val volumeLeft: Float? = null  // Unilateral用
)

// アシストグラフ用データクラス
data class AssistanceDataPoint(
    val date: String,
    val assistanceKg: Float        // アシスト量（kg）
)

// 最大重量グラフ用データクラス
data class WeightDataPoint(
    val date: String,
    val maxWeightKg: Float          // その日の最大重量（kg）
)

/** What a screen reader says for a chart: its date range, the latest value and the highest (empty for no data). */
@Composable
private fun chartSummary(dates: List<String>, values: List<Float>): String {
    if (dates.isEmpty() || values.isEmpty()) return ""
    return stringResource(R.string.chart_summary, dates.first(), dates.last(), values.last().roundToInt(), values.max().roundToInt())
}

enum class Period(val days: Int, val displayNameResId: Int) {
    OneWeek(7, R.string.period_one_week),
    OneMonth(30, R.string.period_one_month),
    ThreeMonths(90, R.string.period_three_months),
    OneYear(365, R.string.period_one_year),
}

/**
 * The first day [this] period covers, up to and including [today]. One week is the calendar
 * week from the user's first day of the week, as on Today; the longer periods count back.
 */
fun Period.startDate(today: LocalDate, firstDay: DayOfWeek): LocalDate = when (this) {
    Period.OneWeek -> weekOf(today, firstDay).first()
    else -> today.minusDays(days.toLong() - 1)
}

enum class GraphType(val displayNameResId: Int) {
    Average(R.string.graph_type_average),
    Max(R.string.graph_type_max),
    Total(R.string.graph_type_total)
}

data class Statistics(
    val totalSets: Int,
    val average: Float,
    val max: Int,
    val min: Int,
    val weeklyChange: Int,
    // Unilateral用
    val averageLeft: Float? = null,
    val maxLeft: Int? = null,
    val minLeft: Int? = null,
    // 荷重統計（weightTrackingEnabled時のみ有効）
    val maxDailyVolume: Float? = null,    // 最大日ボリューム (kg)
    val avgDailyVolume: Float? = null,    // 平均日ボリューム (kg)
    val maxDailyVolumeLeft: Float? = null,    // 最大日ボリューム左 (kg) - Unilateral用
    val avgDailyVolumeLeft: Float? = null,    // 平均日ボリューム左 (kg) - Unilateral用
    val maxWeight: Float? = null,         // 最大荷重 (kg)
    val avgWeight: Float? = null,         // 平均荷重 (kg)
    // The heaviest load as a share of that day's body weight, in percent: only for a share of body weight (ADR 0016).
    val heaviestLoadPercent: Int? = null
)

private class WeightStats(
    val maxDailyVolume: Float?,
    val avgDailyVolume: Float?,
    val maxDailyVolumeLeft: Float?,
    val avgDailyVolumeLeft: Float?,
    val maxWeight: Float?,
    val avgWeight: Float?,
)

// グラフ表示コンポーネント
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraphView(
    exercises: List<Exercise>,
    records: List<HistorySet>,
    selectedExerciseFilter: Exercise?,
    selectedPeriod: Period?,
    onOpenLibrary: () -> Unit = {},
    /** The body weight list (ADR 0016): an exercise with a share of body weight counts it in its volume. */
    bodyWeights: List<BodyWeight> = emptyList(),
    onOpenBodyWeight: () -> Unit = {},
) {
    val firstDay = firstDayOfWeek()
    val cs = MaterialTheme.colorScheme
    var selectedGraphType by remember { mutableStateOf(GraphType.Average) }
    var isDistanceInverted by remember { mutableStateOf(false) }

    if (exercises.isEmpty()) {
        EmptyState(
            text = stringResource(R.string.add_exercises_in_library),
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
        // グラフタイプ選択
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = cs.surfaceContainerLow
                ),
                shape = MaterialTheme.shapes.large
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConnectedChoices(
                        options = GraphType.entries,
                        selected = selectedGraphType,
                        onSelect = { type -> type?.let { selectedGraphType = it } },
                        label = { stringResource(it.displayNameResId) },
                        fill = false,
                    )

                    // 距離トラッキング有効時のみ反転トグルを表示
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
        }

        // グラフ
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

            // 全期間の距離min/maxを計算（フィルター期間に関係なくスケールを固定）
            val allTimeDistanceRange = remember(selectedExerciseFilter, records) {
                if (selectedExerciseFilter!!.distanceTrackingEnabled) {
                    val allDistances = records
                        .filter { it.exerciseId == selectedExerciseFilter!!.id }
                        .mapNotNull { it.distanceCm?.toFloat() }
                    if (allDistances.isNotEmpty()) {
                        Pair(allDistances.minOrNull() ?: 0f, allDistances.maxOrNull() ?: 0f)
                    } else null
                } else null
            }

            LineChart(
                data = graphData,
                exercise = selectedExerciseFilter!!,
                period = selectedPeriod,
                isDistanceInverted = isDistanceInverted,
                allTimeDistanceRange = allTimeDistanceRange
            )
        }

        // ボリュームグラフ（荷重トラッキング有効時のみ）. A share of body weight gives a rep exercise a load too.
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

                val allTimeVolumeMax = remember(selectedExerciseFilter, records, bodyWeights) {
                    val allVolumeData = prepareVolumeData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = null,
                        firstDay = firstDay,
                        bodyWeights = bodyWeights
                    )
                    val maxRight = allVolumeData.maxOfOrNull { it.volumeRight } ?: 0f
                    val maxLeft = allVolumeData.mapNotNull { it.volumeLeft }.maxOrNull() ?: 0f
                    maxOf(maxRight, maxLeft)
                }

                VolumeChart(
                    data = volumeData,
                    period = selectedPeriod,
                    allTimeVolumeMax = allTimeVolumeMax
                )
            }

            // What the body weight leaves out, and the heaviest load per body weight (ADR 0016).
            if (selectedExerciseFilter.bodyWeightPercent != null && selectedExerciseFilter.type == "Dynamic") {
                item {
                    val loadPercent = remember(selectedExerciseFilter, records, selectedPeriod, bodyWeights) {
                        prepareLoadPercentData(selectedExerciseFilter, records, selectedPeriod, firstDay, bodyWeights)
                    }
                    val missing = remember(selectedExerciseFilter, records, selectedPeriod, bodyWeights) {
                        daysWithoutBodyWeight(selectedExerciseFilter, records, selectedPeriod, firstDay, bodyWeights)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BodyWeightNote(missing, hasEntries = bodyWeights.isNotEmpty(), onOpenBodyWeight)
                        if (loadPercent.isNotEmpty()) {
                            val range = Pair(0f, loadPercent.maxOf { it.maxWeightKg })
                            WeightChart(
                                data = loadPercent,
                                period = selectedPeriod,
                                allTimeWeightRange = range,
                                legend = stringResource(R.string.heaviest_load_per_body_weight),
                                valueFormat = { locale, value -> String.format(locale, "%.0f%%", value) },
                            )
                        }
                    }
                }
            }

            // 最大重量グラフ（荷重トラッキング有効時のみ）
            item {
                val weightData = remember(selectedExerciseFilter, records, selectedPeriod) {
                    prepareWeightData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = selectedPeriod,
                        firstDay = firstDay
                    )
                }

                val allTimeWeightRange = remember(selectedExerciseFilter, records) {
                    val allWeightData = prepareWeightData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = null,
                        firstDay = firstDay
                    )
                    if (allWeightData.isNotEmpty()) {
                        Pair(
                            allWeightData.minOf { it.maxWeightKg },
                            allWeightData.maxOf { it.maxWeightKg }
                        )
                    } else {
                        Pair(0f, 0f)
                    }
                }

                // 全記録の日付範囲を計算（メインチャートと同じX軸範囲にするため）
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

                WeightChart(
                    data = weightData,
                    period = selectedPeriod,
                    allTimeWeightRange = allTimeWeightRange,
                    allRecordsDateRange = allRecordsDateRange
                )
            }
        }

        // アシストグラフ（アシストトラッキング有効時のみ）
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

                val allTimeAssistanceRange = remember(selectedExerciseFilter, records) {
                    val allAssistanceData = prepareAssistanceData(
                        exercise = selectedExerciseFilter,
                        records = records,
                        period = null,
                        firstDay = firstDay
                    )
                    if (allAssistanceData.isNotEmpty()) {
                        Pair(
                            allAssistanceData.minOfOrNull { it.assistanceKg } ?: 0f,
                            allAssistanceData.maxOfOrNull { it.assistanceKg } ?: 0f
                        )
                    } else {
                        Pair(0f, 0f)
                    }
                }

                // 全記録の日付範囲を計算（メインチャートと同じX軸範囲にするため）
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

                AssistanceChart(
                    data = assistanceData,
                    period = selectedPeriod,
                    allTimeAssistanceRange = allTimeAssistanceRange,
                    allRecordsDateRange = allRecordsDateRange
                )
            }
        }

        // 統計サマリー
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

// グラフデータ準備関数
/**
 * Whether a day's sets are charted as right and left: the exercise is one-sided, or a set that day has a
 * left value. Deciding from the first set alone drew a one-sided day as two-sided when that set had no left.
 */
internal fun isOneSided(exercise: Exercise, sets: List<HistorySet>): Boolean =
    exercise.laterality == "Unilateral" || sets.any { it.valueLeft != null }

fun prepareGraphData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    graphType: GraphType,
    unit: String,
    firstDay: DayOfWeek
): List<GraphDataPoint> {
    // 対象種目の記録を抽出
    // Warm-ups are not part of any graph or statistic (ADR 0012).
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return emptyList()
    }

    // 期間でフィルター（nullの場合は全期間）
    val today = AppClock.today()
    val filteredRecords = if (period == null) {
        exerciseRecords
    } else {
        val cutoffDate = period.startDate(today, firstDay)
        exerciseRecords.filter { record ->
            try {
                val recordDate = LocalDate.parse(record.date)
                recordDate >= cutoffDate && recordDate <= today
            } catch (e: Exception) {
                false
            }
        }
    }

    if (filteredRecords.isEmpty()) {
        return emptyList()
    }

    // 日付ごとにグループ化して値を計算
    val sessionsByDate = filteredRecords
        .groupBy { it.date }
        .mapValues { (_, sessionRecords) ->
            // Bilateral/Unilateral で分岐
            val isUnilateral = isOneSided(exercise, sessionRecords)

            // 距離の加重平均を計算（距離トラッキング有効時のみ）
            val weightedDistance: Float? = if (exercise.distanceTrackingEnabled) {
                val distanceRecords = sessionRecords.filter { it.distanceCm != null }
                if (distanceRecords.isNotEmpty()) {
                    val totalReps = distanceRecords.sumOf { it.valueRight }
                    if (totalReps > 0) {
                        distanceRecords.sumOf { (it.distanceCm ?: 0) * it.valueRight } / totalReps.toFloat()
                    } else {
                        distanceRecords.mapNotNull { it.distanceCm }.average().toFloat()
                    }
                } else {
                    null
                }
            } else {
                null
            }

            if (isUnilateral) {
                // Unilateral: 左右別々に計算
                val valuesRight = sessionRecords.map { it.valueRight.toDouble() }
                val valuesLeft = sessionRecords.mapNotNull { it.valueLeft?.toDouble() }

                val valueRight = when (graphType) {
                    GraphType.Average -> valuesRight.average().toFloat()
                    GraphType.Max -> valuesRight.maxOrNull()?.toFloat() ?: 0f
                    GraphType.Total -> valuesRight.sum().toFloat()
                }

                val valueLeft = if (valuesLeft.isNotEmpty()) {
                    when (graphType) {
                        GraphType.Average -> valuesLeft.average().toFloat()
                        GraphType.Max -> valuesLeft.maxOrNull()?.toFloat() ?: 0f
                        GraphType.Total -> valuesLeft.sum().toFloat()
                    }
                } else {
                    0f
                }

                Triple(valueRight, valueLeft, weightedDistance)
            } else {
                // Bilateral: 右側のみ
                val values = sessionRecords.map { it.valueRight.toDouble() }
                val value = when (graphType) {
                    GraphType.Average -> values.average().toFloat()
                    GraphType.Max -> values.maxOrNull()?.toFloat() ?: 0f
                    GraphType.Total -> values.sum().toFloat()
                }
                Triple(value, null, weightedDistance)
            }
        }

    // データポイントを作成
    return sessionsByDate.map { (date, values) ->
        val (valueRight, valueLeft, distanceCm) = values

        val label = if (valueLeft != null) {
            String.format(Locale.getDefault(), "$date: R%d$unit / L%d$unit", valueRight.roundToInt(), valueLeft.roundToInt())
        } else {
            String.format(Locale.getDefault(), "$date: %d$unit", valueRight.roundToInt())
        }

        GraphDataPoint(
            date = date,
            value = valueRight,
            valueLeft = valueLeft,
            label = label,
            distanceCm = distanceCm
        )
    }.sortedBy { it.date }
}

// ボリュームデータ準備関数
fun prepareVolumeData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek,
    bodyWeights: List<BodyWeight> = emptyList()
): List<VolumeDataPoint> {
    // 荷重トラッキングが無効な場合は空リスト
    // Volume is reps times kilograms. For a hold it would be seconds times kilograms, a number that
    // means nothing, so holds have none (their max weight is still charted).
    if ((!exercise.weightTrackingEnabled && exercise.bodyWeightPercent == null) || exercise.type != "Dynamic") {
        return emptyList()
    }
    // A share of body weight: every rep has a load, the share of that day's body weight plus what was added.
    if (exercise.bodyWeightPercent != null) {
        return shareVolumes(exercise, setsInPeriod(exercise, records, period, firstDay), bodyWeights).days
            .map { VolumeDataPoint(it.date, it.volumeRight, it.volumeLeft) }
    }

    // 対象種目の記録を抽出
    // Warm-ups are not part of any graph or statistic (ADR 0012).
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return emptyList()
    }

    // 期間でフィルター（nullの場合は全期間）
    val today = AppClock.today()
    val filteredRecords = if (period == null) {
        exerciseRecords
    } else {
        val cutoffDate = period.startDate(today, firstDay)
        exerciseRecords.filter { record ->
            try {
                val recordDate = LocalDate.parse(record.date)
                recordDate >= cutoffDate && recordDate <= today
            } catch (e: Exception) {
                false
            }
        }
    }

    if (filteredRecords.isEmpty()) {
        return emptyList()
    }

    // 荷重データがあるレコードのみ抽出
    val recordsWithWeight = filteredRecords.filter { (it.weightG ?: 0) > 0 || (it.leftWeightG ?: 0) > 0 }
    if (recordsWithWeight.isEmpty()) {
        return emptyList()
    }

    // 日付ごとにグループ化してボリュームを計算
    val volumeByDate = recordsWithWeight
        .groupBy { it.date }
        .mapValues { (_, sessionRecords) ->
            val isUnilateral = isOneSided(exercise, sessionRecords)

            if (isUnilateral) {
                // Unilateral: 左右別々にボリューム計算
                val volumeRight = sessionRecords.sumOf { record ->
                    record.valueRight * (record.weightG ?: 0) / 1000.0
                }.toFloat()
                val volumeLeft = sessionRecords.sumOf { record ->
                    (record.valueLeft ?: 0) * (record.leftWeightG ?: 0) / 1000.0
                }.toFloat()
                Pair(volumeRight, volumeLeft)
            } else {
                // Bilateral: 右側のみ
                val volume = sessionRecords.sumOf { record ->
                    record.valueRight * (record.weightG ?: 0) / 1000.0
                }.toFloat()
                Pair(volume, null)
            }
        }

    // データポイントを作成
    return volumeByDate.map { (date, volumes) ->
        val (volumeRight, volumeLeft) = volumes
        VolumeDataPoint(
            date = date,
            volumeRight = volumeRight,
            volumeLeft = volumeLeft
        )
    }.sortedBy { it.date }
}

/** The sets of [exercise] that count as work in [period] (null for all time), as the graphs read them. */
internal fun setsInPeriod(exercise: Exercise, records: List<HistorySet>, period: Period?, firstDay: DayOfWeek): List<HistorySet> {
    val sets = records.filter { it.countsAsWork && it.exerciseId == exercise.id }
    if (period == null) return sets
    val cutoff = period.startDate(AppClock.today(), firstDay)
    val today = AppClock.today()
    return sets.filter { runCatching { LocalDate.parse(it.date) }.getOrNull()?.let { d -> d >= cutoff && d <= today } == true }
}

/** The heaviest load of each day as a share of that day's body weight, for the chart under the volume chart. */
fun prepareLoadPercentData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek,
    bodyWeights: List<BodyWeight>
): List<WeightDataPoint> =
    shareVolumes(exercise, setsInPeriod(exercise, records, period, firstDay), bodyWeights).days
        .map { WeightDataPoint(it.date, it.heaviestPercent.toFloat()) }

/** How many training days in [period] have no body weight yet and so are not counted. */
fun daysWithoutBodyWeight(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek,
    bodyWeights: List<BodyWeight>
): Int = shareVolumes(exercise, setsInPeriod(exercise, records, period, firstDay), bodyWeights).daysWithoutBodyWeight

/** Under the volume chart: that days before the first body weight are not counted, or that there is no body weight yet. */
@Composable
private fun BodyWeightNote(missingDays: Int, hasEntries: Boolean, onOpenBodyWeight: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    when {
        !hasEntries -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.body_weight_none_yet), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            OutlinedButton(onClick = onOpenBodyWeight) { Text(stringResource(R.string.body_weight_add)) }
        }
        missingDays > 0 -> Text(stringResource(R.string.body_weight_not_counted, missingDays), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
    }
}

// アシストデータ準備関数
fun prepareAssistanceData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek
): List<AssistanceDataPoint> {
    // アシストトラッキングが無効な場合は空リスト
    if (!exercise.assistanceTrackingEnabled) {
        return emptyList()
    }

    // 対象種目の記録を抽出
    // Warm-ups are not part of any graph or statistic (ADR 0012).
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return emptyList()
    }

    // 期間でフィルター（nullの場合は全期間）
    val today = AppClock.today()
    val filteredRecords = if (period == null) {
        exerciseRecords
    } else {
        val cutoffDate = period.startDate(today, firstDay)
        exerciseRecords.filter { record ->
            try {
                val recordDate = LocalDate.parse(record.date)
                recordDate >= cutoffDate && recordDate <= today
            } catch (e: Exception) {
                false
            }
        }
    }

    if (filteredRecords.isEmpty()) {
        return emptyList()
    }

    // アシストデータがあるレコードのみ抽出
    val recordsWithAssistance = filteredRecords.filter { it.assistanceG != null && it.assistanceG > 0 }
    if (recordsWithAssistance.isEmpty()) {
        return emptyList()
    }

    // 日付ごとにグループ化してアシスト量の加重平均を計算（レップ数で重み付け）
    val assistanceByDate = recordsWithAssistance
        .groupBy { it.date }
        .mapValues { (_, sessionRecords) ->
            val totalReps = sessionRecords.sumOf { it.valueRight }
            if (totalReps > 0) {
                sessionRecords.sumOf { (it.assistanceG ?: 0) * it.valueRight } / totalReps.toFloat() / 1000f
            } else {
                sessionRecords.mapNotNull { it.assistanceG }.average().toFloat() / 1000f
            }
        }

    // データポイントを作成
    return assistanceByDate.map { (date, assistanceKg) ->
        AssistanceDataPoint(
            date = date,
            assistanceKg = assistanceKg
        )
    }.sortedBy { it.date }
}

// 最大重量データ準備関数
fun prepareWeightData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek
): List<WeightDataPoint> {
    // 荷重トラッキングが無効な場合は空リスト
    if (!exercise.weightTrackingEnabled) {
        return emptyList()
    }

    // 対象種目の記録を抽出
    // Warm-ups are not part of any graph or statistic (ADR 0012).
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return emptyList()
    }

    // 期間でフィルター（nullの場合は全期間）
    val today = AppClock.today()
    val filteredRecords = if (period == null) {
        exerciseRecords
    } else {
        val cutoffDate = period.startDate(today, firstDay)
        exerciseRecords.filter { record ->
            try {
                val recordDate = LocalDate.parse(record.date)
                recordDate >= cutoffDate && recordDate <= today
            } catch (e: Exception) {
                false
            }
        }
    }

    if (filteredRecords.isEmpty()) {
        return emptyList()
    }

    // 荷重データがあるレコードのみ抽出
    val recordsWithWeight = filteredRecords.filter { (it.weightG ?: 0) > 0 || (it.leftWeightG ?: 0) > 0 }
    if (recordsWithWeight.isEmpty()) {
        return emptyList()
    }

    // 日付ごとにグループ化してその日の最大重量を取得
    val maxWeightByDate = recordsWithWeight
        .groupBy { it.date }
        .mapValues { (_, sessionRecords) ->
            (sessionRecords.maxOf { maxOf(it.weightG ?: 0, it.leftWeightG ?: 0) }) / 1000f
        }

    // データポイントを作成
    return maxWeightByDate.map { (date, maxWeightKg) ->
        WeightDataPoint(
            date = date,
            maxWeightKg = maxWeightKg
        )
    }.sortedBy { it.date }
}

// 折れ線グラフコンポーネント
@Composable
fun LineChart(
    data: List<GraphDataPoint>,
    exercise: Exercise,
    period: Period?,
    isDistanceInverted: Boolean = false,
    allTimeDistanceRange: Pair<Float, Float>? = null
) {
    val cs = MaterialTheme.colorScheme
    val hasDistanceData = data.any { it.distanceCm != null }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (hasDistanceData) 340.dp else 300.dp),
        colors = CardDefaults.cardColors(
            containerColor = cs.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                if (data.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.no_data),
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.record_training_for_exercise),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    SimpleLineChart(
                        data = data,
                        exercise = exercise,
                        period = period,
                        isDistanceInverted = isDistanceInverted,
                        allTimeDistanceRange = allTimeDistanceRange
                    )
                }
            }

            // 凡例（距離データがある場合のみ）
            if (hasDistanceData && data.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 回数
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(cs.primary, CircleShape)
                    )
                    Text(
                        text = " ${stringResource(R.string.legend_reps)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.width(24.dp))

                    // 距離
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(cs.secondary, CircleShape)
                    )
                    Text(
                        text = " ${stringResource(if (isDistanceInverted) R.string.legend_distance_inverted else R.string.legend_distance)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SimpleLineChart(
    data: List<GraphDataPoint>,
    exercise: Exercise,
    period: Period?,
    isDistanceInverted: Boolean = false,
    allTimeDistanceRange: Pair<Float, Float>? = null
) {
    val firstDay = firstDayOfWeek()
    val cs = MaterialTheme.colorScheme
    // Unilateral判定
    val isUnilateral = data.any { it.valueLeft != null }

    // 距離データの有無を判定
    val distanceValues = data.mapNotNull { it.distanceCm }
    val hasDistanceData = distanceValues.isNotEmpty()

    // 単位文字列を取得（@Composable関数内でのみ取得可能）
    val unit = unitSuffix(stringResource(if (exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds))

    val summary = chartSummary(data.map { it.date }, data.map { it.value })
    Canvas(
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = summary }
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (data.isEmpty()) return@Canvas

        // maxValue: 左右両方を考慮
        val maxValue = if (isUnilateral) {
            maxOf(
                data.maxOfOrNull { it.value } ?: 1f,
                data.mapNotNull { it.valueLeft }.maxOrNull() ?: 1f
            )
        } else {
            data.maxOfOrNull { it.value } ?: 1f
        }.let { yAxisTop(it) }

        val minValue = 0f
        val range = (maxValue - minValue).coerceAtLeast(1f)

        // 距離データがある場合は右Y軸用にパディングを拡大
        val leftPadding = 50.dp.toPx()
        val bottomPadding = 16.dp.toPx()
        val topPadding = 32.dp.toPx()
        val rightPadding = if (hasDistanceData) 55.dp.toPx() else 30.dp.toPx()

        // 距離の最小/最大値とレンジ（全期間のデータを使用してスケールを固定）
        val minDistance = allTimeDistanceRange?.first ?: 0f
        val maxDistance = allTimeDistanceRange?.second ?: (if (hasDistanceData) distanceValues.maxOrNull() ?: 0f else 0f)
        // ±7%のマージンを追加
        val distanceMargin = (maxDistance - minDistance) * 0.07f
        val adjustedMinDistance = (minDistance - distanceMargin).coerceAtLeast(0f)
        val adjustedMaxDistance = maxDistance + distanceMargin
        val distanceRange = (adjustedMaxDistance - adjustedMinDistance).coerceAtLeast(1f)

        val graphWidth = size.width - leftPadding - rightPadding
        val graphHeight = size.height - topPadding - bottomPadding

        val textPaint = Paint().apply {
            color = cs.onSurfaceVariant.toArgb()
            textSize = 11.sp.toPx()
            isAntiAlias = true
        }

        val today = AppClock.today()
        val startDate = if (period == null) {
            try {
                LocalDate.parse(data.minOf { it.date })
            } catch (e: Exception) {
                today.minusDays(30)
            }
        } else {
            period.startDate(today, firstDay)
        }
        val endDate = today

        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
        val yLabels = calculateYAxisLabels(0f, maxValue)

        // Y軸グリッド線とラベル
        yLabels.forEach { labelValue ->
            val y = topPadding + graphHeight - ((labelValue - minValue) / range * graphHeight)

            drawLine(
                color = cs.outlineVariant.copy(alpha = 0.3f),
                start = Offset(leftPadding, y),
                end = Offset(size.width - rightPadding, y),
                strokeWidth = 1.dp.toPx()
            )

            // Numbers only; the unit is named once above the axis, so "1 reps" never appears.
            val labelText = "${labelValue.toInt()}"

            drawContext.canvas.nativeCanvas.drawText(
                labelText,
                leftPadding - 8.dp.toPx(),
                y + 4.dp.toPx(),
                textPaint.apply {
                    textAlign = Paint.Align.RIGHT
                }
            )
        }
        drawContext.canvas.nativeCanvas.drawText(
            unit.trim(),
            leftPadding - 8.dp.toPx(),
            topPadding - 12.dp.toPx(),
            textPaint.apply { textAlign = Paint.Align.RIGHT }
        )

        // 右Y軸ラベル描画（距離）- 底部のラベルはスキップしてX軸との干渉を回避
        if (hasDistanceData) {
            val distanceLabels = calculateDistanceYAxisLabels(adjustedMinDistance, adjustedMaxDistance)
            val bottomThreshold = topPadding + graphHeight - 15.dp.toPx() // 底部から15dpは描画しない

            distanceLabels.forEach { labelValue ->
                val normalizedValue = (labelValue - adjustedMinDistance) / distanceRange
                val y = if (isDistanceInverted) {
                    // 反転: 上が大きい値
                    topPadding + normalizedValue * graphHeight
                } else {
                    // 通常: 下が大きい値（距離増加=壁から離れる=難易度up）
                    topPadding + graphHeight - normalizedValue * graphHeight
                }

                // 底部に近いラベルはスキップ（X軸ラベルとの干渉回避）
                if (y < bottomThreshold) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "${labelValue.toInt()}cm",
                        size.width - rightPadding + 8.dp.toPx(),
                        y + 4.dp.toPx(),
                        textPaint.apply {
                            textAlign = Paint.Align.LEFT
                        }
                    )
                }
            }
        }

        // 右側の線（緑）
        val pathRight = Path()
        var isFirstPoint = true

        data.forEach { point ->
            try {
                val pointDate = LocalDate.parse(point.date)
                val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                val y = topPadding + graphHeight - ((point.value - minValue) / range * graphHeight)

                if (isFirstPoint) {
                    pathRight.moveTo(x, y)
                    isFirstPoint = false
                } else {
                    pathRight.lineTo(x, y)
                }
            } catch (e: Exception) {
                // ignore
            }
        }

        // 右側の線を描画（緑）
        drawPath(
            path = pathRight,
            color = cs.primary,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Unilateralの場合、左側の線も描画
        if (isUnilateral) {
            val pathLeft = Path()
            isFirstPoint = true

            data.forEach { point ->
                point.valueLeft?.let { leftValue ->
                    try {
                        val pointDate = LocalDate.parse(point.date)
                        val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                        val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                        val y = topPadding + graphHeight - ((leftValue - minValue) / range * graphHeight)

                        if (isFirstPoint) {
                            pathLeft.moveTo(x, y)
                            isFirstPoint = false
                        } else {
                            pathLeft.lineTo(x, y)
                        }
                    } catch (e: Exception) {
                        // ignore
                    }
                }
            }

            // 左側の線を描画（紫）
            drawPath(
                path = pathLeft,
                color = cs.primary,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // ポイント描画（右側）
        data.forEach { point ->
            try {
                val pointDate = LocalDate.parse(point.date)
                val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                val y = topPadding + graphHeight - ((point.value - minValue) / range * graphHeight)

                drawCircle(
                    color = cs.onSurface.copy(alpha = 0.4f),
                    radius = 6.dp.toPx(),
                    center = Offset(x, y)
                )

                drawCircle(
                    color = cs.primary.copy(alpha = 0.6f),
                    radius = 4.dp.toPx(),
                    center = Offset(x, y)
                )
            } catch (e: Exception) {
                // ignore
            }
        }

        // ポイント描画（左側）- Unilateralのみ
        if (isUnilateral) {
            data.forEach { point ->
                point.valueLeft?.let { leftValue ->
                    try {
                        val pointDate = LocalDate.parse(point.date)
                        val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                        val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                        val y = topPadding + graphHeight - ((leftValue - minValue) / range * graphHeight)

                        drawCircle(
                            color = cs.onSurface.copy(alpha = 0.4f),
                            radius = 6.dp.toPx(),
                            center = Offset(x, y)
                        )

                        drawCircle(
                            color = cs.primary.copy(alpha = 0.6f),
                            radius = 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                    } catch (e: Exception) {
                        // ignore
                    }
                }
            }
        }

        // 距離線の描画（cs.secondary）
        if (hasDistanceData) {
            val pathDistance = Path()
            var isFirstDistancePoint = true

            data.forEach { point ->
                point.distanceCm?.let { distance ->
                    try {
                        val pointDate = LocalDate.parse(point.date)
                        val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                        val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                        val normalizedDistance = (distance - adjustedMinDistance) / distanceRange
                        val y = if (isDistanceInverted) {
                            // 反転: 上が大きい値
                            topPadding + normalizedDistance * graphHeight
                        } else {
                            // 通常: 下が大きい値
                            topPadding + graphHeight - normalizedDistance * graphHeight
                        }

                        if (isFirstDistancePoint) {
                            pathDistance.moveTo(x, y)
                            isFirstDistancePoint = false
                        } else {
                            pathDistance.lineTo(x, y)
                        }
                    } catch (e: Exception) {
                        // ignore
                    }
                }
            }

            drawPath(
                path = pathDistance,
                color = cs.secondary,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // 距離ポイントの描画
            data.forEach { point ->
                point.distanceCm?.let { distance ->
                    try {
                        val pointDate = LocalDate.parse(point.date)
                        val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                        val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                        val normalizedDistance = (distance - adjustedMinDistance) / distanceRange
                        val y = if (isDistanceInverted) {
                            topPadding + normalizedDistance * graphHeight
                        } else {
                            topPadding + graphHeight - normalizedDistance * graphHeight
                        }

                        drawCircle(
                            color = cs.onSurface.copy(alpha = 0.4f),
                            radius = 6.dp.toPx(),
                            center = Offset(x, y)
                        )

                        drawCircle(
                            color = cs.secondary.copy(alpha = 0.6f),
                            radius = 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                    } catch (e: Exception) {
                        // ignore
                    }
                }
            }
        }

        // X軸ラベル
        val displayDates = calculateXAxisDisplayDates(startDate, endDate, period)

        displayDates.forEach { date ->
            val daysFromStart = ChronoUnit.DAYS.between(startDate, date).toInt()
            val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
            val y = size.height - bottomPadding + 20.dp.toPx()

            val dateText = axisDate(date)

            drawContext.canvas.nativeCanvas.drawText(
                dateText,
                x,
                y,
                textPaint.apply {
                    textAlign = Paint.Align.CENTER
                }
            )
        }
    }
}

// ボリュームグラフコンポーネント
@Composable
fun VolumeChart(
    data: List<VolumeDataPoint>,
    period: Period?,
    allTimeVolumeMax: Float
) {
    val cs = MaterialTheme.colorScheme
    val isUnilateral = data.any { it.volumeLeft != null }
    val volumeLabel = stringResource(R.string.legend_volume)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
        colors = CardDefaults.cardColors(
            containerColor = cs.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                if (data.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.no_data),
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.record_weight_for_graph),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    SimpleVolumeChart(
                        data = data,
                        period = period,
                        allTimeVolumeMax = allTimeVolumeMax
                    )
                }
            }

            // 凡例
            if (data.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isUnilateral) {
                        // Unilateral: 右/左
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(cs.primary, CircleShape)
                        )
                        Text(
                            text = " ${stringResource(R.string.right_short)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(cs.primary, CircleShape)
                        )
                        Text(
                            text = " ${stringResource(R.string.left_short)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        // Bilateral: ボリューム
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(cs.primary, CircleShape)
                        )
                        Text(
                            text = " $volumeLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SimpleVolumeChart(
    data: List<VolumeDataPoint>,
    period: Period?,
    allTimeVolumeMax: Float
) {
    // The app's language: numbers use its decimal mark, and the text updates if it changes.
    val numberLocale = LocalConfiguration.current.locales[0]
    val firstDay = firstDayOfWeek()
    val cs = MaterialTheme.colorScheme
    val isUnilateral = data.any { it.volumeLeft != null }

    val summary = chartSummary(data.map { it.date }, data.map { it.volumeRight })
    Canvas(
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = summary }
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (data.isEmpty()) return@Canvas

        // Y軸スケール: 0〜max
        val maxValue = allTimeVolumeMax.coerceAtLeast(1f)
        val minValue = 0f
        val range = maxValue

        val leftPadding = 50.dp.toPx()
        val bottomPadding = 16.dp.toPx()
        val topPadding = 32.dp.toPx()
        val rightPadding = 30.dp.toPx()

        val graphWidth = size.width - leftPadding - rightPadding
        val graphHeight = size.height - topPadding - bottomPadding

        val textPaint = Paint().apply {
            color = cs.onSurfaceVariant.toArgb()
            textSize = 11.sp.toPx()
            isAntiAlias = true
        }

        val today = AppClock.today()
        val startDate = if (period == null) {
            try {
                LocalDate.parse(data.minOf { it.date })
            } catch (e: Exception) {
                today.minusDays(30)
            }
        } else {
            period.startDate(today, firstDay)
        }
        val endDate = today

        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
        val yLabels = calculateVolumeYAxisLabels(0f, maxValue)

        // Y軸グリッド線とラベル
        yLabels.forEach { labelValue ->
            val y = topPadding + graphHeight - (labelValue / range * graphHeight)

            drawLine(
                color = cs.outlineVariant.copy(alpha = 0.3f),
                start = Offset(leftPadding, y),
                end = Offset(size.width - rightPadding, y),
                strokeWidth = 1.dp.toPx()
            )

            val labelText = if (labelValue >= 1000) {
                String.format(numberLocale, "%.1ft", labelValue / 1000f)
            } else {
                "${labelValue.toInt()}kg"
            }

            drawContext.canvas.nativeCanvas.drawText(
                labelText,
                leftPadding - 8.dp.toPx(),
                y + 4.dp.toPx(),
                textPaint.apply {
                    textAlign = Paint.Align.RIGHT
                }
            )
        }

        // 右側の線（緑）
        val pathRight = Path()
        var isFirstPoint = true

        data.forEach { point ->
            try {
                val pointDate = LocalDate.parse(point.date)
                val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                val y = topPadding + graphHeight - (point.volumeRight / range * graphHeight)

                if (isFirstPoint) {
                    pathRight.moveTo(x, y)
                    isFirstPoint = false
                } else {
                    pathRight.lineTo(x, y)
                }
            } catch (e: Exception) {
                // ignore
            }
        }

        drawPath(
            path = pathRight,
            color = cs.primary,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Unilateralの場合、左側の線も描画
        if (isUnilateral) {
            val pathLeft = Path()
            isFirstPoint = true

            data.forEach { point ->
                point.volumeLeft?.let { leftValue ->
                    try {
                        val pointDate = LocalDate.parse(point.date)
                        val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                        val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                        val y = topPadding + graphHeight - (leftValue / range * graphHeight)

                        if (isFirstPoint) {
                            pathLeft.moveTo(x, y)
                            isFirstPoint = false
                        } else {
                            pathLeft.lineTo(x, y)
                        }
                    } catch (e: Exception) {
                        // ignore
                    }
                }
            }

            drawPath(
                path = pathLeft,
                color = cs.primary,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // ポイント描画（右側）
        data.forEach { point ->
            try {
                val pointDate = LocalDate.parse(point.date)
                val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                val y = topPadding + graphHeight - (point.volumeRight / range * graphHeight)

                drawCircle(
                    color = cs.onSurface.copy(alpha = 0.4f),
                    radius = 6.dp.toPx(),
                    center = Offset(x, y)
                )

                drawCircle(
                    color = cs.primary.copy(alpha = 0.6f),
                    radius = 4.dp.toPx(),
                    center = Offset(x, y)
                )
            } catch (e: Exception) {
                // ignore
            }
        }

        // ポイント描画（左側）- Unilateralのみ
        if (isUnilateral) {
            data.forEach { point ->
                point.volumeLeft?.let { leftValue ->
                    try {
                        val pointDate = LocalDate.parse(point.date)
                        val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                        val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                        val y = topPadding + graphHeight - (leftValue / range * graphHeight)

                        drawCircle(
                            color = cs.onSurface.copy(alpha = 0.4f),
                            radius = 6.dp.toPx(),
                            center = Offset(x, y)
                        )

                        drawCircle(
                            color = cs.primary.copy(alpha = 0.6f),
                            radius = 4.dp.toPx(),
                            center = Offset(x, y)
                        )
                    } catch (e: Exception) {
                        // ignore
                    }
                }
            }
        }

        // X軸ラベル
        val displayDates = calculateXAxisDisplayDates(startDate, endDate, period)

        displayDates.forEach { date ->
            val daysFromStart = ChronoUnit.DAYS.between(startDate, date).toInt()
            val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
            val y = size.height - bottomPadding + 20.dp.toPx()

            val dateText = axisDate(date)

            drawContext.canvas.nativeCanvas.drawText(
                dateText,
                x,
                y,
                textPaint.apply {
                    textAlign = Paint.Align.CENTER
                }
            )
        }
    }
}

// アシストグラフコンポーネント
@Composable
fun AssistanceChart(
    data: List<AssistanceDataPoint>,
    period: Period?,
    allTimeAssistanceRange: Pair<Float, Float>,
    allRecordsDateRange: Pair<LocalDate, LocalDate>? = null
) {
    val cs = MaterialTheme.colorScheme
    val assistanceLabel = stringResource(R.string.legend_assistance)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
        colors = CardDefaults.cardColors(
            containerColor = cs.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                if (data.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.no_data),
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.record_assistance_for_graph),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    SimpleAssistanceChart(
                        data = data,
                        period = period,
                        allTimeAssistanceRange = allTimeAssistanceRange,
                        allRecordsDateRange = allRecordsDateRange
                    )
                }
            }

            // 凡例
            if (data.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(cs.tertiary, CircleShape)
                    )
                    Text(
                        text = " $assistanceLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SimpleAssistanceChart(
    data: List<AssistanceDataPoint>,
    period: Period?,
    allTimeAssistanceRange: Pair<Float, Float>,
    allRecordsDateRange: Pair<LocalDate, LocalDate>? = null
) {
    // The app's language: numbers use its decimal mark, and the text updates if it changes.
    val numberLocale = LocalConfiguration.current.locales[0]
    val firstDay = firstDayOfWeek()
    val cs = MaterialTheme.colorScheme
    val summary = chartSummary(data.map { it.date }, data.map { it.assistanceKg })
    Canvas(
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = summary }
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (data.isEmpty()) return@Canvas

        // Y軸スケール: 基準ラインを0に固定（アシストは0kgがゴール）
        val maxValue = allTimeAssistanceRange.second.coerceAtLeast(1f)
        val margin = maxValue * 0.1f
        val adjustedMin = 0f
        val adjustedMax = maxValue + margin
        val range = adjustedMax.coerceAtLeast(1f)

        val leftPadding = 50.dp.toPx()
        val bottomPadding = 16.dp.toPx()
        val topPadding = 32.dp.toPx()
        val rightPadding = 30.dp.toPx()

        val graphWidth = size.width - leftPadding - rightPadding
        val graphHeight = size.height - topPadding - bottomPadding

        val textPaint = Paint().apply {
            color = cs.onSurfaceVariant.toArgb()
            textSize = 11.sp.toPx()
            isAntiAlias = true
        }

        val today = AppClock.today()
        // X軸の日付範囲: 全記録の範囲を使用（メインチャートと同じ）
        val startDate = if (period == null) {
            allRecordsDateRange?.first ?: try {
                LocalDate.parse(data.minOf { it.date })
            } catch (e: Exception) {
                today.minusDays(30)
            }
        } else {
            period.startDate(today, firstDay)
        }
        val endDate = today

        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1
        val yLabels = calculateAssistanceYAxisLabels(adjustedMin, adjustedMax)

        // Y軸グリッド線とラベル（下がるほど進歩なので、上が大きい値）
        yLabels.forEach { labelValue ->
            val y = topPadding + graphHeight - ((labelValue - adjustedMin) / range * graphHeight)

            drawLine(
                color = cs.outlineVariant.copy(alpha = 0.3f),
                start = Offset(leftPadding, y),
                end = Offset(size.width - rightPadding, y),
                strokeWidth = 1.dp.toPx()
            )

            val labelText = String.format(numberLocale, "%.1fkg", labelValue)

            drawContext.canvas.nativeCanvas.drawText(
                labelText,
                leftPadding - 8.dp.toPx(),
                y + 4.dp.toPx(),
                textPaint.apply {
                    textAlign = Paint.Align.RIGHT
                }
            )
        }

        // 線の描画（cs.tertiary）
        val path = Path()
        var isFirstPoint = true

        data.forEach { point ->
            try {
                val pointDate = LocalDate.parse(point.date)
                val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                val y = topPadding + graphHeight - ((point.assistanceKg - adjustedMin) / range * graphHeight)

                if (isFirstPoint) {
                    path.moveTo(x, y)
                    isFirstPoint = false
                } else {
                    path.lineTo(x, y)
                }
            } catch (e: Exception) {
                // ignore
            }
        }

        drawPath(
            path = path,
            color = cs.tertiary,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // ポイント描画
        data.forEach { point ->
            try {
                val pointDate = LocalDate.parse(point.date)
                val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                val y = topPadding + graphHeight - ((point.assistanceKg - adjustedMin) / range * graphHeight)

                drawCircle(
                    color = cs.onSurface.copy(alpha = 0.4f),
                    radius = 6.dp.toPx(),
                    center = Offset(x, y)
                )

                drawCircle(
                    color = cs.tertiary.copy(alpha = 0.6f),
                    radius = 4.dp.toPx(),
                    center = Offset(x, y)
                )
            } catch (e: Exception) {
                // ignore
            }
        }

        // X軸ラベル
        val displayDates = calculateXAxisDisplayDates(startDate, endDate, period)

        displayDates.forEach { date ->
            val daysFromStart = ChronoUnit.DAYS.between(startDate, date).toInt()
            val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
            val y = size.height - bottomPadding + 20.dp.toPx()

            val dateText = axisDate(date)

            drawContext.canvas.nativeCanvas.drawText(
                dateText,
                x,
                y,
                textPaint.apply {
                    textAlign = Paint.Align.CENTER
                }
            )
        }
    }
}

// アシストY軸用のラベル計算（0kg基準）
fun calculateAssistanceYAxisLabels(min: Float, max: Float): List<Float> {
    val range = max - min
    val interval = when {
        range < 5 -> 1f
        range < 10 -> 2f
        range < 25 -> 5f
        range < 50 -> 10f
        else -> 25f
    }

    val adjustedMax = ((max / interval).toInt() + 1) * interval

    // 0kgから均等に配置（0を含む）
    return (0..4).map { i ->
        adjustedMax * i / 4f
    }
}

// 最大重量グラフコンポーネント
@Composable
fun WeightChart(
    data: List<WeightDataPoint>,
    period: Period?,
    allTimeWeightRange: Pair<Float, Float>,
    allRecordsDateRange: Pair<LocalDate, LocalDate>? = null,
    /** The legend under the chart; the max weight by default. */
    legend: String? = null,
    /** How a value is written on the axis; kilograms by default. */
    valueFormat: (java.util.Locale, Float) -> String = { locale, value -> String.format(locale, "%.1fkg", value) },
) {
    val cs = MaterialTheme.colorScheme
    val weightLabel = legend ?: stringResource(R.string.max_weight)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp),
        colors = CardDefaults.cardColors(
            containerColor = cs.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                if (data.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.no_data),
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = stringResource(R.string.record_weight_for_graph),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    SimpleWeightChart(
                        data = data,
                        period = period,
                        allTimeWeightRange = allTimeWeightRange,
                        allRecordsDateRange = allRecordsDateRange,
                        valueFormat = valueFormat
                    )
                }
            }

            // 凡例
            if (data.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Pink600, CircleShape)
                    )
                    Text(
                        text = " $weightLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SimpleWeightChart(
    data: List<WeightDataPoint>,
    period: Period?,
    allTimeWeightRange: Pair<Float, Float>,
    allRecordsDateRange: Pair<LocalDate, LocalDate>? = null,
    valueFormat: (java.util.Locale, Float) -> String = { locale, value -> String.format(locale, "%.1fkg", value) },
) {
    // The app's language: numbers use its decimal mark, and the text updates if it changes.
    val numberLocale = LocalConfiguration.current.locales[0]
    val firstDay = firstDayOfWeek()
    val cs = MaterialTheme.colorScheme
    val summary = chartSummary(data.map { it.date }, data.map { it.maxWeightKg })
    Canvas(
        modifier = Modifier
            .clearAndSetSemantics { contentDescription = summary }
            .fillMaxSize()
            .padding(16.dp)
    ) {
        if (data.isEmpty()) return@Canvas

        // Y軸スケール: 0kg基準（ボリューム/アシストチャートと統一）
        val yLabels = calculateWeightYAxisLabels(allTimeWeightRange.first, allTimeWeightRange.second)
        val adjustedMin = yLabels.first()  // 0kg
        val adjustedMax = yLabels.last()
        val range = (adjustedMax - adjustedMin).coerceAtLeast(1f)

        val leftPadding = 50.dp.toPx()
        val bottomPadding = 16.dp.toPx()
        val topPadding = 32.dp.toPx()
        val rightPadding = 30.dp.toPx()

        val graphWidth = size.width - leftPadding - rightPadding
        val graphHeight = size.height - topPadding - bottomPadding

        val textPaint = Paint().apply {
            color = cs.onSurfaceVariant.toArgb()
            textSize = 11.sp.toPx()
            isAntiAlias = true
        }

        val today = AppClock.today()
        // X軸の日付範囲: 全記録の範囲を使用（メインチャートと同じ）
        val startDate = if (period == null) {
            allRecordsDateRange?.first ?: try {
                LocalDate.parse(data.minOf { it.date })
            } catch (e: Exception) {
                today.minusDays(30)
            }
        } else {
            period.startDate(today, firstDay)
        }
        val endDate = today

        val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1

        // Y軸グリッド線とラベル
        yLabels.forEach { labelValue ->
            val y = topPadding + graphHeight - ((labelValue - adjustedMin) / range * graphHeight)

            drawLine(
                color = cs.outlineVariant.copy(alpha = 0.3f),
                start = Offset(leftPadding, y),
                end = Offset(size.width - rightPadding, y),
                strokeWidth = 1.dp.toPx()
            )

            val labelText = valueFormat(numberLocale, labelValue)

            drawContext.canvas.nativeCanvas.drawText(
                labelText,
                leftPadding - 8.dp.toPx(),
                y + 4.dp.toPx(),
                textPaint.apply {
                    textAlign = Paint.Align.RIGHT
                }
            )
        }

        // 線の描画（Pink600）
        val path = Path()
        var isFirstPoint = true

        data.forEach { point ->
            try {
                val pointDate = LocalDate.parse(point.date)
                val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                val y = topPadding + graphHeight - ((point.maxWeightKg - adjustedMin) / range * graphHeight)

                if (isFirstPoint) {
                    path.moveTo(x, y)
                    isFirstPoint = false
                } else {
                    path.lineTo(x, y)
                }
            } catch (e: Exception) {
                // ignore
            }
        }

        drawPath(
            path = path,
            color = Pink600,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // ポイント描画
        data.forEach { point ->
            try {
                val pointDate = LocalDate.parse(point.date)
                val daysFromStart = ChronoUnit.DAYS.between(startDate, pointDate).toInt()

                val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
                val y = topPadding + graphHeight - ((point.maxWeightKg - adjustedMin) / range * graphHeight)

                drawCircle(
                    color = cs.onSurface.copy(alpha = 0.4f),
                    radius = 6.dp.toPx(),
                    center = Offset(x, y)
                )

                drawCircle(
                    color = Pink600.copy(alpha = 0.6f),
                    radius = 4.dp.toPx(),
                    center = Offset(x, y)
                )
            } catch (e: Exception) {
                // ignore
            }
        }

        // X軸ラベル
        val displayDates = calculateXAxisDisplayDates(startDate, endDate, period)

        displayDates.forEach { date ->
            val daysFromStart = ChronoUnit.DAYS.between(startDate, date).toInt()
            val x = leftPadding + (daysFromStart.toFloat() / (totalDays - 1).coerceAtLeast(1)) * graphWidth
            val y = size.height - bottomPadding + 20.dp.toPx()

            val dateText = axisDate(date)

            drawContext.canvas.nativeCanvas.drawText(
                dateText,
                x,
                y,
                textPaint.apply {
                    textAlign = Paint.Align.CENTER
                }
            )
        }
    }
}

// 最大重量Y軸用のラベル計算（0kg基準・ボリューム/アシストと統一）
fun calculateWeightYAxisLabels(min: Float, max: Float): List<Float> {
    val interval = when {
        max < 5 -> 1f
        max < 10 -> 2f
        max < 25 -> 5f
        max < 50 -> 10f
        else -> 25f
    }

    val adjustedMax = ((max / interval).toInt() + 1) * interval

    // 0kgから均等に配置（0を含む）
    return (0..5).map { i ->
        adjustedMax * i / 5f
    }
}

/**
 * The graph's top: [max] raised to the next label step, so the highest point sits on or under a
 * labelled line instead of above the last label (a 16 s hold drew above "15").
 */
fun yAxisTop(max: Float): Float {
    if (max <= 0f) return max
    val step = generateSequence(1) { if (it.toString().first() == '2') it / 2 * 5 else it * 2 }
        .first { max / it <= 6f }
    return kotlin.math.ceil(max / step) * step
}

fun calculateYAxisLabels(min: Float, max: Float): List<Float> {
    // Whole-number steps from a 1-2-5 ladder, so no label repeats once shown as reps or seconds,
    // and every label stays inside the plotted range (0..max).
    val top = max - min
    val step = generateSequence(1) { if (it.toString().first() == '2') it / 2 * 5 else it * 2 }
        .first { top / it <= 6f }
    return generateSequence(0f) { it + step }.takeWhile { it <= top }.toList()
}

// 距離Y軸用のラベル計算（6個程度、最下部はスキップしてX軸との干渉を回避）
fun calculateDistanceYAxisLabels(min: Float, max: Float): List<Float> {
    val range = max - min
    val interval = when {
        range < 5 -> 1f
        range < 10 -> 2f
        range < 25 -> 5f
        range < 50 -> 10f
        else -> 25f
    }

    val adjustedMin = (min / interval).toInt() * interval
    val adjustedMax = ((max / interval).toInt() + 1) * interval

    // 6個のラベルを生成し、最下部（index 0）をスキップ
    return (1..5).map { i ->
        adjustedMin + (adjustedMax - adjustedMin) * i / 5f
    }
}

// ボリュームY軸用のラベル計算
fun calculateVolumeYAxisLabels(min: Float, max: Float): List<Float> {
    val range = max - min
    val interval = when {
        range < 50 -> 10f
        range < 100 -> 20f
        range < 250 -> 50f
        range < 500 -> 100f
        range < 1000 -> 200f
        else -> 500f
    }

    val adjustedMax = ((max / interval).toInt() + 1) * interval

    return (0..5).map { i ->
        (adjustedMax * i / 5).toFloat()
    }
}

fun calculateXAxisDisplayDates(startDate: LocalDate, endDate: LocalDate, period: Period?): List<LocalDate> {
    val totalDays = ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1

    return when {
        totalDays <= 7 -> {
            (0 until totalDays).map { startDate.plusDays(it.toLong()) }
        }
        totalDays <= 15 -> {
            listOf(
                startDate,
                startDate.plusDays(totalDays / 3L),
                startDate.plusDays(totalDays * 2L / 3),
                endDate
            )
        }
        totalDays <= 30 -> {
            listOf(
                startDate,
                startDate.plusDays(totalDays / 4L),
                startDate.plusDays(totalDays / 2L),
                startDate.plusDays(totalDays * 3L / 4),
                endDate
            )
        }
        else -> {
            listOf(
                startDate,
                startDate.plusDays(totalDays / 3L),
                startDate.plusDays(totalDays * 2L / 3),
                endDate
            )
        }
    }
}

@Composable
fun StatisticsSummary(
    statistics: Statistics,
    exercise: Exercise
) {
    // The app's language: numbers use its decimal mark, and the text updates if it changes.
    val numberLocale = LocalConfiguration.current.locales[0]
    val cs = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = cs.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.statistics_summary),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (statistics.totalSets == 0) {
                Text(
                    text = stringResource(R.string.no_data),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
            } else {
                val unit = unitSuffix(stringResource(if (exercise.type == "Dynamic") R.string.unit_reps else R.string.unit_seconds))
                val isUnilateral = statistics.averageLeft != null

                // 総セット数
                val totalSetsText = stringResource(R.string.total_sets)
                StatItem(totalSetsText, pluralStringResource(R.plurals.set_count, statistics.totalSets, statistics.totalSets))

                if (isUnilateral) {
                    // Unilateral: 左右並べて表示
                    StatItemDual(
                        label = stringResource(R.string.average),
                        valueRight = "${statistics.average.roundToInt()}$unit",
                        valueLeft = "${statistics.averageLeft?.roundToInt() ?: 0}$unit"
                    )
                    StatItemDual(
                        label = stringResource(R.string.best_record),
                        valueRight = "${statistics.max}$unit",
                        valueLeft = "${statistics.maxLeft ?: 0}$unit"
                    )
                } else {
                    // Bilateral: 従来通り
                    StatItem(stringResource(R.string.average), "${statistics.average.roundToInt()}$unit")
                    StatItem(stringResource(R.string.best_record), "${statistics.max}$unit")
                }

                if (statistics.weeklyChange != 0) {
                    val changeText = pluralStringResource(R.plurals.change_format, abs(statistics.weeklyChange), statistics.weeklyChange)
                    StatItem(stringResource(R.string.weekly_change), changeText)
                }

                // 荷重統計（weightTrackingEnabled時のみ）
                if ((exercise.weightTrackingEnabled || exercise.bodyWeightPercent != null) &&
                    (statistics.maxDailyVolume != null || statistics.maxWeight != null || statistics.heaviestLoadPercent != null)
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = cs.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    // ボリューム統計（左右別表示 or 単一表示）
                    if (isUnilateral && statistics.maxDailyVolumeLeft != null) {
                        // Unilateral: 左右並べて表示
                        statistics.maxDailyVolume?.let { maxVolRight ->
                            StatItemDual(
                                label = stringResource(R.string.max_daily_volume),
                                valueRight = String.format(numberLocale, "%.1f kg", maxVolRight),
                                valueLeft = String.format(numberLocale, "%.1f kg", statistics.maxDailyVolumeLeft ?: 0f)
                            )
                        }
                        statistics.avgDailyVolume?.let { avgVolRight ->
                            StatItemDual(
                                label = stringResource(R.string.avg_daily_volume),
                                valueRight = String.format(numberLocale, "%.1f kg", avgVolRight),
                                valueLeft = String.format(numberLocale, "%.1f kg", statistics.avgDailyVolumeLeft ?: 0f)
                            )
                        }
                    } else {
                        // Bilateral: 従来通り
                        statistics.maxDailyVolume?.let { maxVol ->
                            StatItem(stringResource(R.string.max_daily_volume), String.format(numberLocale, "%.1f kg", maxVol))
                        }
                        statistics.avgDailyVolume?.let { avgVol ->
                            StatItem(stringResource(R.string.avg_daily_volume), String.format(numberLocale, "%.1f kg", avgVol))
                        }
                    }

                    statistics.heaviestLoadPercent?.let { percent ->
                        StatItem(stringResource(R.string.heaviest_load_per_body_weight), String.format(numberLocale, "%d%%", percent))
                    }

                    // 荷重統計（左右共通）
                    statistics.maxWeight?.let { maxW ->
                        StatItem(stringResource(R.string.max_weight), String.format(numberLocale, "%.1f kg", maxW))
                    }
                    statistics.avgWeight?.let { avgW ->
                        StatItem(stringResource(R.string.avg_weight), String.format(numberLocale, "%.1f kg", avgW))
                    }
                }
            }
        }
    }
}

@Composable
fun StatItem(
    label: String,
    value: String,
    valueColor: Color? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor ?: cs.onSurfaceVariant
        )
    }
}

// ← 追加: Unilateral用の左右並べて表示
@Composable
fun StatItemDual(
    label: String,
    valueRight: String,
    valueLeft: String
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = valueRight,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = cs.primary
            )
            Text(
                text = "|",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.outlineVariant
            )
            Text(
                text = valueLeft,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = cs.primary
            )
        }
    }
}

// 統計計算関数
fun calculateStatistics(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek,
    bodyWeights: List<BodyWeight> = emptyList()
): Statistics {
    // Warm-ups are not part of any graph or statistic (ADR 0012).
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return Statistics(0, 0f, 0, 0, 0, null, null, null)
    }

    // 期間フィルター（nullの場合は全期間）
    val filteredRecords = if (period == null) {
        exerciseRecords
    } else {
        val cutoffDate = period.startDate(AppClock.today(), firstDay)
        exerciseRecords.filter {
            try {
                LocalDate.parse(it.date) >= cutoffDate
            } catch (e: Exception) {
                false
            }
        }
    }

    if (filteredRecords.isEmpty()) {
        return Statistics(0, 0f, 0, 0, 0, null, null, null)
    }

    // Unilateral判定
    val isUnilateral = isOneSided(exercise, filteredRecords)

    // 右側の値
    val valuesRight = filteredRecords.map { it.valueRight }

    // The last 7 days against the 7 before, from all of the exercise's history: judged inside the chosen
    // period, "1 week" had no earlier week to compare and the change was just this week's count.
    val weekStart = AppClock.today().minusDays(6)
    val thisWeekRecords = exerciseRecords.filter {
        try {
            LocalDate.parse(it.date) >= weekStart
        } catch (e: Exception) {
            false
        }
    }
    val lastWeekRecords = exerciseRecords.filter {
        try {
            val date = LocalDate.parse(it.date)
            date >= weekStart.minusDays(7) && date < weekStart
        } catch (e: Exception) {
            false
        }
    }

    val weeklyChange = thisWeekRecords.size - lastWeekRecords.size

    // 荷重統計（weightTrackingEnabled時のみ）
    val shareDays = if (exercise.bodyWeightPercent != null && exercise.type == "Dynamic") shareVolumes(exercise, filteredRecords, bodyWeights).days else null
    val weightStats = if (shareDays != null) {
        // A share of body weight: volume is reps times the load of the day; weights are what was added.
        val added = filteredRecords.flatMap { listOf(it.weightG ?: 0, it.leftWeightG ?: 0) }.filter { it > 0 }.map { it / 1000f }
        val left = shareDays.mapNotNull { it.volumeLeft }
        WeightStats(
            maxDailyVolume = shareDays.maxOfOrNull { it.volumeRight },
            avgDailyVolume = if (shareDays.isNotEmpty()) shareDays.map { it.volumeRight }.average().toFloat() else null,
            maxDailyVolumeLeft = left.maxOrNull(),
            avgDailyVolumeLeft = if (left.isNotEmpty()) left.average().toFloat() else null,
            maxWeight = added.maxOrNull(),
            avgWeight = if (added.isNotEmpty()) added.average().toFloat() else null,
        )
    } else if (exercise.weightTrackingEnabled) {
        val recordsWithWeight = filteredRecords.filter { (it.weightG ?: 0) > 0 || (it.leftWeightG ?: 0) > 0 }
        if (recordsWithWeight.isNotEmpty()) {
            // 日ごとにボリュームを集計（左右別々）
            val volumeByDateRight = recordsWithWeight
                .groupBy { it.date }
                .mapValues { (_, dayRecords) ->
                    dayRecords.sumOf { record ->
                        record.valueRight * (record.weightG ?: 0) / 1000.0
                    }.toFloat()
                }
                .values
                .toList()

            val volumeByDateLeft = if (isUnilateral) {
                recordsWithWeight
                    .groupBy { it.date }
                    .mapValues { (_, dayRecords) ->
                        dayRecords.sumOf { record ->
                            (record.valueLeft ?: 0) * (record.leftWeightG ?: 0) / 1000.0
                        }.toFloat()
                    }
                    .values
                    .toList()
            } else null

            val weights = recordsWithWeight.flatMap { listOf(it.weightG ?: 0, it.leftWeightG ?: 0) }.filter { it > 0 }.map { it / 1000f }

            // Holds have no volume (seconds times kilograms means nothing), only their weights.
            val hasVolume = exercise.type == "Dynamic"
            WeightStats(
                maxDailyVolume = if (hasVolume) volumeByDateRight.maxOrNull() else null,
                avgDailyVolume = if (hasVolume && volumeByDateRight.isNotEmpty()) volumeByDateRight.average().toFloat() else null,
                maxDailyVolumeLeft = if (hasVolume) volumeByDateLeft?.maxOrNull() else null,
                avgDailyVolumeLeft = if (hasVolume && volumeByDateLeft != null && volumeByDateLeft.isNotEmpty()) volumeByDateLeft.average().toFloat() else null,
                maxWeight = weights.maxOrNull(),
                avgWeight = if (weights.isNotEmpty()) weights.average().toFloat() else null,
            )
        } else null
    } else null

    if (isUnilateral) {
        // Unilateral: 左右別々に計算
        val valuesLeft = filteredRecords.mapNotNull { it.valueLeft }

        return Statistics(
            totalSets = filteredRecords.size,
            average = valuesRight.average().toFloat(),
            max = valuesRight.maxOrNull() ?: 0,
            min = valuesRight.minOrNull() ?: 0,
            weeklyChange = weeklyChange,
            averageLeft = if (valuesLeft.isNotEmpty()) valuesLeft.average().toFloat() else null,
            maxLeft = valuesLeft.maxOrNull(),
            minLeft = valuesLeft.minOrNull(),
            maxDailyVolume = weightStats?.maxDailyVolume,
            avgDailyVolume = weightStats?.avgDailyVolume,
            maxDailyVolumeLeft = weightStats?.maxDailyVolumeLeft,
            avgDailyVolumeLeft = weightStats?.avgDailyVolumeLeft,
            maxWeight = weightStats?.maxWeight,
            avgWeight = weightStats?.avgWeight,
            heaviestLoadPercent = shareDays?.maxOfOrNull { it.heaviestPercent }
        )
    } else {
        // Bilateral: 右側のみ
        return Statistics(
            totalSets = filteredRecords.size,
            average = valuesRight.average().toFloat(),
            max = valuesRight.maxOrNull() ?: 0,
            min = valuesRight.minOrNull() ?: 0,
            weeklyChange = weeklyChange,
            averageLeft = null,
            maxLeft = null,
            minLeft = null,
            maxDailyVolume = weightStats?.maxDailyVolume,
            avgDailyVolume = weightStats?.avgDailyVolume,
            maxDailyVolumeLeft = null,
            avgDailyVolumeLeft = null,
            maxWeight = weightStats?.maxWeight,
            avgWeight = weightStats?.avgWeight,
            heaviestLoadPercent = shareDays?.maxOfOrNull { it.heaviestPercent }
        )
    }
}

/**
 * The unit as it follows a number in this language: " reps" with a space in most languages,
 * "回" with none in Japanese. Taken from value_with_unit so translators control the spacing.
 */
@Composable
private fun unitSuffix(unit: String): String = stringResource(R.string.value_with_unit, 0, unit).substringAfter('0')

/** A short axis date in the user's locale ("28 Sep", "Sep 28", "9/28" where that is the norm). */
private fun axisDate(date: java.time.LocalDate): String {
    val locale = java.util.Locale.getDefault()
    val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMM")
    return date.format(java.time.format.DateTimeFormatter.ofPattern(pattern, locale))
}
