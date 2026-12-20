package app.personalocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The pinned hashes in MODELS.sha256 must match the bundled traineddata files byte for byte. */
class AssetsIntegrityTest {
    @Test fun bundledModelsMatchPinnedHashes() {
        val pinned = Sha256Manifest.parse(File("src/main/assets/MODELS.sha256").readLines())
        assertTrue(pinned.keys.containsAll(listOf("ara.traineddata", "deu.traineddata", "eng.traineddata")))
        for ((name, hash) in pinned) {
            assertEquals(name, hash, Sha256Manifest.sha256(File("src/main/assets/tessdata/$name")))
        }
    }
}
