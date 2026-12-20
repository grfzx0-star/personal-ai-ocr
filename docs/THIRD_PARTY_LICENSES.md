# Third-party components and licenses

Status values: VERIFIED = license text or authoritative metadata was read; PARTIAL = reported by a secondary
source; NOT VERIFIED = from memory or not yet checked. Update after T6.

| Component | Role | License | Status | Source of the claim |
|---|---|---|---|---|
| Tesseract4Android 4.9.0 (JNI wrapper) | OCR API on Android | Apache-2.0 | PARTIAL | GitHub license metadata for adaptech-cz/Tesseract4Android returned Apache-2.0; the version number comes from its README; not resolved in a build |
| Tesseract OCR 5.5.1 (native) | OCR engine | Apache-2.0 | PARTIAL | version per Tesseract4Android README; license per a secondary app README |
| Leptonica 1.85.0 (native) | image library | BSD-style | NOT VERIFIED | version per README; license from memory |
| libjpeg v9f (native) | JPEG | IJG license | NOT VERIFIED | version per README; license from memory |
| libpng 1.6.48 (native) | PNG | libpng license | NOT VERIFIED | version per README; license from memory |
| tessdata_fast `ara`, `deu`, `eng` | OCR language models | Apache-2.0 | VERIFIED | `LICENSE` file of tesseract-ocr/tessdata_fast read (Apache License 2.0 text, `docs/LICENSE-tessdata_fast-Apache-2.0.txt`); files hashed, see `MODELS.sha256` |
| Android platform APIs (`PdfRenderer`, `BitmapFactory`, `Xml`) | import | part of Android (AOSP, Apache-2.0) | NOT VERIFIED | from memory |
| JUnit 4.13.2 (test only) | tests | EPL-1.0 | NOT VERIFIED | from memory; not shipped in the APK |
| Gradle plugins / AGP / Kotlin (build only) | build | various | NOT VERIFIED | not shipped in the APK |

Candidates evaluated but NOT used in v0.1: RapidOCR / PaddleOCR ONNX models (code Apache-2.0, model copyright held by
Baidu — model license NOT VERIFIED), Bergamot/Mozilla translation models (MPL-2.0, English↔X pairs), ML Kit
translation (proprietary SDK, on-demand model download).
