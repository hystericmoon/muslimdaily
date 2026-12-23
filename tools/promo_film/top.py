"""Top colour of every recorded frame, for the status strip above the recording: writes rec/top.js."""
import glob, json, os
from PIL import Image

os.chdir(os.path.join(os.path.dirname(os.path.abspath(__file__)), "rec"))
top = {}
for d in sorted(x for x in os.listdir(".") if os.path.isdir(x)):
    top[d] = ["#%02x%02x%02x" % Image.open(f).convert("RGB").getpixel((3, 1)) for f in sorted(glob.glob(d + "/*.png"))]
open("top.js", "w").write("window.TOP=" + json.dumps(top, separators=(",", ":")))
