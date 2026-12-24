#!/usr/bin/env python3
"""Reports an APK's size against its size budgets.

    python3 -I scripts/apk-size-report.py [--check] <app.apk>
    python3 -I scripts/apk-size-report.py --self-test

The budgets are for the release (R8) APK: fonts at most 920 KB compressed, and at most 1.2 MB of
growth over the published 1.5.0 APK. Growth is left out for a debug APK, whose size says nothing
about a release; its fonts are packaged the same. KB is 1024 bytes. Without --check it only
reports; with it, a broken budget fails.
"""
import io
import os
import sys
import zipfile

FONT_BUDGET = 920 * 1024
GROWTH_BUDGET = int(1.2 * 1024 * 1024)
# kalimory-1.5.0.apk as published on the v1.5.0 GitHub release.
BASELINE_BYTES = 6_304_164


def font_bytes(apk) -> int:
    with zipfile.ZipFile(apk) as archive:
        return sum(entry.compress_size for entry in archive.infolist()
                   if entry.filename.lower().endswith((".ttf", ".otf")))


def verdict(value: int, budget: int) -> str:
    return "within" if value <= budget else f"**over** by {(value - budget) / 1024:.1f} KB"


def report(apk: str) -> bool:
    size, fonts = os.path.getsize(apk), font_bytes(apk)
    ok = fonts <= FONT_BUDGET
    print(f"### APK size ({os.path.basename(apk)})\n")
    print("| | Size | Budget | Result |")
    print("|---|---:|---:|---|")
    print(f"| Fonts, compressed | {fonts / 1024:.1f} KB | 920 KB | {verdict(fonts, FONT_BUDGET)} |")
    print(f"| APK file | {size / 1024:.1f} KB | | |")
    if "debug" not in os.path.basename(apk):
        growth = size - BASELINE_BYTES
        ok = ok and growth <= GROWTH_BUDGET
        print(f"| Growth over 1.5.0 | {growth / 1024:+.1f} KB | 1228.8 KB | "
              f"{verdict(growth, GROWTH_BUDGET)} |")
    else:
        print("| Growth over 1.5.0 | not measured (debug APK) | 1228.8 KB | |")
    return ok


def self_test() -> None:
    data = io.BytesIO()
    with zipfile.ZipFile(data, "w", zipfile.ZIP_STORED) as archive:
        archive.writestr("res/a.ttf", b"x" * 10)
        archive.writestr("res/b.OTF", b"x" * 5)
        archive.writestr("classes.dex", b"x" * 99)
    assert font_bytes(data) == 15
    assert verdict(FONT_BUDGET, FONT_BUDGET) == "within"
    assert verdict(FONT_BUDGET + 1024, FONT_BUDGET) == "**over** by 1.0 KB"
    print("apk-size-report: self-test passed")


def main() -> None:
    args = sys.argv[1:]
    if args == ["--self-test"]:
        return self_test()
    check = "--check" in args
    files = [a for a in args if a != "--check"]
    if len(files) != 1:
        sys.exit(__doc__)
    if not report(files[0]) and check:
        sys.exit("apk-size-report: a size budget is broken")


if __name__ == "__main__":
    main()
