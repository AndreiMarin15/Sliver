"""Protect the responsive Split row shared by the widget and preview."""
import unittest
from pathlib import Path
from xml.etree import ElementTree as ET

APK_SOURCE = Path(__file__).resolve().parents[2]
A = "{http://schemas.android.com/apk/res/android}"

class SplitClockLayout(unittest.TestCase):
    def setUp(self):
        self.layout = ET.parse(APK_SOURCE / "app/src/main/res/layout/cover_home_split.xml")

    def view(self, name):
        match = self.layout.find(".//*[@%sid='@+id/%s']" % (A, name))
        self.assertIsNotNone(match, name)
        return match

    def test_justified_row_redistributes_visible_cells(self):
        names = ("widget_clock", "widget_date", "widget_battery_inline")
        first = self.view(names[0])
        row = next(node for node in self.layout.iter("LinearLayout") if first in list(node))
        self.assertNotIn(A + "weightSum", row.attrib)
        gap = self.view("widget_split_battery_gap")
        self.assertEqual([self.view(name) for name in names], [row[0],row[2],row[4]])
        self.assertIs(gap, row[3])
        for spacer in (row[1], row[3]):
            self.assertEqual("0dp", spacer.get(A + "layout_width"))
            self.assertEqual("1", spacer.get(A + "layout_weight"))
        for cell in (row[0],row[2],row[4]):
            self.assertEqual("wrap_content", cell.get(A + "layout_width"))
        self.assertEqual("gone", gap.get(A + "visibility"))
        self.assertEqual("gone", self.view(names[-1]).get(A + "visibility"))

    def test_the_whole_cluster_starts_at_the_left(self):
        cluster = self.view("widget_split_cluster")
        self.assertEqual("start", cluster.get(A + "layout_gravity"))
        self.assertEqual("154dp", cluster.get(A + "minWidth"))
        self.assertEqual("wrap_content", cluster.get(A + "layout_width"))

    def test_split_halves_align_to_same_center(self):
        for name in ("widget_day_top_text", "widget_day_bottom_text"):
            view = self.view(name)
            self.assertEqual("center", view.get(A + "gravity"))
            self.assertEqual("match_parent", view.get(A + "layout_width"))

if __name__ == "__main__":
    unittest.main()
