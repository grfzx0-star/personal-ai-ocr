package app.personalocr

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/** Reads `sha256sum`-style lines ("<64 hex>  <name>") and computes SHA-256 digests. */
object Sha256Manifest {
    private val HEX64 = Regex("[0-9a-f]{64}")

    fun parse(lines: List<String>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (raw in lines) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(Regex("\\s+"), limit = 2)
            require(parts.size == 2 && HEX64.matches(parts[0])) { "Malformed checksum line" }
            out[parts[1].trimStart('*')] = parts[0]
        }
        return out
    }

    fun sha256(input: InputStream): String {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(64 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            md.update(buf, 0, n)
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    fun sha256(file: File): String = file.inputStream().use { sha256(it) }
}
