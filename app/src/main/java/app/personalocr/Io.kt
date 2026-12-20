package app.personalocr

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

internal fun readLimited(input: InputStream, maxBytes: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buf = ByteArray(16 * 1024)
    while (true) {
        val n = input.read(buf)
        if (n < 0) break
        if (out.size() + n > maxBytes) throw IOException("Input exceeds the $maxBytes byte limit")
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}
