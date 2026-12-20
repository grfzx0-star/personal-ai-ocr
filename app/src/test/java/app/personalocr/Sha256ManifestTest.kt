package app.personalocr

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class Sha256ManifestTest {
    private val h = "e3206d3dc87fd50c24a0fb9f01838615911d25168f4e64415244b67d2bb3e729"

    @Test fun parsesSha256sumFormat() {
        val m = Sha256Manifest.parse(listOf("# comment", "", "$h  ara.traineddata", "$h *deu.traineddata"))
        assertEquals(setOf("ara.traineddata", "deu.traineddata"), m.keys)
        assertEquals(h, m["ara.traineddata"])
    }

    @Test fun rejectsMalformedLine() {
        try {
            Sha256Manifest.parse(listOf("nothex  file"))
            fail("expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
    }

    @Test fun sha256OfKnownString() {
        // SHA-256("abc")
        val digest = Sha256Manifest.sha256("abc".byteInputStream())
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", digest)
    }
}
