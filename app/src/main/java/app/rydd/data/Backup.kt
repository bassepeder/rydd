package app.rydd.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// Separate from the entities so old backups still load after a schema change.
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class BackupFile(
    @EncodeDefault val version: Int = 1,
    val exportedAt: Long,
    val areas: List<AreaRecord>,
    val projects: List<ProjectRecord>,
    val headings: List<HeadingRecord>,
    val tasks: List<TaskRecord>,
    val checklist: List<ChecklistRecord>,
    val tags: List<TagRecord>,
    val taskTags: List<TaskTagRecord>,
)

@Serializable data class AreaRecord(val id: Long, val title: String, val sortOrder: Double, val collapsed: Boolean = false)

@Serializable
data class ProjectRecord(
    val id: Long,
    val title: String,
    val notes: String = "",
    val areaId: Long? = null,
    val start: String,
    val startDate: String? = null,
    val deadline: String? = null,
    val status: String,
    val completedAt: Long? = null,
    val trashedAt: Long? = null,
    val sortOrder: Double,
    val createdAt: Long,
)

@Serializable data class HeadingRecord(val id: Long, val projectId: Long, val title: String, val sortOrder: Double)

@Serializable
data class TaskRecord(
    val id: Long,
    val title: String,
    val notes: String = "",
    val start: String,
    val startDate: String? = null,
    val evening: Boolean = false,
    val reminder: String? = null,
    val repeat: String? = null,
    val repeatedFrom: Long? = null,
    val deadline: String? = null,
    val projectId: Long? = null,
    val headingId: Long? = null,
    val areaId: Long? = null,
    val status: String,
    val completedAt: Long? = null,
    val trashedAt: Long? = null,
    val sortOrder: Double,
    val todayOrder: Double,
    val createdAt: Long,
)

@Serializable data class ChecklistRecord(val id: Long, val taskId: Long, val title: String, val done: Boolean, val sortOrder: Double)

@Serializable data class TagRecord(val id: Long, val title: String, val sortOrder: Double)

@Serializable data class TaskTagRecord(val taskId: Long, val tagId: Long)

val BackupJson = Json {
    ignoreUnknownKeys = true
    prettyPrint = true
    encodeDefaults = false
}

@Dao
interface BackupDao {
    @Query("SELECT * FROM areas") suspend fun areas(): List<Area>
    @Query("SELECT * FROM projects") suspend fun projects(): List<Project>
    @Query("SELECT * FROM headings") suspend fun headings(): List<Heading>
    @Query("SELECT * FROM tasks") suspend fun tasks(): List<Task>
    @Query("SELECT * FROM checklist_items") suspend fun checklist(): List<ChecklistItem>
    @Query("SELECT * FROM tags") suspend fun tags(): List<Tag>
    @Query("SELECT * FROM task_tags") suspend fun taskTags(): List<TaskTag>

    @Query("DELETE FROM task_tags") suspend fun clearTaskTags()
    @Query("DELETE FROM tags") suspend fun clearTags()
    @Query("DELETE FROM checklist_items") suspend fun clearChecklist()
    @Query("DELETE FROM tasks") suspend fun clearTasks()
    @Query("DELETE FROM headings") suspend fun clearHeadings()
    @Query("DELETE FROM projects") suspend fun clearProjects()
    @Query("DELETE FROM areas") suspend fun clearAreas()

    @Insert suspend fun insertAreas(rows: List<Area>)
    @Insert suspend fun insertProjects(rows: List<Project>)
    @Insert suspend fun insertHeadings(rows: List<Heading>)
    @Insert suspend fun insertTasks(rows: List<Task>)
    @Insert suspend fun insertChecklist(rows: List<ChecklistItem>)
    @Insert suspend fun insertTags(rows: List<Tag>)
    @Insert suspend fun insertTaskTags(rows: List<TaskTag>)
}
