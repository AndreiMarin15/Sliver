from pathlib import Path
import unittest

SRC = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"


class DirectCoverIdleWork(unittest.TestCase):
    def test_inactive_display_exits_before_routing_and_geometry(self):
        display = (SRC / "DirectCoverDisplay.java").read_text()
        route = display.split("private static Display find", 1)[1].split("static boolean canLaunch", 1)[0]
        guard = route.index("if(!innerOff||!coverOn||")
        self.assertLess(guard, route.index("DISPLAY_CATEGORY_PRESENTATION"))
        self.assertLess(guard, route.index("cover.getRealMetrics"))
        self.assertIn("Display.FLAG_SECURE", route)
        self.assertIn("DirectCoverRoute.eligible", route)

    def test_overlay_stops_observing_after_detach(self):
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        self.assertIn("if(wanted==noticing)return", overlay)
        self.assertIn("LabNotifications.forget(noticesChanged)", overlay)
        detach = overlay.split("protected void onDetachedFromWindow()", 1)[1]
        self.assertLess(detach.index("connected=false"), detach.index("syncNoticeObserver()"))
        self.assertIn("if(generation!=glanceGeneration)return;", overlay)
