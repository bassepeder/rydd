package app.rydd.data

import java.time.LocalDate

sealed interface SectionHeader {
    data object Evening : SectionHeader
    data class Day(val date: LocalDate) : SectionHeader
}

data class ListSection(val key: String, val header: SectionHeader?, val tasks: List<Task>)

object Lists {
    fun inbox(tasks: List<Task>) = tasks.filter { it.isOpen && it.start == Start.INBOX }

    fun isToday(task: Task, today: LocalDate) =
        task.start != Start.SOMEDAY && task.startDate?.let { it <= today } == true

    fun today(tasks: List<Task>, today: LocalDate): List<ListSection> {
        val open = tasks.filter { it.isOpen && isToday(it, today) }
        return listOf(
            ListSection("today", null, open.filterNot { it.evening }),
            ListSection("evening", SectionHeader.Evening, open.filter { it.evening }),
        ).filter { it.tasks.isNotEmpty() || it.header == null }
    }

    fun upcoming(tasks: List<Task>, today: LocalDate): List<ListSection> =
        tasks.filter { it.isOpen && it.start != Start.SOMEDAY && it.startDate?.isAfter(today) == true }
            .groupBy { it.startDate!! }
            .toSortedMap()
            .map { (date, items) -> ListSection(date.toString(), SectionHeader.Day(date), items) }

    fun anytime(tasks: List<Task>, today: LocalDate) =
        tasks.filter { it.isOpen && it.start == Start.ANYTIME && (it.startDate == null || it.startDate <= today) }

    fun someday(tasks: List<Task>) = tasks.filter { it.isOpen && it.start == Start.SOMEDAY }

    fun logbook(tasks: List<Task>) =
        tasks.filter { !it.isOpen }.sortedByDescending { it.completedAt }
}
