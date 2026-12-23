from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]/"app/src/main/java/me/arc/sliver"
def java(name):
    return (ROOT/(name+".java")).read_text()
class CoverNoDim(unittest.TestCase):
    def test_panels_animate_only_the_sheet_and_keep_outside_actions(self):
        quick=java("DirectCoverQuickSettings")
        notices=java("DirectNotificationPopup")
        agenda=java("DirectCoverOverlay")
        self.assertNotIn("scrim",quick+notices)
        self.assertNotIn("backdrop.animate()",agenda)
        self.assertIn("setOnClickListener(v->close.run())",quick)
        self.assertIn("blankAt(x,y)",notices)
        self.assertIn("box.setOnClickListener(v->dismissAgenda())",agenda)
        self.assertNotIn("scroll.setAlpha",notices)
    def test_android_window_on_cover_clears_dim_flag_without_disabling_secure(self):
        popup=java("PopupStyle")
        self.assertIn("if(dim&&!coverDisplay)",popup)
        self.assertIn("else w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)",popup)
        self.assertIn("if(secure)w.addFlags(WindowManager.LayoutParams.FLAG_SECURE)",popup)
    def test_explicit_wallpaper_dimming_still_available(self):
        self.assertIn("dimEnabled(c)?100-strength(c):0",java("DirectCoverWallpaper"))
if __name__=="__main__":
    unittest.main()
