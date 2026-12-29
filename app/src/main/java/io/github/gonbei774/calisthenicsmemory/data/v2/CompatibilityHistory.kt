package io.github.gonbei774.calisthenicsmemory.data.v2

import io.github.gonbei774.calisthenicsmemory.data.Exercise
import io.github.gonbei774.calisthenicsmemory.data.AppDatabase
import io.github.gonbei774.calisthenicsmemory.data.TrainingRecord
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class HistorySource { LEGACY, V2 }

/**
 * One set as the legacy history screens show it, from either store. It is
 * read-only: [source] says which store owns it, and only [HistorySource.LEGACY]
 * rows carry a [legacyRecordId] that legacy edit and delete actions may use.
 */
@Serializable
data class HistorySet(
    val source: HistorySource,
    val legacyRecordId: Long?,
    val setEntryIds: List<Long>,
    val exerciseId: Long,
    val date: String,
    val time: String,
    val setNumber: Int,
    val valueRight: Int,
    val valueLeft: Int?,
    val comment: String,
    val distanceCm: Int?,
    val weightG: Int?,
    val assistanceG: Int?,
    /** The v2 exercise occurrence this set belongs to; null for legacy rows. */
    val sessionExerciseId: Long? = null,
    /** The v2 workout this set belongs to; null for legacy rows. */
    val workoutSessionId: Long? = null,
    /** The user marked this set as a warm-up; always false for legacy rows. */
    val warmUp: Boolean = false,
    /** The user's effort rating, 0..[Effort.MAX_EFFORT_LEFT]; null when not rated, and for legacy rows. */
    val effortLeft: Int? = null,
    /**
     * The left side's own distance, weight and assistance, for a one-sided set (valueLeft is not null): they may
     * differ from the right side's. For a two-sided set they are null; read them through [leftDistanceCm],
     * [leftWeightG] and [leftAssistanceG], which fall back to the single value.
     */
    val distanceLeftCm: Int? = null,
    val weightLeftG: Int? = null,
    val assistanceLeftG: Int? = null,
    /** A one-sided set done on the left alone: [valueRight] then holds the left side's value. */
    val leftOnly: Boolean = false,
) {
    /** The legacy row behind this set, for legacy edit and delete actions; null for v2-only sets. */
    fun toLegacyRecord(): TrainingRecord? = legacyRecordId?.takeIf { source == HistorySource.LEGACY }?.let {
        TrainingRecord(
            id = it, exerciseId = exerciseId, valueRight = valueRight, valueLeft = valueLeft, setNumber = setNumber,
            date = date, time = time, comment = comment, distanceCm = distanceCm, weightG = weightG, assistanceG = assistanceG,
        )
    }
}

/** A completed v2 set that no legacy record backs, joined with its session and exercise. */
data class V2HistoryRow(
    val setEntryId: Long,
    val sessionExerciseId: Long,
    /** Null once the exercise was deleted from the library; [historyExerciseId] still tells its sets apart. */
    val exerciseId: Long?,
    val exerciseKindSnapshot: ExerciseKind,
    val setNumber: Int,
    val orderIndex: Int,
    val side: BodySide,
    val repetitions: Int?,
    val durationMillis: Long?,
    val distanceCm: Int?,
    val addedWeightGrams: Int?,
    val assistanceGrams: Int?,
    val completedAtEpochMillis: Long?,
    val sessionStartedAtEpochMillis: Long,
    val sessionComment: String?,
    val workoutSessionId: Long = 0,
    /** The occurrence's position in its workout, for execution order across occurrences. */
    val sessionExerciseOrderIndex: Int = 0,
    val roundNumber: Int? = null,
    val isWarmUp: Boolean = false,
    val effortLeft: Int? = null,
    val exerciseNameSnapshot: String = "",
) {
    val historyExerciseId: Long get() = exerciseId ?: DeletedExercise.idOf(exerciseNameSnapshot, exerciseKindSnapshot)
}

/** An exercise that saved workouts still name but the library no longer has. */
data class DeletedExercise(val name: String, val kind: ExerciseKind, val laterality: Laterality) {
    /** For the history screens only: it is never stored, and its id is below zero. */
    fun toExercise() = Exercise(
        id = idOf(name, kind),
        name = name,
        type = if (kind == ExerciseKind.ISOMETRIC) "Isometric" else "Dynamic",
        laterality = if (laterality == Laterality.UNILATERAL) "Unilateral" else "Bilateral",
    )

    companion object {
        /** The same id for the same name and kind, so an exercise's deleted sets stay together across workouts. */
        fun idOf(name: String, kind: ExerciseKind): Long = -1L - ("$kind/$name".hashCode().toLong() and 0xFFFFFFFFL)
    }
}

/**
 * The compatibility read path: legacy records plus v2-only
 * workouts, each set shown once. Converted legacy records are shown from the legacy
 * table, and their v2 copies (which carry legacyTrainingRecordId) are excluded, so
 * turning v2 on or off never hides or duplicates history.
 */
object CompatibilityHistory {
    private val DATE = DateTimeFormatter.ofPattern("uuuu-MM-dd")
    private val TIME = DateTimeFormatter.ofPattern("HH:mm")

    fun merge(legacy: List<TrainingRecord>, v2: List<V2HistoryRow>, zone: ZoneId): List<HistorySet> {
        val legacySets = legacy.map {
            HistorySet(
                HistorySource.LEGACY, it.id, emptyList(), it.exerciseId, it.date, it.time, it.setNumber,
                it.valueRight, it.valueLeft, it.comment, it.distanceCm, it.weightG, it.assistanceG,
                // A legacy row holds one value for both sides.
                distanceLeftCm = it.distanceCm.takeIf { _ -> it.valueLeft != null },
                weightLeftG = it.weightG.takeIf { _ -> it.valueLeft != null },
                assistanceLeftG = it.assistanceG.takeIf { _ -> it.valueLeft != null },
            )
        }
        // RIGHT and LEFT entries of one set (in one round) become one row, as the legacy screens store them.
        val v2Groups = v2.groupBy { Triple(it.sessionExerciseId, it.roundNumber, it.setNumber) }.values
            .map { rows -> rows.sortedBy { it.orderIndex } }
        // Legacy saves numbered an exercise's sets 1..n in execution order, across rounds and repeated
        // occurrences in one workout; displayed v2 set numbers follow that rule.
        val numbered = v2Groups.groupBy { it.first().workoutSessionId to it.first().historyExerciseId }.values.flatMap { sets ->
            sets.sortedWith(compareBy({ it.first().sessionExerciseOrderIndex }, { it.first().orderIndex }))
                .mapIndexed { index, rows -> index + 1 to rows }
        }
        val v2Sets = numbered.map { (displayNumber, rows) ->
            val right = rows.firstOrNull { it.side == BodySide.RIGHT }
            val left = rows.firstOrNull { it.side == BodySide.LEFT }
            val primary = rows.firstOrNull { it.side == BodySide.BILATERAL } ?: right ?: left!!
            // Legacy history stamps a whole saved workout with one time, and its screens group sets by it,
            // so a v2 set takes its session's start rather than its own completion time.
            val at = Instant.ofEpochMilli(primary.sessionStartedAtEpochMillis).atZone(zone)
            HistorySet(
                source = HistorySource.V2,
                legacyRecordId = null,
                setEntryIds = rows.map { it.setEntryId },
                exerciseId = primary.historyExerciseId,
                date = at.format(DATE),
                time = at.format(TIME),
                setNumber = displayNumber,
                valueRight = value(primary),
                valueLeft = if (primary.side == BodySide.BILATERAL || left == null || left === primary) null else value(left),
                comment = primary.sessionComment.orEmpty(),
                distanceCm = primary.distanceCm,
                weightG = primary.addedWeightGrams,
                assistanceG = primary.assistanceGrams,
                sessionExerciseId = primary.sessionExerciseId,
                workoutSessionId = primary.workoutSessionId,
                // A set is a warm-up only when every side is marked, so real work is never dropped by a
                // half-marked set; two different ratings (only from an edited backup) read as the harder one.
                warmUp = rows.all { it.isWarmUp },
                effortLeft = rows.mapNotNull { Effort.normalized(it.effortLeft) }.minOrNull(),
                distanceLeftCm = left?.takeIf { primary.side != BodySide.BILATERAL && it !== primary }?.distanceCm,
                weightLeftG = left?.takeIf { primary.side != BodySide.BILATERAL && it !== primary }?.addedWeightGrams,
                assistanceLeftG = left?.takeIf { primary.side != BodySide.BILATERAL && it !== primary }?.assistanceGrams,
                leftOnly = primary.side == BodySide.LEFT,
            )
        }
        return (legacySets + v2Sets).sortedWith(
            compareByDescending<HistorySet> { it.date }.thenByDescending { it.time }
                .thenBy { it.source }.thenBy { it.exerciseId }.thenBy { it.setNumber }
        )
    }

    /** Repetitions for dynamic sets; whole seconds (rounded down) for isometric ones, as legacy stores them. */
    private fun value(row: V2HistoryRow): Int = when (row.exerciseKindSnapshot) {
        ExerciseKind.DYNAMIC -> row.repetitions ?: 0
        ExerciseKind.ISOMETRIC -> ((row.durationMillis ?: 0) / 1_000).toInt()
    }

    suspend fun read(database: AppDatabase, zone: ZoneId): List<HistorySet> =
        merge(database.backupDao().records(), database.workoutSessionDao().v2OnlyHistoryRows(), zone)

    /**
     * The sets of the newest workout of [exerciseId], from either store, ordered by set number.
     * A legacy workout is every record at one date and time, as the legacy query defines it.
     */
    suspend fun latestSession(database: AppDatabase, exerciseId: Long, zone: ZoneId): List<HistorySet> {
        val merged = merge(
            database.trainingRecordDao().getLatestSessionByExercise(exerciseId),
            database.workoutSessionDao().latestV2OnlySessionRows(exerciseId),
            zone,
        )
        val newest = merged.firstOrNull() ?: return emptyList()
        return merged
            .filter { it.source == newest.source && it.date == newest.date && it.time == newest.time }
            .sortedBy { it.setNumber }
    }

    /** Whether [exerciseId] has a set on [date] in [zone], from either store. */
    suspend fun hasSetOn(database: AppDatabase, exerciseId: Long, date: LocalDate, zone: ZoneId): Boolean {
        if (database.trainingRecordDao().hasRecordOnDate(exerciseId, date.format(DATE))) return true
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        return database.workoutSessionDao().hasV2OnlySetStartedBetween(exerciseId, start, end)
    }
}

/**
 * A set done with the body alone: no added weight, assistance or distance. A typed 0 counts as none.
 * Bests compare plain sets only, as a loaded or assisted count means something else.
 */
val HistorySet.isPlain: Boolean
    get() = (weightG ?: 0) == 0 && (assistanceG ?: 0) == 0 && (distanceCm ?: 0) == 0 &&
        (leftWeightG ?: 0) == 0 && (leftAssistanceG ?: 0) == 0 && (leftDistanceCm ?: 0) == 0

/** The right side's value, or both sides' together; null when only the left side was done (then [HistorySet.valueRight] is the left's). */
val HistorySet.rightValue: Int? get() = valueRight.takeIf { !leftOnly }

/** The left side's value; null when that side was not done, or the set is not one side at a time. */
val HistorySet.leftValue: Int? get() = if (leftOnly) valueRight else valueLeft

/** The left side's distance: its own for a one-sided set, the single value otherwise. */
val HistorySet.leftDistanceCm: Int? get() = if (valueLeft != null) distanceLeftCm else distanceCm

/** The left side's weight: its own for a one-sided set, the single value otherwise. */
val HistorySet.leftWeightG: Int? get() = if (valueLeft != null) weightLeftG else weightG

/** The left side's assistance: its own for a one-sided set, the single value otherwise. */
val HistorySet.leftAssistanceG: Int? get() = if (valueLeft != null) assistanceLeftG else assistanceG

/** [HistorySet.isPlain] for a stored set. */
val SetEntryEntity.isPlain: Boolean
    get() = (addedWeightGrams ?: 0) == 0 && (assistanceGrams ?: 0) == 0 && (distanceCm ?: 0) == 0
