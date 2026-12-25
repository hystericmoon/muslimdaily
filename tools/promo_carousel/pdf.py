# LinkedIn document posts: the English slides of each set as one PDF, a slide per page (1080x1350 pt).
# python tools/promo_carousel/pdf.py <folder with carousel-*/english/*.png> [artwork prayer ...]
# LinkedIn has no alt text for a document, so the title says what it is and each page carries its alt text as invisible,
# selectable text (alt-text.md): a screen reader that opens the PDF reads the slides. Post the alt text in a comment too.
import io, re, sys
from pathlib import Path
from PIL import Image
from reportlab.lib.utils import ImageReader
from reportlab.pdfbase.pdfmetrics import stringWidth
from reportlab.pdfgen.canvas import Canvas
HERE = Path(__file__).parent; ALT = (HERE / "alt-text.md").read_text()
TITLE = {"features": "Adwam: prayer, adhkar and duas", "artwork": "Adwam: masjid art for your Today screen", "memorising": "Adwam: memorize duas, step by step",
         "prayer": "Adwam: prayer times, all month long", "ramadan": "Adwam: ready for Ramadan",
         "dhikr": "Adwam: morning and evening adhkar", "widgets": "Adwam: prayer times on your home screen",
         "qibla": "Adwam: qibla and nearby mosques", "duas": "Adwam: duas with their sources"}
def alts(name):
    head = "# Alt text for the feature carousel" if name == "features" else f"# {name.capitalize()} set"
    a = re.findall(r"^\d\. (.*)$", ALT.split(head)[1].split("## English")[1], re.M)[:8]; assert len(a) == 8, name; return a
def lines(t, w=1000, size=22):
    out = [""]
    for word in t.split():
        if stringWidth(f"{out[-1]} {word}", "Helvetica", size) > w: out.append("")
        out[-1] = f"{out[-1]} {word}".strip()
    return out
if __name__ == "__main__":
    root = Path(sys.argv[1])
    for name in sys.argv[2:] or TITLE:
        pages = sorted((root / f"carousel-{name}/english").glob("*.png")); assert len(pages) == 8, (name, len(pages))
        out = root / f"carousel-{name}/adwam-{name}-linkedin.pdf"; c = Canvas(str(out), pagesize=(1080, 1350), lang="en")
        c.setTitle(TITLE[name]); c.setAuthor("Adwam"); c.setSubject("Free prayer, adhkar and dua app for Android")
        for p, a in zip(pages, alts(name)):
            b = io.BytesIO(); Image.open(p).convert("RGB").save(b, "JPEG", quality=93, subsampling=0); b.seek(0)
            c.drawImage(ImageReader(b), 0, 0, 1080, 1350); t = c.beginText(40, 1290); t.setTextRenderMode(3); t.setFont("Helvetica", 22, 27)
            for l in lines(a.replace("→", ">")): t.textLine(l)
            c.drawText(t); c.showPage()
        c.save(); print(out, f"{out.stat().st_size / 1e6:.1f} MB")
