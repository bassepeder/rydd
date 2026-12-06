package app.rydd.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

class Store(
    private val db: RyddDatabase,
    private val scope: CoroutineScope,
) {
    // One write at a time, or two quick edits to a to-do can undo each other.
    private val writes = Mutex()

    private fun write(block: suspend () -> Unit) {
        scope.launch { writes.withLock { block() } }
    }

    // so no edit from the app lands between sync reading the rows and writing the merge back
    suspend fun <T> exclusive(block: suspend (RyddDatabase) -> T): T = writes.withLock { db.withTransaction { block(db) } }

    fun changes(): Flow<Set<String>> = db.invalidationTracker.createFlow(
        "areas", "projects", "headings", "tasks", "checklist_items", "tags", "task_tags",
        emitInitialState = false,
    )

    private val tasks = db.tasks()
    private val projects = db.projects()
    private val areas = db.areas()
    private val checklist = db.checklist()
    private val tagDao = db.tags()
    private val headings = db.headings()
    private val since = Instant.now() - Duration.ofDays(1)

    val snapshot: StateFlow<Snapshot?> = combine(
        tasks.observeActive(since),
        projects.observeOpen(),
        areas.observeAll(),
        projects.observeProgress(),
        checklist.observeActive(since),
        tagDao.observeAll(),
        tagDao.observeTaskTags(),
        headings.observeAll(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        Snapshot(
            tasks = values[0] as List<Task>,
            projects = values[1] as List<Project>,
            areas = values[2] as List<Area>,
            progress = (values[3] as List<Progress>).associateBy { it.projectId },
            checklists = (values[4] as List<ChecklistItem>).groupBy { it.taskId },
            tags = values[5] as List<Tag>,
            taskTags = (values[6] as List<TaskTag>).groupBy({ it.taskId }, { it.tagId }).mapValues { it.value.toSet() },
            headings = values[7] as List<Heading>,
        )
    }.stateIn(scope, SharingStarted.Eagerly, null)

    val logged: StateFlow<List<Task>> = tasks.observeLogged(limit = 1000)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashedTasks: StateFlow<List<Task>> = tasks.observeTrashed()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashedProjects: StateFlow<List<Project>> = projects.observeTrashed()
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun loggedIn(projectId: Long) = tasks.observeLoggedIn(projectId)

    val today: StateFlow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            delay(30_000)
        }
    }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, LocalDate.now())

    suspend fun add(task: Task): Long {
        val first = tasks.minSortOrder() ?: 0.0
        val firstToday = tasks.minTodayOrder() ?: 0.0
        return tasks.insert(task.copy(sortOrder = first - 1, todayOrder = firstToday - 1))
    }

    suspend fun insertAt(task: Task, order: Double, inToday: Boolean): Long {
        val placed = if (inToday) {
            task.copy(todayOrder = order, sortOrder = (tasks.minSortOrder() ?: 0.0) - 1)
        } else {
            task.copy(sortOrder = order, todayOrder = (tasks.minTodayOrder() ?: 0.0) - 1)
        }
        return tasks.insert(placed)
    }

    fun rename(id: Long, title: String) = edit(id) { it.copy(title = title) }

    fun setNotes(id: Long, notes: String) = edit(id) { it.copy(notes = notes) }

    // Newly scheduled for today goes to the top.
    fun schedule(ids: List<Long>, choice: When?) {
        write {
            val top = (tasks.minTodayOrder() ?: 0.0) - 1
            val day = today.value
            tasks.updateAll(
                tasks.getAll(ids).mapIndexed { i, task ->
                    val next = task.scheduled(choice, day)
                    val movedIntoToday = next.whenChoice(day) != task.whenChoice(day) &&
                        (choice == When.Today || choice == When.Evening)
                    if (movedIntoToday) next.copy(todayOrder = top - ids.size + i) else next
                },
            )
        }
    }

    fun move(id: Long, order: Double, inToday: Boolean, change: (Task) -> Task = { it }) = edit(id) {
        change(if (inToday) it.copy(todayOrder = order) else it.copy(sortOrder = order))
    }

    suspend fun task(id: Long): Task? = tasks.get(id)

    suspend fun isEmpty(): Boolean {
        val dao = db.backup()
        return tasks.count() == 0 && dao.projects().isEmpty() && dao.areas().isEmpty()
    }

    suspend fun clear() {
        writes.withLock { db.withTransaction { clearAll() } }
    }

    // Not on a phone that already has to-dos, like one updated from before the welcome project.
    suspend fun welcome(context: Context) = writes.withLock {
        if (tasks.count() == 0) db.welcome(context, today.value)
    }

    fun snooze(id: Long, date: LocalDate, time: LocalTime?) = edit(id) {
        it.copy(start = Start.ANYTIME, startDate = date, reminder = time ?: it.reminder)
    }

    fun setReminder(id: Long, time: LocalTime?) = edit(id) { it.reminding(time, LocalDateTime.now()) }

    fun setDeadline(ids: List<Long>, deadline: LocalDate?) = editAll(ids) { it.copy(deadline = deadline) }

    // Reopening takes the next round back, unless it's been ticked off already.
    fun setStatus(ids: List<Long>, status: TaskStatus) = write {
        val now = Instant.now()
        db.withTransaction {
            for (task in tasks.getAll(ids)) {
                tasks.update(task.copy(status = status, completedAt = if (status == TaskStatus.OPEN) null else now))
                val wasOpen = task.status == TaskStatus.OPEN
                if (wasOpen && status != TaskStatus.OPEN) task.repeatRule?.let { repeatNext(task, it, now) }
                if (!wasOpen && status == TaskStatus.OPEN) tasks.deleteCopiesOf(task.id)
            }
        }
    }

    private suspend fun repeatNext(task: Task, rule: RepeatRule, now: Instant) {
        val day = today.value
        val start = task.startDate ?: day
        val next = if (rule.afterCompletion) rule.nextAfterCompletion(day) else rule.nextAfter(maxOf(day, start), start)
        val copy = task.copy(
            id = 0,
            status = TaskStatus.OPEN,
            completedAt = null,
            start = Start.ANYTIME,
            startDate = next,
            deadline = task.deadline?.let { next.plusDays(ChronoUnit.DAYS.between(start, it)) },
            repeatedFrom = task.id,
            createdAt = now,
            // Two phones ticking off the same round offline should make one next round, not two.
            uid = derivedUid(task.uid, next.toString()),
        )
        val id = tasks.insert(copy)
        checklist.insertAll(
            checklist.forTask(task.id).map { it.copy(id = 0, uid = derivedUid(copy.uid, it.uid), taskId = id, done = false) },
        )
        tagDao.tag(tagDao.forTask(task.id).map { it.copy(taskId = id) })
    }

    fun setRepeat(id: Long, rule: RepeatRule?) = edit(id) { task ->
        if (rule == null) return@edit task.copy(repeat = null)
        val needsDate = task.startDate == null || task.start != Start.ANYTIME
        task.copy(
            repeat = rule.encode(),
            start = Start.ANYTIME,
            startDate = if (needsDate) today.value else task.startDate,
        )
    }

    fun moveTo(ids: List<Long>, destination: Destination) = editAll(ids) { it.movedTo(destination) }

    fun trash(ids: List<Long>) {
        write { tasks.trash(ids, Instant.now()) }
    }

    fun restore(ids: List<Long>) {
        write { tasks.restore(ids) }
    }

    fun deleteForever(ids: List<Long>) {
        write { tasks.deleteAll(ids) }
    }

    fun emptyTrash() {
        write {
            val far = Instant.now().plusSeconds(60)
            db.withTransaction {
                tasks.purgeTrash(far)
                projects.purgeTrash(far)
            }
        }
    }

    // the copies' ids, for the list to light up
    suspend fun duplicate(ids: List<Long>): List<Long> = writes.withLock {
        db.withTransaction {
            tasks.getAll(ids).map { task ->
                val copy = tasks.insert(
                    task.copy(
                        id = 0,
                        uid = newUid(),
                        sortOrder = task.sortOrder + 0.001,
                        todayOrder = task.todayOrder + 0.001,
                        createdAt = Instant.now(),
                    ),
                )
                checklist.insertAll(checklist.forTask(task.id).map { it.copy(id = 0, uid = newUid(), taskId = copy) })
                tagDao.tag(tagDao.forTask(task.id).map { it.copy(taskId = copy) })
                copy
            }
        }
    }

    fun setStatus(id: Long, status: TaskStatus) = setStatus(listOf(id), status)

    fun deleteIfBlank(id: Long) {
        write { tasks.deleteIfBlank(id) }
    }

    init {
        write {
            // A to-do left empty when the app was killed mid-edit.
            tasks.deleteBlank()
            headings.deleteEmptyUntitled()
            val monthAgo = Instant.now() - Duration.ofDays(30)
            tasks.purgeTrash(monthAgo)
            projects.purgeTrash(monthAgo)
        }
    }

    suspend fun addChecklistItem(taskId: Long, after: Long?): Long {
        val items = checklist.forTask(taskId)
        val index = items.indexOfFirst { it.id == after }
        val order = when {
            after == null || index < 0 -> (items.lastOrNull()?.sortOrder ?: 0.0) + 1
            index == items.lastIndex -> items[index].sortOrder + 1
            else -> (items[index].sortOrder + items[index + 1].sortOrder) / 2
        }
        return checklist.insert(ChecklistItem(taskId = taskId, sortOrder = order))
    }

    suspend fun addChecklistItems(taskId: Long, after: Long, titles: List<String>): Long? {
        val items = checklist.forTask(taskId)
        val index = items.indexOfFirst { it.id == after }
        if (index < 0) return null
        val start = items[index].sortOrder
        val end = items.getOrNull(index + 1)?.sortOrder ?: (start + titles.size + 1)
        val step = (end - start) / (titles.size + 1)
        var last: Long? = null
        db.withTransaction {
            titles.forEachIndexed { i, title ->
                last = checklist.insert(ChecklistItem(taskId = taskId, title = title, sortOrder = start + step * (i + 1)))
            }
        }
        return last
    }

    fun editChecklistItem(id: Long, change: (ChecklistItem) -> ChecklistItem) {
        write {
            val item = checklist.get(id) ?: return@write
            checklist.update(change(item))
        }
    }

    fun deleteChecklistItem(id: Long) {
        write { checklist.delete(id) }
    }

    suspend fun addTag(title: String): Long {
        tagDao.byTitle(title.trim())?.let { return it.id }
        return tagDao.insert(Tag(title = title.trim(), sortOrder = (tagDao.maxSortOrder() ?: 0.0) + 1))
    }

    fun renameTag(id: Long, title: String) {
        write {
            val tag = tagDao.byId(id) ?: return@write
            // Names are unique, renaming onto an existing tag does nothing.
            if (title.isBlank() || tagDao.byTitle(title.trim())?.let { it.id != id } == true) return@write
            tagDao.update(tag.copy(title = title.trim()))
        }
    }

    fun deleteTag(id: Long) {
        write { tagDao.delete(id) }
    }

    fun setTagged(taskIds: List<Long>, tagId: Long, tagged: Boolean) {
        write {
            if (tagged) tagDao.tag(taskIds.map { TaskTag(it, tagId) }) else tagDao.untag(taskIds, tagId)
        }
    }

    // A heading dropped in the middle of a section takes the to-dos below it along.
    suspend fun addHeading(projectId: Long, after: Long?, takes: List<Long>): Long {
        val existing = headings.inProject(projectId)
        val index = existing.indexOfFirst { it.id == after }
        val order = when {
            existing.isEmpty() -> 1.0
            after == null -> existing.first().sortOrder - 1
            index == existing.lastIndex -> existing[index].sortOrder + 1
            else -> (existing[index].sortOrder + existing[index + 1].sortOrder) / 2
        }
        return db.withTransaction {
            val id = headings.insert(Heading(projectId = projectId, sortOrder = order))
            tasks.updateAll(tasks.getAll(takes).map { it.copy(headingId = id) })
            id
        }
    }

    fun renameHeading(id: Long, title: String) {
        write {
            val heading = headings.get(id) ?: return@write
            headings.update(heading.copy(title = title))
        }
    }

    // A heading left without a title, and with nothing under it yet, isn't worth keeping.
    fun deleteHeadingIfEmpty(id: Long) {
        write {
            val heading = headings.get(id) ?: return@write
            if (heading.title.isBlank() && tasks.countInHeading(id) == 0) headings.delete(id)
        }
    }

    fun deleteEmptyHeadings() {
        write { headings.deleteEmptyUntitled() }
    }

    fun deleteHeading(id: Long) {
        write {
            db.withTransaction {
                tasks.clearHeading(id)
                headings.delete(id)
            }
        }
    }

    suspend fun export(): String {
        val dao = db.backup()
        val file = db.withTransaction {
            BackupFile(
                exportedAt = Instant.now().toEpochMilli(),
                areas = dao.areas().map { it.record() },
                projects = dao.projects().map { it.record() },
                headings = dao.headings().map { it.record() },
                tasks = dao.tasks().map { it.record() },
                checklist = dao.checklist().map { it.record() },
                tags = dao.tags().map { it.record() },
                taskTags = dao.taskTags().map { it.record() },
            )
        }
        return BackupJson.encodeToString(BackupFile.serializer(), file)
    }

    fun parseBackup(json: String): BackupFile? = runCatching { BackupJson.decodeFromString(BackupFile.serializer(), json) }.getOrNull()

    // Replaces everything. Rows keep their ids so the links between them survive.
    suspend fun restore(file: BackupFile) {
        val dao = db.backup()
        writes.withLock {
            db.withTransaction {
                clearAll()
                dao.insertAreas(file.areas.map { it.entity() })
                dao.insertProjects(file.projects.map { it.entity() })
                dao.insertHeadings(file.headings.map { it.entity() })
                dao.insertTasks(file.tasks.map { it.entity() })
                dao.insertChecklist(file.checklist.map { it.entity() })
                dao.insertTags(file.tags.map { it.entity() })
                dao.insertTaskTags(file.taskTags.map { it.entity() })
            }
        }
    }

    private suspend fun clearAll() {
        val dao = db.backup()
        dao.clearTaskTags()
        dao.clearTags()
        dao.clearChecklist()
        dao.clearTasks()
        dao.clearHeadings()
        dao.clearProjects()
        dao.clearAreas()
    }

    suspend fun convertToProject(taskId: Long): Long? = writes.withLock {
        db.withTransaction {
            val task = tasks.get(taskId) ?: return@withTransaction null
            val areaId = task.areaId ?: task.projectId?.let { projects.get(it)?.areaId }
            val projectId = projects.insert(
                Project(
                    title = task.title,
                    notes = task.notes,
                    areaId = areaId,
                    start = if (task.start == Start.SOMEDAY) Start.SOMEDAY else Start.ANYTIME,
                    startDate = task.startDate,
                    deadline = task.deadline,
                    sortOrder = (projects.maxSortOrder() ?: 0.0) + 1,
                ),
            )
            val now = Instant.now()
            checklist.forTask(taskId).forEachIndexed { index, item ->
                tasks.insert(
                    Task(
                        title = item.title,
                        start = Start.ANYTIME,
                        projectId = projectId,
                        status = if (item.done) TaskStatus.COMPLETED else TaskStatus.OPEN,
                        completedAt = if (item.done) now else null,
                        sortOrder = index.toDouble(),
                    ),
                )
            }
            tasks.delete(taskId)
            projectId
        }
    }

    suspend fun addProject(areaId: Long?): Long =
        projects.insert(Project(areaId = areaId, sortOrder = (projects.maxSortOrder() ?: 0.0) + 1))

    fun editProject(id: Long, change: (Project) -> Project) {
        write {
            val project = projects.get(id) ?: return@write
            projects.update(change(project))
        }
    }

    // Undo finds the to-dos by this timestamp.
    fun completeProject(id: Long): Instant {
        val now = Instant.now()
        write {
            db.withTransaction {
                val project = projects.get(id) ?: return@withTransaction
                tasks.completeAllIn(id, now)
                projects.update(project.copy(status = TaskStatus.COMPLETED, completedAt = now))
            }
        }
        return now
    }

    fun reopenProject(id: Long, completedAt: Instant) {
        write {
            db.withTransaction {
                val project = projects.get(id) ?: return@withTransaction
                tasks.reopenAllIn(id, completedAt)
                projects.update(project.copy(status = TaskStatus.OPEN, completedAt = null))
            }
        }
    }

    fun trashProject(id: Long) {
        write {
            val now = Instant.now()
            db.withTransaction {
                val project = projects.get(id) ?: return@withTransaction
                tasks.trashAllIn(id, now)
                projects.update(project.copy(trashedAt = now))
            }
        }
    }

    // Only the to-dos trashed together with the project, not ones deleted from it earlier.
    fun restoreProject(id: Long) {
        write {
            db.withTransaction {
                val project = projects.get(id) ?: return@withTransaction
                project.trashedAt?.let { tasks.restoreAllIn(id, it) }
                projects.update(project.copy(trashedAt = null))
            }
        }
    }

    suspend fun addArea(): Long = areas.insert(Area(sortOrder = (areas.maxSortOrder() ?: 0.0) + 1))

    fun editArea(id: Long, change: (Area) -> Area) {
        write {
            val area = areas.get(id) ?: return@write
            areas.update(change(area))
        }
    }

    // Areas aren't trashed, so their projects and to-dos go to the Trash on their own.
    fun deleteArea(id: Long) {
        write {
            val now = Instant.now()
            db.withTransaction {
                tasks.trashAllInArea(id, now)
                for (project in projects.inArea(id)) {
                    tasks.trashAllIn(project.id, now)
                    projects.update(project.copy(areaId = null, trashedAt = now))
                }
                areas.delete(id)
            }
        }
    }

    private fun editAll(ids: List<Long>, change: (Task) -> Task) {
        write { tasks.updateAll(tasks.getAll(ids).map(change)) }
    }

    private fun edit(id: Long, change: (Task) -> Task) {
        write {
            val task = tasks.get(id) ?: return@write
            tasks.update(change(task))
        }
    }
}
