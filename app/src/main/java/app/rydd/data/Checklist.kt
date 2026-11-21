package app.rydd.data

import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Entity(
    tableName = "checklist_items",
    foreignKeys = [ForeignKey(entity = Task::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("taskId"), Index("uid", unique = true)],
)
data class ChecklistItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String = "",
    val done: Boolean = false,
    val sortOrder: Double = 0.0,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface ChecklistDao {
    @Query(
        """
        SELECT checklist_items.* FROM checklist_items JOIN tasks ON tasks.id = checklist_items.taskId
        WHERE tasks.status = 'OPEN' OR tasks.completedAt >= :since
        ORDER BY checklist_items.sortOrder
        """,
    )
    fun observeActive(since: Instant): Flow<List<ChecklistItem>>

    @Query("SELECT * FROM checklist_items WHERE id = :id")
    suspend fun get(id: Long): ChecklistItem?

    @Query("SELECT * FROM checklist_items WHERE taskId = :taskId ORDER BY sortOrder")
    suspend fun forTask(taskId: Long): List<ChecklistItem>

    @Insert
    suspend fun insert(item: ChecklistItem): Long

    @Insert
    suspend fun insertAll(items: List<ChecklistItem>)

    @Update
    suspend fun update(item: ChecklistItem)

    @Query("DELETE FROM checklist_items WHERE id = :id")
    suspend fun delete(id: Long)
}

private val Bullet = Regex("""^([-*•–☐☑]|\[[ xX]?]|\d+[.)])\s+""")

// Strips bullets and numbering from pasted lines.
fun checklistLines(text: String): List<String> {
    val lines = text.lines()
    if (lines.size == 1) return lines
    val cleaned = lines.map { it.trim().replaceFirst(Bullet, "") }
    return listOf(cleaned.first()) + cleaned.drop(1).filter { it.isNotEmpty() }
}
