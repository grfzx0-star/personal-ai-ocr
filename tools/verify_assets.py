#!/usr/bin/env python3
"""Verify bundled model files against app/src/main/assets/MODELS.sha256. Exit 1 on any mismatch."""
import hashlib
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")


def main():
    bad = 0
    with open(os.path.join(ASSETS, "MODELS.sha256"), encoding="utf-8") as f:
        for line in f:
            line = line.strip()
            if not line or line.startswith("#"):
                continue
            digest, name = line.split(None, 1)
            name = name.lstrip("*")
            path = os.path.join(ASSETS, "tessdata", name)
            actual = hashlib.sha256(open(path, "rb").read()).hexdigest()
            ok = actual == digest
            bad += not ok
            print(("OK   " if ok else "FAIL ") + name + " " + actual)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
