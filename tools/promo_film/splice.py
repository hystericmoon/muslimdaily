"""Puts newly rendered frames into a finished film, without encoding the rest of it again.

python3 splice.py <old.mp4> <folder of NNNNN.jpg> <new.mp4> [plain]

"plain" is for a film whose white is 234/127/127 in YUV (the vertical Indonesian one of 23 Dec 2026), not 235/128/128:
with the wrong one the picture flickers by one step of colour at each join.

Only the stretches between the keyframes around the new frames are encoded (same settings as encode.sh); every other
picture and all of the sound are copied. Frames in such a stretch that were not rendered come from the old film.
"""
import glob, os, subprocess as sp, sys, tempfile

FPS = 60
X264 = ("-c:v libx264 -preset medium -crf 18 -maxrate 14M -bufsize 28M -color_primaries bt709 -color_trc bt709 "
        "-colorspace bt709").split()
TS = "-f mpegts -muxdelay 0 -muxpreload 0".split()  # keeps the order the pictures are shown in, a raw stream does not
YUV = "scale=out_color_matrix=bt709:out_range=tv:flags=bicubic+accurate_rnd+full_chroma_int,format=yuv420p"
PLAIN = "scale=in_color_matrix=bt601:in_range=pc:out_color_matrix=bt709:out_range=tv,format=yuv420p"


def run(*a, **k):
    return sp.run(["ffmpeg", "-y", "-loglevel", "error", *map(str, a)], check=True, **k)


def main(old, frames, new, tone=""):
    yuv = PLAIN if tone == "plain" else YUV
    new_frames = sorted(int(os.path.basename(f)[:-4]) for f in glob.glob(f"{frames}/*.jpg"))
    pk = sp.run(["ffprobe", "-v", "error", "-select_streams", "v", "-show_entries", "packet=pts_time,flags", "-of",
                 "csv=p=0", old], check=True, capture_output=True, text=True).stdout.split()
    keys = sorted(round(float(p.split(",")[0]) * FPS) for p in pk if "K" in p.split(",")[1])
    total = len(pk)
    keys.append(total)
    # the stretches (keyframe to keyframe) that hold new frames, joined when they touch
    parts = []
    for a, z in zip(keys, keys[1:]):
        hit = any(a <= f < z for f in new_frames)
        if parts and parts[-1][2] == hit:
            parts[-1][1] = z
        else:
            parts.append([a, z, hit])
    print(os.path.basename(old), parts)
    size = sp.run(["ffprobe", "-v", "error", "-select_streams", "v", "-show_entries", "stream=width,height", "-of",
                   "csv=p=0:s=x", old], check=True, capture_output=True, text=True).stdout.strip()
    w, h = map(int, size.split("x"))
    have = set(new_frames)
    with tempfile.TemporaryDirectory(dir=os.path.dirname(os.path.abspath(new))) as tmp:
        names = []
        for i, (a, z, hit) in enumerate(parts):
            seg = f"{tmp}/{i}.ts"
            names.append(seg)
            if not hit:
                run("-ss", f"{a / FPS + .001 if a else 0:.4f}", "-i", old, "-map", "0:v", "-c", "copy", "-frames:v", z - a,
                    "-avoid_negative_ts", "disabled", "-bsf:v", "h264_mp4toannexb,setts=pts=PTS-STARTPTS:dts=DTS", *TS, seg)
                continue
            enc = sp.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "yuv420p", "-s", size,
                            "-r", str(FPS), "-color_range", "tv", "-colorspace", "bt709", "-i", "-", *X264, *TS, seg],
                           stdin=sp.PIPE)
            old_yuv = sp.Popen(["ffmpeg", "-loglevel", "error", "-ss", f"{a / FPS:.4f}", "-i", old, "-frames:v", str(z - a),
                                "-map", "0:v", "-f", "rawvideo", "-pix_fmt", "yuv420p", "-"], stdout=sp.PIPE)
            n, f = w * h * 3 // 2, a
            while f < z:
                if f not in have:
                    enc.stdin.write(old_yuv.stdout.read(n))
                    f += 1
                    continue
                e = f
                while e < z and e in have:
                    e += 1
                jpg = sp.Popen(["ffmpeg", "-loglevel", "error", "-framerate", str(FPS), "-start_number", str(f), "-i",
                                f"{frames}/%05d.jpg", "-frames:v", str(e - f), "-vf", yuv, "-f", "rawvideo", "-"],
                               stdout=sp.PIPE)
                for _ in range(f, e):
                    enc.stdin.write(jpg.stdout.read(n))
                    old_yuv.stdout.read(n)
                assert jpg.wait() == 0
                f = e
            enc.stdin.close()
            assert enc.wait() == 0 and old_yuv.wait() == 0
        with open(f"{tmp}/list.txt", "w") as out:
            out.write("ffconcat version 1.0\n")
            for s, (a, z, _) in zip(names, parts):
                out.write(f"file {os.path.basename(s)}\nduration {(z - a) / FPS:.6f}\n")
        # one picture is 1500 ticks; decoding starts two pictures early, as in the old film
        run("-f", "concat", "-i", f"{tmp}/list.txt", "-i", old, "-map", "0:v", "-map", "1:a", "-c", "copy", "-bsf:v",
            "setts=pts=round(PTS/1500)*1500:dts=(N-2)*1500", "-video_track_timescale", 15360, "-movflags", "+faststart", new)


main(*sys.argv[1:])
