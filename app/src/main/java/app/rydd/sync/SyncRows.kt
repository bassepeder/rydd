package app.rydd.sync

import app.rydd.data.Area
import app.rydd.data.ChecklistItem
import app.rydd.data.Heading
import app.rydd.data.Project
import app.rydd.data.RyddDatabase
import app.rydd.data.Start
import app.rydd.data.Tag
import app.rydd.data.Task
import app.rydd.data.TaskStatus
import app.rydd.data.TaskTag
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.LocalTime

suspend fun RyddDatabase.syncContent(): SyncContent {
    val rows = backup()
    val areas = rows.areas()
    val projects = rows.projects()
    val headings = rows.headings()
    val tasks = rows.tasks()
    val tags = rows.tags()
    val areaUid = areas.associate { it.id to it.uid }
    val projectUid = projects.associate { it.id to it.uid }
    val headingUid = headings.associate { it.id to it.uid }
    val taskUid = tasks.associate { it.id to it.uid }
    val tagUid = tags.associate { it.id to it.uid }
    return SyncContent(
        areas = areas.map { SyncArea(it.uid, it.updatedAt, it.title, it.sortOrder) },
        projects = projects.map {
            SyncProject(
                uid = it.uid,
                updatedAt = it.updatedAt,
                title = it.title,
                notes = it.notes,
                area = it.areaId?.let(areaUid::get),
                start = it.start.name,
                startDate = it.startDate?.toString(),
                deadline = it.deadline?.toString(),
                status = it.status.name,
                completedAt = it.completedAt?.toEpochMilli(),
                trashedAt = it.trashedAt?.toEpochMilli(),
                sortOrder = it.sortOrder,
                createdAt = it.createdAt.toEpochMilli(),
            )
        },
        headings = headings.mapNotNull { h -> projectUid[h.projectId]?.let { SyncHeading(h.uid, h.updatedAt, it, h.title, h.sortOrder) } },
        tasks = tasks.map {
            SyncTask(
                uid = it.uid,
                updatedAt = it.updatedAt,
                title = it.title,
                notes = it.notes,
                start = it.start.name,
                startDate = it.startDate?.toString(),
                evening = it.evening,
                reminder = it.reminder?.toString(),
                repeat = it.repeat,
                repeatedFrom = it.repeatedFrom?.let(taskUid::get),
                deadline = it.deadline?.toString(),
                project = it.projectId?.let(projectUid::get),
                heading = it.headingId?.let(headingUid::get),
                area = it.areaId?.let(areaUid::get),
                status = it.status.name,
                completedAt = it.completedAt?.toEpochMilli(),
                trashedAt = it.trashedAt?.toEpochMilli(),
                sortOrder = it.sortOrder,
                todayOrder = it.todayOrder,
                createdAt = it.createdAt.toEpochMilli(),
            )
        },
        checklist = rows.checklist().mapNotNull { c ->
            taskUid[c.taskId]?.let { SyncChecklistItem(c.uid, c.updatedAt, it, c.title, c.done, c.sortOrder) }
        },
        tags = tags.map { SyncTag(it.uid, it.updatedAt, it.title, it.sortOrder) },
        links = rows.taskTags().mapNotNull { link ->
            val task = taskUid[link.taskId] ?: return@mapNotNull null
            val tag = tagUid[link.tagId] ?: return@mapNotNull null
            SyncLink(task, tag, link.updatedAt)
        },
        deleted = sync().tombstones().map { SyncDeleted(it.kind, it.uid, it.deletedAt) },
    )
}

// parents first, so children can look up their local ids
suspend fun RyddDatabase.apply(merge: Merge) {
    val dao = sync()
    val rows = backup()
    for ((from, to) in merge.renameTags) dao.renameTag(from, to)

    val areas = rows.areas().associateBy { it.uid }
    val areaId = areas.mapValues { it.value.id }.toMutableMap()
    for (r in merge.upsert.areas) {
        val old = areas[r.uid]
        // Collapsed or not is up to each phone.
        val row = Area(old?.id ?: 0, r.title, r.sortOrder, old?.collapsed ?: false, r.uid, r.updatedAt)
        if (old != null) dao.update(row) else areaId[r.uid] = dao.insert(row)
    }

    val projects = rows.projects().associateBy { it.uid }
    val projectId = projects.mapValues { it.value.id }.toMutableMap()
    for (r in merge.upsert.projects) {
        val row = Project(
            id = projects[r.uid]?.id ?: 0,
            title = r.title,
            notes = r.notes,
            areaId = r.area?.let(areaId::get),
            start = Start.valueOf(r.start),
            startDate = r.startDate?.let(::syncDate),
            deadline = r.deadline?.let(::syncDate),
            status = TaskStatus.valueOf(r.status),
            completedAt = r.completedAt?.let(Instant::ofEpochMilli),
            trashedAt = r.trashedAt?.let(Instant::ofEpochMilli),
            sortOrder = r.sortOrder,
            createdAt = Instant.ofEpochMilli(r.createdAt),
            uid = r.uid,
            updatedAt = r.updatedAt,
        )
        if (row.id != 0L) dao.update(row) else projectId[r.uid] = dao.insert(row)
    }

    val headings = rows.headings().associateBy { it.uid }
    val headingId = headings.mapValues { it.value.id }.toMutableMap()
    for (r in merge.upsert.headings) {
        val parent = projectId[r.project] ?: continue
        val row = Heading(headings[r.uid]?.id ?: 0, parent, r.title, r.sortOrder, r.uid, r.updatedAt)
        if (row.id != 0L) dao.update(row) else headingId[r.uid] = dao.insert(row)
    }

    val tags = rows.tags().associateBy { it.uid }
    val tagId = tags.mapValues { it.value.id }.toMutableMap()
    for (r in merge.upsert.tags) {
        val row = Tag(tags[r.uid]?.id ?: 0, r.title, r.sortOrder, r.uid, r.updatedAt)
        if (row.id != 0L) dao.update(row) else tagId[r.uid] = dao.insert(row)
    }

    val tasks = rows.tasks().associateBy { it.uid }
    val taskId = tasks.mapValues { it.value.id }.toMutableMap()
    // oldest first, so a repeat's previous round already has a local id
    for (r in merge.upsert.tasks.sortedBy { it.createdAt }) {
        val row = Task(
            id = tasks[r.uid]?.id ?: 0,
            title = r.title,
            notes = r.notes,
            start = Start.valueOf(r.start),
            startDate = r.startDate?.let(::syncDate),
            evening = r.evening,
            reminder = r.reminder?.let(LocalTime::parse),
            repeat = r.repeat,
            repeatedFrom = r.repeatedFrom?.let(taskId::get),
            deadline = r.deadline?.let(::syncDate),
            projectId = r.project?.let(projectId::get),
            headingId = r.heading?.let(headingId::get),
            areaId = r.area?.let(areaId::get),
            status = TaskStatus.valueOf(r.status),
            completedAt = r.completedAt?.let(Instant::ofEpochMilli),
            trashedAt = r.trashedAt?.let(Instant::ofEpochMilli),
            sortOrder = r.sortOrder,
            todayOrder = r.todayOrder,
            createdAt = Instant.ofEpochMilli(r.createdAt),
            uid = r.uid,
            updatedAt = r.updatedAt,
        )
        if (row.id != 0L) dao.update(row) else taskId[r.uid] = dao.insert(row)
    }

    val checklist = rows.checklist().associateBy { it.uid }
    for (r in merge.upsert.checklist) {
        val parent = taskId[r.task] ?: continue
        val row = ChecklistItem(checklist[r.uid]?.id ?: 0, parent, r.title, r.done, r.sortOrder, r.uid, r.updatedAt)
        if (row.id != 0L) dao.update(row) else dao.insert(row)
    }

    for (r in merge.upsert.links) {
        val task = taskId[r.task] ?: continue
        val tag = tagId[r.tag] ?: continue
        dao.insert(TaskTag(task, tag, r.updatedAt))
    }

    val deleted = merge.delete.groupBy({ it.kind }, { it.uid })
    deleted["link"].orEmpty().forEach { uid ->
        val (task, tag) = uid.split("/", limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        dao.deleteLink(task, tag)
    }
    deleted["checklist"]?.let { dao.deleteChecklist(it) }
    deleted["task"]?.let { dao.deleteTasks(it) }
    deleted["heading"]?.let { dao.deleteHeadings(it) }
    deleted["project"]?.let { dao.deleteProjects(it) }
    deleted["area"]?.let { dao.deleteAreas(it) }
    deleted["tag"]?.let { dao.deleteTags(it) }
}

// no date, so one bad date doesn't stop the whole sync
fun syncDate(text: String): LocalDate? = try {
    LocalDate.parse(text)
} catch (e: DateTimeParseException) {
    null
}
