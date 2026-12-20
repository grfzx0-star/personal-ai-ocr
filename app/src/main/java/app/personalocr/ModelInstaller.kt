package app.personalocr

import android.content.Context
import java.io.File

/**
 * Copies the bundled Tesseract language files into app-private storage and verifies each file
 * against the SHA-256 values pinned in assets/MODELS.sha256. No network access is involved.
 */
object ModelInstaller {
    fun pinnedHashes(context: Context): Map<String, String> =
        context.assets.open("MODELS.sha256").bufferedReader().use { Sha256Manifest.parse(it.readLines()) }

    /** Returns the directory that CONTAINS the `tessdata` folder (what TessBaseAPI.init expects). */
    fun install(context: Context): File {
        val root = File(context.filesDir, "tesseract")
        val dir = File(root, "tessdata")
        check(dir.isDirectory || dir.mkdirs()) { "Cannot create model directory" }
        for ((name, expected) in pinnedHashes(context)) {
            val target = File(dir, name)
            if (!target.exists() || Sha256Manifest.sha256(target) != expected) {
                context.assets.open("tessdata/$name").use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                check(Sha256Manifest.sha256(target) == expected) { "Model integrity check failed: $name" }
            }
        }
        return root
    }
}
