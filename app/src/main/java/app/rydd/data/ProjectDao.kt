package app.rydd.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE status = 'OPEN' AND trashedAt IS NULL ORDER BY sortOrder")
    fun observeOpen(): Flow<List<Project>>

    @Query("SELECT * FROM projects WHERE trashedAt IS NOT NULL ORDER BY trashedAt DESC")
    fun observeTrashed(): Flow<List<Project>>

    @Query("DELETE FROM projects WHERE trashedAt IS NOT NULL AND trashedAt < :before")
    suspend fun purgeTrash(before: Instant)

    @Query(
        """
        SELECT projectId, COUNT(*) AS total, SUM(status = 'COMPLETED') AS done
        FROM tasks WHERE projectId IS NOT NULL AND status != 'CANCELED' AND trashedAt IS NULL
        GROUP BY projectId
        """,
    )
    fun observeProgress(): Flow<List<Progress>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun get(id: Long): Project?

    @Query("SELECT MAX(sortOrder) FROM projects")
    suspend fun maxSortOrder(): Double?

    @Insert
    suspend fun insert(project: Project): Long

    @Update
    suspend fun update(project: Project)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM projects WHERE areaId = :areaId AND trashedAt IS NULL")
    suspend fun inArea(areaId: Long): List<Project>
}

@Dao
interface AreaDao {
    @Query("SELECT * FROM areas ORDER BY sortOrder")
    fun observeAll(): Flow<List<Area>>

    @Query("SELECT * FROM areas WHERE id = :id")
    suspend fun get(id: Long): Area?

    @Query("SELECT MAX(sortOrder) FROM areas")
    suspend fun maxSortOrder(): Double?

    @Insert
    suspend fun insert(area: Area): Long

    @Update
    suspend fun update(area: Area)

    @Query("DELETE FROM areas WHERE id = :id")
    suspend fun delete(id: Long)
}
