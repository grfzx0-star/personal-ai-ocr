package app.personalocr

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import java.io.IOException

sealed class OpenedDocument(val label: String) : AutoCloseable {
    class TextDoc(label: String, val text: String) : OpenedDocument(label) {
        override fun close() {}
    }

    class PageDoc(
        label: String,
        val pageCount: Int,
        private val render: (Int) -> Bitmap,
        private val releasePage: (Bitmap) -> Unit,
        private val onClose: () -> Unit
    ) : OpenedDocument(label) {
        fun page(index: Int): Bitmap = render(index)
        fun release(bitmap: Bitmap) = releasePage(bitmap)
        override fun close() = onClose()
    }
}

/** Opens user-selected documents via the Storage Access Framework (no storage permission needed). */
object DocumentImporter {
    const val DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    const val MAX_PDF_PAGES = 30
    const val MAX_IMAGE_SIDE = 3000
    const val MAX_TEXT_BYTES = 5 * 1024 * 1024
    const val PDF_TARGET_WIDTH = 1800

    /** Upper bound for a rendered PDF page so an extreme page aspect ratio cannot allocate a huge bitmap. */
    const val MAX_PDF_PAGE_HEIGHT = 4000

    /**
     * Size of a rendered PDF page: scale to [targetWidth] while keeping the aspect ratio, then
     * clamp to [maxHeight] and [maxWidth]. Pure function so it can be unit tested without Android.
     */
    internal fun pdfPageSize(
        sourceWidth: Int,
        sourceHeight: Int,
        targetWidth: Int = PDF_TARGET_WIDTH,
        maxHeight: Int = MAX_PDF_PAGE_HEIGHT,
        maxWidth: Int = PDF_TARGET_WIDTH
    ): Pair<Int, Int> {
        require(sourceWidth > 0 && sourceHeight > 0) { "Invalid page size" }
        var scale = targetWidth.toDouble() / sourceWidth
        var width = sourceWidth * scale
        var height = sourceHeight * scale
        if (height > maxHeight) {
            scale = maxHeight.toDouble() / sourceHeight
            width = sourceWidth * scale
            height = sourceHeight * scale
        }
        if (width > maxWidth) {
            scale = maxWidth.toDouble() / sourceWidth
            width = sourceWidth * scale
            height = sourceHeight * scale
        }
        return width.toInt().coerceAtLeast(1) to height.toInt().coerceAtLeast(1)
    }

    fun open(resolver: ContentResolver, uri: Uri): OpenedDocument {
        val type = resolver.getType(uri) ?: "application/octet-stream"
        return when {
            type == "application/pdf" -> openPdf(resolver, uri)
            type.startsWith("image/") -> openImage(resolver, uri)
            type == "text/plain" -> OpenedDocument.TextDoc("text", readText(resolver, uri))
            type == DOCX_MIME -> OpenedDocument.TextDoc("docx", openStream(resolver, uri).use { DocxTextExtractor.extract(it) })
            else -> throw IllegalArgumentException("Unsupported document type: $type")
        }
    }

    private fun openStream(resolver: ContentResolver, uri: Uri) =
        resolver.openInputStream(uri) ?: throw IOException("Cannot open document")

    private fun readText(resolver: ContentResolver, uri: Uri): String =
        String(openStream(resolver, uri).use { readLimited(it, MAX_TEXT_BYTES) }, Charsets.UTF_8)

    private fun openImage(resolver: ContentResolver, uri: Uri): OpenedDocument {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream(resolver, uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > MAX_IMAGE_SIDE) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = openStream(resolver, uri).use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw IOException("Image could not be decoded")
        // Known limitation (v0.1): EXIF rotation is not applied.
        return OpenedDocument.PageDoc("image", 1, { bitmap }, { }, { bitmap.recycle() })
    }

    private fun openPdf(resolver: ContentResolver, uri: Uri): OpenedDocument {
        val pfd = resolver.openFileDescriptor(uri, "r") ?: throw IOException("Cannot open PDF")
        val renderer = try {
            PdfRenderer(pfd)
        } catch (e: Throwable) {
            pfd.close()
            throw e
        }
        val count = minOf(renderer.pageCount, MAX_PDF_PAGES)
        return OpenedDocument.PageDoc(
            "pdf", count,
            { i -> renderPage(renderer, i) },
            { it.recycle() },
            { renderer.close(); pfd.close() }
        )
    }

    private fun renderPage(renderer: PdfRenderer, index: Int): Bitmap {
        val page = renderer.openPage(index)
        try {
            val (width, height) = pdfPageSize(page.width, page.height)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bitmap
        } finally {
            page.close()
        }
    }
}
