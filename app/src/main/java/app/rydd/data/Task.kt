package app.rydd.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

enum class Start { INBOX, ANYTIME, SOMEDAY }

enum class TaskStatus { OPEN, COMPLETED, CANCELED }

@Entity(tableName = "tasks", indices = [Index("status"), Index("projectId"), Index("areaId"), Index("headingId")])
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String = "",
    val notes: String = "",
    val start: Start = Start.INBOX,
    val startDate: LocalDate? = null,
    val evening: Boolean = false,
    val deadline: LocalDate? = null,
    val projectId: Long? = null,
    val headingId: Long? = null,
    val areaId: Long? = null,
    val status: TaskStatus = TaskStatus.OPEN,
    val completedAt: Instant? = null,
    val trashedAt: Instant? = null,
    val sortOrder: Double = 0.0,
    val todayOrder: Double = 0.0,
    val createdAt: Instant = Instant.now(),
) {
    val isOpen get() = status == TaskStatus.OPEN

    fun whenChoice(today: LocalDate): When? = when {
        start == Start.SOMEDAY -> When.Someday
        startDate == null -> null
        startDate <= today -> if (evening) When.Evening else When.Today
        else -> When.On(startDate)
    }

    fun scheduled(choice: When?, today: LocalDate): Task = when (choice) {
        When.Today -> copy(start = Start.ANYTIME, startDate = today, evening = false)
        When.Evening -> copy(start = Start.ANYTIME, startDate = today, evening = true)
        When.Someday -> copy(start = Start.SOMEDAY, startDate = null, evening = false)
        is When.On ->
            if (choice.date <= today) scheduled(When.Today, today)
            else copy(start = Start.ANYTIME, startDate = choice.date, evening = false)
        null -> copy(start = Start.ANYTIME, startDate = null, evening = false)
    }
}
