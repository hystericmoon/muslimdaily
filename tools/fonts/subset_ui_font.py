#!/usr/bin/env python3
"""Rebuild the subset Latin UI font (Google Sans Flex) from the original upstream file.

Usage:
  python -m venv .venv-fonts && .venv-fonts/bin/pip install fonttools brotli
  .venv-fonts/bin/python tools/fonts/subset_ui_font.py ORIGINAL.ttf [--out PATH] [--check-only]

ORIGINAL.ttf is the unmodified GoogleSansFlex variable TTF (version 5.000, see docs/fonts.md).
Steps: pin opsz/wdth/ROND/slnt at their defaults and limit wght to 400..700 (the only axis
and range the app uses, see design/.../theme/Type.kt), then subset to Latin blocks plus every
character found in the app's strings and content. The OFL permits modification; the name
table keeps the copyright/licence records (no reserved-name rename: see docs/fonts.md).
"""
import io, argparse, glob, json, re, sys, os
import xml.etree.ElementTree as ET
from fontTools.ttLib import TTFont
from fontTools.varLib import instancer
from fontTools import subset

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DEFAULT_OUT = os.path.join(ROOT, "design/src/main/res/font/haho_google_sans_flex.ttf")

# Unicode ranges always kept.
RANGES = [
    (0x0020, 0x007E),  # Basic Latin
    (0x00A0, 0x00FF),  # Latin-1 Supplement
    (0x0100, 0x017F),  # Latin Extended-A
    (0x0180, 0x024F),  # Latin Extended-B
    (0x02B0, 0x02FF),  # Modifier letters (ʿ ʾ ʻ ʼ and friends)
    (0x0300, 0x036F),  # Combining diacritics (dots below, macrons)
    (0x1E00, 0x1EFF),  # Latin Extended Additional (ḥ ṣ ḍ ṭ ẓ)
    (0x2000, 0x206F),  # General punctuation
    (0x2070, 0x209F),  # Super/subscripts
    (0x20A0, 0x20CF),  # Currency
    (0x2190, 0x21FF),  # Arrows
    (0x2212, 0x2212),
    (0x2022, 0x2022),
]


def scan_chars():
    """Every non-Arabic character the app can show in the Latin UI font."""
    texts = []
    for p in glob.glob(os.path.join(ROOT, "*/src/main/res/values*/strings.xml")):
        for el in ET.parse(p).getroot().iter():
            if el.text:
                texts.append(el.text)
            texts.extend(el.attrib.values())
    for name in ("duas.json", "rawatib.json", "taxonomy.json"):
        p = os.path.join(ROOT, "content", name)
        if os.path.exists(p):
            def walk(o, key=None):
                if isinstance(o, dict):
                    for k, v in o.items():
                        if k != "arabic":  # Arabic uses its own fonts
                            walk(v, k)
                elif isinstance(o, list):
                    for v in o:
                        walk(v, key)
                elif isinstance(o, str):
                    texts.append(o)
            walk(json.load(open(p, encoding="utf-8")))
    chars = set("".join(texts))
    # Arabic script, format controls and whitespace are handled elsewhere.
    def needs_glyph(c):
        cp = ord(c)
        if c.isspace() or cp < 0x20:
            return False
        if 0x0600 <= cp <= 0x06FF or 0x0750 <= cp <= 0x077F or 0xFB50 <= cp <= 0xFEFF:
            return False
        if cp in (0x200B, 0x200C, 0x200D, 0x200E, 0x200F, 0x202A, 0x202B, 0x202C, 0xFEFF):
            return False
        return True
    return {c for c in chars if needs_glyph(c)}


def build(src, out, needed):
    f = TTFont(src)
    f = instancer.instantiateVariableFont(
        f, {"opsz": 18, "wdth": 100, "ROND": 0, "slnt": 0, "wght": (400, 400, 700)}
    )
    # Round-trip so the subsetter sees a clean font (instancer leaves lazy glyph tables).
    buf = io.BytesIO()
    f.save(buf)
    buf.seek(0)
    f = TTFont(buf)
    unicodes = {ord(c) for c in needed}
    for a, b in RANGES:
        unicodes.update(range(a, b + 1))
    opts = subset.Options()
    opts.layout_features = ["*"]
    opts.name_IDs = ["*"]
    opts.name_legacy = True
    opts.notdef_outline = True
    opts.glyph_names = False
    opts.hinting = False
    opts.drop_tables += ["DSIG"]
    s = subset.Subsetter(opts)
    s.populate(unicodes=unicodes)
    s.subset(f)
    f.save(out)


def check(path, needed, original=None):
    """Fail only if the subset lost a glyph the original had. Characters the upstream font
    never had are listed for information (Android falls back to a system font for them)."""
    f = TTFont(path)
    cmap = f.getBestCmap()
    missing = sorted(c for c in needed if ord(c) not in cmap)
    axes = [(a.axisTag, a.minValue, a.defaultValue, a.maxValue) for a in f["fvar"].axes]
    print(f"{path}: {os.path.getsize(path)} bytes, {len(f.getGlyphOrder())} glyphs, axes {axes}")
    print(f"scanned {len(needed)} distinct characters")
    fmt = lambda cs: " ".join("U+%04X %r" % (ord(c), c) for c in cs) or "none"
    if original:
        ocmap = TTFont(original).getBestCmap()
        lost = [c for c in missing if ord(c) in ocmap]
        never = [c for c in missing if ord(c) not in ocmap]
        print(f"lost by subsetting (must be none): {fmt(lost)}")
        print(f"not in upstream font either (system fallback, unchanged): {fmt(never)}")
        return not lost
    print(f"missing: {fmt(missing)}")
    return not missing


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("original", nargs="?")
    ap.add_argument("--out", default=DEFAULT_OUT)
    ap.add_argument("--check-only", action="store_true")
    a = ap.parse_args()
    needed = scan_chars()
    if not a.check_only:
        if not a.original:
            ap.error("ORIGINAL.ttf required")
        build(a.original, a.out, needed)
    sys.exit(0 if check(a.out, needed, a.original) else 1)
