package app.rydd.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "projects", indices = [Index("areaId"), Index("uid", unique = true)])
data class Project(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val notes: String = "",
    val areaId: Long? = null,
    val start: Start = Start.ANYTIME,
    val startDate: LocalDate? = null,
    val deadline: LocalDate? = null,
    val status: TaskStatus = TaskStatus.OPEN,
    val completedAt: Instant? = null,
    val trashedAt: Instant? = null,
    val sortOrder: Double = 0.0,
    val createdAt: Instant = Instant.now(),
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
) {
    val isOpen get() = status == TaskStatus.OPEN

    fun isActive(today: LocalDate) =
        isOpen && start != Start.SOMEDAY && (startDate == null || startDate <= today)
}

@Entity(tableName = "areas", indices = [Index("uid", unique = true)])
data class Area(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val sortOrder: Double = 0.0,
    val collapsed: Boolean = false,
    @ColumnInfo(defaultValue = "") val uid: String = newUid(),
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = System.currentTimeMillis(),
)

data class Progress(
    val projectId: Long,
    val total: Int,
    @ColumnInfo(name = "done") val done: Int,
) {
    val fraction get() = if (total == 0) 0f else done.toFloat() / total
}
