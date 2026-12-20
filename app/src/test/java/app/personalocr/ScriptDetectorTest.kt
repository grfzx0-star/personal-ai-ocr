package app.personalocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptDetectorTest {
    @Test fun arabicOnly() = assertEquals(Script.ARABIC, ScriptDetector.classify("مرحبا بالعالم، هذا نص تجريبي"))
    @Test fun germanOnly() = assertEquals(Script.LATIN, ScriptDetector.classify("Guten Tag, wie geht's? Äpfel und Öl"))
    @Test fun mixedLine() = assertEquals(Script.MIXED, ScriptDetector.classify("Rechnung Nr 12 فاتورة رقم"))
    @Test fun digitsAndPunctuationOnly() = assertEquals(Script.NONE, ScriptDetector.classify("2026-12-20 ١٢٣ ... !?"))
    @Test fun emptyString() = assertEquals(Script.NONE, ScriptDetector.classify(""))
    @Test fun arabicShareIsHighForArabic() = assertTrue(ScriptDetector.share("مرحبا", Script.ARABIC) > 0.99)
    @Test fun arabicShareIsZeroForLatin() = assertEquals(0.0, ScriptDetector.share("Hallo", Script.ARABIC), 0.0)
    @Test fun umlautsCountAsLatin() = assertEquals(1.0, ScriptDetector.share("äöüß", Script.LATIN), 0.0)
}
