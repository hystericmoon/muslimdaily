# Writes the two parts of the 3D website that come from elsewhere in the repo:
#   site3d/whatsnew.json   the app's own What's new (tools/site/build_whatsnew.py)
#   site3d/privasi.html    docs/privacy-policy.md, Indonesian and English
# python3 tools/site3d/build_pages.py   (at every release, and when the policy changes)
import html, re, subprocess, sys
from pathlib import Path
R = Path(__file__).resolve().parents[2]
subprocess.run([sys.executable, "-I", str(R / "tools/site/build_whatsnew.py"), str(R / "site3d/whatsnew.json")], check=True)
_, idn, eng = re.split(r"^## .+$", (R / "docs/privacy-policy.md").read_text("utf-8"), flags=re.M)
def body(t):
    out = []
    for p in re.split(r"\n\s*\n", t.strip()):
        p = html.escape(" ".join(p.split()), quote=False)
        p = re.sub(r"https://[\w./-]+[\w/]", lambda m: f'<a href="{m[0]}">{m[0]}</a>', p)
        p = p.replace("mail@hahostudio.id", '<a href="mailto:mail@hahostudio.id">mail@hahostudio.id</a>')
        out.append("<p>" + re.sub(r"\*\*(.+?)\*\*", r"<b>\1</b>", p) + "</p>")
    return "\n".join(out)
(R / "site3d/privasi.html").write_text(f"""<!doctype html>
<!-- Written by tools/site3d/build_pages.py from docs/privacy-policy.md. -->
<html lang="id" data-time="0">
<head><meta charset="utf-8"><title>Kebijakan privasi Adwam</title><meta name="viewport" content="width=device-width, initial-scale=1"><link rel="canonical" href="https://adwam.hahostudio.id/privasi.html">
<link rel="icon" href="mark.svg" type="image/svg+xml"><link rel="stylesheet" href="style.css"></head>
<body class="doc"><main id="paper" class="wrap">
<p class="links"><a href="index.html">Kembali ke Adwam</a><a href="#english" lang="en">English</a></p>
<h1>Kebijakan privasi</h1>
{body(idn)}
<div id="english" lang="en"><h1>Privacy policy</h1>
{body(eng)}
<p class="links"><a href="index.html">Back to Adwam</a></p></div>
</main></body></html>
""", "utf-8")
