# Personal OCR (internal Android app) — v0.1.0 scaffold

Offline OCR for images, scanned PDFs, DOCX and TXT. Languages: Arabic, German, English.
Personal, internal use only. No account, no telemetry, **no network permission**.

## Status (read this first)

| Item | Status | Evidence |
|---|---|---|
| Source tree, Gradle project, tests written | VERIFIED (files exist) | this archive |
| Bundled models match pinned SHA-256 | VERIFIED | `python3 tools/verify_assets.py` → 3× OK |
| Source manifest declares no permissions | VERIFIED | `python3 tools/check_manifest.py app/src/main/AndroidManifest.xml` → PASS |
| Python tools (CER, manifest gate): 16 tests | VERIFIED | `python3 -m unittest discover -s tools -v` → OK (run in the authoring sandbox) |
| Kotlin code compiles | NOT VERIFIED | no JDK compiler / Gradle / Android SDK reachable in the authoring sandbox |
| Kotlin unit tests pass | NOT VERIFIED | same reason |
| Dependency `tesseract4android:4.9.0`, AGP 8.7.3, Kotlin 2.0.21 resolve | NOT VERIFIED | versions from library README / author knowledge, never resolved |
| APK built, signed, SHA-256 | **BLOCKED — no APK exists** | build must run on your PC or CI |
| OCR accuracy (ar/de/en), mixed text, RAM, offline behaviour | NOT VERIFIED | `docs/VERIFICATION_PLAN.md` T1–T8 not executed on a device |

### Build and release notes

- **Gradle version (F-004).** There is no Gradle Wrapper in this repository. CI pins Gradle 8.9 through
  `gradle/actions/setup-gradle@v4` (`gradle-version: "8.9"`); a local build needs Gradle 8.9 on `PATH`.
  AGP 8.7.3 and Kotlin 2.0.21 are pinned in `build.gradle.kts` but have not been resolved in a real build yet.
- **Tag `v1.0.0` (F-005).** The tag points at the initial scaffold commit and is a debug/milestone marker only.
  The app version is `versionName = "0.1.0"`; no APK has been built from this tag.
- **OCR acceptance tests T1–T8 (F-006).** None of the accuracy, memory or offline tests in
  `docs/VERIFICATION_PLAN.md` have been executed. No accuracy claim is made for `COMBINED` or `PAGE_ROUTED`.
- **DOCX extraction.** Text is read from `word/document.xml` by matching local element names
  (`t`, `tab`, `br`, `p`), covered by `DocxTextExtractorTest`.

## What the app does
Pick a file with the system file picker (no storage permission) → images are decoded (max side 3000 px),
PDFs are rendered page by page (max 30 pages, 1800 px wide, page height capped at 4000 px), DOCX/TXT are read as text →
Tesseract OCR (`ara`, `deu`, `eng`, tessdata_fast) → text shown on screen. Nothing is written to disk
except the verified model files in app-private storage.

Two strategies, both selectable in the UI so they can be benchmarked:
- **Combined**: one pass with `ara+deu+eng`.
- **Page-routed**: pass 1 `ara`, pass 2 `deu+eng`; the page result with the higher
  `confidence × script share` wins. Page-level only; **no claim that mixed Arabic/German pages work**
  until test T2 is done. Line-level routing is intentionally not implemented yet.

Known limitations: EXIF rotation ignored; no translation (gated, see below); no handwriting;
DOCX reader extracts plain text only; copying to the clipboard exposes text to other apps.

## Translation (not in v0.1)
Planned gate: Mozilla/Bergamot models (MPL-2.0) are English↔X, so Arabic↔German would be two hops
through English. Arabic availability in Mozilla's catalog is NOT VERIFIED. Translation will only be added
after that is verified and you approve.

## Layout
```
app/                  Android module (Kotlin, plain Android Views, one dependency: Tesseract4Android)
app/src/main/assets/  tessdata/{ara,deu,eng}.traineddata + MODELS.sha256 (pinned hashes)
app/src/test/         JUnit tests (script detection, checksum parsing, manifest policy, asset integrity)
tools/                cer.py (CER/WER, Arabic-aware), check_manifest.py, verify_assets.py, tests
docs/                 VERIFICATION_PLAN.md, THIRD_PARTY_LICENSES.md, PRIVACY.md
.github/workflows/    build.yml (optional CI build, free GitHub Actions)
```

## Build — Path B (command line, Windows PowerShell). Each step changes your PC: do it only when you decide to.
1. JDK 17 (e.g. Temurin 17) and Gradle 8.9 on `PATH`.
2. Android command-line tools; then:
   `sdkmanager --licenses` and `sdkmanager "platforms;android-35" "build-tools;35.0.0"`
3. Create `local.properties` in the project root: `sdk.dir=C\:\\path\\to\\android-sdk`
4. Run the checks and tests: 
   `python tools\verify_assets.py` · `python tools\check_manifest.py app\src\main\AndroidManifest.xml` · `gradle :app:testDebugUnitTest`
5. Create your signing key once (keep it offline, back it up, never commit it):
   `keytool -genkeypair -v -keystore release.jks -alias personalocr -keyalg RSA -keysize 4096 -validity 10000`
6. Build the signed release APK:
   ```
   $env:KEYSTORE_PATH="C:\path\release.jks"; $env:KEYSTORE_PASSWORD="..."; $env:KEY_ALIAS="personalocr"; $env:KEY_PASSWORD="..."
   gradle :app:assembleRelease
   ```
   Output: `app\build\outputs\apk\release\app-release.apk`
7. Verify and checksum:
   `apksigner verify --print-certs app-release.apk` · `certutil -hashfile app-release.apk SHA256`
8. Check the MERGED manifest (library manifests can add permissions):
   `python tools\check_manifest.py app\build\intermediates\merged_manifests\release\processReleaseManifest\AndroidManifest.xml`
   (the exact folder can differ by AGP version; search under `app\build\intermediates\merged_manifests`).

## Build — Path C (GitHub Actions, free runner)
Push to a repository, add secrets `KS_B64` (base64 of your keystore), `KEYSTORE_PASSWORD`, `KEY_ALIAS`,
`KEY_PASSWORD`, then run the `build` workflow. Without secrets it builds an UNSIGNED APK (not installable).
Private-repository free minutes: NOT VERIFIED. If you use CI, treat the repository and secrets as the trust anchor.

## Rule for reporting
An APK is only reported as built when the build log shows `BUILD SUCCESSFUL`, the file exists, `apksigner verify`
passes and its SHA-256 is recorded. Send me the log and I will assess it.
