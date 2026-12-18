import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import capture_phone as cp  # noqa: E402

SAMPLE = """<?xml version='1.0' encoding='UTF-8' standalone='yes' ?>
<hierarchy rotation="0">
  <node text="" content-desc="" clickable="false" selected="false" bounds="[0,0][1080,2340]">
    <node text="Tampilan" content-desc="" clickable="true" selected="false" bounds="[0,400][1080,560]" />
    <node text="" content-desc="Mode: Terang" clickable="true" selected="true" bounds="[100,700][400,820]" />
    <node text="" content-desc="Mode: Gelap" clickable="true" selected="false" bounds="[400,700][700,820]" />
    <node text="" content-desc="Hijau" clickable="true" selected="false" bounds="[100,1000][196,1096]" />
    <node text="" content-desc="Monokrom" clickable="true" selected="true" checked="false" bounds="[200,1000][296,1096]" />
    <node text="Doa" content-desc="" clickable="true" selected="false" bounds="[300,2200][500,2300]" />
    <node text="Doa harian" content-desc="" clickable="false" selected="false" bounds="[100,300][500,360]" />
    <node text="" content-desc="Sumber dan derajat: Sahih, HR. Bukhari. Ketuk untuk rincian." clickable="true" bounds="[50,1500][1030,1620]" />
    <node text="empty" content-desc="" clickable="false" bounds="[0,0][0,0]" />
  </node>
</hierarchy>
"""


class ParsingTest(unittest.TestCase):
    def test_bounds_and_center(self):
        self.assertEqual(cp.parse_bounds("[10,20][110,60]"), (10, 20, 110, 60))
        self.assertIsNone(cp.parse_bounds("nonsense"))
        self.assertEqual(cp.center((10, 20, 110, 60)), (60, 40))

    def test_parse_nodes_skips_empty_bounds(self):
        nodes = cp.parse_nodes(SAMPLE)
        self.assertNotIn("empty", [n.text for n in nodes])
        self.assertTrue(any(n.desc == "Mode: Terang" and n.on for n in nodes))

    def test_find_exact_beats_contains(self):
        nodes = cp.parse_nodes(SAMPLE)
        n = cp.find_node(nodes, cp.TAB_DUAS)
        self.assertEqual(n.text, "Doa")  # not "Doa harian"

    def test_find_either_language_and_contains(self):
        nodes = cp.parse_nodes(SAMPLE)
        self.assertIsNotNone(cp.find_node(nodes, ("Tampilan", "Display")))
        self.assertIsNotNone(cp.find_node(nodes, ("zzz", "tampilan")))  # case-insensitive
        chip = cp.find_node(nodes, cp.SOURCE_CHIP)
        self.assertEqual(cp.center(chip.bounds), (540, 1560))
        self.assertIsNone(cp.find_node(nodes, ("Tidak ada", "Nothing")))

    def test_pick_bottom(self):
        nodes = cp.parse_nodes(SAMPLE)
        self.assertEqual(cp.find_node(nodes, ("Doa", "Duas"), "bottom").bounds[3], 2300)

    def test_selected_label(self):
        nodes = cp.parse_nodes(SAMPLE)
        self.assertEqual(cp.selected_label(nodes, cp.MODE_LABELS), "light")
        self.assertEqual(cp.selected_label(nodes, cp.THEME_LABELS), "monochrome")

    def test_devices_and_size(self):
        out = "List of devices attached\nR58M123\tdevice\nemulator-5554\toffline\n\n"
        self.assertEqual(cp.parse_devices(out), [("R58M123", "device"), ("emulator-5554", "offline")])
        self.assertEqual(cp.parse_wm_size("Physical size: 1080x2340\nOverride size: 720x1560"), (720, 1560))

    def test_swipe_and_png(self):
        x1, y1, x2, y2 = cp.swipe_coords(1080, 2000)
        self.assertEqual(x1, x2)
        self.assertGreater(y1, y2)
        self.assertTrue(cp.is_png(b"\x89PNG\r\n\x1a\n...."))
        self.assertFalse(cp.is_png(b"<html>"))

    def test_adb_candidates(self):
        c = cp.adb_candidates({"ANDROID_HOME": "/sdk"}, "/Users/x")
        self.assertEqual(c[0], "/sdk/platform-tools/adb")
        self.assertEqual(c[-1], "/Users/x/Library/Android/sdk/platform-tools/adb")


class PlanTest(unittest.TestCase):
    def test_full_plan_counts_and_names(self):
        plan = cp.build_plan(themes=cp.parse_themes("all"))
        names = [s.filename for s in plan]
        self.assertEqual(len(names), len(set(names)))
        core = [s for s in plan if s.theme == cp.DEFAULT_THEME]
        self.assertEqual(len(core), 2 * (len(cp.CORE_SCREENS) + 1))
        gallery = [s for s in plan if s.theme != cp.DEFAULT_THEME]
        self.assertEqual(len(gallery), 15 * 2 * 2)
        self.assertIn("01-today-default-light.png", names)
        self.assertIn("03-dzikir-pagi-green-dark.png", names)
        self.assertIn("12-home-default-dark.png", names)

    def test_only_and_themes(self):
        plan = cp.build_plan(only=["today"], themes=cp.parse_themes("green,blue"))
        self.assertEqual({s.screen for s in plan}, {"today"})
        self.assertEqual({s.theme for s in plan}, {"monochrome", "green", "blue"})

    def test_unknown_theme(self):
        with self.assertRaises(ValueError):
            cp.parse_themes("green,neon")

    def test_labels_are_pairs_and_steps_known(self):
        for s in cp.CORE_SCREENS:
            for st in s.steps:
                self.assertIn(st[0], ("start", "tap", "scroll_tap", "wait", "back", "home"))
                if st[0] == "start":
                    self.assertIn(st[1], ("TODAY", "MORNING_RUN", "EVENING_RUN", "SLEEP_EVENT", "MEMORIZE", "MOSQUES", "FASTING", "LOCATION"))
        for label in list(cp.THEME_LABELS.values()) + list(cp.MODE_LABELS.values()):
            self.assertEqual(len(label), 2)


if __name__ == "__main__":
    unittest.main()
