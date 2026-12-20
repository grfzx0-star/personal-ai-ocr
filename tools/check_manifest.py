#!/usr/bin/env python3
"""Policy gate for an Android manifest (source, merged, or decoded from an APK).

Fails (exit 1) when the manifest declares any permission other than the app's own
<package>.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION (added by AndroidX), when backup or cleartext
traffic is not explicitly disabled, or when the app is debuggable.

Usage: python3 check_manifest.py PATH_TO_AndroidManifest.xml [--package app.personalocr]
For an APK: decode first, e.g. `apktool d app-release.apk` (free) or inspect `aapt2 dump permissions`.
"""
import argparse
import sys
import xml.etree.ElementTree as ET

ANDROID = "{http://schemas.android.com/apk/res/android}"


def check(xml_text, package=None):
    root = ET.fromstring(xml_text)
    package = package or root.get("package") or ""
    problems = []
    allowed_self = package + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" if package else None
    for tag in ("uses-permission", "uses-permission-sdk-23", "uses-permission-sdk-m"):
        for el in root.iter(tag):
            name = el.get(ANDROID + "name") or el.get("android:name") or "?"
            if name != allowed_self:
                problems.append("permission declared: " + name)
    app = root.find("application")
    if app is None:
        problems.append("no <application> element")
    else:
        def attr(n):
            return app.get(ANDROID + n) if app.get(ANDROID + n) is not None else app.get("android:" + n)
        if attr("allowBackup") != "false":
            problems.append("android:allowBackup is not explicitly false")
        if attr("usesCleartextTraffic") != "false":
            problems.append("android:usesCleartextTraffic is not explicitly false")
        if attr("debuggable") == "true":
            problems.append("application is debuggable")
    return problems


def main(argv=None):
    ap = argparse.ArgumentParser()
    ap.add_argument("manifest")
    ap.add_argument("--package")
    a = ap.parse_args(argv)
    with open(a.manifest, encoding="utf-8") as f:
        problems = check(f.read(), a.package)
    if problems:
        print("FAIL:")
        for p in problems:
            print("  -", p)
        return 1
    print("PASS: " + a.manifest)
    return 0


if __name__ == "__main__":
    sys.exit(main())
