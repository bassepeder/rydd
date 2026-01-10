package app.rydd.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

fun Area.record() = AreaRecord(id, title, sortOrder, collapsed)
fun AreaRecord.entity() = Area(id, title, sortOrder, collapsed)

fun Project.record() = ProjectRecord(
    id, title, notes, areaId, start.name, startDate?.toString(), deadline?.toString(), status.name,
    completedAt?.toEpochMilli(), trashedAt?.toEpochMilli(), sortOrder, createdAt.toEpochMilli(),
)

fun ProjectRecord.entity() = Project(
    id = id,
    title = title,
    notes = notes,
    areaId = areaId,
    start = Start.valueOf(start),
    startDate = startDate?.let(LocalDate::parse),
    deadline = deadline?.let(LocalDate::parse),
    status = TaskStatus.valueOf(status),
    completedAt = completedAt?.let(Instant::ofEpochMilli),
    trashedAt = trashedAt?.let(Instant::ofEpochMilli),
    sortOrder = sortOrder,
    createdAt = Instant.ofEpochMilli(createdAt),
)

fun Heading.record() = HeadingRecord(id, projectId, title, sortOrder)
fun HeadingRecord.entity() = Heading(id, projectId, title, sortOrder)

fun Task.record() = TaskRecord(
    id = id,
    title = title,
    notes = notes,
    start = start.name,
    startDate = startDate?.toString(),
    evening = evening,
    reminder = reminder?.toString(),
    repeat = repeat,
    repeatedFrom = repeatedFrom,
    deadline = deadline?.toString(),
    projectId = projectId,
    headingId = headingId,
    areaId = areaId,
    status = status.name,
    completedAt = completedAt?.toEpochMilli(),
    trashedAt = trashedAt?.toEpochMilli(),
    sortOrder = sortOrder,
    todayOrder = todayOrder,
    createdAt = createdAt.toEpochMilli(),
)

fun TaskRecord.entity() = Task(
    id = id,
    title = title,
    notes = notes,
    start = Start.valueOf(start),
    startDate = startDate?.let(LocalDate::parse),
    evening = evening,
    reminder = reminder?.let(LocalTime::parse),
    repeat = repeat,
    repeatedFrom = repeatedFrom,
    deadline = deadline?.let(LocalDate::parse),
    projectId = projectId,
    headingId = headingId,
    areaId = areaId,
    status = TaskStatus.valueOf(status),
    completedAt = completedAt?.let(Instant::ofEpochMilli),
    trashedAt = trashedAt?.let(Instant::ofEpochMilli),
    sortOrder = sortOrder,
    todayOrder = todayOrder,
    createdAt = Instant.ofEpochMilli(createdAt),
)

fun ChecklistItem.record() = ChecklistRecord(id, taskId, title, done, sortOrder)
fun ChecklistRecord.entity() = ChecklistItem(id, taskId, title, done, sortOrder)

fun Tag.record() = TagRecord(id, title, sortOrder)
fun TagRecord.entity() = Tag(id, title, sortOrder)

fun TaskTag.record() = TaskTagRecord(taskId, tagId)
fun TaskTagRecord.entity() = TaskTag(taskId, tagId)
