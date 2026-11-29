package app.rydd.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class WebDavNamesTest {
    @Test
    fun nextcloud() {
        val xml = """
            <?xml version="1.0"?>
            <d:multistatus xmlns:d="DAV:" xmlns:s="http://sabredav.org/ns">
              <d:response><d:href>/remote.php/dav/files/kari/Rydd/</d:href></d:response>
              <d:response><d:href>/remote.php/dav/files/kari/Rydd/rydd-abc.json</d:href></d:response>
              <d:response><d:href>/remote.php/dav/files/kari/Rydd/rydd-d%20e.json</d:href></d:response>
            </d:multistatus>
        """
        assertEquals(listOf("Rydd", "rydd-abc.json", "rydd-d e.json"), webDavNames(xml))
    }

    @Test
    fun `other prefixes and full urls`() {
        val xml = """<D:multistatus xmlns:D="DAV:"><D:response><D:href>https://nas.local/dav/Rydd/rydd-1.json</D:href></D:response>
            <response xmlns="DAV:"><href>/Rydd/rydd-2.json</href></response></D:multistatus>"""
        assertEquals(listOf("rydd-1.json", "rydd-2.json"), webDavNames(xml))
    }
}
