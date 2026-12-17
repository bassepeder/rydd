package app.rydd.data

import java.time.LocalDate
import java.time.ZoneId

sealed interface SectionHeader {
    data object Evening : SectionHeader
    data class Day(val date: LocalDate) : SectionHeader
    data class ProjectGroup(val project: Project, val progress: Float) : SectionHeader
    data class AreaGroup(val area: Area) : SectionHeader
    data class HeadingGroup(val heading: Heading) : SectionHeader
    data class Later(val count: Int, val expanded: Boolean) : SectionHeader
    data class Logged(val count: Int, val expanded: Boolean) : SectionHeader
    data class RestOfMonth(val month: LocalDate) : SectionHeader
    data class Month(val month: LocalDate) : SectionHeader
    data class Year(val year: Int) : SectionHeader
    data class LoggedDay(val date: LocalDate) : SectionHeader
    data class LoggedMonth(val month: LocalDate) : SectionHeader
}

sealed interface Entry {
    val key: String

    data class TaskEntry(val task: Task, val subtitle: String? = null) : Entry {
        override val key get() = "t${task.id}"
    }

    data class ProjectEntry(val project: Project, val progress: Float) : Entry {
        override val key get() = "p${project.id}"
    }

    // Next rounds of repeating to-dos, shown ahead in Upcoming.
    data class RepeatEntry(val task: Task, val date: LocalDate) : Entry {
        override val key get() = "r${task.id}-$date"
    }
}

data class ListSection(
    val key: String,
    val header: SectionHeader?,
    val entries: List<Entry>,
    val showDates: Boolean = false,
) {
    val tasks get() = entries.filterIsInstance<Entry.TaskEntry>().map { it.task }
}

object Lists {
    fun isToday(task: Task, today: LocalDate) =
        (task.start != Start.SOMEDAY && task.startDate?.let { it <= today } == true) ||
            task.deadline?.let { it <= today } == true

    // Falls back to the deadline when there's no start date.
    private fun upcomingDay(task: Task, today: LocalDate): LocalDate? {
        if (isToday(task, today)) return null
        val start = task.startDate?.takeIf { task.start != Start.SOMEDAY && it > today }
        return start ?: task.deadline?.takeIf { it > today && task.startDate == null }
    }

    private fun Snapshot.open() = tasks.filter { it.isOpen || it.id in kept }

    private fun Snapshot.withParent(tasks: List<Task>) = tasks.map { Entry.TaskEntry(it, parentTitle(it)) }

    private fun Snapshot.projectIsActive(task: Task, today: LocalDate) =
        task.projectId == null || projectsById[task.projectId]?.isActive(today) == true

    fun inbox(s: Snapshot): List<ListSection> =
        single(s.open().filter { it.start == Start.INBOX && it.projectId == null && it.areaId == null })

    fun today(s: Snapshot, today: LocalDate): List<ListSection> {
        val open = s.open().filter { isToday(it, today) }.sortedBy { it.todayOrder }
        return listOf(
            ListSection("today", null, s.withParent(open.filterNot { it.evening })),
            ListSection("evening", SectionHeader.Evening, s.withParent(open.filter { it.evening })),
        ).filter { it.entries.isNotEmpty() || it.header == null }
    }

    fun upcoming(s: Snapshot, today: LocalDate): List<ListSection> {
        val horizon = today.withDayOfMonth(1).plusMonths(12)
        val byDay: Map<LocalDate, List<Entry>> = (
            s.open().mapNotNull { task -> upcomingDay(task, today)?.let { it to (Entry.TaskEntry(task, s.parentTitle(task)) as Entry) } } +
                ahead(s, today, horizon)
            ).groupBy({ it.first }, { it.second })
            .toSortedMap()
        val sections = mutableListOf<ListSection>()
        for (offset in 1L..7L) {
            val day = today.plusDays(offset)
            sections += ListSection(day.toString(), SectionHeader.Day(day), byDay[day].orEmpty())
        }
        val weekEnd = today.plusDays(7)
        byDay.filterKeys { it > weekEnd }.entries
            .groupBy { (day, _) ->
                when {
                    day >= horizon -> SectionHeader.Year(day.year)
                    day.year == weekEnd.year && day.month == weekEnd.month -> SectionHeader.RestOfMonth(day.withDayOfMonth(1))
                    else -> SectionHeader.Month(day.withDayOfMonth(1))
                }
            }
            .forEach { (header, days) ->
                sections += ListSection(header.toString(), header, days.flatMap { it.value }, showDates = true)
            }
        return sections
    }

    private fun ahead(s: Snapshot, today: LocalDate, until: LocalDate): List<Pair<LocalDate, Entry>> =
        s.tasks.filter { it.isOpen && it.startDate != null && it.repeatRule?.afterCompletion == false }
            .flatMap { task ->
                val rule = task.repeatRule!!
                val from = maxOf(task.startDate!!, today)
                generateSequence(rule.nextAfter(from, task.startDate)) { rule.nextAfter(it, task.startDate) }
                    .takeWhile { it < until }
                    .take(6)
                    .map { it to Entry.RepeatEntry(task, it) }
                    .toList()
            }

    fun anytime(s: Snapshot, today: LocalDate): List<ListSection> {
        val tasks = s.open().filter {
            it.start == Start.ANYTIME && (it.startDate == null || it.startDate <= today) && s.projectIsActive(it, today)
        }
        return grouped(s, tasks, s.projects.filter { it.isActive(today) })
    }

    fun someday(s: Snapshot): List<ListSection> {
        val tasks = s.open().filter { it.start == Start.SOMEDAY && it.projectId == null }
        val projects = s.projects.filter { it.isOpen && it.start == Start.SOMEDAY }
        val sections = grouped(s, tasks, emptyList())
        if (projects.isEmpty()) return sections
        return sections + ListSection("someday-projects", null, projects.map { projectEntry(s, it) })
    }

    fun logbook(s: Snapshot, logged: List<Task>, today: LocalDate, zone: ZoneId): List<ListSection> =
        logged.groupBy { task ->
            val day = task.completedAt?.atZone(zone)?.toLocalDate() ?: today
            when {
                day >= today.minusDays(1) -> day
                else -> day.withDayOfMonth(1)
            }
        }.map { (day, tasks) ->
            val header = if (day >= today.minusDays(1)) SectionHeader.LoggedDay(day) else SectionHeader.LoggedMonth(day)
            ListSection("log-$day", header, s.withParent(tasks))
        }

    fun trash(s: Snapshot, tasks: List<Task>, projects: List<Project>): List<ListSection> = listOf(
        ListSection("tasks", null, tasks.map { Entry.TaskEntry(it, s.parentTitle(it)) }),
        ListSection("projects", null, projects.map { Entry.ProjectEntry(it, 0f) }),
    )

    fun deadlines(s: Snapshot): List<ListSection> =
        listOf(ListSection("all", null, s.withParent(s.open().filter { it.deadline != null }.sortedBy { it.deadline })))

    fun repeating(s: Snapshot): List<ListSection> =
        listOf(ListSection("all", null, s.withParent(s.open().filter { it.repeat != null }.sortedBy { it.startDate }), showDates = true))

    fun tag(s: Snapshot, tagId: Long): List<ListSection> =
        grouped(s, Search.tagged(s, tagId), s.projects.filter { it.isOpen })

    private fun isLater(task: Task, today: LocalDate) =
        task.isOpen && (task.start == Start.SOMEDAY || task.startDate?.let { it > today } == true)

    private fun laterAndLogged(
        s: Snapshot,
        later: List<Task>,
        logged: List<Task>,
        showLater: Boolean,
        showLogged: Boolean,
    ): List<ListSection> = listOfNotNull(
        later.takeIf { it.isNotEmpty() }?.let {
            ListSection("later", SectionHeader.Later(it.size, showLater), if (showLater) it.map { t -> Entry.TaskEntry(t) } else emptyList(), showDates = true)
        },
        logged.takeIf { it.isNotEmpty() }?.let {
            ListSection("logged", SectionHeader.Logged(it.size, showLogged), if (showLogged) s.withParent(it).map { e -> e.copy(subtitle = null) } else emptyList())
        },
    )

    fun project(
        s: Snapshot,
        id: Long,
        today: LocalDate,
        logged: List<Task> = emptyList(),
        showLater: Boolean = false,
        showLogged: Boolean = false,
    ): List<ListSection> {
        val all = s.open().filter { it.projectId == id }
        val tasks = all.filterNot { isLater(it, today) }
        // a to-do ticked a moment ago is still up there, the list can't show it twice
        val shown = all.mapTo(HashSet()) { it.id }
        val headings = s.headingsByProject[id].orEmpty()
        val known = headings.map { it.id }.toSet()
        return listOf(ListSection("loose", null, tasks.filter { it.headingId !in known }.map { Entry.TaskEntry(it) })) +
            headings.map { heading ->
                ListSection(
                    "hd${heading.id}",
                    SectionHeader.HeadingGroup(heading),
                    tasks.filter { it.headingId == heading.id }.map { Entry.TaskEntry(it) },
                )
            } +
            laterAndLogged(s, all.filter { isLater(it, today) }, logged.filterNot { it.id in shown }, showLater, showLogged)
    }

    fun area(s: Snapshot, id: Long, today: LocalDate, showLater: Boolean = false): List<ListSection> {
        val all = s.open().filter { it.areaId == id && it.projectId == null }
        val projects = s.projects.filter { it.areaId == id && it.isOpen }
        return listOf(
            ListSection("tasks", null, all.filterNot { isLater(it, today) }.map { Entry.TaskEntry(it) }),
            ListSection("projects", null, projects.map { projectEntry(s, it) }),
        ) + laterAndLogged(s, all.filter { isLater(it, today) }, emptyList(), showLater, false)
    }

    // Same order as the home screen.
    private fun grouped(s: Snapshot, tasks: List<Task>, projects: List<Project>): List<ListSection> {
        val byProject = tasks.filter { it.projectId != null }.groupBy { it.projectId }
        val byArea = tasks.filter { it.projectId == null && it.areaId != null }.groupBy { it.areaId }
        val loose = tasks.filter { it.projectId == null && it.areaId == null }
        val sections = mutableListOf(ListSection("loose", null, loose.map { Entry.TaskEntry(it) }))

        fun projectSection(project: Project) = byProject[project.id]?.let {
            ListSection(
                "p${project.id}",
                SectionHeader.ProjectGroup(project, s.progress[project.id]?.fraction ?: 0f),
                it.map { t -> Entry.TaskEntry(t) },
            )
        }

        projects.filter { it.areaId == null }.mapNotNullTo(sections, ::projectSection)
        for (area in s.areas) {
            byArea[area.id]?.let {
                sections += ListSection("a${area.id}", SectionHeader.AreaGroup(area), it.map { t -> Entry.TaskEntry(t) })
            }
            projects.filter { it.areaId == area.id }.mapNotNullTo(sections, ::projectSection)
        }
        return sections
    }

    private fun projectEntry(s: Snapshot, project: Project) =
        Entry.ProjectEntry(project, s.progress[project.id]?.fraction ?: 0f)

    private fun single(tasks: List<Task>) = listOf(ListSection("all", null, tasks.map { Entry.TaskEntry(it) }))
}
