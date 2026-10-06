package app.rydd.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface TaskDao {
    @Query("SELECT COUNT(*) FROM tasks WHERE headingId = :id")
    suspend fun countInHeading(id: Long): Int

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun count(): Int

    @Query("SELECT * FROM tasks WHERE trashedAt IS NULL AND (status = 'OPEN' OR completedAt >= :since) ORDER BY sortOrder")
    fun observeActive(since: Instant): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE trashedAt IS NOT NULL ORDER BY trashedAt DESC")
    fun observeTrashed(): Flow<List<Task>>

    @Query("UPDATE tasks SET trashedAt = :at WHERE id IN (:ids)")
    suspend fun trash(ids: List<Long>, at: Instant)

    @Query("UPDATE tasks SET trashedAt = :at WHERE projectId = :projectId AND trashedAt IS NULL")
    suspend fun trashAllIn(projectId: Long, at: Instant)

    @Query("DELETE FROM tasks WHERE repeatedFrom = :id AND status = 'OPEN'")
    suspend fun deleteCopiesOf(id: Long)

    @Query("UPDATE tasks SET headingId = NULL WHERE headingId = :headingId")
    suspend fun clearHeading(headingId: Long)

    @Query("UPDATE tasks SET trashedAt = NULL WHERE id IN (:ids)")
    suspend fun restore(ids: List<Long>)

    @Query("UPDATE tasks SET trashedAt = NULL WHERE projectId = :projectId AND trashedAt = :at")
    suspend fun restoreAllIn(projectId: Long, at: Instant)

    @Query("DELETE FROM tasks WHERE trashedAt IS NOT NULL AND trashedAt < :before")
    suspend fun purgeTrash(before: Instant)

    @Query("SELECT * FROM tasks WHERE status != 'OPEN' AND trashedAt IS NULL ORDER BY completedAt DESC LIMIT :limit")
    fun observeLogged(limit: Int): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE projectId = :projectId AND status != 'OPEN' AND trashedAt IS NULL ORDER BY completedAt DESC")
    fun observeLoggedIn(projectId: Long): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun get(id: Long): Task?

    @Query("SELECT MIN(sortOrder) FROM tasks")
    suspend fun minSortOrder(): Double?

    @Query("SELECT MIN(todayOrder) FROM tasks WHERE status = 'OPEN'")
    suspend fun minTodayOrder(): Double?

    @Query("SELECT * FROM tasks WHERE id IN (:ids)")
    suspend fun getAll(ids: List<Long>): List<Task>

    @Insert
    suspend fun insert(task: Task): Long

    @Update
    suspend fun update(task: Task)

    @Update
    suspend fun updateAll(tasks: List<Task>)

    @Query("DELETE FROM tasks WHERE id IN (:ids)")
    suspend fun deleteAll(ids: List<Long>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: Long)

    @Query(
        """
        DELETE FROM tasks WHERE id = :id AND TRIM(title) = '' AND TRIM(notes) = ''
        AND NOT EXISTS (SELECT 1 FROM checklist_items WHERE taskId = tasks.id)
        """,
    )
    suspend fun deleteIfBlank(id: Long)

    @Query(
        """
        DELETE FROM tasks WHERE TRIM(title) = '' AND TRIM(notes) = ''
        AND NOT EXISTS (SELECT 1 FROM checklist_items WHERE taskId = tasks.id)
        """,
    )
    suspend fun deleteBlank()

    @Query("UPDATE tasks SET status = 'COMPLETED', completedAt = :at WHERE projectId = :projectId AND status = 'OPEN'")
    suspend fun completeAllIn(projectId: Long, at: Instant)

    @Query("UPDATE tasks SET status = 'OPEN', completedAt = NULL WHERE projectId = :projectId AND completedAt = :at")
    suspend fun reopenAllIn(projectId: Long, at: Instant)

    @Query("UPDATE tasks SET trashedAt = :at, areaId = NULL WHERE areaId = :areaId AND trashedAt IS NULL")
    suspend fun trashAllInArea(areaId: Long, at: Instant)
}
