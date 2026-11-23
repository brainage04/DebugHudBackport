#!/usr/bin/env python3
"""Checks the debug options footer fits every shipped language.

1.16.1 draws a button label with `drawCenteredString` and no scissor
(`AbstractWidget.java:114`), so a label wider than its button spills into the 4 px gap and over
its neighbour. This script computes each footer button's width the way `DebugOptionsScreen.init`
does, and fails if any label is wider than the button that draws it, or if two adjacent labels
overlap.

Widths come from the 1.16.1 font, not from a render: the bitmap atlases give
`(int)(0.5 + q * f) + 1` (`BitmapProvider.java:118-121`), the unicode fallback gives
`(right - left) / 2 + 1` (`LegacyUnicodeBitmapsProvider.java:247`), and a space is 4
(`FontSet.java:29`). The model reproduces the en_us screenshot: "Default profile" 74 px and
"Performance profile" 103 px, against 73 and 102 px of ink.

Inputs (defaults suit the checkout):
  --lang-dir   the mod's language files (default full/src/main/resources/assets/debughudbackport/lang)
  --assets     a directory holding `assets/minecraft/textures/font/*.png` and
               `assets/minecraft/font/glyph_sizes.bin` from the 1.16.1 client jar
               (default: the Loom cache, else the merged jar)

Exits non-zero with the first violation, so the harness fails on the old layout.
"""

import argparse
import glob
import re
import json
import os
import struct
import sys
import zipfile
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SCREEN = ROOT / "full/src/main/java/io/github/brainage04/debughudbackport/screen/DebugOptionsScreen.java"

ASCII = list(range(0, 256))
ACCENTED = list(range(0xC0, 0x180))
NONLATIN = list(range(0x400, 0x460)) + list(range(0x490, 0x500))


def read_png(path):
    data = open(path, "rb").read()
    pos, idat, width, height, colour_type = 8, b"", 0, 0, 0
    while pos < len(data):
        length = struct.unpack(">I", data[pos:pos + 4])[0]
        kind = data[pos + 4:pos + 8]
        chunk = data[pos + 8:pos + 8 + length]
        if kind == b"IHDR":
            width, height, _, colour_type = struct.unpack(">IIBB", chunk[:10])
        elif kind == b"IDAT":
            idat += chunk
        elif kind == b"IEND":
            break
        pos += 12 + length
    raw = zlib.decompress(idat)
    channels = {0: 1, 2: 3, 3: 1, 4: 2, 6: 4}[colour_type]
    stride = width * channels
    out = bytearray(height * stride)
    previous = bytearray(stride)
    p = 0
    for y in range(height):
        filter_type = raw[p]
        p += 1
        line = bytearray(raw[p:p + stride])
        p += stride
        if filter_type == 1:
            for i in range(channels, stride):
                line[i] = (line[i] + line[i - channels]) & 255
        elif filter_type == 2:
            for i in range(stride):
                line[i] = (line[i] + previous[i]) & 255
        elif filter_type == 3:
            for i in range(stride):
                left = line[i - channels] if i >= channels else 0
                line[i] = (line[i] + ((left + previous[i]) >> 1)) & 255
        elif filter_type == 4:
            for i in range(stride):
                left = line[i - channels] if i >= channels else 0
                up = previous[i]
                up_left = previous[i - channels] if i >= channels else 0
                estimate = left + up - up_left
                da, db, dc = abs(estimate - left), abs(estimate - up), abs(estimate - up_left)
                nearest = left if (da <= db and da <= dc) else (up if db <= dc else up_left)
                line[i] = (line[i] + nearest) & 255
        out[y * stride:(y + 1) * stride] = line
        previous = line
    return width, height, channels, bytes(out)


def bitmap_advances(path, codepoints):
    width, height, channels, pixels = read_png(path)
    cell_width, cell_height = width // 16, height // 16
    scale = cell_height / (height // 16)
    advances = {}
    for index, codepoint in enumerate(codepoints):
        if codepoint in (0, 32):
            continue
        column, row = index % 16, index // 16
        rightmost = 0
        for m in range(cell_width - 1, -1, -1):
            hit = False
            for o in range(cell_height):
                x = column * cell_width + m
                y = row * cell_height + o
                if pixels[(y * width + x) * channels + (channels - 1)] != 0:
                    hit = True
                    break
            if hit:
                rightmost = m + 1
                break
        advances[codepoint] = int(0.5 + rightmost * scale) + 1
    return advances


def load_font(assets):
    advances = {}
    advances.update(bitmap_advances(assets / "textures/font/ascii.png", ASCII))
    advances.update(bitmap_advances(assets / "textures/font/accented.png", ACCENTED))
    advances.update(bitmap_advances(assets / "textures/font/nonlatin_european.png", NONLATIN))
    sizes = (assets / "font/glyph_sizes.bin").read_bytes()

    def width(text):
        total = 0
        for character in text:
            codepoint = ord(character)
            if codepoint == 32:
                total += 4
                continue
            advance = advances.get(codepoint)
            if advance is None:
                packed = sizes[codepoint] if codepoint < len(sizes) else 0
                left, right = packed >> 4, packed & 0xF
                advance = (right - left) // 2 + 1 if packed and left <= right else 6
            total += advance
        return total

    return width


def find_assets(explicit):
    if explicit:
        return Path(explicit)
    cache = Path.home() / ".gradle/caches/fabric-loom"
    for jar in sorted(cache.glob("1.16.1/*.jar")) + sorted(cache.glob("minecraftMaven/**/minecraft-merged-1.16.1*.jar")):
        try:
            with zipfile.ZipFile(jar) as archive:
                if "assets/minecraft/font/glyph_sizes.bin" in archive.namelist():
                    target = ROOT / "build/gridlines-font"
                    for name in ("textures/font/ascii.png", "textures/font/accented.png",
                                 "textures/font/nonlatin_european.png", "font/glyph_sizes.bin"):
                        member = "assets/minecraft/" + name
                        out = target / name
                        out.parent.mkdir(parents=True, exist_ok=True)
                        out.write_bytes(archive.read(member))
                    return target
        except (zipfile.BadZipFile, KeyError):
            continue
    sys.exit("no 1.16.1 client jar with font assets; pass --assets")


def read_layout():
    """The constants and the shrink rule, read from the screen under test."""
    source = SCREEN.read_text()
    constants = {}
    for name, value in re.findall(r"private static final int (\w+) = (\d+);", source):
        constants[name] = int(value)
    # The old code floors a profile button at PROFILE_BUTTON_MIN_WIDTH; the fix floors it at its label.
    floors_at_min = "Math.max(PROFILE_BUTTON_MIN_WIDTH, defaultWidth - share)" in source
    two_rows = "FOOTER_HEIGHT_TWO_ROWS" in source
    return constants, floors_at_min, two_rows


def footer_widths(width, default_label, performance_label, layout):
    constants, floors_at_min, two_rows = layout
    row_width = constants["ROW_WIDTH"]
    gap = constants["FOOTER_GAP"]
    done = constants["DONE_WIDTH"]
    caption_floor = constants["GUI_SCALE_MIN_WIDTH"]
    padding = constants.get("PROFILE_BUTTON_PADDING", 12)
    content = row_width - 4
    default_width = width(default_label) + padding
    performance_width = width(performance_label) + padding
    if floors_at_min:
        default_width = max(constants["PROFILE_BUTTON_MIN_WIDTH"], default_width)
        performance_width = max(constants["PROFILE_BUTTON_MIN_WIDTH"], performance_width)
    gui_scale_width = max(caption_floor, content - default_width - performance_width - gap * 3 - done)
    overflow = default_width + performance_width + gui_scale_width + gap * 3 + done - content
    if overflow > 0:
        share = overflow // 2
        if floors_at_min:
            floor = constants["PROFILE_BUTTON_MIN_WIDTH"]
            default_width = max(floor, default_width - share)
            performance_width = max(floor, performance_width - (overflow - share))
        else:
            default_width -= min(default_width - width(default_label), share)
            performance_width -= min(performance_width - width(performance_label), overflow - share)
        gui_scale_width = content - default_width - performance_width - gap * 3 - done
    if two_rows and gui_scale_width < caption_floor:
        default_width = (content - gap) // 2
        performance_width = content - gap - default_width
        gui_scale_width = content - gap - done
    return default_width, performance_width, gui_scale_width


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--lang-dir", default=str(ROOT / "full/src/main/resources/assets/debughudbackport/lang"))
    parser.add_argument("--assets")
    args = parser.parse_args()

    width = load_font(find_assets(args.assets))
    layout = read_layout()
    base = json.load(open(os.path.join(args.lang_dir, "en_us.json")))

    def translate(table, key):
        value = table.get(key)
        if value is None:
            value = base.get(key)
        return value if value is not None else ""

    failures = []
    checked = 0
    for path in sorted(glob.glob(os.path.join(args.lang_dir, "*.json"))):
        code = os.path.basename(path)[:-5]
        table = json.load(open(path))
        default_label = translate(table, "debug.options.profile.default")
        performance_label = translate(table, "debug.options.profile.performance")
        default_width, performance_width, gui_scale_width = footer_widths(
            width, default_label, performance_label, layout)
        checked += 1
        for label, button in ((default_label, default_width), (performance_label, performance_width)):
            if width(label) > button:
                failures.append("%s: '%s' is %d px in a %d px button" % (code, label, width(label), button))
        if gui_scale_width < 0:
            failures.append("%s: the caption has %d px" % (code, gui_scale_width))
        # Adjacent labels: the profile buttons are 4 px apart, so their labels must not meet.
        if width(default_label) + width(performance_label) > default_width + performance_width + layout[0]["FOOTER_GAP"]:
            failures.append("%s: the two profile labels overlap" % code)

    if failures:
        print("\n".join(failures[:20]))
        languages = sorted({line.split(":")[0] for line in failures})
        sys.exit("%d of %d languages put a label outside its button" % (len(languages), checked))
    print("every label fits its button in %d languages" % checked)


if __name__ == "__main__":
    main()
