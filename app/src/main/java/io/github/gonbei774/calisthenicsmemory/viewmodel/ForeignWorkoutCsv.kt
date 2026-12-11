package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.R
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/** The export of another training app that Kalimory can read. */
enum class ForeignApp { STRONG, HEVY, FITNOTES }

/** One set read from another app's export, in this app's units: weight in grams, distance in centimetres. */
data class ForeignSet(
    val line: Int,
    /** A workout is one start time and title; its sets share both. */
    val date: String,
    val time: String,
    val workout: String,
    val exerciseName: String,
    val reps: Int,
    val seconds: Int,
    val weightG: Int?,
    val distanceCm: Int?,
    val warmUp: Boolean,
    val comment: String,
    /** FitNotes gives the day only; [time] is then a placeholder. */
    val dayOnly: Boolean = false,
)

/** What a file holds: the sets that could be read, and the lines that could not be, each as a message with its line number. */
data class ForeignFile(val app: ForeignApp, val sets: List<ForeignSet>, val unreadable: List<ImportIssue>)

/**
 * Reads the CSV exports of Strong, Hevy and FitNotes (their workout files, in either weight unit). No file leaves
 * the phone: the user picks it. Strong and Hevy rows keep their own start time; FitNotes gives the day only, so its
 * time is a placeholder and the set is marked day-only. Nothing else is guessed.
 */
object ForeignWorkoutCsv {
    private const val GRAMS_PER_POUND = 453.59237
    private val STRONG_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
    private val FITNOTES_DATE = java.time.format.DateTimeFormatter.ISO_LOCAL_DATE
    private val HEVY_DATE = DateTimeFormatter.ofPattern("d MMM uuuu, HH:mm", Locale.ENGLISH)
    private val OUT_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd")
    private val OUT_TIME = DateTimeFormatter.ofPattern("HH:mm")

    private fun headerOf(text: String): List<String> =
        parseCsvRecords(text.removePrefix("\uFEFF")).firstOrNull()?.map { it.trim().lowercase() }.orEmpty()

    fun detect(text: String): ForeignApp? {
        val header = headerOf(text)
        return when {
            "date" in header && "workout name" in header && "exercise name" in header -> ForeignApp.STRONG
            "date" in header && "exercise" in header && "category" in header && "reps" in header -> ForeignApp.FITNOTES
            "title" in header && "start_time" in header && "exercise_title" in header -> ForeignApp.HEVY
            else -> null
        }
    }

    /** "mm:ss" or "hh:mm:ss" as seconds; anything else is 0. */
    private fun clockSeconds(text: String): Int {
        val parts = text.split(":").map { it.trim().toIntOrNull() ?: return 0 }
        return when (parts.size) { 2 -> parts[0] * 60 + parts[1]; 3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]; else -> 0 }
    }

    fun parse(text: String): ForeignFile? {
        val app = detect(text) ?: return null
        val records = parseCsvRecords(text.removePrefix("\uFEFF"))
        val header = records.first().map { it.trim().lowercase() }
        fun col(vararg names: String) = names.firstNotNullOfOrNull { n -> header.indexOf(n).takeIf { it >= 0 } }
        val weightCol = header.indexOfFirst { it == "weight" || it.startsWith("weight (") || it == "weight_kg" || it == "weight_lbs" }
        val lbs = weightCol >= 0 && header[weightCol].let { it.contains("lb") }
        val repsCol = col("reps")
        val distanceCol = header.indexOfFirst { it == "distance" || it.startsWith("distance (") || it == "distance_km" || it == "distance_miles" }
        val miles = distanceCol >= 0 && header[distanceCol].contains("mi")
        // Strong writes distance in metres; Hevy in kilometres.
        val distanceFactor = when { app == ForeignApp.HEVY && miles -> 1_609_344.0 / 10; app == ForeignApp.HEVY -> 100_000.0; else -> 100.0 }
        val secondsCol = col("seconds", "duration_seconds")
        val dateCol = col("date", "start_time")!!
        val titleCol = col("workout name", "title")
        val exerciseCol = col("exercise name", "exercise_title", "exercise")!!
        val unitCol = col("distance unit")
        val timeCol = col("time")
        val noteCol = col("workout notes", "description")
        val typeCol = col("set_type")
        val orderCol = col("set order")

        val sets = mutableListOf<ForeignSet>()
        val bad = mutableListOf<ImportIssue>()
        records.drop(1).forEachIndexed { index, row ->
            val line = index + 2
            fun cell(i: Int?) = i?.let { row.getOrNull(it) }?.trim().orEmpty()
            val start = try {
                when (app) {
                    ForeignApp.STRONG -> LocalDateTime.parse(cell(dateCol), STRONG_DATE)
                    ForeignApp.HEVY -> LocalDateTime.parse(cell(dateCol), HEVY_DATE)
                    ForeignApp.FITNOTES -> java.time.LocalDate.parse(cell(dateCol), FITNOTES_DATE).atStartOfDay()
                }
            } catch (e: DateTimeParseException) {
                bad += ImportIssue(R.string.csv_issue_foreign_date, listOf(cell(dateCol))).atLine(line); return@forEachIndexed
            }
            val name = cell(exerciseCol)
            if (name.isEmpty()) { bad += ImportIssue(R.string.csv_issue_no_name).atLine(line); return@forEachIndexed }
            val reps = cell(repsCol).toDoubleOrNull()?.toInt() ?: 0
            val seconds = if (app == ForeignApp.FITNOTES) clockSeconds(cell(timeCol)) else cell(secondsCol).toDoubleOrNull()?.toInt() ?: 0
            if (reps <= 0 && seconds <= 0) { bad += ImportIssue(R.string.csv_issue_no_value).atLine(line); return@forEachIndexed }
            val weight = cell(weightCol.takeIf { it >= 0 }).toDoubleOrNull()?.takeIf { it > 0 }
                ?.let { Math.round(it * if (lbs) GRAMS_PER_POUND else 1000.0).toInt() }
            val distance = cell(distanceCol.takeIf { it >= 0 }).toDoubleOrNull()?.takeIf { it > 0 }?.let {
                val factor = if (app == ForeignApp.FITNOTES) when (cell(unitCol).lowercase()) { "km" -> 100_000.0; "mi" -> 160_934.4; "m" -> 100.0; else -> 0.0 } else distanceFactor
                if (factor > 0) Math.round(it * factor).toInt() else null
            }
            val warmUp = cell(typeCol).equals("warmup", ignoreCase = true) || cell(orderCol).equals("W", ignoreCase = true)
            sets += ForeignSet(
                line, start.format(OUT_DATE), start.format(OUT_TIME), cell(titleCol), name,
                reps = reps, seconds = if (reps > 0) 0 else seconds, weightG = weight, distanceCm = distance,
                warmUp = warmUp, comment = cell(noteCol), dayOnly = app == ForeignApp.FITNOTES,
            )
        }
        return ForeignFile(app, sets, bad)
    }
}
