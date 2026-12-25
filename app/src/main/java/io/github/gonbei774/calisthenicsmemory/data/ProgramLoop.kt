package io.github.gonbei774.calisthenicsmemory.data

import kotlinx.serialization.Serializable
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Serializable
@Entity(
    tableName = "program_loops",
    foreignKeys = [
        ForeignKey(
            entity = Program::class,
            parentColumns = ["id"],
            childColumns = ["programId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("programId")]
)
data class ProgramLoop(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val programId: Long,
    val sortOrder: Int,
    val rounds: Int,
    val restBetweenRounds: Int
)

/** The position after every standalone exercise and loop, which share one order in a program (a loop's own exercises count within it). */
fun nextProgramSortOrder(exercises: List<ProgramExercise>, loops: List<ProgramLoop>): Int =
    ((exercises.filter { it.loopId == null }.map { it.sortOrder } + loops.map { it.sortOrder }).maxOrNull() ?: -1) + 1

/** A superset is a loop of exactly two exercises with one set each: its rounds are the superset's sets. */
fun isSupersetShape(setsPerExercise: List<Int>) = setsPerExercise.size == 2 && setsPerExercise.all { it == 1 }
