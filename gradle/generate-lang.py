#!/usr/bin/env python3
"""Generates the full edition's translations from Minecraft 26.4 Snapshot 2's own language files.

Every key the mod defines (the keys of `en_us.json`) is mapped to the 26.4 key that carries the same
text there (KEY_MAP below). For each language code that both Minecraft 1.16.1 and 26.4 ship, the
26.4 translations of those keys are written to
`full/src/main/resources/assets/debughudbackport/lang/<code>.json`. A key that 26.4 itself does not
translate for a language is left out, so Minecraft falls back to the English text, as it does in
26.4. `en_us.json` is the hand-written source of the key list and is never touched.

Inputs (defaults suit the checkout after `./gradlew runSnapshotTestInstance`, which downloads
26.4 into `run/instances/.portablemc`):
  --portablemc  portablemc root holding `versions/` and `assets/` (default run/instances/.portablemc)
  --version     26.4 version id inside it (default 26.4-snapshot-2)
  --index-1161  1.16.1's asset index, which lists its language files (default: Loom's cached
                ~/.gradle/caches/fabric-loom/assets/indexes/1.16.1-1.16.json)

Only the Python standard library is used. The output is deterministic: rerunning it with the same
inputs rewrites byte-identical files.
"""

import argparse
import json
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LANG_DIR = ROOT / "full/src/main/resources/assets/debughudbackport/lang"

# Mod key -> 26.4 key. Each mod key is a verbatim copy of a 26.4 key, so the mapping is the
# identity; it is spelled out so that adding a mod key without naming its 26.4 counterpart fails.
KEY_MAP = {
    "debug.entry.always": "debug.entry.always",
    "debug.entry.overlay": "debug.entry.overlay",
    "debug.options.category.renderer": "debug.options.category.renderer",
    "debug.options.category.text": "debug.options.category.text",
    "debug.options.help": "debug.options.help",
    "debug.options.notAllowed.tooltip": "debug.options.notAllowed.tooltip",
    "debug.options.profile.default": "debug.options.profile.default",
    "debug.options.profile.performance": "debug.options.profile.performance",
    "debug.options.search": "debug.options.search",
    "debug.options.title": "debug.options.title",
    "debug.options.warning": "debug.options.warning",
    "options.debugGuiScale.tooltip": "options.debugGuiScale.tooltip",
    "options.debugGuiScale.unchanged": "options.debugGuiScale.unchanged",
    "options.generic_value": "options.generic_value",
}


def load_json(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--portablemc", type=Path, default=ROOT / "run/instances/.portablemc")
    parser.add_argument("--version", default="26.4-snapshot-2")
    parser.add_argument("--index-1161", type=Path,
                        default=Path.home() / ".gradle/caches/fabric-loom/assets/indexes/1.16.1-1.16.json")
    args = parser.parse_args()

    mod_english = load_json(LANG_DIR / "en_us.json")
    if set(mod_english) != set(KEY_MAP):
        sys.exit("KEY_MAP and en_us.json differ: %s" % sorted(set(mod_english) ^ set(KEY_MAP)))

    version_dir = args.portablemc / "versions" / args.version
    index_id = load_json(version_dir / (args.version + ".json"))["assetIndex"]["id"]
    objects = load_json(args.portablemc / "assets/indexes" / (index_id + ".json"))["objects"]
    with zipfile.ZipFile(version_dir / (args.version + ".jar")) as jar:
        english_264 = json.loads(jar.read("assets/minecraft/lang/en_us.json").decode("utf-8"))

    for mod_key, key_264 in KEY_MAP.items():
        if english_264.get(key_264) != mod_english[mod_key]:
            sys.exit("%s: English text differs from 26.4's %s: %r vs %r"
                     % (mod_key, key_264, mod_english[mod_key], english_264.get(key_264)))

    def codes(index_objects):
        prefix, suffix = "minecraft/lang/", ".json"
        return {k[len(prefix):-len(suffix)] for k in index_objects
                if k.startswith(prefix) and k.endswith(suffix)}

    codes_1161 = codes(load_json(args.index_1161)["objects"])
    shared = sorted(codes_1161 & codes(objects))

    for stale in LANG_DIR.glob("*.json"):
        if stale.stem != "en_us" and stale.stem not in shared:
            stale.unlink()

    untranslated = {}
    for code in shared:
        digest = objects["minecraft/lang/%s.json" % code]["hash"]
        translations = load_json(args.portablemc / "assets/objects" / digest[:2] / digest)
        out = {}
        for mod_key in sorted(KEY_MAP):
            value = translations.get(KEY_MAP[mod_key])
            if value is None:
                untranslated.setdefault(code, []).append(mod_key)
            else:
                out[mod_key] = value
        path = LANG_DIR / (code + ".json")
        if out:
            path.write_text(json.dumps(out, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        elif path.exists():
            path.unlink()

    print("languages in both 1.16.1 and 26.4: %d (plus en_us)" % len(shared))
    print("1.16.1 only (no 26.4 file): %s" % ", ".join(sorted(codes_1161 - set(shared))))
    for code, keys in sorted(untranslated.items()):
        print("%s: no 26.4 translation for %s (English fallback)" % (code, ", ".join(keys)))


if __name__ == "__main__":
    main()
