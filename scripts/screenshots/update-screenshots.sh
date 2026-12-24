#!/usr/bin/env bash
# Regenerates the store and README screenshots and the social preview from the app itself (#158).
#
# The screens are drawn by StoreScreenshotsTest and StoreRestScreenshotTest under Robolectric with
# made-up data, so no device or emulator is needed and every run gives the same pictures. Needs JDK
# 17, ImageMagick 7 (magick), rsvg-convert and fontTools (python3 -m pip install fonttools).
#
#   scripts/screenshots/update-screenshots.sh
#
# Writes fastlane/metadata/android/en-US/images/phoneScreenshots/1-8.png (Light, 1080 x 1920),
# .github/readme/screens/<screen>-<light|dark>.png (540 x 960) and
# .github/readme/social-preview-<light|dark>.png (2560 x 1280), the README's work, recover and
# cairn pictures from the golden images, and the store banner
# fastlane/metadata/android/en-US/images/featureGraphic.png (1024 x 500). Look at every changed image before
# committing it. The social preview is uploaded by hand in the repository's settings.
set -euo pipefail

root=$(cd "$(dirname "$0")/../.." && pwd)
cd "$root"
for tool in magick rsvg-convert python3; do
    command -v "$tool" >/dev/null || { echo "update-screenshots: $tool is missing" >&2; exit 1; }
done
python3 -c 'import fontTools' 2>/dev/null || { echo "update-screenshots: fontTools is missing" >&2; exit 1; }

shots=$(mktemp -d)
trap 'rm -rf "$shots"' EXIT
KALIMORY_SCREENSHOTS="$shots" ./gradlew -q recordRoborazziDebug \
    --tests '*StoreScreenshotsTest*' --tests '*StoreRestScreenshotTest*'

# Store order: what a newcomer sees first.
order=(today review bodymap rest progressions chain step calendar)
store=fastlane/metadata/android/en-US/images/phoneScreenshots
for i in "${!order[@]}"; do
    for theme in light dark; do
        [ -f "$shots/${order[$i]}-$theme.png" ] || { echo "update-screenshots: ${order[$i]}-$theme.png was not drawn" >&2; exit 1; }
    done
    magick "$shots/${order[$i]}-light.png" -resize '1080x1920!' -strip "$store/$((i + 1)).png"
    for theme in light dark; do
        magick "$shots/${order[$i]}-$theme.png" -resize 540x960 -strip ".github/readme/screens/${order[$i]}-$theme.png"
    done
done

for theme in light dark; do
    python3 scripts/screenshots/social_preview.py "$theme" \
        ".github/readme/screens/today-$theme.png" ".github/readme/screens/progressions-$theme.png" "$shots/social-$theme.svg"
    rsvg-convert -w 2560 -h 1280 "$shots/social-$theme.svg" | magick - -strip ".github/readme/social-preview-$theme.png"
done

# The store banner (F-Droid and Play: 1024 x 500) is the light social preview, scaled and trimmed.
magick .github/readme/social-preview-light.png -resize 1024x512 -gravity center -crop 1024x500+0+0 +repage -strip \
    fastlane/metadata/android/en-US/images/featureGraphic.png
# The README's workout row, from the committed golden images.
goldens=app/src/test/screenshots
for theme in light dark; do
    magick "$goldens/WorkoutReps_$theme.png" -resize '540x960!' -strip ".github/readme/screens/work-$theme.png"
    magick "$goldens/WorkoutRest_$theme.png" -resize '540x960!' -strip ".github/readme/screens/recover-$theme.png"
    magick "$goldens/KalCairn_$theme.png" -crop 140x372+56+24 +repage -strip ".github/readme/cairn-$theme.png"
done
echo "update-screenshots: done; review the changed images with git status"
