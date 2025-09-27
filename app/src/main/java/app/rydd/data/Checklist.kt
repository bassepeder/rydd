package app.rydd.data

import androidx.room.Dao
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
    indices = [Index("taskId")],
)
data class ChecklistItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String = "",
    val done: Boolean = false,
    val sortOrder: Double = 0.0,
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
