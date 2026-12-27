package app.personalocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Covers F-001: DOCX text must come out of word/document.xml with the local tag names. */
class DocxTextExtractorTest {

    private fun docx(documentXml: String): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(documentXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        return bytes.toByteArray()
    }

    private fun extract(documentXml: String): String =
        DocxTextExtractor.extract(ByteArrayInputStream(docx(documentXml)))

    @Test
    fun extractsArabicGermanAndEnglishRuns() {
        val xml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>مرحبا بالعالم</w:t></w:r></w:p>
                <w:p><w:r><w:t>Grüße aus Berlin</w:t></w:r></w:p>
                <w:p><w:r><w:t>Hello world</w:t></w:r></w:p>
              </w:body>
            </w:document>
        """.trimIndent()

        assertEquals("مرحبا بالعالم\nGrüße aus Berlin\nHello world", extract(xml))
    }

    @Test
    fun handlesTabBreakAndParagraphBoundaries() {
        val xml = """
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>
            <w:p><w:r><w:t>Links</w:t><w:tab/><w:t>Rechts</w:t></w:r></w:p>
            <w:p><w:r><w:t>Zeile 1</w:t><w:br/><w:t>Zeile 2</w:t></w:r></w:p>
            </w:body></w:document>
        """.trimIndent()

        assertEquals("Links\tRechts\nZeile 1\nZeile 2", extract(xml))
    }

    @Test
    fun unescapesXmlEntities() {
        val xml = """<w:document><w:body><w:p><w:r><w:t>Tom &amp; Jerry &lt;3</w:t></w:r></w:p></w:body></w:document>"""
        assertEquals("Tom & Jerry <3", extract(xml))
    }

    @Test
    fun readsTextFromNamespacedRunsWithoutPrefixMatch() {
        // Regression for F-001: prefix must not be part of the matched element name.
        val xml = """<w:document><w:body><w:p><w:r><w:t xml:space="preserve">  spaced  </w:t></w:r></w:p></w:body></w:document>"""
        assertEquals("spaced", extract(xml))
    }

    @Test
    fun failsWhenDocumentXmlIsMissing() {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("word/styles.xml"))
            zip.write("<x/>".toByteArray())
            zip.closeEntry()
        }
        assertThrows(IOException::class.java) {
            DocxTextExtractor.extract(ByteArrayInputStream(bytes.toByteArray()))
        }
    }
}
