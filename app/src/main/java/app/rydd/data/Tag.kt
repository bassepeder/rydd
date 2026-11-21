package app.rydd.data

import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tags", indices = [Index("title", unique = true), Index("uid", unique = true)])
data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val sortOrder: Double = 0.0,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "task_tags",
    primaryKeys = ["taskId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = Task::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Tag::class, parentColumns = ["id"], childColumns = ["tagId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("tagId")],
)
data class TaskTag(
    val taskId: Long,
    val tagId: Long,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY sortOrder, title")
    fun observeAll(): Flow<List<Tag>>

    @Query("SELECT * FROM task_tags")
    fun observeTaskTags(): Flow<List<TaskTag>>

    @Query("SELECT * FROM tags WHERE id = :id")
    suspend fun byId(id: Long): Tag?

    @Query("SELECT * FROM tags WHERE title = :title COLLATE NOCASE")
    suspend fun byTitle(title: String): Tag?

    @Query("SELECT MAX(sortOrder) FROM tags")
    suspend fun maxSortOrder(): Double?

    @Insert
    suspend fun insert(tag: Tag): Long

    @Update
    suspend fun update(tag: Tag)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun tag(links: List<TaskTag>)

    @Query("DELETE FROM task_tags WHERE taskId IN (:taskIds) AND tagId = :tagId")
    suspend fun untag(taskIds: List<Long>, tagId: Long)

    @Query("SELECT * FROM task_tags WHERE taskId = :taskId")
    suspend fun forTask(taskId: Long): List<TaskTag>
}
