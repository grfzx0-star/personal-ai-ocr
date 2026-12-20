import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import cer as C
import check_manifest as M

GOOD = """<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.personalocr">
<application android:allowBackup="false" android:usesCleartextTraffic="false"/></manifest>"""


class CerTests(unittest.TestCase):
    def test_identical(self):
        self.assertEqual(C.cer("Hallo Welt", "Hallo Welt"), 0.0)

    def test_one_substitution(self):
        self.assertAlmostEqual(C.cer("abc", "abd"), 1 / 3)

    def test_whitespace_and_bidi_marks_ignored(self):
        self.assertEqual(C.cer("a  b", "a\u200f b"), 0.0)

    def test_arabic_diacritics_optional(self):
        ref, hyp = "كَتَبَ", "كتب"
        self.assertGreater(C.cer(ref, hyp), 0.0)
        self.assertEqual(C.cer(ref, hyp, strip_diacritics=True), 0.0)

    def test_nfc_normalisation(self):
        self.assertEqual(C.cer("\u00e4", "a\u0308"), 0.0)

    def test_empty_reference_rejected(self):
        with self.assertRaises(ValueError):
            C.cer("", "x")

    def test_wer(self):
        self.assertAlmostEqual(C.wer("a b c d", "a b x d"), 0.25)

    def test_line_script(self):
        self.assertEqual(C.line_script("مرحبا"), "arabic")
        self.assertEqual(C.line_script("Hallo"), "latin")
        self.assertEqual(C.line_script("Hallo مرحبا"), "mixed")
        self.assertEqual(C.line_script("123"), "other")

    def test_per_script(self):
        res = C.cer_per_script(["مرحبا", "Hallo"], ["مرحبا", "Hallx"])
        self.assertEqual(res["arabic"], 0.0)
        self.assertAlmostEqual(res["latin"], 0.2)

    def test_per_script_line_mismatch(self):
        with self.assertRaises(ValueError):
            C.cer_per_script(["a", "b"], ["a"])


class ManifestTests(unittest.TestCase):
    def test_good(self):
        self.assertEqual(M.check(GOOD), [])

    def test_internet_rejected(self):
        bad = GOOD.replace("<application", '<uses-permission android:name="android.permission.INTERNET"/><application')
        self.assertTrue(any("INTERNET" in p for p in M.check(bad)))

    def test_own_androidx_permission_allowed(self):
        ok = GOOD.replace("<application", '<uses-permission android:name="app.personalocr.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"/><application')
        self.assertEqual(M.check(ok), [])

    def test_backup_must_be_false(self):
        self.assertTrue(M.check(GOOD.replace('allowBackup="false"', 'allowBackup="true"')))

    def test_cleartext_must_be_explicit(self):
        self.assertTrue(M.check(GOOD.replace(' android:usesCleartextTraffic="false"', "")))

    def test_debuggable_rejected(self):
        self.assertTrue(M.check(GOOD.replace("<application ", '<application android:debuggable="true" ')))


if __name__ == "__main__":
    unittest.main()
