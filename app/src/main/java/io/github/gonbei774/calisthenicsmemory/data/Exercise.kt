package io.github.gonbei774.calisthenicsmemory.data

import kotlinx.serialization.Serializable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.gonbei774.calisthenicsmemory.data.catalogue.Muscle

@Serializable
@Entity(
    tableName = "exercises",
    indices = [
        Index(value = ["name", "type"], unique = true),
        // At most one library exercise per catalogue step; unlinked exercises are null.
        Index(value = ["catalogId"], unique = true),
    ]
)
data class Exercise(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val type: String,
    val group: String? = null,           // Group name, optional.
    val sortOrder: Int = 0,              // Level 0 to 10; 0 is the default with no group.
    val displayOrder: Int = 0,           // Display order (0, 1, 2...), for reordering.
    val laterality: String = "Bilateral", // "Bilateral" or "Unilateral" (default Bilateral).
    val targetSets: Int? = null,         // Target sets, optional.
    val targetValue: Int? = null,        // Target reps or seconds, optional.
    val isFavorite: Boolean = false,     // Favourite (default false).
    val restInterval: Int? = null,       // This exercise's rest in seconds, optional.
    val repDuration: Int? = null,        // This exercise's seconds per rep, optional.
    val distanceTrackingEnabled: Boolean = false,  // Whether distance is recorded.
    val weightTrackingEnabled: Boolean = false,    // Whether weight is recorded.
    val assistanceTrackingEnabled: Boolean = false, // Whether assistance is recorded.
    val description: String? = null,              // Description, at most 120 characters.
    /** The catalogue step this exercise was added from, such as "push.incline". */
    val catalogId: String? = null,
    /**
     * Muscles the owner chose for an exercise of their own: those it works and those that help.
     * Used only while the exercise has no catalogue step; a step's muscles are fixed.
     */
    @ColumnInfo(defaultValue = "") val primaryMuscles: Set<Muscle> = emptySet(),
    @ColumnInfo(defaultValue = "") val secondaryMuscles: Set<Muscle> = emptySet(),
    /**
     * The share of body weight one rep lifts, in whole percent (1 to 100), for a rep exercise such as
     * push-ups. Null by default: the app never suggests a number.
     */
    val bodyWeightPercent: Int? = null,
)