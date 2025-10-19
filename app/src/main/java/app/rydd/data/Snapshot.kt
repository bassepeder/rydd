package app.rydd.data

data class Snapshot(
    val tasks: List<Task>,
    val projects: List<Project>,
    val areas: List<Area>,
    val progress: Map<Long, Progress>,
    val checklists: Map<Long, List<ChecklistItem>> = emptyMap(),
    val tags: List<Tag> = emptyList(),
    val taskTags: Map<Long, Set<Long>> = emptyMap(),
    val headings: List<Heading> = emptyList(),
    // Just ticked off, still shown so the check can be seen and undone.
    val kept: Set<Long> = emptySet(),
) {
    val projectsById = projects.associateBy { it.id }
    val areasById = areas.associateBy { it.id }
    val tagsById = tags.associateBy { it.id }
    val headingsByProject = headings.groupBy { it.projectId }

    fun tagsOf(task: Task): List<Tag> = taskTags[task.id].orEmpty().mapNotNull { tagsById[it] }.sortedBy { it.sortOrder }

    // The list a to-do belongs to, as shown under its title in Today and friends.
    fun parentTitle(task: Task): String? =
        task.projectId?.let { projectsById[it]?.title } ?: task.areaId?.let { areasById[it]?.title }

    companion object {
        val Empty = Snapshot(emptyList(), emptyList(), emptyList(), emptyMap())
    }
}
