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
        val xml = """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>Tom &amp; Jerry &lt;3</w:t></w:r></w:p></w:body></w:document>"""
        assertEquals("Tom & Jerry <3", extract(xml))
    }

    @Test
    fun resolvesNumericCharacterReferences() {
        val xml = """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>&#x645;&#1585;&#1581;&#1576;&#1575; &#65;&#66;</w:t></w:r></w:p></w:body></w:document>"""
        assertEquals("مرحبا AB", extract(xml))
    }

    @Test
    fun readsCdataSections() {
        val xml = """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t><![CDATA[Raw <text> & stuff]]></w:t></w:r></w:p></w:body></w:document>"""
        assertEquals("Raw <text> & stuff", extract(xml))
    }

    @Test
    fun acceptsCustomNamespacePrefix() {
        val xml = """
            <word:document xmlns:word="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <word:body>
                <word:p><word:r><word:t>Benutzerdefiniert</word:t></word:r></word:p>
              </word:body>
            </word:document>
        """.trimIndent()

        assertEquals("Benutzerdefiniert", extract(xml))
    }

    @Test
    fun readsTextFromNamespacedRunsWithoutPrefixMatch() {
        val xml = """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t xml:space="preserve">  spaced  </w:t></w:r></w:p></w:body></w:document>"""
        assertEquals("spaced", extract(xml))
    }

    @Test
    fun throwsIOExceptionOnMalformedXml() {
        val malformed = """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:t>unclosed"""
        assertThrows(IOException::class.java) { extract(malformed) }
    }

    @Test
    fun rejectsDoctypeAndExternalEntities() {
        val xxe = """
            <?xml version="1.0" encoding="UTF-8"?>
            <!DOCTYPE foo [ <!ENTITY xxe SYSTEM "file:///etc/passwd"> ]>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>&xxe;</w:t></w:r></w:p></w:body></w:document>
        """.trimIndent()

        assertThrows(IOException::class.java) { extract(xxe) }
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
