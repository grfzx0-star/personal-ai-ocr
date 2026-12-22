package app.personalocr

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

/** Minimal DOCX text reader: only word/document.xml, size-limited, no external entity resolution. */
object DocxTextExtractor {
    const val MAX_XML_BYTES = 20 * 1024 * 1024

    fun extract(input: InputStream): String {
        ZipInputStream(input).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    return parse(readLimited(zip, MAX_XML_BYTES))
                }
                entry = zip.nextEntry
            }
        }
        throw IOException("word/document.xml not found")
    }

    private fun parse(xml: ByteArray): String {
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    // XmlPullParser.name is the local name; the namespace prefix is separate.
                    "t" -> sb.append(parser.nextText())
                    "tab" -> sb.append('\t')
                    "br" -> sb.append('\n')
                }
                XmlPullParser.END_TAG -> if (parser.name == "p") sb.append('\n')
            }
            event = parser.next()
        }
        return sb.toString().trim()
    }
}
