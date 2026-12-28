package io.github.gonbei774.calisthenicsmemory.viewmodel

import io.github.gonbei774.calisthenicsmemory.R
import java.time.LocalDate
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
    private val FITNOTES_DATE = DateTimeFormatter.ISO_LOCAL_DATE
    private val HEVY_DATE = DateTimeFormatter.ofPattern("d MMM uuuu, HH:mm", Locale.ENGLISH)
    private val OUT_DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd")
    private val OUT_TIME = DateTimeFormatter.ofPattern("HH:mm")

    /** Some Strong exports put ";" between fields, and then write decimals with a comma. */
    private fun separatorFor(text: String): Char {
        val first = text.lineSequence().firstOrNull { it.isNotBlank() } ?: ""
        return if (first.count { it == ';' } > first.count { it == ',' }) ';' else ','
    }

    private fun headerOf(text: String): List<String> =
        parseCsvLines(text.removePrefix("\uFEFF"), separatorFor(text)).firstOrNull()?.fields?.map { it.trim().lowercase() }.orEmpty()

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
        val separator = separatorFor(text)
        val records = parseCsvLines(text.removePrefix("\uFEFF"), separator)
        val header = records.first().fields.map { it.trim().lowercase() }
        fun col(vararg names: String) = names.firstNotNullOfOrNull { n -> header.indexOf(n).takeIf { it >= 0 } }
        val weightCol = header.indexOfFirst { it == "weight" || it.startsWith("weight (") || it == "weight_kg" || it == "weight_lbs" }
        val lbs = weightCol >= 0 && header[weightCol].let { it.contains("lb") }
        val repsCol = col("reps")
        val distanceCol = header.indexOfFirst { it == "distance" || it.startsWith("distance (") || it == "distance_km" || it == "distance_miles" }
        val distanceHeader = header.getOrNull(distanceCol).orEmpty()
        // A unit in the header wins; without one, Strong writes distance in metres and Hevy in kilometres.
        val distanceFactor = when {
            "mile" in distanceHeader || "(mi)" in distanceHeader -> 160_934.4
            "km" in distanceHeader -> 100_000.0
            "meter" in distanceHeader || "(m)" in distanceHeader -> 100.0
            app == ForeignApp.HEVY -> 100_000.0
            else -> 100.0
        }
        val secondsCol = col("seconds", "duration_seconds")
        val dateCol = col("date", "start_time")!!
        val titleCol = col("workout name", "title")
        val exerciseCol = col("exercise name", "exercise_title", "exercise")!!
        // A unit column says more than the header of the value: some exports write "Weight" with the unit beside it.
        val distanceUnitCol = col("distance unit", "distance_unit")
        val weightUnitCol = col("weight unit", "weight_unit")
        val timeCol = col("time")
        val noteCol = col("workout notes", "description")
        // A note on a set or on an exercise: Strong "Notes", Hevy "exercise_notes", FitNotes "Comment".
        val setNoteCol = col("notes", "exercise_notes", "comment")
        val typeCol = col("set_type")
        val orderCol = col("set order")

        val sets = mutableListOf<ForeignSet>()
        val bad = mutableListOf<ImportIssue>()
        // The notes of each workout and of its sets, each said once, in file order. Strong may write the
        // workout's note on its first row only.
        val workoutNotes = HashMap<Triple<String, String, String>, LinkedHashSet<String>>()
        val notes = HashMap<Triple<String, String, String>, LinkedHashSet<String>>()
        records.drop(1).forEach { record ->
            val line = record.line
            val row = record.fields
            fun cell(i: Int?) = i?.let { row.getOrNull(it) }?.trim().orEmpty()
            fun number(i: Int?) = cell(i).let { if (separator == ';') it.replace(',', '.') else it }.toDoubleOrNull()
            // Strong writes a row for the rest after a set, and for a note: neither is a set. The note is kept.
            val kind = if (app == ForeignApp.STRONG) cell(orderCol).lowercase() else ""
            if (kind == "rest timer" || kind == "rest") return@forEach
            val start = try {
                when (app) {
                    ForeignApp.STRONG -> LocalDateTime.parse(cell(dateCol), STRONG_DATE)
                    ForeignApp.HEVY -> LocalDateTime.parse(cell(dateCol), HEVY_DATE)
                    ForeignApp.FITNOTES -> LocalDate.parse(cell(dateCol), FITNOTES_DATE).atStartOfDay()
                }
            } catch (e: DateTimeParseException) {
                bad += ImportIssue(R.string.csv_issue_foreign_date, listOf(cell(dateCol))).atLine(line); return@forEach
            }
            val name = cell(exerciseCol)
            if (name.isEmpty()) { bad += ImportIssue(R.string.csv_issue_no_name).atLine(line); return@forEach }
            fun keepNote() {
                val workout = Triple(start.format(OUT_DATE), start.format(OUT_TIME), cell(titleCol))
                cell(noteCol).takeIf { it.isNotEmpty() }?.let { workoutNotes.getOrPut(workout) { LinkedHashSet() }.add(it) }
                cell(setNoteCol).takeIf { it.isNotEmpty() }?.let { notes.getOrPut(workout) { LinkedHashSet() }.add("$name: $it") }
            }
            if (kind == "note") { keepNote(); return@forEach }
            val reps = number(repsCol)?.toInt() ?: 0
            val seconds = if (app == ForeignApp.FITNOTES) clockSeconds(cell(timeCol)) else number(secondsCol)?.toInt() ?: 0
            if (reps <= 0 && seconds <= 0) { bad += ImportIssue(R.string.csv_issue_no_value).atLine(line); return@forEach }
            val weight = number(weightCol.takeIf { it >= 0 })?.takeIf { it > 0 }
                ?.let {
                    val pounds = cell(weightUnitCol).lowercase().let { unit -> if (unit.isEmpty()) lbs else unit.startsWith("lb") || unit.startsWith("pound") }
                    Math.round(it * if (pounds) GRAMS_PER_POUND else 1000.0).toInt()
                }
            val distance = number(distanceCol.takeIf { it >= 0 })?.takeIf { it > 0 }?.let {
                val factor = when (cell(distanceUnitCol).lowercase()) {
                    "km" -> 100_000.0
                    "mi", "mile", "miles" -> 160_934.4
                    "m" -> 100.0
                    // FitNotes always names the unit; the others only name one the header does not.
                    "" -> if (app == ForeignApp.FITNOTES) 0.0 else distanceFactor
                    else -> 0.0
                }
                if (factor > 0) Math.round(it * factor).toInt() else null
            }
            val warmUp = cell(typeCol).equals("warmup", ignoreCase = true) || cell(orderCol).equals("W", ignoreCase = true)
            sets += ForeignSet(
                line, start.format(OUT_DATE), start.format(OUT_TIME), cell(titleCol), name,
                reps = reps, seconds = if (reps > 0) 0 else seconds, weightG = weight, distanceCm = distance,
                warmUp = warmUp, comment = "", dayOnly = app == ForeignApp.FITNOTES,
            )
            keepNote()
        }
        // A workout has one comment here, and its sets must share it: the workout's own note, then the set notes.
        val commented = sets.map { set ->
            val workout = Triple(set.date, set.time, set.workout)
            set.copy(comment = (workoutNotes[workout].orEmpty() + notes[workout].orEmpty()).joinToString("\n"))
        }
        return ForeignFile(app, commented, bad)
    }
}
