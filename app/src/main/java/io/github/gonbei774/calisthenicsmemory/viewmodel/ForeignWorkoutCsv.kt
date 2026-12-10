package io.github.gonbei774.calisthenicsmemory.viewmodel

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

/** The export of another training app that Kalimory can read. */
enum class ForeignApp { STRONG, HEVY }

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
)

/** What a file holds: the sets that could be read, and the lines that could not be (line number, reason). */
data class ForeignFile(val app: ForeignApp, val sets: List<ForeignSet>, val unreadable: List<Pair<Int, String>>)

/**
 * Reads the CSV exports of Strong and Hevy (their workout files, in either weight unit). No file leaves the
 * phone: the user picks it. Rows keep the app's own start time; nothing is guessed.
 */
object ForeignWorkoutCsv {
    private const val GRAMS_PER_POUND = 453.59237
    private val STRONG_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
    private val HEVY_DATE = DateTimeFormatter.ofPattern("d MMM uuuu, HH:mm", Locale.ENGLISH)
    private val OUT_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd")
    private val OUT_TIME = DateTimeFormatter.ofPattern("HH:mm")

    private fun headerOf(text: String): List<String> =
        parseCsvRecords(text.removePrefix("\uFEFF")).firstOrNull()?.map { it.trim().lowercase() }.orEmpty()

    fun detect(text: String): ForeignApp? {
        val header = headerOf(text)
        return when {
            "date" in header && "workout name" in header && "exercise name" in header -> ForeignApp.STRONG
            "title" in header && "start_time" in header && "exercise_title" in header -> ForeignApp.HEVY
            else -> null
        }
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
        val exerciseCol = col("exercise name", "exercise_title")!!
        val noteCol = col("workout notes", "description")
        val typeCol = col("set_type")
        val orderCol = col("set order")

        val sets = mutableListOf<ForeignSet>()
        val bad = mutableListOf<Pair<Int, String>>()
        records.drop(1).forEachIndexed { index, row ->
            val line = index + 2
            fun cell(i: Int?) = i?.let { row.getOrNull(it) }?.trim().orEmpty()
            val start = try {
                LocalDateTime.parse(cell(dateCol), if (app == ForeignApp.STRONG) STRONG_DATE else HEVY_DATE)
            } catch (e: DateTimeParseException) {
                bad += line to "date: ${cell(dateCol)}"; return@forEachIndexed
            }
            val name = cell(exerciseCol)
            if (name.isEmpty()) { bad += line to "exercise name"; return@forEachIndexed }
            val reps = cell(repsCol).toDoubleOrNull()?.toInt() ?: 0
            val seconds = cell(secondsCol).toDoubleOrNull()?.toInt() ?: 0
            if (reps <= 0 && seconds <= 0) { bad += line to "no reps or time"; return@forEachIndexed }
            val weight = cell(weightCol.takeIf { it >= 0 }).toDoubleOrNull()?.takeIf { it > 0 }
                ?.let { Math.round(it * if (lbs) GRAMS_PER_POUND else 1000.0).toInt() }
            val distance = cell(distanceCol.takeIf { it >= 0 }).toDoubleOrNull()?.takeIf { it > 0 }?.let { Math.round(it * distanceFactor).toInt() }
            val warmUp = cell(typeCol).equals("warmup", ignoreCase = true) || cell(orderCol).equals("W", ignoreCase = true)
            sets += ForeignSet(
                line, start.format(OUT_DATE), start.format(OUT_TIME), cell(titleCol), name,
                reps = reps, seconds = if (reps > 0) 0 else seconds, weightG = weight, distanceCm = distance,
                warmUp = warmUp, comment = cell(noteCol),
            )
        }
        return ForeignFile(app, sets, bad)
    }
}
