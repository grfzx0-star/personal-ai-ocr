package app.personalocr

import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyReportTest {
    @Test fun reportsNoInternetWhenNoPermissions() {
        val text = PrivacyReport.format(emptyList(), false, mapOf("ara.traineddata" to "a".repeat(64)))
        assertTrue(text.contains("INTERNET permission declared: NO"))
        assertTrue(text.contains("Declared permissions: none"))
    }

    @Test fun reportsInternetWhenDeclared() {
        val text = PrivacyReport.format(listOf("android.permission.INTERNET"), true, emptyMap())
        assertTrue(text.contains("INTERNET permission declared: YES"))
        assertTrue(text.contains("Android backup allowed: YES"))
    }
}
