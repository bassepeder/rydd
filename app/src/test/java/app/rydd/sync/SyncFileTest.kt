package app.rydd.sync

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncFileTest {
    private val file = SyncFile(device = "laptop", writtenAt = 1, content = SyncContent())
    private val text = SyncJson.encodeToString(SyncFile.serializer(), file)

    @Test
    fun `reads what another device wrote`() {
        assertEquals(file, parseSyncFile(text))
    }

    @Test
    fun `a damaged file gives nothing`() {
        assertNull(parseSyncFile(text.take(text.length / 2)))
        assertNull(parseSyncFile(""))
    }

    @Test
    fun `neither does a newer format`() {
        assertNull(parseSyncFile(text.replace("\"format\":1", "\"format\":2")))
    }
}
