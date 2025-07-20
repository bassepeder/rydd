package app.rydd.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

enum class Start { INBOX, ANYTIME, SOMEDAY }

enum class TaskStatus { OPEN, COMPLETED, CANCELED }

@Entity(tableName = "tasks", indices = [Index("status"), Index("projectId"), Index("areaId")])
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val notes: String = "",
    val start: Start = Start.INBOX,
    val startDate: LocalDate? = null,
    val evening: Boolean = false,
    val deadline: LocalDate? = null,
    val projectId: Long? = null,
    val areaId: Long? = null,
    val status: TaskStatus = TaskStatus.OPEN,
    val completedAt: Instant? = null,
    val sortOrder: Double = 0.0,
    val createdAt: Instant = Instant.now(),
) {
    val isOpen get() = status == TaskStatus.OPEN
}
