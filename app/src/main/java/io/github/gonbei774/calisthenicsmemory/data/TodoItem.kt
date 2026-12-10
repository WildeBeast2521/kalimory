package io.github.gonbei774.calisthenicsmemory.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One item of a To Do entry: an exercise, group, program or interval routine. An entry holds one or
 * more, in [sortOrder]; the entry's own type and reference mirror its first item, so a single-item
 * entry reads as it always did. [lastCompletedDate] is this item's own tick, used while an entry holds
 * several; the entry's date still decides whether it is due.
 */
@Entity(
    tableName = "todo_items",
    foreignKeys = [ForeignKey(entity = TodoTask::class, parentColumns = ["id"], childColumns = ["todoTaskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("todoTaskId")],
)
data class TodoItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val todoTaskId: Long,
    val type: String,
    val referenceId: Long,
    val sortOrder: Int,
    val lastCompletedDate: String? = null,
)
