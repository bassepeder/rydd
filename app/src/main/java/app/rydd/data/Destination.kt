package app.rydd.data

sealed interface Destination {
    data object Nowhere : Destination
    data object Inbox : Destination
    data class Area(val id: Long) : Destination
    data class Project(val id: Long) : Destination

    companion object {
        fun of(task: Task): Destination = when {
            task.projectId != null -> Project(task.projectId)
            task.areaId != null -> Area(task.areaId)
            task.start == Start.INBOX -> Inbox
            else -> Nowhere
        }
    }
}

// Out of the Inbox means Anytime, back into it clears When.
fun Task.movedTo(destination: Destination): Task = when (destination) {
    Destination.Inbox -> copy(projectId = null, areaId = null, start = Start.INBOX, startDate = null, evening = false)
    Destination.Nowhere -> copy(projectId = null, areaId = null, start = if (start == Start.INBOX) Start.ANYTIME else start)
    is Destination.Area -> copy(projectId = null, areaId = destination.id, start = if (start == Start.INBOX) Start.ANYTIME else start)
    is Destination.Project -> copy(projectId = destination.id, areaId = null, start = if (start == Start.INBOX) Start.ANYTIME else start)
}
