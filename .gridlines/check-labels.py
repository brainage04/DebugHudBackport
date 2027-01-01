#!/usr/bin/env python3
"""Checks the debug options footer fits every shipped language.

1.16.1 draws a button label with `drawCenteredString` and no scissor
(`AbstractWidget.java:114`), so a label wider than its button spills into the 4 px gap and over
its neighbour. This script computes each footer button's width the way `DebugOptionsScreen.init`
does, and fails if any label is wider than the button that draws it, or if two adjacent labels
overlap. It also fails if en_us's default caption, "GUI Scale: Auto", scrolls: the screen draws the
caption 2 px inside each edge of its button and scrolls it when it is wider than that.

Widths come from the 1.16.1 font, not from a render. The providers, their codepoints and their
declared cell heights are read from `font/default.json`; each bitmap glyph's advance is
`(int)(0.5 + q * f) + 1` with `f = height / cellHeight` (`BitmapProvider.java:118-121`), where `q`
is the rightmost column with non-zero alpha. `accented.png` and `nonlatin_european.png` are
palette images, so alpha is the `tRNS` entry for the pixel's palette index, not the index itself.
The unicode fallback gives `(right - left) / 2 + 1` (`LegacyUnicodeBitmapsProvider.java:247`), and
a space is 4 (`FontSet.java:29`).

The model is pinned to three renders, each 1 px under the ink because the last glyph's right side
bearing is not drawn: en_us "Default profile" 74 against 73, "Performance profile" 103 against 102;
ga_ie "Próifíl réamhshocraithe" 119 against 118, "Próifíl feidhmíochta" 97 against 96; ru_ru
"По умолчанию" 72 against 71, "Отладка быстродействия" 132 against 131.

Inputs (defaults suit the checkout):
  --lang-dir   the mod's language files (default full/src/main/resources/assets/debughudbackport/lang)
  --assets     a directory holding `textures/font/*.png`, `font/default.json`,
               `font/glyph_sizes.bin` and `lang/en_us.json` from the 1.16.1 client jar's
               `assets/minecraft/` (default: extracted from the Loom cache)
  --loom-cache the Loom cache holding the 1.16.1 client jar (default ~/.gradle/caches/fabric-loom)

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

# The providers, in the order font/default.json lists them. The first provider that has a glyph wins: FontManager
# reads them last to first (FontManager.java:78), reverses that list (:173), and FontSet.getRaw returns the first
# provider with the glyph (FontSet.java:102-109).
FONT_JSON = "font/default.json"


def read_png(path):
    data = open(path, "rb").read()
    pos, idat, width, height, colour_type = 8, b"", 0, 0, 0
    palette, transparency = None, None
    while pos < len(data):
        length = struct.unpack(">I", data[pos:pos + 4])[0]
        kind = data[pos + 4:pos + 8]
        chunk = data[pos + 8:pos + 8 + length]
        if kind == b"IHDR":
            width, height, _, colour_type = struct.unpack(">IIBB", chunk[:10])
        elif kind == b"PLTE":
            palette = chunk
        elif kind == b"tRNS":
            transparency = chunk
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
    return width, height, colour_type, channels, bytes(out), palette, transparency


def alpha_at(colour_type, channels, pixels, palette, transparency, x, y, width):
    """The pixel's alpha, which for a palette image is the tRNS entry for its index."""
    offset = (y * width + x) * channels
    if colour_type == 3:
        index = pixels[offset]
        if transparency is None:
            return 255
        return transparency[index] if index < len(transparency) else 255
    if colour_type == 6:
        return pixels[offset + 3]
    if colour_type == 4:
        return pixels[offset + 1]
    return 255 if pixels[offset] != 0 else 0


def bitmap_advances(path, codepoints, declared_height, columns):
    width, height, colour_type, channels, pixels, palette, transparency = read_png(path)
    # BitmapProvider: cell width = image width / the row's length, cell height = image height / rows.
    cell_width = width // columns
    cell_height = height // (len(codepoints) // columns)
    # BitmapProvider: f = declared height / cell height, advance = (int)(0.5 + q * f) + 1.
    scale = declared_height / cell_height
    advances = {}
    for index, codepoint in enumerate(codepoints):
        if codepoint in (0, 32):
            continue
        column, row = index % columns, index // columns
        rightmost = 0
        for m in range(cell_width - 1, -1, -1):
            hit = False
            for o in range(cell_height):
                x = column * cell_width + m
                y = row * cell_height + o
                if alpha_at(colour_type, channels, pixels, palette, transparency, x, y, width) != 0:
                    hit = True
                    break
            if hit:
                rightmost = m + 1
                break
        advances[codepoint] = int(0.5 + rightmost * scale) + 1
    return advances


def load_font(assets):
    """Every bitmap provider font/default.json declares, then the unicode fallback."""
    definition = json.loads((assets / FONT_JSON).read_text())
    advances = {}
    for provider in definition["providers"]:
        if provider["type"] != "bitmap":
            continue
        name = provider["file"].split("/")[-1]
        codepoints = [ord(character) for row in provider["chars"] for character in row]
        columns = len(provider["chars"][0])
        # BitmapProvider.java:68 defaults the height to 8.
        declared = provider.get("height", 8)
        for codepoint, advance in bitmap_advances(assets / "textures/font" / name, codepoints, declared, columns).items():
            advances.setdefault(codepoint, advance)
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


def find_assets(explicit, loom_cache):
    if explicit:
        return Path(explicit)
    cache = Path(loom_cache)
    for jar in sorted(cache.glob("1.16.1/*.jar")) + sorted(cache.glob("minecraftMaven/**/minecraft-merged-1.16.1*.jar")):
        try:
            with zipfile.ZipFile(jar) as archive:
                if "assets/minecraft/font/glyph_sizes.bin" in archive.namelist():
                    target = ROOT / "build/gridlines-font"
                    for name in ("textures/font/ascii.png", "textures/font/accented.png",
                                 "textures/font/nonlatin_european.png", "font/glyph_sizes.bin",
                                 "font/default.json", "lang/en_us.json"):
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
    # The column the footer is laid out over, read from the code: bd86e19 used the 350 px row box,
    # the fix uses the rows' content column (rowWidth - 4).
    if "contentWidth(ROW_WIDTH)" in source:
        column = constants["ROW_WIDTH"] - 4
    else:
        column = constants["ROW_WIDTH"]
    return constants, floors_at_min, two_rows, column


def footer_widths(width, default_label, performance_label, layout):
    constants, floors_at_min, two_rows, content = layout
    gap = constants["FOOTER_GAP"]
    done = constants["DONE_WIDTH"]
    caption_floor = constants["GUI_SCALE_MIN_WIDTH"]
    padding = constants.get("PROFILE_BUTTON_PADDING", 12)
    default_width = width(default_label) + padding
    performance_width = width(performance_label) + padding
    if floors_at_min:
        default_width = max(constants["PROFILE_BUTTON_MIN_WIDTH"], default_width)
        performance_width = max(constants["PROFILE_BUTTON_MIN_WIDTH"], performance_width)
    # The code's order: the caption takes the remainder; if that is under its floor, the profile buttons give
    # back padding only, never their labels; a caption still under its floor moves the footer to two rows.
    gui_scale_width = content - default_width - performance_width - gap * 3 - done
    if gui_scale_width < caption_floor:
        shortfall = caption_floor - gui_scale_width
        if floors_at_min:
            floor = constants["PROFILE_BUTTON_MIN_WIDTH"]
            share = shortfall // 2
            default_width = max(floor, default_width - share)
            performance_width = max(floor, performance_width - (shortfall - share))
        else:
            default_slack = default_width - width(default_label)
            performance_slack = performance_width - width(performance_label)
            from_default = min(default_slack, shortfall // 2)
            from_performance = min(performance_slack, shortfall - from_default)
            from_default = min(default_slack, shortfall - from_performance)
            default_width -= from_default
            performance_width -= from_performance
        gui_scale_width = content - default_width - performance_width - gap * 3 - done
    two_row_footer = two_rows and gui_scale_width < caption_floor
    if two_row_footer:
        default_width = (content - gap) // 2
        performance_width = content - gap - default_width
        gui_scale_width = content - gap - done
    return default_width, performance_width, gui_scale_width, two_row_footer


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--lang-dir", default=str(ROOT / "full/src/main/resources/assets/debughudbackport/lang"))
    parser.add_argument("--assets")
    parser.add_argument("--loom-cache", default=str(Path.home() / ".gradle/caches/fabric-loom"))
    args = parser.parse_args()

    assets = find_assets(args.assets, args.loom_cache)
    width = load_font(assets)
    layout = read_layout()
    base = json.load(open(os.path.join(args.lang_dir, "en_us.json")))
    vanilla = json.loads((assets / "lang/en_us.json").read_text())
    # The caption is options.generic_value over vanilla's options.guiScale and options.guiScale.auto.
    caption = base["options.generic_value"] % (vanilla["options.guiScale"], vanilla["options.guiScale.auto"])

    def translate(table, key):
        value = table.get(key)
        if value is None:
            value = base.get(key)
        return value if value is not None else ""

    failures = []
    checked = 0
    two_row_languages = 0
    for path in sorted(glob.glob(os.path.join(args.lang_dir, "*.json"))):
        code = os.path.basename(path)[:-5]
        table = json.load(open(path))
        default_label = translate(table, "debug.options.profile.default")
        performance_label = translate(table, "debug.options.profile.performance")
        default_width, performance_width, gui_scale_width, two_row_footer = footer_widths(
            width, default_label, performance_label, layout)
        checked += 1
        two_row_languages += two_row_footer
        if code == "en_us" and width(caption) > gui_scale_width - 4:
            failures.append("en_us: '%s' is %d px, and its %d px button shows %d px without scrolling"
                            % (caption, width(caption), gui_scale_width, gui_scale_width - 4))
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
        sys.exit("the footer fails in %d of %d languages" % (len(languages), checked))
    print("every label fits its button in %d languages, %d of them on two rows" % (checked, two_row_languages))


if __name__ == "__main__":
    main()
