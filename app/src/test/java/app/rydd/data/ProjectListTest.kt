package app.rydd.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ProjectListTest {
    private val today = LocalDate.of(2026, 12, 17)
    private val project = Project(id = 1, title = "Welcome")
    private val done = Task(id = 1, projectId = 1, start = Start.ANYTIME, status = TaskStatus.COMPLETED, completedAt = Instant.now())
    private val open = Task(id = 2, projectId = 1, start = Start.ANYTIME)
    private val older = Task(id = 3, projectId = 1, start = Start.ANYTIME, status = TaskStatus.COMPLETED, completedAt = Instant.now())

    private fun keys(sections: List<ListSection>) = sections.flatMap { section -> section.entries.map { it.key } }

    @Test
    fun `a to-do still kept after ticking isn't in the completed section too`() {
        val s = Snapshot(listOf(done, open, older), listOf(project), emptyList(), emptyMap(), kept = setOf(done.id))
        val sections = Lists.project(s, 1, today, logged = listOf(done, older), showLogged = true)
        assertEquals(listOf("t1", "t2", "t3"), keys(sections))
        assertEquals(SectionHeader.Logged(1, true), sections.last().header)
    }

    @Test
    fun `a to-do just reopened isn't in the completed section while that list catches up`() {
        val reopened = done.copy(status = TaskStatus.OPEN, completedAt = null)
        val s = Snapshot(listOf(reopened, open, older), listOf(project), emptyList(), emptyMap())
        val sections = Lists.project(s, 1, today, logged = listOf(done, older), showLogged = true)
        assertEquals(listOf("t1", "t2", "t3"), keys(sections))
    }

    @Test
    fun `completed to-dos still show once they've left`() {
        val s = Snapshot(listOf(done, open, older), listOf(project), emptyList(), emptyMap())
        val sections = Lists.project(s, 1, today, logged = listOf(done, older), showLogged = true)
        assertEquals(listOf("t2", "t1", "t3"), keys(sections))
    }
}
