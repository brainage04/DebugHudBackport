#!/usr/bin/env bash
# Runs inside the nomad-heavy job on the node: Xvfb, the game, and the bridge all here.
set -uo pipefail
OUT="$PWD/build/gridlines"
rm -rf "$OUT"; mkdir -p "$OUT"
mkdir -p "$OUT/instance"
# A fresh game directory: the world is copied in by the run task's own prepare step, and the options are ours.
printf 'tutorialStep:none\nonboardAccessibility:false\nskipMultiplayerWarning:true\nfullscreen:false\nguiScale:2\npauseOnLostFocus:false\n' > "$OUT/instance/options.txt"
# The repo's own instance task generates the world, copies it in, adds the mods and starts the bridge.

DISP=:97
Xvfb $DISP -screen 0 1280x720x24 >/dev/null 2>&1 &
XVFB=$!
sleep 2
export DISPLAY=$DISP

./gradlew --no-daemon --console=plain :full:runTestInstance > "$OUT/game.log" 2>&1 &
GAME=$!

GAMEDIR=run/instances/full
for i in $(seq 1 200); do
  [ -f "$GAMEDIR/test-instance-bridge.port" ] && break
  sleep 2
done
if [ ! -f "$GAMEDIR/test-instance-bridge.port" ]; then
  echo "no bridge port after 400s"; tail -30 "$OUT/game.log"; kill $GAME $XVFB 2>/dev/null; exit 1
fi
echo "bridge port: $(cat "$GAMEDIR/test-instance-bridge.port")"

# F3+F6 opens the debug options screen; the window is the only one on this display.
sleep 25
XDOTOOL=$(command -v xdotool || echo /run/current-system/sw/bin/xdotool)
if [ ! -x "$XDOTOOL" ]; then echo "no xdotool"; kill $GAME $XVFB 2>/dev/null; exit 1; fi
"$XDOTOOL" search --onlyvisible --name "." 2>/dev/null | head -1 | xargs -r -I{} "$XDOTOOL" windowactivate --sync {} 2>/dev/null
sleep 1
# F3 must be held while F6 goes down, with a gap so the game sees the modifier first.
"$XDOTOOL" keydown F3
sleep 1
"$XDOTOOL" keydown F6
sleep 1
"$XDOTOOL" keyup F6
sleep 1
"$XDOTOOL" keyup F3
sleep 4

python3 - "$OUT" "$GAMEDIR" <<'PY'
import socket, sys, pathlib
out = pathlib.Path(sys.argv[1])
port = int((pathlib.Path(sys.argv[2]) / 'test-instance-bridge.port').read_text().strip())
def send(req):
    s = socket.create_connection(('127.0.0.1', port), 40)
    s.sendall((req + '\n').encode())
    r = s.recv(8192).decode().strip()
    s.close()
    return r
for req in (f'screenshot {out}/screen.png', f'geometry {out}/geometry.json', f'f3text {out}/f3.txt'):
    print(req, '->', send(req))
# The two languages the review named: ga_ie has the widest default label, ru_ru the widest performance one.
for code in ('ga_ie', 'ru_ru'):
    print('language', code, '->', send(f'language {code}'))
    print('screenshot', '->', send(f'screenshot {out}/screen-{code}.png'))
    print('geometry', '->', send(f'geometry {out}/geometry-{code}.json'))
PY

python3 .gridlines/check.py "$OUT/geometry.json"
CHECK=$?
# Every footer label must fit its button in every shipped language; this is the check the P1 regression
# needed, and it fails on bd86e19.
python3 .gridlines/check-labels.py || CHECK=1
kill $GAME 2>/dev/null
sleep 3
kill $XVFB 2>/dev/null
echo "inner done"
exit $CHECK
