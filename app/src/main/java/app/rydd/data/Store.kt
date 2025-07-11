package app.rydd.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

class Store(
    private val db: RyddDatabase,
    private val scope: CoroutineScope,
) {
    private val tasks = db.tasks()

    val active: StateFlow<List<Task>?> = tasks.observeActive(Instant.now() - Duration.ofDays(1))
        .stateIn(scope, SharingStarted.Eagerly, null)

    val today: StateFlow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(30_000)
        }
    }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, LocalDate.now())

    suspend fun add(task: Task): Long {
        val first = tasks.minSortOrder() ?: 0.0
        return tasks.insert(task.copy(sortOrder = first - 1))
    }

    fun rename(id: Long, title: String) = edit(id) { it.copy(title = title) }

    fun setCompleted(id: Long, completed: Boolean) = edit(id) {
        if (completed) it.copy(status = TaskStatus.COMPLETED, completedAt = Instant.now())
        else it.copy(status = TaskStatus.OPEN, completedAt = null)
    }

    fun delete(id: Long) {
        scope.launch { tasks.delete(id) }
    }

    private fun edit(id: Long, change: (Task) -> Task) {
        scope.launch {
            val task = tasks.get(id) ?: return@launch
            tasks.update(change(task))
        }
    }
}
