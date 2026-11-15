package app.rydd.data

fun shareText(task: Task, checklist: List<ChecklistItem>): String = buildList {
    add(task.title.trim())
    task.notes.trim().takeIf { it.isNotEmpty() }?.let(::add)
    checklist.filter { it.title.isNotBlank() }
        .takeIf { it.isNotEmpty() }
        ?.joinToString("\n") { (if (it.done) "☑ " else "☐ ") + it.title.trim() }
        ?.let(::add)
}.filter { it.isNotEmpty() }.joinToString("\n\n")
