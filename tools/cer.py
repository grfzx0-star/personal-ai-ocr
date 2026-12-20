#!/usr/bin/env python3
"""Character / word error rate for OCR evaluation (Arabic-aware normalisation).

Usage:  python3 cer.py REF.txt HYP.txt [--strip-diacritics] [--per-script]
--per-script pairs lines 1:1 (REF and HYP must have the same number of non-empty lines) and reports
CER separately for Arabic-script and Latin-script reference lines, plus the mixed/other lines.
"""
import argparse
import re
import sys
import unicodedata

_ARABIC_MARKS = re.compile(r"[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")  # incl. tatweel
_BIDI_CONTROLS = re.compile(r"[\u200E\u200F\u202A-\u202E\u2066-\u2069\u061C]")


def normalize(text, strip_diacritics=False):
    text = unicodedata.normalize("NFC", text)
    text = _BIDI_CONTROLS.sub("", text)
    if strip_diacritics:
        text = _ARABIC_MARKS.sub("", text)
    return re.sub(r"\s+", " ", text).strip()


def edit_distance(a, b):
    if len(a) < len(b):
        a, b = b, a
    previous = list(range(len(b) + 1))
    for i, ca in enumerate(a, 1):
        current = [i]
        for j, cb in enumerate(b, 1):
            current.append(min(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + (ca != cb)))
        previous = current
    return previous[-1]


def cer(ref, hyp, strip_diacritics=False):
    r = normalize(ref, strip_diacritics)
    h = normalize(hyp, strip_diacritics)
    if not r:
        raise ValueError("empty reference")
    return edit_distance(r, h) / len(r)


def wer(ref, hyp, strip_diacritics=False):
    r = normalize(ref, strip_diacritics).split(" ")
    h = normalize(hyp, strip_diacritics).split(" ")
    if r == [""]:
        raise ValueError("empty reference")
    return edit_distance(r, h) / len(r)


def line_script(line):
    ar = la = 0
    for ch in line:
        if not ch.isalpha():
            continue
        name = unicodedata.name(ch, "")
        if name.startswith("ARABIC"):
            ar += 1
        elif name.startswith("LATIN"):
            la += 1
    total = ar + la
    if total == 0:
        return "other"
    if ar / total >= 0.85:
        return "arabic"
    if la / total >= 0.85:
        return "latin"
    return "mixed"


def cer_per_script(ref_lines, hyp_lines, strip_diacritics=False):
    ref_lines = [x for x in ref_lines if x.strip()]
    hyp_lines = [x for x in hyp_lines if x.strip()]
    if len(ref_lines) != len(hyp_lines):
        raise ValueError("line counts differ: %d vs %d" % (len(ref_lines), len(hyp_lines)))
    totals = {}
    for r, h in zip(ref_lines, hyp_lines):
        nr, nh = normalize(r, strip_diacritics), normalize(h, strip_diacritics)
        errors, length = totals.get(line_script(r), (0, 0))
        totals[line_script(r)] = (errors + edit_distance(nr, nh), length + len(nr))
    return {k: (e / n if n else None) for k, (e, n) in totals.items()}


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("ref")
    ap.add_argument("hyp")
    ap.add_argument("--strip-diacritics", action="store_true")
    ap.add_argument("--per-script", action="store_true")
    a = ap.parse_args(argv)
    ref = open(a.ref, encoding="utf-8").read()
    hyp = open(a.hyp, encoding="utf-8").read()
    print("CER %.4f  WER %.4f" % (cer(ref, hyp, a.strip_diacritics), wer(ref, hyp, a.strip_diacritics)))
    if a.per_script:
        for k, v in sorted(cer_per_script(ref.splitlines(), hyp.splitlines(), a.strip_diacritics).items()):
            print("  %-7s CER %s" % (k, "n/a" if v is None else "%.4f" % v))
    return 0


if __name__ == "__main__":
    sys.exit(main())
