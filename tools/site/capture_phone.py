#!/usr/bin/env python3
"""Take real-device screenshots of Adwam for the website, over adb.

Run on a Mac (or Linux) with an Android phone connected over USB and USB debugging on.
Standard library only (Python 3.9+). One file, so it can be downloaded on its own.

    python3 capture_phone.py --list      # print the planned shots, touch nothing
    python3 capture_phone.py --check     # walk every navigation path once, report missing labels
    python3 capture_phone.py             # take all the shots

The script drives the installed app through adb: `am start` for screens that have a direct entry
(the notification destinations), and `uiautomator dump` + `input tap` for everything else. It
switches the app's own Mode (light/dark) and Colour theme from Settings > Display, and puts both
back when it finishes, also on Ctrl-C. Apart from Android demo mode (clock, battery; switched off
again at the end) it changes no system setting and does not touch the app's data.

Every label is an (Indonesian, English) pair taken from the app's strings.xml; either matches.
Edit the tables below to change what is shot.
"""
import argparse
import datetime
import os
import re
import shutil
import signal
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from typing import Dict, List, NamedTuple, Optional, Sequence, Tuple

Label = Tuple[str, str]  # (Indonesian, English)

ACTIVITY = "id.haho.muslimdaily.MainActivity"
DEFAULT_PACKAGE = "id.haho.adwam"
DUMP_PATH = "/sdcard/adwam_capture_ui.xml"

# --------------------------------------------------------------------------------------------
# Labels. Source: app/src/main/res/values/strings.xml (ID) and values-en/strings.xml (EN).
# --------------------------------------------------------------------------------------------
TAB_PRAYER: Label = ("Shalat", "Prayer")            # nav_salat
TAB_DUAS: Label = ("Doa", "Duas")                    # nav_duas
GEAR_SETTINGS: Label = ("Pengaturan", "Settings")    # nav_settings (title-bar gear, content description)
ROW_DISPLAY: Label = ("Tampilan", "Display")         # settings_display
TOOL_QIBLA: Label = ("Kiblat", "Qibla")              # qibla_open (tile on the Shalat tab)
TAB_MY_ROUTINES: Label = ("Rangkaian saya", "My routines")  # library_tab_mine
SOURCE_CHIP: Label = ("Sumber dan derajat", "Source and grading")  # dua_source_chip_description

MODE_LABELS: Dict[str, Label] = {  # SegmentedRow describes each segment as "<title>: <option>"
    "system": ("Mode: Sistem", "Mode: System"),
    "light": ("Mode: Terang", "Mode: Light"),
    "dark": ("Mode: Gelap", "Mode: Dark"),
}

# ColorTheme enum order (design/.../ColorSchemes.kt); the first is the app's default.
THEME_LABELS: Dict[str, Label] = {
    "monochrome": ("Monokrom", "Monochrome"),
    "green": ("Hijau", "Green"),
    "blue": ("Biru", "Blue"),
    "purple": ("Ungu", "Purple"),
    "red": ("Merah", "Red"),
    "burgundy": ("Marun", "Burgundy"),
    "teal": ("Toska", "Teal"),
    "mocha": ("Moka", "Mocha"),
    "sand": ("Emas pasir", "Sand gold"),
    "indigo": ("Nila malam", "Night indigo"),
    "sage": ("Sage", "Sage"),
    "rose": ("Mawar", "Dusty rose"),
    "lavender": ("Lavender", "Lavender"),
    "peach": ("Persik", "Peach"),
    "lilac": ("Lila", "Lilac"),
    "coral": ("Koral", "Coral"),
    "wallpaper": ("Warna wallpaper", "Wallpaper colours"),
}
DEFAULT_THEME = "monochrome"
FILE_THEME_NAME = {DEFAULT_THEME: "default"}  # the default theme is named "default" in file names
# `--themes all` is every theme except wallpaper (it depends on the phone's wallpaper); name it
# explicitly (`--themes wallpaper`) to include it.
ALL_THEMES = [t for t in THEME_LABELS if t != "wallpaper"]

# --------------------------------------------------------------------------------------------
# Shot plan. Steps: ("start", DESTINATION) cold-starts the app on a screen (Destination enum in
# notifications/Notifier.kt); ("tap", label[, "bottom"]) taps a label ("bottom" = the lowest match,
# for bottom-bar tabs); ("scroll_tap", label) scrolls to find it first; ("wait", seconds); ("back",).
# --------------------------------------------------------------------------------------------
Step = tuple


class Screen(NamedTuple):
    num: int
    name: str
    steps: Sequence[Step]


CORE_SCREENS: List[Screen] = [
    Screen(1, "today", [("start", "TODAY")]),
    Screen(2, "shalat", [("start", "TODAY"), ("tap", TAB_PRAYER, "bottom")]),
    Screen(3, "dzikir-pagi", [("start", "MORNING_RUN"), ("wait", 2.0)]),
    Screen(4, "hafalan", [("start", "MEMORIZE")]),
    Screen(5, "puasa", [("start", "FASTING")]),
    Screen(6, "dua-sumber", [("start", "MORNING_RUN"), ("wait", 2.0), ("scroll_tap", SOURCE_CHIP), ("wait", 1.0)]),
    Screen(7, "kiblat", [("start", "TODAY"), ("tap", TAB_PRAYER, "bottom"), ("tap", TOOL_QIBLA), ("wait", 1.5)]),
    Screen(8, "masjid", [("start", "MOSQUES"), ("wait", 1.5)]),
    Screen(9, "rangkaian-saya", [("start", "TODAY"), ("tap", TAB_DUAS, "bottom"), ("tap", TAB_MY_ROUTINES)]),
    # The counter (Penghitung) has no entry in the app right now (its tile in the Duas library is
    # hidden in CategoryGrid), so it is not planned. Add Screen(10, "penghitung", ...) if it returns.
    Screen(11, "pengaturan", [("start", "TODAY"), ("tap", GEAR_SETTINGS)]),
]
# Screens shot in every theme of the gallery (by name from CORE_SCREENS).
GALLERY_SCREENS = ["today", "dzikir-pagi"]
HOME_NUM = 12
HOME_STEPS: List[Step] = [("home",), ("wait", 1.0)]
MODES = ["light", "dark"]


class Shot(NamedTuple):
    num: int
    screen: str
    theme: str
    mode: str
    steps: Sequence[Step]

    @property
    def filename(self) -> str:
        theme = FILE_THEME_NAME.get(self.theme, self.theme)
        return "%02d-%s-%s-%s.png" % (self.num, self.screen, theme, self.mode)


def parse_themes(value: str) -> List[str]:
    """`all` or a comma list of theme names; raises ValueError on an unknown name."""
    value = (value or "all").strip().lower()
    if value == "all":
        return list(ALL_THEMES)
    names = [v.strip().lower() for v in value.split(",") if v.strip()]
    for n in names:
        if n == "default":
            names[names.index(n)] = DEFAULT_THEME
    bad = [n for n in names if n not in THEME_LABELS]
    if bad:
        raise ValueError("unknown theme(s): %s (known: %s)" % (", ".join(bad), ", ".join(THEME_LABELS)))
    return names


def build_plan(only: Optional[Sequence[str]] = None, themes: Optional[Sequence[str]] = None) -> List[Shot]:
    """All shots in the order they are taken (grouped so Mode and Colour change as rarely as possible).

    `only` keeps shots whose screen name (e.g. "today", "home") is listed. Gallery shots are for
    every theme except the default one, which the core set already covers.
    """
    themes = list(themes) if themes is not None else list(ALL_THEMES)
    by_name = {s.name: s for s in CORE_SCREENS}
    plan: List[Shot] = []
    for mode in MODES:
        for s in CORE_SCREENS:
            plan.append(Shot(s.num, s.name, DEFAULT_THEME, mode, s.steps))
        plan.append(Shot(HOME_NUM, "home", DEFAULT_THEME, mode, HOME_STEPS))
    for theme in themes:
        if theme == DEFAULT_THEME:
            continue
        for mode in MODES:
            for name in GALLERY_SCREENS:
                s = by_name[name]
                plan.append(Shot(s.num, s.name, theme, mode, s.steps))
    if only:
        wanted = {o.strip().lower() for o in only if o.strip()}
        plan = [p for p in plan if p.screen in wanted]
    return plan


# --------------------------------------------------------------------------------------------
# Pure helpers: UI dump parsing, node finding, geometry, adb lookup.
# --------------------------------------------------------------------------------------------
class Node(NamedTuple):
    text: str
    desc: str
    bounds: Tuple[int, int, int, int]
    clickable: bool
    on: bool  # selected or checked


_BOUNDS = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


def parse_bounds(value: str) -> Optional[Tuple[int, int, int, int]]:
    m = _BOUNDS.fullmatch((value or "").strip())
    return tuple(int(g) for g in m.groups()) if m else None  # type: ignore[return-value]


def center(bounds: Tuple[int, int, int, int]) -> Tuple[int, int]:
    left, top, right, bottom = bounds
    return (left + right) // 2, (top + bottom) // 2


def parse_nodes(xml_text: str) -> List[Node]:
    """Every node of a `uiautomator dump` that has bounds of non-zero size."""
    root = ET.fromstring(xml_text.strip())
    nodes: List[Node] = []
    for el in root.iter("node"):
        b = parse_bounds(el.get("bounds", ""))
        if b is None or b[2] <= b[0] or b[3] <= b[1]:
            continue
        nodes.append(Node(
            text=el.get("text", "") or "",
            desc=el.get("content-desc", "") or "",
            bounds=b,
            clickable=el.get("clickable") == "true",
            on=el.get("selected") == "true" or el.get("checked") == "true",
        ))
    return nodes


def find_node(nodes: Sequence[Node], label: Label, pick: str = "first") -> Optional[Node]:
    """A node whose text or content description equals a label (either language); else one that
    contains it, ignoring case. `pick` "bottom" takes the lowest match (bottom-bar tabs)."""
    wanted = [l for l in label if l]
    for matches in (
        lambda n, l: n.text == l or n.desc == l,
        lambda n, l: l.lower() in n.text.lower() or l.lower() in n.desc.lower(),
    ):
        found = [n for n in nodes if any(matches(n, l) for l in wanted)]
        if found:
            return max(found, key=lambda n: n.bounds[3]) if pick == "bottom" else found[0]
    return None


def selected_label(nodes: Sequence[Node], options: Dict[str, Label]) -> Optional[str]:
    """The key of the option whose node is selected/checked (exact match on its description or text)."""
    for key, label in options.items():
        for n in nodes:
            if n.on and (n.desc in label or n.text in label):
                return key
    return None


def adb_candidates(env: Dict[str, str], home: str) -> List[str]:
    out = []
    if env.get("ANDROID_HOME"):
        out.append(os.path.join(env["ANDROID_HOME"], "platform-tools", "adb"))
    if env.get("ANDROID_SDK_ROOT"):
        out.append(os.path.join(env["ANDROID_SDK_ROOT"], "platform-tools", "adb"))
    out.append(os.path.join(home, "Library", "Android", "sdk", "platform-tools", "adb"))
    return out


def find_adb() -> Optional[str]:
    on_path = shutil.which("adb")
    if on_path:
        return on_path
    for c in adb_candidates(dict(os.environ), os.path.expanduser("~")):
        if os.path.isfile(c) and os.access(c, os.X_OK):
            return c
    return None


def parse_devices(output: str) -> List[Tuple[str, str]]:
    """(serial, state) for each line of `adb devices` after the header."""
    rows = []
    for line in output.splitlines()[1:]:
        parts = line.split()
        if len(parts) >= 2 and not line.startswith("*"):
            rows.append((parts[0], parts[1]))
    return rows


def parse_wm_size(output: str) -> Optional[Tuple[int, int]]:
    """(width, height) from `wm size` output; the override size wins over the physical one."""
    found = re.findall(r"(\d+)x(\d+)", output)
    return (int(found[-1][0]), int(found[-1][1])) if found else None


def swipe_coords(width: int, height: int, up: bool = True) -> Tuple[int, int, int, int]:
    """x1, y1, x2, y2 for a swipe that scrolls the content up (finger moves up) or back down."""
    x = width // 2
    top, bottom = int(height * 0.28), int(height * 0.72)
    return (x, bottom, x, top) if up else (x, top, x, bottom)


def is_png(data: bytes) -> bool:
    return data[:8] == b"\x89PNG\r\n\x1a\n"


# --------------------------------------------------------------------------------------------
# Device driving.
# --------------------------------------------------------------------------------------------
class CaptureError(Exception):
    pass


class NotFound(CaptureError):
    def __init__(self, label: Label):
        super().__init__("label not found: %s" % " / ".join(label))
        self.label = label


def log(msg: str) -> None:
    print(msg, flush=True)


class Phone:
    def __init__(self, adb: str, serial: str, package: str, delay: float, max_scroll: int = 6):
        self.adb, self.serial, self.package = adb, serial, package
        self.delay, self.max_scroll = delay, max_scroll
        self.size = (1080, 2340)
        self.last_dump = ""
        self._scrolled = 0

    # -- adb plumbing
    def run(self, *args: str, binary: bool = False, check: bool = True, timeout: int = 60):
        cmd = [self.adb, "-s", self.serial] + list(args)
        res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, timeout=timeout)
        if check and res.returncode != 0:
            raise CaptureError("adb %s failed: %s" % (" ".join(args[:3]), res.stderr.decode("utf-8", "replace").strip()))
        return res.stdout if binary else res.stdout.decode("utf-8", "replace")

    def shell(self, *args: str, check: bool = True) -> str:
        return self.run("shell", *args, check=check)

    def screencap(self) -> bytes:
        data = self.run("exec-out", "screencap", "-p", binary=True)
        if not is_png(data):
            raise CaptureError("screencap did not return a PNG")
        return data

    def dump(self) -> List[Node]:
        """The UI tree. Compose animations can make the first tries fail, so retry."""
        last = "no attempt"
        for attempt in range(5):
            try:
                self.shell("uiautomator", "dump", DUMP_PATH, check=False)
                xml_text = self.run("exec-out", "cat", DUMP_PATH, check=False)
                if "<hierarchy" in xml_text:
                    self.last_dump = xml_text
                    return parse_nodes(xml_text)
                last = xml_text.strip()[:120] or "empty dump"
            except (ET.ParseError, subprocess.TimeoutExpired) as e:
                last = str(e)
            time.sleep(0.4 + 0.3 * attempt)
        raise CaptureError("uiautomator dump failed: %s" % last)

    def load_size(self) -> None:
        try:
            size = parse_wm_size(self.shell("wm", "size", check=False))
            if size:
                self.size = size
        except CaptureError:
            pass

    # -- gestures
    def tap(self, x: int, y: int) -> None:
        self.shell("input", "tap", str(x), str(y))

    def swipe(self, up: bool = True) -> None:
        x1, y1, x2, y2 = swipe_coords(self.size[0], self.size[1], up)
        self.shell("input", "swipe", str(x1), str(y1), str(x2), str(y2), "350")
        time.sleep(0.5)

    def scroll_top(self, times: int) -> None:
        for _ in range(times + 1):
            self.swipe(up=False)

    def back(self) -> None:
        self.shell("input", "keyevent", "KEYCODE_BACK")

    def home(self) -> None:
        self.shell("input", "keyevent", "KEYCODE_HOME")

    def start(self, destination: str) -> None:
        self.shell("am", "start", "-S", "-n", "%s/%s" % (self.package, ACTIVITY), "--es", "destination", destination)
        time.sleep(self.delay + 1.5)

    def find(self, label: Label, pick: str = "first", scroll: bool = False) -> Node:
        """Find a label; with `scroll`, swipe up until it shows (then the caller may scroll_top)."""
        self._scrolled = 0
        for i in range(self.max_scroll + 1 if scroll else 1):
            node = find_node(self.dump(), label, pick)
            if node:
                return node
            if scroll and i < self.max_scroll:
                self.swipe(up=True)
                self._scrolled += 1
        raise NotFound(label)

    def tap_label(self, label: Label, pick: str = "first", scroll: bool = False) -> Node:
        node = self.find(label, pick, scroll)
        x, y = center(node.bounds)
        self.tap(x, y)
        time.sleep(self.delay * 0.7)
        return node

    # -- steps and shots
    def run_steps(self, steps: Sequence[Step]) -> None:
        for step in steps:
            kind = step[0]
            if kind == "start":
                self.start(step[1])
            elif kind == "tap":
                self.tap_label(step[1], step[2] if len(step) > 2 else "first")
            elif kind == "scroll_tap":
                self.tap_label(step[1], scroll=True)
            elif kind == "wait":
                time.sleep(step[1])
            elif kind == "back":
                self.back()
                time.sleep(0.6)
            elif kind == "home":
                self.home()
            else:
                raise CaptureError("unknown step %r" % (kind,))

    # -- appearance (Settings > Display)
    def open_display(self) -> None:
        self.run_steps([("start", "TODAY"), ("tap", GEAR_SETTINGS), ("tap", ROW_DISPLAY)])

    def read_appearance(self) -> Tuple[Optional[str], Optional[str]]:
        """(mode key, theme key) currently selected, read from the Display screen."""
        self.open_display()
        mode = theme = None
        scrolled = 0
        for i in range(self.max_scroll + 1):
            nodes = self.dump()
            mode = mode or selected_label(nodes, MODE_LABELS)
            theme = theme or selected_label(nodes, THEME_LABELS)
            if mode and theme:
                break
            if i < self.max_scroll:
                self.swipe(up=True)
                scrolled += 1
        self.scroll_top(scrolled)
        return mode, theme

    def set_appearance(self, mode: Optional[str], theme: Optional[str]) -> None:
        """Choose Mode and/or Colour on the Display screen (each only if it is not already selected)."""
        self.open_display()
        nodes = self.dump()
        if mode and selected_label(nodes, {mode: MODE_LABELS[mode]}) != mode:
            self.tap_label(MODE_LABELS[mode])
        if theme:
            scrolled = 0
            for i in range(self.max_scroll + 1):
                nodes = self.dump()
                node = find_node(nodes, THEME_LABELS[theme])
                if node:
                    if not node.on:
                        x, y = center(node.bounds)
                        self.tap(x, y)
                        time.sleep(self.delay * 0.7)
                    break
                if i == self.max_scroll:
                    raise NotFound(THEME_LABELS[theme])
                self.swipe(up=True)
                scrolled += 1
        time.sleep(self.delay)

    # -- demo mode (clock 9:41, full battery, no notification icons); failures are ignored
    def demo_on(self) -> Optional[str]:
        previous = None
        try:
            previous = self.shell("settings", "get", "global", "sysui_demo_allowed", check=False).strip()
            self.shell("settings", "put", "global", "sysui_demo_allowed", "1")
            bc = ["am", "broadcast", "-a", "com.android.systemui.demo"]
            self.shell(*bc, "-e", "command", "enter")
            self.shell(*bc, "-e", "command", "clock", "-e", "hhmm", "0941")
            self.shell(*bc, "-e", "command", "battery", "-e", "level", "100", "-e", "plugged", "false")
            self.shell(*bc, "-e", "command", "network", "-e", "wifi", "show", "-e", "level", "4")
            self.shell(*bc, "-e", "command", "notifications", "-e", "visible", "false")
        except CaptureError as e:
            log("  (demo mode not available on this phone, carrying on: %s)" % e)
        return previous

    def demo_off(self, previous: Optional[str]) -> None:
        try:
            self.shell("am", "broadcast", "-a", "com.android.systemui.demo", "-e", "command", "exit", check=False)
            value = previous if previous in ("0", "1") else "0"
            self.shell("settings", "put", "global", "sysui_demo_allowed", value, check=False)
        except Exception:  # noqa: BLE001 - cleanup must never raise
            pass


# --------------------------------------------------------------------------------------------
# The run.
# --------------------------------------------------------------------------------------------
class Interrupted(Exception):
    pass


def _raise_interrupted(signum, frame):  # noqa: ARG001
    raise Interrupted()


def save_failure(phone: Phone, out_dir: str, shot_name: str) -> None:
    fail_dir = os.path.join(out_dir, "_failed")
    os.makedirs(fail_dir, exist_ok=True)
    try:
        with open(os.path.join(fail_dir, shot_name + ".png"), "wb") as f:
            f.write(phone.screencap())
    except Exception:  # noqa: BLE001
        pass
    if phone.last_dump:
        with open(os.path.join(fail_dir, shot_name + ".xml"), "w", encoding="utf-8") as f:
            f.write(phone.last_dump)


def take_shot(phone: Phone, shot: Shot, out_dir: str) -> None:
    phone.run_steps(shot.steps)
    time.sleep(phone.delay)
    data = phone.screencap()
    with open(os.path.join(out_dir, shot.filename), "wb") as f:
        f.write(data)


def run_check(phone: Phone, plan: List[Shot], themes: Sequence[str]) -> int:
    """Walk each distinct navigation path once; list labels that were not found."""
    missing: List[str] = []
    log("Checking the Display screen (Mode and Colour labels)...")
    try:
        phone.open_display()
        phone.dump()
        for key in MODES + ["system"]:
            try:
                phone.find(MODE_LABELS[key])
            except NotFound as e:
                missing.append("Display > %s" % e)
        for t in themes:
            try:
                phone.find(THEME_LABELS[t], scroll=True)
                phone.scroll_top(phone._scrolled)
            except NotFound as e:
                missing.append("Display > colour %s: %s" % (t, e))
    except CaptureError as e:
        missing.append("Display screen: %s" % e)
    seen = set()
    for shot in plan:
        key = repr(shot.steps)
        if key in seen:
            continue
        seen.add(key)
        log("Checking %s ..." % shot.screen)
        try:
            phone.run_steps(shot.steps)
            phone.dump()
        except CaptureError as e:
            missing.append("%s: %s" % (shot.screen, e))
    if missing:
        log("\nNot found / failed:")
        for m in missing:
            log("  - " + m)
        return 1
    log("\nAll navigation paths worked.")
    return 0


def run_capture(phone: Phone, plan: List[Shot], out_dir: str, home_reminder: bool) -> Tuple[List[str], List[Tuple[str, str]]]:
    ok: List[str] = []
    failed: List[Tuple[str, str]] = []
    current: Tuple[Optional[str], Optional[str]] = (None, None)
    for index, shot in enumerate(plan, 1):
        log("[%d/%d] %s" % (index, len(plan), shot.filename))
        want = (shot.mode, shot.theme)
        try:
            if want != current:
                phone.set_appearance(shot.mode if want[0] != current[0] else None,
                                     shot.theme if want[1] != current[1] else None)
                current = want
            take_shot(phone, shot, out_dir)
            ok.append(shot.filename)
        except Interrupted:
            raise
        except Exception as e:  # noqa: BLE001 - one bad shot must not stop the run
            log("   FAILED: %s" % e)
            failed.append((shot.filename, str(e)))
            save_failure(phone, out_dir, shot.filename[:-4])
            current = (None, None)  # the appearance may be half-changed; set it again for the next shot
    return ok, failed


def choose_device(adb: str, serial: Optional[str]) -> str:
    out = subprocess.run([adb, "devices"], stdout=subprocess.PIPE, stderr=subprocess.PIPE).stdout.decode("utf-8", "replace")
    rows = parse_devices(out)
    ready = [s for s, st in rows if st == "device"]
    if serial:
        if serial not in ready:
            raise CaptureError("device %s is not connected and authorised. adb sees: %s" % (serial, rows or "nothing"))
        return serial
    unauthorized = [s for s, st in rows if st == "unauthorized"]
    if not ready:
        hint = " Unlock the phone and accept the 'Allow USB debugging' prompt." if unauthorized else ""
        raise CaptureError("no phone found over adb.%s Check the cable and USB debugging, then run `adb devices`." % hint)
    if len(ready) > 1:
        raise CaptureError("several devices connected (%s). Pass --serial <one of them>." % ", ".join(ready))
    return ready[0]


def print_plan(plan: List[Shot]) -> None:
    for s in plan:
        steps = " > ".join(
            "%s %s" % (st[0], st[1] if isinstance(st[1], str) else "/".join(st[1])) if len(st) > 1 else st[0]
            for st in s.steps if st[0] != "wait"
        )
        print("%-40s %s" % (s.filename, steps))
    print("\n%d shots planned" % len(plan))


def main(argv: Optional[Sequence[str]] = None) -> int:
    p = argparse.ArgumentParser(description="Take real-device Adwam screenshots over adb.")
    p.add_argument("--package", default=DEFAULT_PACKAGE, help="app id (default %(default)s; the debug build is id.haho.adwam.debug)")
    p.add_argument("--out", help="output folder (default ~/Desktop/adwam-shots/<date-time>)")
    p.add_argument("--only", help="comma list of screens, e.g. today,home (see --list)")
    p.add_argument("--themes", default="all", help="all, or a comma list such as green,blue (default all)")
    p.add_argument("--serial", help="adb serial, when several devices are connected")
    p.add_argument("--delay", type=float, default=1.5, help="seconds to let a screen settle before a shot (default 1.5)")
    p.add_argument("--list", action="store_true", help="print the planned shots and exit")
    p.add_argument("--check", action="store_true", help="walk each navigation path once and report missing labels; no shots")
    args = p.parse_args(argv)

    try:
        themes = parse_themes(args.themes)
    except ValueError as e:
        p.error(str(e))
    plan = build_plan(args.only.split(",") if args.only else None, themes)
    if args.list:
        print_plan(plan)
        return 0
    if not plan:
        p.error("nothing to shoot: --only matches no screen (see --list)")

    adb = find_adb()
    if not adb:
        log("adb not found. Install it with: brew install --cask android-platform-tools")
        return 2
    try:
        serial = choose_device(adb, args.serial)
    except CaptureError as e:
        log("Error: %s" % e)
        return 2

    phone = Phone(adb, serial, args.package, args.delay)
    if "package:%s" % args.package not in phone.shell("pm", "list", "packages", args.package, check=False).split():
        log("Error: %s is not installed on the phone. Use --package if you use another build." % args.package)
        return 2
    phone.load_size()

    out_dir = args.out or os.path.join(
        os.path.expanduser("~/Desktop/adwam-shots"), datetime.datetime.now().strftime("%Y%m%d-%H%M"))
    out_dir = os.path.expanduser(out_dir)
    if not args.check:
        os.makedirs(out_dir, exist_ok=True)

    signal.signal(signal.SIGINT, _raise_interrupted)
    signal.signal(signal.SIGTERM, _raise_interrupted)

    original: Tuple[Optional[str], Optional[str]] = (None, None)
    demo_before: Optional[str] = None
    demo_started = False
    ok: List[str] = []
    failed: List[Tuple[str, str]] = []
    code = 0
    try:
        log("Phone %s, app %s" % (serial, args.package))
        original = phone.read_appearance()
        log("Current look: mode=%s colour=%s (restored at the end)" % original)
        if args.check:
            code = run_check(phone, plan, [t for t in themes if t != DEFAULT_THEME] + [DEFAULT_THEME])
        else:
            if any(s.screen == "home" for s in plan):
                log("Reminder: put the Adwam widget on the home screen first. The home shots show whatever is there.")
            demo_before = phone.demo_on()
            demo_started = True
            ok, failed = run_capture(phone, plan, out_dir, True)
    except Interrupted:
        log("\nInterrupted, putting things back...")
        code = 130
    except CaptureError as e:
        log("Error: %s" % e)
        code = 2
    finally:
        signal.signal(signal.SIGINT, signal.SIG_IGN)  # cleanup must finish
        if demo_started:
            phone.demo_off(demo_before)
        if original[0] or original[1]:
            try:
                phone.set_appearance(original[0], original[1])
                log("Restored mode=%s colour=%s" % original)
            except Exception as e:  # noqa: BLE001
                log("Could not restore the look automatically (%s). Set Mode %s and Colour %s in Settings > Display." % (e, original[0], original[1]))
        try:
            phone.home()
        except Exception:  # noqa: BLE001
            pass

    if not args.check:
        log("\nDone: %d ok, %d failed" % (len(ok), len(failed)))
        for name, why in failed:
            log("  FAILED %s: %s" % (name, why))
        if failed:
            log("Debug screenshots and UI dumps of the failures are in %s" % os.path.join(out_dir, "_failed"))
        log("Output folder: %s" % out_dir)
        if failed and code == 0:
            code = 1
    return code


if __name__ == "__main__":
    sys.exit(main())
