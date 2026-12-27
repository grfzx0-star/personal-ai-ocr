package app.personalocr

import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.ErrorHandler
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.SAXParseException
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.io.StringReader
import java.util.zip.ZipInputStream
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilder
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException

/**
 * Minimal DOCX text reader: only word/document.xml, size-limited, hardened against XXE.
 *
 * Uses the standard DOM parser with namespace awareness and matches elements on their LOCAL
 * name ("t", "tab", "br", "p"), so any namespace prefix (w:, word:, ...) works.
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

    internal fun parse(xml: ByteArray): String {
        val builder = newBuilder()
        val document = try {
            builder.parse(ByteArrayInputStream(xml))
        } catch (e: SAXException) {
            throw IOException("Malformed XML in word/document.xml", e)
        } catch (e: ParserConfigurationException) {
            throw IOException("XML parser could not be configured safely", e)
        }
        val sb = StringBuilder()
        document.documentElement?.let { appendText(it, sb) }
        return sb.toString().trim()
    }

    private fun newBuilder(): DocumentBuilder {
        val factory = DocumentBuilderFactory.newInstance()
        factory.isNamespaceAware = true
        factory.isValidating = false
        factory.isXIncludeAware = false
        factory.isExpandEntityReferences = false
        setFeature(factory, XMLConstants.FEATURE_SECURE_PROCESSING, true)
        setFeature(factory, "http://apache.org/xml/features/disallow-doctype-decl", true)
        setFeature(factory, "http://xml.org/sax/features/external-general-entities", false)
        setFeature(factory, "http://xml.org/sax/features/external-parameter-entities", false)
        setFeature(factory, "http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        val builder = factory.newDocumentBuilder()
        // Never resolve anything external; an empty source keeps the parser offline.
        builder.setEntityResolver { _, _ -> InputSource(StringReader("")) }
        builder.setErrorHandler(object : ErrorHandler {
            override fun warning(e: SAXParseException) = Unit
            override fun error(e: SAXParseException) = throw e
            override fun fatalError(e: SAXParseException) = throw e
        })
        return builder
    }

    /**
     * Best effort: platforms whose parser does not know a feature keep their own secure defaults.
     */
    private fun setFeature(factory: DocumentBuilderFactory, name: String, value: Boolean) {
        try {
            factory.setFeature(name, value)
        } catch (ignored: ParserConfigurationException) {
            // Feature unsupported by this platform's XML parser.
        }
    }

    private fun appendText(node: Node, sb: StringBuilder) {
        if (node is Element) {
            when (localName(node)) {
                "t" -> {
                    sb.append(node.textContent ?: "")
                    return
                }
                "tab" -> {
                    sb.append('\t')
                    return
                }
                "br" -> {
                    sb.append('\n')
                    return
                }
            }
        }
        var child = node.firstChild
        while (child != null) {
            appendText(child, sb)
            child = child.nextSibling
        }
        if (node is Element && localName(node) == "p") sb.append('\n')
    }

    private fun localName(node: Element): String =
        node.localName ?: node.nodeName.substringAfter(':')
}
