# Privacy design (v0.1)

Design decisions (each is a claim to be proven by `VERIFICATION_PLAN.md`, not a proof in itself):
- The manifest declares **no permissions**, including no `INTERNET`. Without it Android denies the app network sockets.
- Documents are chosen through the system file picker; the app never requests storage access.
- Documents and results exist only in memory; nothing is cached or saved. The only files written are the three
  OCR model files in app-private storage, checked against pinned SHA-256 hashes.
- `allowBackup=false`, `usesCleartextTraffic=false`, `FLAG_SECURE` (no screenshots, blank recent-apps preview).
- Error messages show only the exception class, never document-derived text.
- No analytics, no crash reporter, no ads, no accounts, no remote configuration.
- Residual risks: the clipboard is readable by other apps after "Copy text"; a rooted or compromised phone can read
  app memory; a malicious PDF/DOCX could crash or stress the parsers (size and page limits are applied).
- Optional network features: none exist in this version. Any future one (for example model download) must be a
  separate build variant, disclosed on the Privacy screen, and approved first.
