"""Checks the debug options screen sits on one column, from the geometry the client wrote.

Exits non-zero with the first violation, so the harness fails on the old layout.
"""
import json, sys

geo = json.load(open(sys.argv[1]))
screen = geo['guiWidth']
widgets = [w for w in geo['widgets'] if w['width'] > 0]
footers = [w for w in widgets if w['y'] >= geo['guiHeight'] - 33]
if len(footers) != 4:
    sys.exit("expected 4 footer buttons, found %d" % len(footers))
# The rows' content column: getRowLeft() adds 2 to the row box, and the content is rowWidth - 4
# (AbstractSelectionList.java:443-445, DebugOptionsScreen.contentWidth).
left = geo['guiWidth'] // 2 - 350 // 2 + 2
right = left + 350 - 4
first = min(w['x'] for w in footers)
last = max(w['x'] + w['width'] for w in footers)
if first != left or last != right:
    sys.exit("the footer spans %d..%d, the rows %d..%d" % (first, last, left, right))
for a, b in zip(footers, footers[1:]):
    gap = b['x'] - (a['x'] + a['width'])
    if gap != 4:
        sys.exit("gap before '%s' is %d px, expected 4" % (b['message'], gap))
print("footer on the row column: %d..%d, 4 px gaps, %d buttons" % (first, last, len(footers)))
