"""Cuts the recitation of the later duas from the Qur'an (quran_32 to quran_46) from whole surahs.

    python3 -I tools/quran_duas/cut_audio.py DIR    # the surahs are kept in DIR (about 400 MB)

fetch_audio.py took quran_01 to quran_31 from the per-ayah files of the King Fahd Glorious Qur'an
Printing Complex. The Complex has rebuilt its site and those files are gone (checked 26 Dec 2026).
QuranicAudio.com has the same recording by Sheikh Maher al-Muaiqly as whole surahs: the ayat we already
ship match it at a waveform correlation of 0.82 to 0.96 (another recording of his: about 0.05).

Each clip runs from the first to the last word of its ayat, with the silence around them, and is not
edited otherwise. Where the reciter pauses inside a dua and goes on without repeating a word, the pause
becomes a phrase boundary. In quran_45 he goes back a few words after each breath, as reciters do in long
ayat, so it stays one phrase. The places were found with a Qur'an speech model (tarteel-ai/whisper-base-
ar-quran), whose words had to be exactly the ayat's.
"""
import csv
import hashlib
import io
import subprocess
import sys
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CSV_PATH = ROOT / "content/source/duas.csv"
AUDIO_DIR = ROOT / "content/audio"
URL = "https://download.quranicaudio.com/quran/maher_almu3aiqly/year1440/{:03d}.mp3"
AROUND = 0.4  # seconds of the silence kept before and after

# The surah files the times below were read from.
SHA256 = {
    3: "b0da08dadd6f47ac6a901c7206405e8c2b7fd4940981c02e1a0d257bd28ad221",
    5: "0cf9bf113e8b8b3f7c0267775e1fc03ca4a5142667daec4052e97d501a3ca7d4",
    7: "020c1913c63c1d069a1503ccafc947f931bc115ccc7390673c6a15fb789f3dac",
    9: "0c7965c5286dcc34f409bb3178f1a6fe20102fdde4d12455d6ae15fc5262ba9e",
    10: "a7d759fff600044fe791cd4594a3bac18501d1a30bc71e5a633e03887148232e",
    11: "7864d4ad3f9c6b3b5353869416fc0cd8290acac238c3fcb7db2d20441c76fe26",
    12: "aee28bd2748297928de16ded55a04954bd64045ede9482cd13f87498d8eeca2c",
    14: "ae874b39f9932e98bb9fef875f1ac261cbd216a4e137f20df176f90d993abcf6",
    23: "670b0b9796ccaad7f3a21311c69f35289acd919d7671a9b14bc2ba117ee4c93e",
    26: "25046a19bce995eaf2ca39be3f862b83f9d5cf8febc8663971a6e8795f6b73bd",
    28: "6870efd5fa98e91fdeadcde91343ab4d81469fc5e1363758e387486486f3ab10",
    29: "e231931934c427348508bab9d6745b6856575bcc682265ea142dd4742649e24d",
    60: "fe212027098fc15d947743c42058a4267bf9537ad385d2488c5478134ca4bbad",
}

# id: (surah, start, end in the surah's file, [(phrase start in seconds after the start, the words before it)])
CUTS = {
    "quran_32": (7, 3594.69, 3691.08, [(7.66, "رَجُلًا لِّمِيقَـٰتِنَا ۖ"), (22.17, "قَبْلُ وَإِيَّـٰىَ ۖ"), (30.7, "ٱلسُّفَهَآءُ مِنَّآ ۖ"), (45.0, "مَن تَشَآءُ ۖ"), (56.57, "ٱلْغَـٰفِرِينَ ﴿١٥٥﴾"), (70.09, "هُدْنَآ إِلَيْكَ ۚ"), (83.39, "كُلَّ شَىْءٍ ۚ")]),
    "quran_33": (11, 1140.3, 1161.97, [(11.0, "بِهِۦ عِلْمٌ ۖ")]),
    "quran_34": (23, 1574.69, 1596.23, []),
    "quran_35": (3, 1273.78, 1287.35, []),
    "quran_36": (5, 2671.13, 2697.79, [(16.85, "مِنَ ٱلْحَقِّ ۖ")]),
    "quran_37": (12, 2456.25, 2487.53, [(12.32, "تَأْوِيلِ ٱلْأَحَادِيثِ ۚ"), (23.1, "ٱلدُّنْيَا وَٱلْـَٔاخِرَةِ ۖ")]),
    "quran_38": (26, 959.32, 983.25, [(6.73, "يَوْمَ يُبْعَثُونَ ﴿٨٧﴾"), (16.16, "وَلَا بَنُونَ ﴿٨٨﴾")]),
    "quran_39": (7, 1103.2, 1119.51, []),
    "quran_40": (9, 3517.45, 3535.77, [(10.38, "إِلَّا هُوَ ۖ")]),
    "quran_41": (10, 2159.05, 2179.44, [(12.96, "لِّلْقَوْمِ ٱلظَّـٰلِمِينَ ﴿٨٥﴾")]),
    "quran_42": (28, 473.38, 488.41, [(8.15, "خَآئِفًا يَتَرَقَّبُ ۖ")]),
    "quran_43": (28, 490.24, 506.28, []),
    "quran_44": (29, 647.55, 655.16, []),
    "quran_45": (60, 139.82, 241.05, []),
    "quran_46": (14, 977.93, 993.79, []),
}


def surah(folder: Path, number: int) -> Path:
    path = folder / f"s{number:03d}.mp3"
    if not path.exists():
        req = urllib.request.Request(URL.format(number), headers={"User-Agent": "adwam-content-import"})
        with urllib.request.urlopen(req, timeout=600) as r:
            path.write_bytes(r.read())
    if hashlib.sha256(path.read_bytes()).hexdigest() != SHA256[number]:
        raise SystemExit(f"{path}: not the file the times were read from")
    return path


def cut(src: Path, start: float, end: float, dst: Path) -> None:
    subprocess.run(
        ["ffmpeg", "-nostdin", "-loglevel", "error", "-y", "-ss", f"{start - AROUND:.2f}", "-to", f"{end + AROUND:.2f}",
         "-i", str(src), "-map", "0:a", "-map_metadata", "-1", "-ac", "1", "-ar", "48000", "-c:a", "libopus",
         "-b:a", "32k", "-application", "voip", str(dst)],
        check=True,
    )


def phrased(arabic: str, start: float, end: float, breaks: list[tuple[float, str]]) -> tuple[str, str]:
    """The Arabic with "|" at the reciter's pauses, and the time of each phrase in the clip."""
    times = [AROUND, *(round(AROUND + at, 2) for at, _ in breaks), round(AROUND + end - start, 2)]
    for _, words in breaks:
        if arabic.count(f"{words} ") != 1:
            raise SystemExit(f"'{words}' is not in the dua once")
        arabic = arabic.replace(f"{words} ", f"{words} | ")
    return arabic, "; ".join(f"{a:.2f}-{b:.2f}" for a, b in zip(times, times[1:])) if breaks else ""


def main(argv: list[str]) -> int:
    if len(argv) != 1:
        print(__doc__)
        return 2
    folder = Path(argv[0])
    folder.mkdir(parents=True, exist_ok=True)
    raw = CSV_PATH.read_bytes().decode("utf-8")
    rows = list(csv.DictReader(io.StringIO(raw, newline="")))
    for r in rows:
        if r["id"] not in CUTS:
            continue
        number, start, end, breaks = CUTS[r["id"]]
        r["audio_file"] = f"{r['id']}.opus"
        cut(surah(folder, number), start, end, AUDIO_DIR / r["audio_file"])
        r["arabic"], r["audio_segments"] = phrased(r["arabic"].replace(" |", ""), start, end, breaks)
    out = io.StringIO(newline="")
    w = csv.DictWriter(out, fieldnames=list(rows[0]), lineterminator="\r\n" if "\r\n" in raw else "\n")
    w.writeheader()
    w.writerows(rows)
    CSV_PATH.write_bytes(out.getvalue().encode("utf-8"))
    print(f"{len(CUTS)} clips cut; now run tools/build_content.py")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
