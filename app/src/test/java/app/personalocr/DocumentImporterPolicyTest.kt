package app.personalocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** Covers F-003: rendered PDF pages must never exceed the configured height/width bounds. */
class DocumentImporterPolicyTest {

    @Test
    fun keepsTargetWidthForANormalPortraitPage() {
        val (w, h) = DocumentImporter.pdfPageSize(1000, 1414)
        assertEquals(1800, w)
        assertTrue("height $h must stay under the cap", h <= DocumentImporter.MAX_PDF_PAGE_HEIGHT)
        assertEquals(2545, h)
    }

    @Test
    fun clampsAnExtremelyTallPageToTheMaximumHeight() {
        val (w, h) = DocumentImporter.pdfPageSize(200, 100000)
        assertEquals(DocumentImporter.MAX_PDF_PAGE_HEIGHT, h)
        assertTrue("width must stay within the target width: $w", w in 1..DocumentImporter.PDF_TARGET_WIDTH)
    }

    @Test
    fun clampsAnExtremelyWidePage() {
        val (w, h) = DocumentImporter.pdfPageSize(100000, 200)
        assertTrue(w <= DocumentImporter.PDF_TARGET_WIDTH)
        assertTrue(h <= DocumentImporter.MAX_PDF_PAGE_HEIGHT)
        assertTrue(h >= 1)
    }

    @Test
    fun neverReturnsZeroDimensions() {
        val (w, h) = DocumentImporter.pdfPageSize(10000, 10000, targetWidth = 1, maxHeight = 1, maxWidth = 1)
        assertTrue(w >= 1)
        assertTrue(h >= 1)
    }

    @Test
    fun rejectsInvalidPageSizes() {
        assertThrows(IllegalArgumentException::class.java) { DocumentImporter.pdfPageSize(0, 100) }
        assertThrows(IllegalArgumentException::class.java) { DocumentImporter.pdfPageSize(100, 0) }
    }
}
