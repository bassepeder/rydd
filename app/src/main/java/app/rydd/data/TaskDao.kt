package app.rydd.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE status = 'OPEN' OR completedAt >= :since ORDER BY sortOrder")
    fun observeActive(since: Instant): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE status != 'OPEN' ORDER BY completedAt DESC LIMIT :limit")
    fun observeLogged(limit: Int): Flow<List<Task>>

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

    @Query("DELETE FROM tasks WHERE projectId = :projectId")
    suspend fun deleteAllIn(projectId: Long)

    @Query("DELETE FROM tasks WHERE areaId = :areaId OR projectId IN (SELECT id FROM projects WHERE areaId = :areaId)")
    suspend fun deleteAllInArea(areaId: Long)
}
