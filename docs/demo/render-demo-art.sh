#!/usr/bin/env bash
# SVG -> JPEG with a headless Chromium browser and Pillow.
# Usage: node make-demo-art.mjs && BROWSER=/path/to/chrome ./render-demo-art.sh
set -euo pipefail
cd "$(dirname "$0")"
BROWSER="${BROWSER:-google-chrome}"
T="${TMP_ART:-/tmp/easyhome-art}"
mkdir -p "$T" photos
cp svg/*.svg "$T/"
for f in svg/*.svg; do
  n=$(basename "$f" .svg)
  case $n in album*) s=1080,1350 ;; *) s=920,920 ;; esac
  "$BROWSER" --headless=new --disable-gpu --hide-scrollbars --user-data-dir="$T/profile" \
    --window-size=$s --screenshot="$T/$n.png" "file:///${T#/}/$n.svg" >/dev/null 2>&1
  python3 -c "import sys; from PIL import Image; Image.open(sys.argv[1]).convert('RGB').save(sys.argv[2], quality=88)" "$T/$n.png" "photos/$n.jpg"
done
