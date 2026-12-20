package app.personalocr

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Static policy gate on the SOURCE manifest. The merged/final manifest is checked by tools/check_manifest.py. */
class ManifestPolicyTest {
    private val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }
        .newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))

    @Test fun declaresNoPermissionsAtAll() {
        assertEquals(0, doc.getElementsByTagName("uses-permission").length)
        assertEquals(0, doc.getElementsByTagName("uses-permission-sdk-23").length)
    }

    @Test fun backupAndCleartextAreDisabled() {
        val app = doc.getElementsByTagName("application").item(0).attributes
        assertEquals("false", app.getNamedItem("android:allowBackup").nodeValue)
        assertEquals("false", app.getNamedItem("android:usesCleartextTraffic").nodeValue)
    }
}
