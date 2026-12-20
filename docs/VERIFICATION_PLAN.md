# Verification plan — evidence, not descriptions

Record for every test: date, phone model, Android version, app version, APK SHA-256, raw result files.
No pass/fail thresholds are claimed here; the "proposed" values must be agreed with the owner before testing.
Use only non-sensitive test documents (synthetic or public-domain). Never upload them anywhere.

| ID | Test | Method | Evidence kept | Pass criterion |
|---|---|---|---|---|
| T1 | OCR accuracy ar / de / en | 10+ pages per language (printed, screenshot, scan). Ground truth in UTF-8 `.txt`. Run app, copy text to `hyp.txt`. `python tools/cer.py ref.txt hyp.txt [--strip-diacritics]` | ref/hyp files, CER/WER table | proposed: CER ≤ 5 % printed, to be agreed |
| T2 | Mixed Arabic/German on one page | Pages with one script per line, equal line counts in ref/hyp. Run both strategies. `python tools/cer.py ref.txt hyp.txt --per-script` | per-script CER for COMBINED vs PAGE_ROUTED | mixed-text support may be claimed only if per-script CER meets the agreed threshold for both scripts |
| T3 | Works without internet; no traffic | (a) Airplane mode + Wi-Fi off, rerun T1 subset. (b) Android per-app data usage = 0 bytes after all tests. (c) Optional: capture the phone's traffic on a PC-run hotspot with Wireshark while testing | screenshots, pcap | zero packets from the phone attributable to the app; (a) results identical to T1 |
| T4 | Manifest and real permissions | `python tools/check_manifest.py` on source AND merged manifest; `aapt2 dump permissions app-release.apk`; Privacy screen in app; Android Settings → App → Permissions | tool output, screenshot | no permission declared (except `<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` if present) and all three sources agree |
| T5 | RAM and stability | 20-page PDF and 12 MP photo, 10 consecutive runs each; `adb shell dumpsys meminfo app.personalocr` before/after; note app-reported heap line | meminfo dumps, crash log | no crash, no ANR, memory returns near baseline after a run; thresholds agreed per device |
| T6 | Licenses | Fill `THIRD_PARTY_LICENSES.md`; `gradle :app:dependencies --configuration releaseRuntimeClasspath`; check every artifact and native library | completed table + license texts | every component has a verified license row, none "unknown" |
| T7 | APK integrity | `apksigner verify --print-certs`; `certutil -hashfile … SHA256`; compare with CI/local build output | verify log, hash | verification passes, hash recorded in release notes |
| T8 | Import types | one file each: JPG, PNG, PDF (text-less scan), DOCX, TXT | screenshots | text appears; unsupported types fail with a clear error |

Installing the APK on the phone, enabling developer options, `adb` and any capture tool change the owner's
environment: each needs explicit prior approval.
