from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]/"app/src/main/java/me/arc/sliver"
class CoverPressPolish(unittest.TestCase):
    def test_selector_is_rounded_without_insetting_row_hit_area(self):
        ov=(ROOT/"DirectCoverOverlay.java").read_text()
        self.assertIn("list.setSelector(roundedListSelector())",ov)
        self.assertIn("face.setCornerRadius(dp(15))",ov)
        self.assertIn("padding.setEmpty();return false",ov)
    def test_app_sheet_has_header_gap_and_a_bounded_scroll_area(self):
        sheet=(ROOT/"DirectCoverQuickSettings.java").read_text()
        self.assertIn("headerSize.bottomMargin=dp(12)",sheet)
        self.assertIn("appSheetLimit=appSheet?limit:0",sheet)
        self.assertIn("MeasureSpec.AT_MOST",sheet)
        self.assertIn("scroll.addView(sections",sheet)
if __name__=="__main__":
    unittest.main()
