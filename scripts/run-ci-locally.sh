#!/usr/bin/env bash
# The gate while work stays local: what .github/workflows/android-ci.yml checks, on this machine.
# Ends with one line, "local CI <commit>: PASS" or "FAIL". Device tests use emulator-5554 only and
# start from a clean install. --no-device skips them and says so in the last line.
set -euo pipefail
cd "$(dirname "$0")/.."

device=1
[[ "${1:-}" == "--no-device" ]] && device=0

commit="$(git rev-parse --short HEAD)"
[[ -z "$(git status --porcelain)" ]] || commit+="+uncommitted"
result=FAIL
note=""
trap 'echo "local CI $commit: $result$note"' EXIT

export ANDROID_SERIAL=emulator-5554
if (( device )); then
  adb -s "$ANDROID_SERIAL" get-state >/dev/null 2>&1 || {
    echo "error: start the floor_api29 emulator on port 5554, or pass --no-device" >&2
    exit 1
  }
fi

python3 -I scripts/changelog-links.py --check
python3 -I scripts/catalogue/generate_catalogue.py . --check
# CI installs the package for this one; here it is checked when the machine already has it.
if python3 -I -c 'import materialyoucolor' 2>/dev/null; then
  python3 -I scripts/design/scheme.py . --check
else
  note=" (colour scheme not checked: install materialyoucolor==3.1.2)"
fi
SCHEMA_BASE_REF="$(git merge-base master HEAD)" scripts/check-room-schemas.sh
./gradlew testDebugUnitTest lintDebug :app:detektDebug assembleDebug compileDebugAndroidTestKotlin
scripts/check-apk-permissions.sh app/build/outputs/apk/debug/*.apk
# Reports only: the budgets are for the release APK (see the script for --check).
python3 -I scripts/apk-size-report.py app/build/outputs/apk/debug/*.apk

if (( device )); then
  adb -s "$ANDROID_SERIAL" uninstall io.github.wildebeast2521.kalimory >/dev/null 2>&1 || true
  ./gradlew connectedDebugAndroidTest
else
  note+=" (device tests not run)"
fi
result=PASS
