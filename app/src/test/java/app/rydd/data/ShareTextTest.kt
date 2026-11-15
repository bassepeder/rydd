package app.rydd.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ShareTextTest {
    private val task = Task(title = "Order moving boxes", notes = "Ask at the shop first.", sortOrder = 0.0, todayOrder = 0.0)

    private fun item(title: String, done: Boolean = false) = ChecklistItem(taskId = 1, title = title, done = done, sortOrder = 0.0)

    @Test
    fun `title notes and checklist are separated by blank lines`() {
        assertEquals(
            "Order moving boxes\n\nAsk at the shop first.\n\n☑ Small boxes\n☐ Packing tape",
            shareText(task, listOf(item("Small boxes", done = true), item("Packing tape"))),
        )
    }

    @Test
    fun `empty parts are left out`() {
        assertEquals("Order moving boxes", shareText(task.copy(notes = "  "), listOf(item(""))))
    }

    @Test
    fun `a shared checklist pastes back without its boxes`() {
        assertEquals(listOf("Small boxes", "Packing tape"), checklistLines("☑ Small boxes\n☐ Packing tape"))
    }
}
