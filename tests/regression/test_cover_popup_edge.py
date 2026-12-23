from java_source import java_file
import unittest
def java(name):
    return java_file((name+".java")).read_text()
class CoverPopupEdge(unittest.TestCase):
    def test_all_cover_sheets_use_consistent_theme_aware_outline(self):
        for sheet in ("DirectCoverQuickSettings","DirectNotificationPopup"):
            self.assertIn("CoverPopupEdge.panel(palette.base,palette.ink",java(sheet))
        self.assertIn("CoverFrost.bind(sheet,frost",java("DirectCoverOverlay"))
        self.assertIn("if(coverDisplay)return CoverPopupEdge.panel",java("PopupStyle"))
        self.assertIn("setStroke(Math.max(1,stroke),SliverTheme.mix(base,ink,24))",java("CoverPopupEdge"))
if __name__=="__main__":
    unittest.main()
