#!/usr/bin/env python3
"""Checks every palette in palettes.json against WCAG 2.2 AA for the pairs the prototype draws.

    python3 tools/prototype/check_palettes.py tools/prototype/palettes.json

Text pairs need 4.5:1, non-text pairs (control edges, the timeline line, the gold dot) 3:1.
Prints one line per palette and theme with the weakest pair, and exits 1 if any new palette fails
(current palettes are reported for comparison only).
"""
import json
import sys

TEXT = [
    ("ink", "bg"), ("ink", "s1"), ("ink", "s2"), ("ink", "s3"),
    ("ink2", "bg"), ("ink2", "s1"), ("ink2", "s2"),
    ("pr", "bg"), ("pr", "s1"), ("pr", "s2"),
    ("onpr", "pr"), ("onprc", "prc"), ("ontert", "tert"), ("onwarn", "warnc"),
]
NONTEXT = [("outline", "bg"), ("outline", "s1"), ("pr", "s3"), ("gold", "bg"), ("gold", "s1")]
PHASES = ["dawn", "morning", "noon", "after", "dusk", "night"]


def lum(h):
    h = h.lstrip("#")
    c = [int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    c = [x / 12.92 if x <= 0.04045 else ((x + 0.055) / 1.055) ** 2.4 for x in c]
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def ratio(a, b):
    la, lb = sorted((lum(a), lum(b)), reverse=True)
    return (la + 0.05) / (lb + 0.05)


def check(theme):
    res = []
    for f, b in TEXT:
        res.append((ratio(theme[f], theme[b]), 4.5, f"{f}/{b}"))
    for f, b in NONTEXT:
        res.append((ratio(theme[f], theme[b]), 3.0, f"{f}/{b}"))
    for p in PHASES:
        for f in ("ink", "ink2", "pr"):
            res.append((ratio(theme[f], theme["phase"][p]), 4.5, f"{f}/phase.{p}"))
    return res


def flatten(data):
    """Yields (label, palette, counts) for both file shapes: a flat list, or slots with before/after."""
    for p in data.get("palettes", []):
        yield p["id"], p, True
    for sl in data.get("slots", []):
        yield f"{sl['slot']} now", sl["before"], False
        yield f"{sl['slot']} new", sl["after"], True


def main():
    data = json.load(open(sys.argv[1]))
    bad = 0
    for label, p, counts in flatten(data):
        for t in ("light", "dark"):
            res = check(p[t])
            fails = [r for r in res if r[0] < r[1]]
            weakest = min(res, key=lambda r: r[0] / r[1])
            if counts:
                bad += len(fails)
            status = "FAIL " + ", ".join(f"{n} {r:.2f}" for r, _, n in fails) if fails else "pass"
            print(f"{label:14} {t:5} {status:6} weakest {weakest[2]} {weakest[0]:.2f}:1 (needs {weakest[1]})")
    sys.exit(1 if bad else 0)


if __name__ == "__main__":
    main()
