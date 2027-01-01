#!/usr/bin/env bash
# Usage: capture.sh <biome> <y> <yaw> <pitch> [label]
# Teleports the spectator camera in the running slot-8 client to the nearest <biome> (via
# /locatebiome, coordinates read back from the chat log) at height <y> facing <yaw>/<pitch>,
# clears chat, waits for chunks, and copies the F2 screenshot to /tmp/dhb-icon/raw/<label>.png.
# Use biome "here" to shoot from the current position, "sky" to look straight up from y.
set -euo pipefail
biome=$1; y=$2; yaw=$3; pitch=$4; label=${5:-$biome-$yaw-$pitch}
export DISPLAY=:98
G=/tmp/dhb-playtest/game-8
W=$(xdotool search --name Minecraft | head -1)
chat() { xdotool key --window "$W" t; sleep 0.6; xdotool type --window "$W" --delay 20 "$1"; xdotool key --window "$W" Return; sleep 1; }
if [ "$biome" = here ]; then
  chat "/tp @s ~ $y ~ $yaw $pitch"
else
  chat "/locatebiome minecraft:$biome"
  sleep 4
  line=$(grep "The nearest minecraft:$biome is at" "$G/logs/latest.log" | tail -1)
  coords=$(sed -E 's/.*is at \[(-?[0-9]+), ~, (-?[0-9]+)\].*/\1 \2/' <<<"$line")
  read -r x z <<<"$coords"
  [ -n "$x" ] || { echo "no location for $biome" >&2; exit 1; }
  chat "/tp @s $x $y $z $yaw $pitch"
fi
xdotool keydown --window "$W" F3; xdotool key --window "$W" d; xdotool keyup --window "$W" F3
sleep 9
mkdir -p /tmp/dhb-icon/raw
cp "$(/tmp/dhb-playtest/shot.sh 8)" "/tmp/dhb-icon/raw/$label.png"
echo "/tmp/dhb-icon/raw/$label.png"
