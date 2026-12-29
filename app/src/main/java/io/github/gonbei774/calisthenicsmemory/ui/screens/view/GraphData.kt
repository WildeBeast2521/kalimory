package io.github.gonbei774.calisthenicsmemory.ui.screens.view

import io.github.gonbei774.calisthenicsmemory.data.v2.leftDistanceCm
import io.github.gonbei774.calisthenicsmemory.data.v2.leftValue
import io.github.gonbei774.calisthenicsmemory.data.v2.rightValue
import java.util.Locale
import io.github.gonbei774.calisthenicsmemory.util.AppClock
import io.github.gonbei774.calisthenicsmemory.ui.screens.today.weekOf
import java.time.DayOfWeek
import io.github.gonbei774.calisthenicsmemory.R
import io.github.gonbei774.calisthenicsmemory.data.BodyWeight
import io.github.gonbei774.calisthenicsmemory.data.v2.leftWeightG
import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork
import io.github.gonbei774.calisthenicsmemory.data.v2.leftAssistanceG
import java.time.LocalDate
import kotlin.math.roundToInt

data class GraphDataPoint(
    val date: String,
    val value: Float?,   // The right side, or both together; null when only the left side was done that day.
    val label: String = "",
    val valueLeft: Float? = null,  // The left side, for one-sided exercises.
    val distanceCm: Float? = null  // Distance tracking.
)

// Volume graph data.
data class VolumeDataPoint(
    val date: String,
    val volumeRight: Float,        // kg (the only value when both sides work together).
    val volumeLeft: Float? = null  // One side at a time.
)

// Assistance graph data.
data class AssistanceDataPoint(
    val date: String,
    val assistanceKg: Float        // Assistance (kg).
)

// Max weight graph data.
data class WeightDataPoint(
    val date: String,
    val maxWeightKg: Float          // The day's max weight (kg).
)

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
    // Null when the right side of a one-sided exercise was never done.
    val average: Float?,
    val max: Int?,
    val min: Int?,
    val weeklyChange: Int,
    // One side at a time.
    val averageLeft: Float? = null,
    val maxLeft: Int? = null,
    val minLeft: Int? = null,
    // Load statistics (only with weight tracking).
    val maxDailyVolume: Float? = null,    // Max daily volume (kg).
    val avgDailyVolume: Float? = null,    // Average daily volume (kg).
    val maxDailyVolumeLeft: Float? = null,    // Max daily volume, left (kg).
    val avgDailyVolumeLeft: Float? = null,    // Average daily volume, left (kg).
    val maxWeight: Float? = null,         // Max weight (kg).
    val avgWeight: Float? = null,         // Average weight (kg).
    // The heaviest load as a share of that day's body weight, in percent: only for a share of body weight.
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

fun prepareGraphData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    graphType: GraphType,
    unit: String,
    firstDay: DayOfWeek
): List<GraphDataPoint> {
    // Records of this exercise.
    // Warm-ups are not part of any graph or statistic.
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return emptyList()
    }

    // Filter by period (null is all time).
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

    // Group by date and compute the values.
    val sessionsByDate = filteredRecords
        .groupBy { it.date }
        .mapValues { (_, sessionRecords) ->
            val isUnilateral = isOneSided(exercise, sessionRecords)

            // Weighted average distance (with distance tracking).
            val weightedDistance: Float? = if (exercise.distanceTrackingEnabled) {
                // Distance and count of each side done.
                val sides = sessionRecords.flatMap { record ->
                    listOfNotNull(
                        record.rightValue?.let { reps -> record.distanceCm?.let { it to reps } },
                        record.leftValue?.let { reps -> record.leftDistanceCm?.let { it to reps } },
                    )
                }
                val totalReps = sides.sumOf { it.second }
                when {
                    sides.isEmpty() -> null
                    totalReps > 0 -> sides.sumOf { (cm, reps) -> cm * reps } / totalReps.toFloat()
                    else -> sides.map { it.first }.average().toFloat()
                }
            } else {
                null
            }

            if (isUnilateral) {
                // One side at a time: left and right apart.
                fun of(values: List<Int>): Float? = if (values.isEmpty()) null else when (graphType) {
                    GraphType.Average -> values.average().toFloat()
                    GraphType.Max -> values.max().toFloat()
                    GraphType.Total -> values.sum().toFloat()
                }

                Triple(of(sessionRecords.mapNotNull { it.rightValue }), of(sessionRecords.mapNotNull { it.leftValue }), weightedDistance)
            } else {
                // Both sides: the right value only.
                val values = sessionRecords.map { it.valueRight.toDouble() }
                val value = when (graphType) {
                    GraphType.Average -> values.average().toFloat()
                    GraphType.Max -> values.maxOrNull()?.toFloat() ?: 0f
                    GraphType.Total -> values.sum().toFloat()
                }
                Triple<Float?, Float?, Float?>(value, null, weightedDistance)
            }
        }

    return sessionsByDate.map { (date, values) ->
        val (valueRight, valueLeft, distanceCm) = values

        val label = if (valueLeft != null && valueRight != null) {
            String.format(Locale.getDefault(), "%s: R%d$unit / L%d$unit", date, valueRight.roundToInt(), valueLeft.roundToInt())
        } else if (valueLeft != null) {
            String.format(Locale.getDefault(), "%s: L%d$unit", date, valueLeft.roundToInt())
        } else {
            String.format(Locale.getDefault(), "%s: %d$unit", date, valueRight?.roundToInt() ?: 0)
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

fun prepareVolumeData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek,
    bodyWeights: List<BodyWeight> = emptyList()
): List<VolumeDataPoint> {
    // Empty without weight tracking.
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

    // Records of this exercise.
    // Warm-ups are not part of any graph or statistic.
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return emptyList()
    }

    // Filter by period (null is all time).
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

    // Only records with a weight.
    val recordsWithWeight = filteredRecords.filter { (it.weightG ?: 0) > 0 || (it.leftWeightG ?: 0) > 0 }
    if (recordsWithWeight.isEmpty()) {
        return emptyList()
    }

    val volumeByDate = recordsWithWeight
        .groupBy { it.date }
        .mapValues { (_, sessionRecords) ->
            val isUnilateral = isOneSided(exercise, sessionRecords)

            if (isUnilateral) {
                val volumeRight = sessionRecords.sumOf { record ->
                    (record.rightValue ?: 0) * (record.weightG ?: 0) / 1000.0
                }.toFloat()
                val volumeLeft = sessionRecords.sumOf { record ->
                    (record.leftValue ?: 0) * (record.leftWeightG ?: 0) / 1000.0
                }.toFloat()
                Pair(volumeRight, volumeLeft)
            } else {
                // Both sides: the right value only.
                val volume = sessionRecords.sumOf { record ->
                    record.valueRight * (record.weightG ?: 0) / 1000.0
                }.toFloat()
                Pair(volume, null)
            }
        }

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

fun prepareAssistanceData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek
): List<AssistanceDataPoint> {
    // Empty without assistance tracking.
    if (!exercise.assistanceTrackingEnabled) {
        return emptyList()
    }

    // Records of this exercise.
    // Warm-ups are not part of any graph or statistic.
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return emptyList()
    }

    // Filter by period (null is all time).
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

    // Only records with assistance.
    val recordsWithAssistance = filteredRecords.filter { (it.assistanceG ?: 0) > 0 || (it.leftAssistanceG ?: 0) > 0 }
    if (recordsWithAssistance.isEmpty()) {
        return emptyList()
    }

    // Per date, assistance averaged by reps, over both sides of a one-sided set.
    val assistanceByDate = recordsWithAssistance
        .groupBy { it.date }
        .mapValues { (_, sessionRecords) ->
            // Assistance and reps of each assisted side.
            val sides = sessionRecords.flatMap { set ->
                listOfNotNull(set.rightValue?.let { (set.assistanceG ?: 0) to it }, set.leftValue?.let { (set.leftAssistanceG ?: 0) to it })
            }.filter { (grams, _) -> grams > 0 }
            val totalReps = sides.sumOf { it.second }
            if (totalReps > 0) {
                sides.sumOf { (grams, reps) -> grams.toLong() * reps } / totalReps.toFloat() / 1000f
            } else {
                sides.map { it.first }.average().toFloat() / 1000f
            }
        }

    return assistanceByDate.map { (date, assistanceKg) ->
        AssistanceDataPoint(
            date = date,
            assistanceKg = assistanceKg
        )
    }.sortedBy { it.date }
}

fun prepareWeightData(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek
): List<WeightDataPoint> {
    // Empty without weight tracking.
    if (!exercise.weightTrackingEnabled) {
        return emptyList()
    }

    // Records of this exercise.
    // Warm-ups are not part of any graph or statistic.
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return emptyList()
    }

    // Filter by period (null is all time).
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

    // Only records with a weight.
    val recordsWithWeight = filteredRecords.filter { (it.weightG ?: 0) > 0 || (it.leftWeightG ?: 0) > 0 }
    if (recordsWithWeight.isEmpty()) {
        return emptyList()
    }

    // The day's max weight.
    val maxWeightByDate = recordsWithWeight
        .groupBy { it.date }
        .mapValues { (_, sessionRecords) ->
            (sessionRecords.maxOf { maxOf(it.weightG ?: 0, it.leftWeightG ?: 0) }) / 1000f
        }

    return maxWeightByDate.map { (date, maxWeightKg) ->
        WeightDataPoint(
            date = date,
            maxWeightKg = maxWeightKg
        )
    }.sortedBy { it.date }
}

fun calculateStatistics(
    exercise: Exercise,
    records: List<HistorySet>,
    period: Period?,
    firstDay: DayOfWeek,
    bodyWeights: List<BodyWeight> = emptyList()
): Statistics {
    // Warm-ups are not part of any graph or statistic.
    val exerciseRecords = records.filter { it.countsAsWork && it.exerciseId == exercise.id }

    if (exerciseRecords.isEmpty()) {
        return Statistics(0, 0f, 0, 0, 0, null, null, null)
    }

    // Period filter (null is all time).
    val filteredRecords = if (period == null) {
        exerciseRecords
    } else {
        // Up to today, as the graphs.
        val dates = period.startDate(AppClock.today(), firstDay)..AppClock.today()
        exerciseRecords.filter {
            try {
                LocalDate.parse(it.date) in dates
            } catch (e: Exception) {
                false
            }
        }
    }

    if (filteredRecords.isEmpty()) {
        return Statistics(0, 0f, 0, 0, 0, null, null, null)
    }

    val isUnilateral = isOneSided(exercise, filteredRecords)

    val valuesRight = filteredRecords.mapNotNull { it.rightValue }

    // The last 7 days against the 7 before, from all of the exercise's history: judged inside the chosen
    // period, "1 week" had no earlier week to compare and the change was just this week's count.
    val weekStart = AppClock.today().minusDays(6)
    val thisWeekRecords = exerciseRecords.filter {
        try {
            LocalDate.parse(it.date) in weekStart..AppClock.today()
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

    // Load statistics (only with weight tracking).
    val shareDays = if (exercise.bodyWeightPercent != null && exercise.type == "Dynamic") shareVolumes(exercise, filteredRecords, bodyWeights).days else null
    val weightStats = if (shareDays != null) {
        // A share of body weight: volume is reps times the load of the day; weights are what was added.
        val added = filteredRecords.flatMap { it.sideWeights() }.filter { it > 0 }.map { it / 1000f }
        val left = shareDays.mapNotNull { it.volumeLeft }
        val right = shareDays.filter { it.rightDone }.map { it.volumeRight }
        WeightStats(
            maxDailyVolume = right.maxOrNull(),
            avgDailyVolume = if (right.isNotEmpty()) right.average().toFloat() else null,
            maxDailyVolumeLeft = left.maxOrNull(),
            avgDailyVolumeLeft = if (left.isNotEmpty()) left.average().toFloat() else null,
            maxWeight = added.maxOrNull(),
            avgWeight = if (added.isNotEmpty()) added.average().toFloat() else null,
        )
    } else if (exercise.weightTrackingEnabled) {
        val recordsWithWeight = filteredRecords.filter { (it.weightG ?: 0) > 0 || (it.leftWeightG ?: 0) > 0 }
        if (recordsWithWeight.isNotEmpty()) {
            // Volume per day, left and right apart.
            val volumeByDateRight = recordsWithWeight
                .filter { it.rightValue != null }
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
                    .filter { it.leftValue != null }
                    .groupBy { it.date }
                    .mapValues { (_, dayRecords) ->
                        dayRecords.sumOf { record ->
                            (record.leftValue ?: 0) * (record.leftWeightG ?: 0) / 1000.0
                        }.toFloat()
                    }
                    .values
                    .toList()
            } else null

            val weights = recordsWithWeight.flatMap { it.sideWeights() }.filter { it > 0 }.map { it / 1000f }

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
        // One side at a time: left and right apart.
        val valuesLeft = filteredRecords.mapNotNull { it.leftValue }

        return Statistics(
            totalSets = filteredRecords.size,
            average = if (valuesRight.isNotEmpty()) valuesRight.average().toFloat() else null,
            max = valuesRight.maxOrNull(),
            min = valuesRight.minOrNull(),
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
        // Both sides: the right value only.
        return Statistics(
            totalSets = filteredRecords.size,
            average = if (valuesRight.isNotEmpty()) valuesRight.average().toFloat() else null,
            max = valuesRight.maxOrNull(),
            min = valuesRight.minOrNull(),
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

/** The load of each side done; one value for a set that uses both together. */
private fun HistorySet.sideWeights(): List<Int> =
    listOfNotNull(weightG.takeIf { rightValue != null }, leftWeightG.takeIf { leftValue != null })
