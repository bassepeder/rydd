package app.rydd.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ChecklistLinesTest {
    @Test
    fun `typing keeps the text as it is`() {
        assertEquals(listOf("  milk "), checklistLines("  milk "))
    }

    @Test
    fun `a pasted list becomes one item per line`() {
        assertEquals(listOf("Milk", "Eggs", "Bread"), checklistLines("Milk\nEggs\nBread"))
    }

    @Test
    fun `bullets and numbers are dropped`() {
        assertEquals(
            listOf("Milk", "Eggs", "Bread", "Coffee", "Tea"),
            checklistLines("- Milk\n* Eggs\n• Bread\n1. Coffee\n[ ] Tea"),
        )
    }

    @Test
    fun `blank lines and windows line endings are skipped`() {
        assertEquals(listOf("Milk", "Eggs"), checklistLines("Milk\r\n\r\nEggs\r\n"))
    }

    @Test
    fun `text already in the item stays in front of the first line`() {
        assertEquals(listOf("Buy milk", "Eggs"), checklistLines("Buy milk\nEggs"))
    }
}
