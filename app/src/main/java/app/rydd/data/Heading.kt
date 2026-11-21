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

@Entity(
    tableName = "headings",
    foreignKeys = [ForeignKey(entity = Project::class, parentColumns = ["id"], childColumns = ["projectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("projectId"), Index("uid", unique = true)],
)
data class Heading(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val projectId: Long,
    val title: String = "",
    val sortOrder: Double = 0.0,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
)

@Dao
interface HeadingDao {
    @Query("SELECT * FROM headings ORDER BY sortOrder")
    fun observeAll(): Flow<List<Heading>>

    @Query("SELECT * FROM headings WHERE id = :id")
    suspend fun get(id: Long): Heading?

    @Query("SELECT * FROM headings WHERE projectId = :projectId ORDER BY sortOrder")
    suspend fun inProject(projectId: Long): List<Heading>

    @Insert
    suspend fun insert(heading: Heading): Long

    @Update
    suspend fun update(heading: Heading)

    @Query("DELETE FROM headings WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM headings WHERE TRIM(title) = '' AND id NOT IN (SELECT headingId FROM tasks WHERE headingId IS NOT NULL)")
    suspend fun deleteEmptyUntitled()
}
