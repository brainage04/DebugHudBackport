#!/usr/bin/env bash
# Usage: compose.sh <raw.png> <out-prefix> [clock-frame]
# Crops the top-right 256x256 GUI pixels of a 512x512 GUI-scale-1 capture and enlarges it
# with nearest-neighbour scaling to <out-prefix>-1024.png (4x) and <out-prefix>-512.png (2x).
# Also writes <out-prefix>-speedrun-1024.png: the same icon with the vanilla 1.16.1 clock item
# (textures/item/clock_<frame>.png, default 00) enlarged 16x, 16 px from the left edge and
# vertically centred.
set -euo pipefail
raw=$1; out=$2; frame=${3:-00}
clock=$(cd "$(dirname "$0")" && pwd)/assets/clock_$frame.png
nix shell nixpkgs#imagemagick --command bash -c "
  magick '$raw' -crop 256x256+256+0 +repage -filter point -resize 400% -strip '$out-1024.png' &&
  magick '$raw' -crop 256x256+256+0 +repage -filter point -resize 200% -strip '$out-512.png' &&
  magick '$out-1024.png' \\( '$clock' -filter point -resize 1600% \\) -gravity west -geometry +16+0 -composite -strip '$out-speedrun-1024.png'
"
