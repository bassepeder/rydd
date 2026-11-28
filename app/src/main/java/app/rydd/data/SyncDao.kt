package app.rydd.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface SyncDao {
    @Query("SELECT * FROM tombstones") suspend fun tombstones(): List<Tombstone>
    @Query("DELETE FROM tombstones WHERE deletedAt < :before") suspend fun forgetDeletedBefore(before: Long)

    @Insert suspend fun insert(row: Area): Long
    @Insert suspend fun insert(row: Project): Long
    @Insert suspend fun insert(row: Heading): Long
    @Insert suspend fun insert(row: Task): Long
    @Insert suspend fun insert(row: ChecklistItem): Long
    @Insert suspend fun insert(row: Tag): Long
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insert(row: TaskTag)

    @Update suspend fun update(row: Area)
    @Update suspend fun update(row: Project)
    @Update suspend fun update(row: Heading)
    @Update suspend fun update(row: Task)
    @Update suspend fun update(row: ChecklistItem)
    @Update suspend fun update(row: Tag)

    @Query("UPDATE tags SET uid = :to WHERE uid = :from") suspend fun renameTag(from: String, to: String)

    @Query("DELETE FROM areas WHERE uid IN (:uids)") suspend fun deleteAreas(uids: List<String>)
    @Query("DELETE FROM projects WHERE uid IN (:uids)") suspend fun deleteProjects(uids: List<String>)
    @Query("DELETE FROM headings WHERE uid IN (:uids)") suspend fun deleteHeadings(uids: List<String>)
    @Query("DELETE FROM tasks WHERE uid IN (:uids)") suspend fun deleteTasks(uids: List<String>)
    @Query("DELETE FROM checklist_items WHERE uid IN (:uids)") suspend fun deleteChecklist(uids: List<String>)
    @Query("DELETE FROM tags WHERE uid IN (:uids)") suspend fun deleteTags(uids: List<String>)

    @Query(
        """
        DELETE FROM task_tags WHERE taskId = (SELECT id FROM tasks WHERE uid = :task)
        AND tagId = (SELECT id FROM tags WHERE uid = :tag)
        """,
    )
    suspend fun deleteLink(task: String, tag: String)
}
