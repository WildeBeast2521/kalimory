package io.github.gonbei774.calisthenicsmemory.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "training_records",
    foreignKeys = [
        ForeignKey(
            entity = Exercise::class,
            parentColumns = ["id"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("exerciseId")]
)
data class TrainingRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val exerciseId: Long,          // Exercise ID.
    val valueRight: Int,           // Renamed from value to valueRight: the right side, or both.
    val valueLeft: Int? = null,    // The left side, for one-sided exercises; null when both sides work together.
    val setNumber: Int,            // Set number.
    val date: String,              // Date (YYYY-MM-DD).
    val time: String,              // Time (HH:mm).
    val comment: String = "",      // Comment.
    val distanceCm: Int? = null,   // Distance (cm), optional.
    val weightG: Int? = null,      // Added weight (g), optional.
    val assistanceG: Int? = null   // Assistance (g), optional.
)