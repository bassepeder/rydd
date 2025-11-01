package app.rydd.data

import java.time.LocalDate

data class SearchResults(
    val projects: List<Project>,
    val areas: List<Area>,
    val tags: List<Tag>,
    val tasks: List<Task>,
)

object Search {
    // Every word has to match somewhere, in any order.
    private fun matches(text: String, words: List<String>) = words.all { text.contains(it, ignoreCase = true) }

    fun run(s: Snapshot, query: String, deep: Boolean, logged: List<Task>): SearchResults {
        val words = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return SearchResults(emptyList(), emptyList(), emptyList(), emptyList())
        val pool = if (deep) s.tasks.filter { it.isOpen } + logged else s.tasks.filter { it.isOpen }
        val tasks = pool.filter { task ->
            matches(task.title, words) || (
                deep && (
                    matches(task.notes, words) ||
                        s.checklists[task.id].orEmpty().any { matches(it.title, words) }
                    )
                )
        }
        return SearchResults(
            projects = s.projects.filter { matches(it.title, words) },
            areas = s.areas.filter { matches(it.title, words) },
            tags = s.tags.filter { matches(it.title, words) },
            tasks = tasks.distinctBy { it.id }.take(80),
        )
    }

    fun tagged(s: Snapshot, tagId: Long): List<Task> =
        s.tasks.filter { it.isOpen && tagId in s.taskTags[it.id].orEmpty() }
}

fun Task.home(today: LocalDate): Home = when {
    projectId != null -> Home.Project(projectId)
    areaId != null -> Home.Area(areaId)
    start == Start.INBOX -> Home.Inbox
    !isOpen -> Home.Logbook
    Lists.isToday(this, today) -> Home.Today
    start == Start.SOMEDAY -> Home.Someday
    startDate != null && startDate > today -> Home.Upcoming
    else -> Home.Anytime
}

sealed interface Home {
    data object Inbox : Home
    data object Today : Home
    data object Upcoming : Home
    data object Anytime : Home
    data object Someday : Home
    data object Logbook : Home
    data class Project(val id: Long) : Home
    data class Area(val id: Long) : Home
}
