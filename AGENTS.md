# AGENTS.md — personal-ai-ocr

Instructions for AI agents and automated assistants working in this repository.
Follows the `GS-Agent-Skills` governance model (`G0`–`G5`).

## 1. Scope and Identity

- Repository: `grfzx0-star/personal-ai-ocr` (offline Android OCR app, Kotlin + Tesseract4Android).
- Before changing anything, confirm the repository root, branch and remote
  (`git rev-parse --show-toplevel`, `git branch --show-current`, `git remote -v`).
- Never mix files, evidence or assumptions with other repositories.

## 2. Default Mode: READ-ONLY

- Inspection, review and planning need no permission.
- Creating or editing files, branching, committing, pushing, opening a PR or merging
  require an explicit, task-specific write authorization naming the allowed paths.
- Authorization for one operation does not authorize another.

## 3. Security Boundaries (do not weaken)

- **Zero permissions:** `AndroidManifest.xml` must declare no `<uses-permission>`.
  In particular the app must never request `android.permission.INTERNET`.
- **No network:** no HTTP/DNS/socket APIs and no network dependency may be added.
- **No cleartext, no backup:** `usesCleartextTraffic="false"` and `allowBackup="false"` stay.
- **Model integrity:** `assets/tessdata/*.traineddata` are verified against the pinned
  SHA-256 values in `assets/MODELS.sha256`; never bypass `ModelInstaller`'s check and never
  write outside `filesDir`.
- **Document content stays in memory:** never persist, log or transmit document text.
  Error surfaces show only the exception class name.
- Never commit keystores, passwords or any secret; signing is driven only by environment
  variables (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`).

## 4. Resource Limits

- Images: max side 3000 px (`MAX_IMAGE_SIDE`). PDF: max 30 pages (`MAX_PDF_PAGES`),
  rendered at 1800 px wide with height capped at 4000 px (`MAX_PDF_PAGE_HEIGHT`).
- TXT: 5 MB (`MAX_TEXT_BYTES`). DOCX `word/document.xml`: 20 MB (`MAX_XML_BYTES`).
- Do not raise these limits without an explicit decision recorded in the PR.

## 5. Verification Rules

- No completion claim without reproducible evidence. Report with the five labels:
  `PASS`, `FAIL`, `NOT VERIFIED`, `BLOCKED`, `NOT APPLICABLE`.
- Standard checks: `python3 -m unittest discover -s tools -v`,
  `python3 tools/verify_assets.py`, `python3 tools/check_manifest.py app/src/main/AndroidManifest.xml`,
  `gradle :app:testDebugUnitTest`.
- **No Gradle Wrapper in this repository:** local builds need Gradle 8.9 on `PATH`; CI uses
  `gradle/actions/setup-gradle@v4` with `gradle-version: "8.9"`. Do not assume a wrapper exists.
- CI (`.github/workflows/build.yml`) runs on `push` to `main`, on `pull_request` and on
  `workflow_dispatch`, with `permissions: contents: read`. The signed build runs only on manual
  dispatch and only when signing secrets are present.
- `main` is protected by human review: never merge or push directly to `main`.

## 6. Reporting

End every task with a structured status block using only the five labels above, plus the exact
commit SHA, the commands executed and their output.
