#!/usr/bin/env python3
"""Dev-only: compare the app's prayer times with Kemenag's published schedule (eQuran/myQuran).

Never shipped, not part of the app.

How it works
  1. Writes a small city list, then runs the JVM test
     app/src/test/.../domain/prayer/CompareExportTest.kt through Gradle with the environment
     variables ADWAM_COMPARE_IN / ADWAM_COMPARE_OUT set. The test prints PrayerCalculator's
     output (default Kemenag preset) as CSV. Without those variables the test does nothing.
  2. Fetches the published schedule from the myQuran public API (the data behind eQuran):
       GET https://api.myquran.com/v2/sholat/kota/cari/{name}        -> city id
       GET https://api.myquran.com/v2/sholat/jadwal/{id}/{yyyy}/{mm}   -> the month's schedule
  3. Prints the per-prayer difference in minutes (app minus Kemenag) and flags |diff| > 2.

Run (from the repo root; needs ANDROID_HOME and network access to api.myquran.com):
    export ANDROID_HOME=/opt/android-sdk
    python tools/compare_equran.py --start 2026-12-01 --end 2026-12-07
    python tools/compare_equran.py --app-csv app.csv   # reuse an earlier export, skip Gradle

Coordinates and elevations below are approximate city centres, not Kemenag's own points, so a
difference of about one minute is expected (see KemenagReferenceTest). Exit code 1 if any
difference exceeds --threshold minutes.
"""
import argparse
import csv
import json
import os
import subprocess
import sys
import tempfile
import urllib.parse
import urllib.request
from collections import defaultdict
from datetime import date, timedelta
from pathlib import Path

API = "https://api.myquran.com/v2/sholat"
ROOT = Path(__file__).resolve().parent.parent
PRAYERS = ["subuh", "terbit", "dzuhur", "ashar", "maghrib", "isya"]

# name, search keyword for the API, latitude, longitude, time zone, elevation (m), all approximate.
CITIES = [
    ("Jakarta", "jakarta", -6.2146, 106.8451, "Asia/Jakarta", 8),
    ("Bandung", "bandung", -6.9175, 107.6191, "Asia/Jakarta", 768),
    ("Surabaya", "surabaya", -7.2575, 112.7521, "Asia/Jakarta", 5),
    ("Medan", "medan", 3.5952, 98.6722, "Asia/Jakarta", 25),
    ("Makassar", "makassar", -5.1477, 119.4327, "Asia/Makassar", 5),
    ("Banda Aceh", "banda aceh", 5.5483, 95.3238, "Asia/Jakarta", 5),
    ("Jayapura", "jayapura", -2.5337, 140.7181, "Asia/Jayapura", 5),
]


def get_json(url):
    req = urllib.request.Request(url, headers={"User-Agent": "adwam-dev-compare"})
    with urllib.request.urlopen(req, timeout=30) as r:
        return json.load(r)


def city_id(keyword):
    data = get_json(f"{API}/kota/cari/{urllib.parse.quote(keyword)}")["data"]
    # Prefer a "KOTA X" entry over a "KAB. X" one.
    data.sort(key=lambda c: (not c["lokasi"].upper().startswith("KOTA"), c["lokasi"]))
    return data[0]["id"], data[0]["lokasi"]


def month_schedule(cid, year, month):
    jadwal = get_json(f"{API}/jadwal/{cid}/{year}/{month:02d}")["data"]["jadwal"]
    return {row["date"]: row for row in jadwal}


def run_app(start, end, out_csv):
    with tempfile.NamedTemporaryFile("w", suffix=".csv", delete=False) as f:
        for name, _, lat, lon, zone, elev in CITIES:
            f.write(f"{name},{lat},{lon},{zone},{elev},{start},{end}\n")
        cities_file = f.name
    env = dict(os.environ, ADWAM_COMPARE_IN=cities_file, ADWAM_COMPARE_OUT=str(out_csv))
    # cleanTest and --no-build-cache force a real run (the env vars are not Gradle inputs).
    cmd = ["./gradlew", "-q", "--no-build-cache", ":app:cleanTestDebugUnitTest", ":app:testDebugUnitTest",
           "--tests", "id.haho.muslimdaily.domain.prayer.CompareExportTest"]
    subprocess.run(cmd, cwd=ROOT, env=env, check=True)


def minutes(hhmm):
    h, m = hhmm.split(":")[:2]
    return int(h) * 60 + int(m)


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--start", default=date.today().isoformat())
    ap.add_argument("--end", default=(date.today() + timedelta(days=6)).isoformat())
    ap.add_argument("--threshold", type=int, default=2, help="flag differences above this many minutes")
    ap.add_argument("--app-csv", help="reuse an exported CSV instead of running Gradle")
    args = ap.parse_args()

    app_csv = Path(args.app_csv) if args.app_csv else Path(tempfile.mkdtemp()) / "app.csv"
    if not args.app_csv:
        run_app(args.start, args.end, app_csv)
    with open(app_csv, newline="") as f:
        ours = {(r["city"], r["date"]): r for r in csv.DictReader(f)}

    flagged = 0
    for name, keyword, *_ in CITIES:
        try:
            cid, label = city_id(keyword)
            months = {}
            diffs = defaultdict(list)
            for (city, day), row in sorted(ours.items()):
                if city != name:
                    continue
                y, m = int(day[:4]), int(day[5:7])
                if (y, m) not in months:
                    months[(y, m)] = month_schedule(cid, y, m)
                ref = months[(y, m)].get(day)
                if ref is None:
                    continue
                for p in PRAYERS:
                    diffs[p].append((day, minutes(row[p]) - minutes(ref[p])))
        except Exception as e:  # network blocked, API changed: say so, do not work around it
            print(f"{name}: cannot fetch the published schedule ({e})", file=sys.stderr)
            return 2
        print(f"\n{name} (Kemenag: {label}); app minus published, minutes")
        print("  prayer    min  max  mean   days over threshold")
        for p in PRAYERS:
            d = [v for _, v in diffs[p]]
            if not d:
                continue
            over = [day for day, v in diffs[p] if abs(v) > args.threshold]
            flagged += len(over)
            mark = "  <-- FLAG " + ", ".join(over) if over else ""
            print(f"  {p:8} {min(d):4} {max(d):4} {sum(d) / len(d):5.1f}{mark}")
    print(f"\n{flagged} value(s) differ by more than {args.threshold} minutes")
    return 1 if flagged else 0


if __name__ == "__main__":
    sys.exit(main())
