package io.github.gonbei774.calisthenicsmemory.ui.screens

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.v2.HistorySet
import io.github.gonbei774.calisthenicsmemory.data.v2.countsAsWork

/**
 * Format training records for clipboard copy
 *
 * Example: "Push-up: 12/11/10, Bridge: 20/20/20/30, Plank: 35s/32s/30s"
 *
 * Rules:
 * - Group by exercise
 * - Within each exercise, sort by time + set number
 * - Merge multiple sessions into one
 * - One side at a time: R6 L5/R5 L4 (sets separated by a slash).
 * - Isometric: 35s/32s/30s, one side at a time R35 L32s
 */
fun formatRecordsForClipboard(
    records: List<HistorySet>,
    exercises: List<Exercise>,
    // The language's own letters for the right side alone and for seconds.
    rightShort: String = "R",
    secondsShort: String = "s",
    leftShort: String = "L",
    // How a one-sided set reads, right then left; the screen passes the language's own letters.
    sideValues: (right: Int, left: Int) -> String = { right, left -> "R$right L$left" },
): String {
    if (records.none { it.countsAsWork }) return ""

    val exerciseMap = exercises.associateBy { it.id }

    // Group by exercise and sort by time + set number
    // The summary lists the work; warm-ups are left out.
    val recordsByExercise = records
        .filter { it.countsAsWork }
        .groupBy { it.exerciseId }
        .mapValues { (_, recs) ->
            recs.sortedWith(compareBy({ it.time }, { it.setNumber }))
        }

    return recordsByExercise.entries.mapNotNull { (exerciseId, sortedRecords) ->
        val exercise = exerciseMap[exerciseId] ?: return@mapNotNull null
        val exerciseName = exercise.name

        val valuesText = when {
            // Unilateral exercise - format: R6 L5/R5 L4
            exercise.laterality == "Unilateral" -> {
                val unit = if (exercise.type == "Isometric") secondsShort else ""
                val pairs = sortedRecords.map { record ->
                    (record.valueLeft?.let { sideValues(record.valueRight, it) } ?: "${if (record.leftOnly) leftShort else rightShort}${record.valueRight}") + unit
                }
                pairs.joinToString("/")
            }

            // Isometric exercise - format: 35s/32s/30s
            exercise.type == "Isometric" -> {
                val values = sortedRecords.map { "${it.valueRight}$secondsShort" }
                values.joinToString("/")
            }

            // Dynamic Bilateral exercise - format: 12/11/10
            else -> {
                val values = sortedRecords.map { it.valueRight.toString() }
                values.joinToString("/")
            }
        }

        "$exerciseName: $valuesText"
    }.joinToString(", ")
}
