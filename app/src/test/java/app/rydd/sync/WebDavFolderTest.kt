package app.rydd.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class WebDavFolderTest {
    @Test
    fun `https when it's left out`() {
        assertEquals("https://cloud.example.com/remote.php/dav/files/kari/Rydd/", webDavFolder("cloud.example.com/remote.php/dav/files/kari/Rydd").toString())
    }

    @Test
    fun `keeps what's there`() {
        assertEquals("http://10.0.2.2:8090/Rydd/", webDavFolder(" http://10.0.2.2:8090/Rydd/ ").toString())
    }
}
