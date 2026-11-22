package app.rydd.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MergeTest {
    private fun task(uid: String, title: String, at: Long) =
        SyncTask(uid = uid, updatedAt = at, title = title, start = "INBOX", status = "OPEN", sortOrder = 0.0, todayOrder = 0.0, createdAt = 0)

    private fun tag(uid: String, title: String, at: Long = 1) = SyncTag(uid, at, title, 0.0)

    @Test
    fun `a newer edit from another phone wins`() {
        val local = SyncContent(tasks = listOf(task("a", "Buy milk", 10)))
        val other = SyncContent(tasks = listOf(task("a", "Buy oat milk", 20)))
        assertEquals(listOf(task("a", "Buy oat milk", 20)), merge(local, listOf(other)).upsert.tasks)
    }

    @Test
    fun `an older edit from another phone changes nothing`() {
        val local = SyncContent(tasks = listOf(task("a", "Buy oat milk", 20)))
        val other = SyncContent(tasks = listOf(task("a", "Buy milk", 10)))
        assertTrue(merge(local, listOf(other)).isEmpty)
    }

    @Test
    fun `new rows come over`() {
        val other = SyncContent(tasks = listOf(task("b", "Call the dentist", 5)))
        assertEquals(listOf(task("b", "Call the dentist", 5)), merge(SyncContent(), listOf(other)).upsert.tasks)
    }

    @Test
    fun `a deletion wins over older edits`() {
        val local = SyncContent(tasks = listOf(task("a", "Buy milk", 10)))
        val other = SyncContent(deleted = listOf(SyncDeleted("task", "a", 15)))
        assertEquals(listOf(SyncDeleted("task", "a", 15)), merge(local, listOf(other)).delete)
    }

    @Test
    fun `an edit after a deletion brings the row back`() {
        val local = SyncContent(deleted = listOf(SyncDeleted("task", "a", 15)))
        val other = SyncContent(tasks = listOf(task("a", "Buy milk", 20)))
        assertEquals(listOf(task("a", "Buy milk", 20)), merge(local, listOf(other)).upsert.tasks)
    }

    @Test
    fun `a deleted row from a stale phone stays deleted`() {
        val stale = SyncContent(tasks = listOf(task("a", "Buy milk", 10)))
        val other = SyncContent(deleted = listOf(SyncDeleted("task", "a", 15)))
        val merged = merge(SyncContent(deleted = listOf(SyncDeleted("task", "a", 15))), listOf(stale, other))
        assertTrue(merged.isEmpty)
    }

    @Test
    fun `the order of the other phones doesn't matter`() {
        val one = SyncContent(tasks = listOf(task("a", "One", 10), task("b", "Two", 30)))
        val two = SyncContent(tasks = listOf(task("a", "Three", 20), task("b", "Four", 25)))
        val forward = merge(SyncContent(), listOf(one, two)).upsert.tasks.toSet()
        val backward = merge(SyncContent(), listOf(two, one)).upsert.tasks.toSet()
        assertEquals(forward, backward)
        assertEquals(setOf(task("a", "Three", 20), task("b", "Two", 30)), forward)
    }

    @Test
    fun `a tie is broken the same way on both phones`() {
        val mine = SyncContent(tasks = listOf(task("a", "Mine", 10)))
        val theirs = SyncContent(tasks = listOf(task("a", "Theirs", 10)))
        val here = merge(mine, listOf(theirs)).upsert.tasks.firstOrNull() ?: mine.tasks.first()
        val there = merge(theirs, listOf(mine)).upsert.tasks.firstOrNull() ?: theirs.tasks.first()
        assertEquals(here, there)
    }

    @Test
    fun `two tags with the same name become one`() {
        val local = SyncContent(tags = listOf(tag("b2", "Errand")), links = listOf(SyncLink("t1", "b2", 1)))
        val other = SyncContent(tags = listOf(tag("a1", "errand")), links = listOf(SyncLink("t2", "a1", 1)))
        val here = merge(local, listOf(other))
        assertEquals(mapOf("b2" to "a1"), here.renameTags)
        assertEquals(listOf(tag("a1", "errand")), here.upsert.tags)
        assertEquals(listOf(SyncLink("t2", "a1", 1)), here.upsert.links)

        val there = merge(other, listOf(local))
        assertTrue(there.renameTags.isEmpty())
        assertTrue(there.upsert.tags.isEmpty())
        assertEquals(listOf(SyncLink("t1", "a1", 1)), there.upsert.links)
    }

    @Test
    fun `a removed tag comes off on the other phone`() {
        val local = SyncContent(tags = listOf(tag("x", "Phone")), links = listOf(SyncLink("t1", "x", 5)))
        val other = SyncContent(tags = listOf(tag("x", "Phone")), deleted = listOf(SyncDeleted("link", "t1/x", 9)))
        assertEquals(listOf(SyncDeleted("link", "t1/x", 9)), merge(local, listOf(other)).delete)
    }

    @Test
    fun `merging what was just merged changes nothing`() {
        val local = SyncContent(tasks = listOf(task("a", "Buy milk", 10)))
        val other = SyncContent(tasks = listOf(task("a", "Buy oat milk", 20), task("b", "Call", 5)))
        val first = merge(local, listOf(other))
        val after = SyncContent(tasks = listOf(task("a", "Buy oat milk", 20), task("b", "Call", 5)))
        assertTrue(merge(after, listOf(other)).isEmpty)
        assertEquals(2, first.upsert.tasks.size)
    }
}
