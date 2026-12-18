#!/usr/bin/env python3
"""Subset the six bundled Arabic fonts without changing how any Arabic renders.

Usage:
  pip install fonttools brotli            (add uharfbuzz pillow for --verify)
  python tools/fonts/subset_arabic_fonts.py ORIG_DIR [--out DIR] [--verify]

ORIG_DIR holds the unmodified fonts under their res/font names (amiri_regular.ttf, ...). The
originals are in git history: `git show <commit before the subset>:app/src/main/res/font/NAME.ttf`.
Kept: the full Arabic blocks, Basic Latin, general punctuation, format controls, dotted circle,
plus every character in content/*.json and the strings.xml files. ALL OpenType features and
scripts are kept (Qur'anic marks need mark/mkmk/ccmp/liga/calt), hinting is kept, variable
axes are untouched. Only glyphs for scripts the app never draws (Latin Extended, Cyrillic,
Greek, ...) are dropped.
--verify shapes every distinct Arabic string in content/*.json with original and subset
(uharfbuzz): no .notdef, identical clusters/advances/offsets, and a pixel comparison of a sample.
"""
import argparse, glob, json, os, random, sys
import xml.etree.ElementTree as ET
from fontTools.ttLib import TTFont
from fontTools import subset

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
FONT_DIR = os.path.join(ROOT, "app/src/main/res/font")
NAMES = ["amiri_bold", "amiri_quran", "amiri_regular", "noto_naskh_arabic",
         "noto_sans_arabic", "scheherazade_new"]
RANGES = [(0x0600, 0x06FF), (0x0750, 0x077F), (0x08A0, 0x08FF), (0xFB50, 0xFDFF),
          (0xFE70, 0xFEFF), (0x0020, 0x007E), (0x00A0, 0x00A0), (0x2000, 0x206F),
          (0x25CC, 0x25CC), (0x200C, 0x200F)]


def texts():
    out = []
    for p in glob.glob(os.path.join(ROOT, "*/src/main/res/values*/strings.xml")):
        for el in ET.parse(p).getroot().iter():
            if el.text:
                out.append(el.text)
    return out


def arabic_strings():
    found = set()
    def walk(o, key=None):
        if isinstance(o, dict):
            for k, v in o.items():
                walk(v, k)
        elif isinstance(o, list):
            for v in o:
                walk(v, key)
        elif isinstance(o, str) and any(0x0600 <= ord(c) <= 0x06FF for c in o):
            found.add(o)
    for p in sorted(glob.glob(os.path.join(ROOT, "content", "*.json"))):
        walk(json.load(open(p, encoding="utf-8")))
    return sorted(found)


def wanted_codepoints():
    cps = set()
    for a, b in RANGES:
        cps.update(range(a, b + 1))
    for t in texts() + arabic_strings():
        cps.update(ord(c) for c in t)
    return cps


def build(src, out, cps):
    f = TTFont(src)
    o = subset.Options()
    o.layout_features = ["*"]
    o.layout_scripts = ["*"]
    o.name_IDs = ["*"]
    o.name_legacy = True
    o.name_languages = ["*"]
    o.notdef_outline = True
    o.glyph_names = False
    o.hinting = True
    o.legacy_kern = True
    o.drop_tables += ["DSIG"]
    s = subset.Subsetter(o)
    s.populate(unicodes=cps)
    s.subset(f)
    f.save(out)


def verify(orig_dir, out_dir):
    import uharfbuzz as hb
    from PIL import Image, ImageChops, ImageDraw, ImageFont
    strings = arabic_strings()
    print(f"{len(strings)} distinct Arabic strings")
    ok = True
    rnd = random.Random(1)
    sample = rnd.sample(strings, min(50, len(strings)))
    for name in NAMES:
        po, ps = os.path.join(orig_dir, name + ".ttf"), os.path.join(out_dir, name + ".ttf")
        fo, fs = hb.Font(hb.Face(open(po, "rb").read())), hb.Font(hb.Face(open(ps, "rb").read()))
        wghts = [None]
        if "fvar" in TTFont(po):
            wghts = [400, 700]
        notdef = diff = 0
        for w in wghts:
            if w:
                fo.set_variations({"wght": w}); fs.set_variations({"wght": w})
            for t in strings:
                res = []
                for ft in (fo, fs):
                    b = hb.Buffer(); b.add_str(t); b.guess_segment_properties()
                    hb.shape(ft, b)
                    res.append([(i.cluster, p.x_advance, p.y_advance, p.x_offset, p.y_offset)
                                for i, p in zip(b.glyph_infos, b.glyph_positions)])
                    if ft is fs:
                        notdef += sum(1 for i in b.glyph_infos if i.codepoint == 0)
                if res[0] != res[1]:
                    diff += 1
        # pixel compare via Pillow+Raqm at 40px
        pix = 0
        for t in sample:
            imgs = []
            for p in (po, ps):
                ft = ImageFont.truetype(p, 40, layout_engine=ImageFont.Layout.RAQM)
                im = Image.new("L", (1800, 120), 255)
                ImageDraw.Draw(im).text((10, 20), t[:60], font=ft, fill=0, language="ar")
                imgs.append(im)
            if ImageChops.difference(*imgs).getbbox():
                pix += 1
        print(f"{name}: shaped {len(strings) * len(wghts)} runs, notdef={notdef}, "
              f"shaping diffs={diff}, pixel diffs={pix}/{len(sample)}")
        ok &= notdef == 0 and diff == 0 and pix == 0
    return ok


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("orig_dir")
    ap.add_argument("--out", default=FONT_DIR)
    ap.add_argument("--verify", action="store_true")
    a = ap.parse_args()
    cps = wanted_codepoints()
    for n in NAMES:
        src, dst = os.path.join(a.orig_dir, n + ".ttf"), os.path.join(a.out, n + ".ttf")
        before = os.path.getsize(src)
        build(src, dst, cps)
        print(f"{n}: {before} -> {os.path.getsize(dst)} bytes")
    if a.verify and not verify(a.orig_dir, a.out):
        sys.exit("VERIFY FAILED")
