package app.personalocr

import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Minimal DOCX text reader: only word/document.xml, size-limited, no external entity resolution.
 *
 * The parser is intentionally dependency-free (no android.util.Xml) so it can be exercised by
 * plain JVM unit tests. Tag names are matched on their LOCAL name ("t", "tab", "br", "p"), never
 * on a namespace prefix: XmlPullParser.name / raw markup carry the prefix separately, which is
 * what broke the earlier "w:t" comparison and produced empty text for every DOCX.
 */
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

    internal fun parse(xml: ByteArray): String = parseText(String(xml, Charsets.UTF_8))

    internal fun parseText(xml: String): String {
        val sb = StringBuilder()
        var index = 0
        while (index < xml.length) {
            val lt = xml.indexOf('<', index)
            if (lt < 0) break
            val gt = xml.indexOf('>', lt)
            if (gt < 0) break
            val raw = xml.substring(lt + 1, gt)
            index = gt + 1
            when {
                raw.startsWith("!") || raw.startsWith("?") -> Unit
                raw.startsWith("/") -> if (localName(raw.substring(1)) == "p") sb.append('\n')
                else -> {
                    val selfClosing = raw.endsWith("/")
                    when (localName(raw.trimEnd('/'))) {
                        "t" -> if (!selfClosing) {
                            val next = xml.indexOf('<', index)
                            val end = if (next < 0) xml.length else next
                            sb.append(unescape(xml.substring(index, end)))
                            index = end
                        }
                        "tab" -> sb.append('\t')
                        "br" -> sb.append('\n')
                    }
                }
            }
        }
        return sb.toString().trim()
    }

    private fun localName(raw: String): String {
        val trimmed = raw.trim().trimEnd('/').trim()
        val name = trimmed.substringBefore(' ').substringBefore('\t').substringBefore('\n')
        return name.substringAfter(':')
    }

    private fun unescape(text: String): String =
        text.replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
}
