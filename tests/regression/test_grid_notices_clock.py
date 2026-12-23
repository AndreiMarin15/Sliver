from pathlib import Path
import unittest

SRC = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"

class GridNoticesClockIntegrationTest(unittest.TestCase):
    def test_notices_update_in_place_and_dont_close_drawer(self):
        grid = (SRC / "DirectCoverGrid.java").read_text()
        refresh = grid.split(" void refreshNotices(){", 1)[1].split(" void refreshAppearance", 1)[0]
        self.assertIn("drawer.getChildAt(i)", refresh)
        self.assertIn("favoriteGrid.getChildAt(i)", refresh)
        self.assertNotIn("notifyDataSetChanged", refresh)
        self.assertNotIn("inboxButton", grid)
        self.assertIn("gesture==GridHomeGesture.ALERTS)notices.run()", grid)
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        self.assertIn("if(gridShowing())gridHome.refreshNotices();", overlay)
        self.assertIn("showNotices(item.pkg);", overlay)

    def test_badges_use_counts_and_revalidate_access(self):
        grid = (SRC / "DirectCoverGrid.java").read_text()
        self.assertIn("revealNotices?WidgetNoticeIndex.count(bound.pkg):0", grid)
        self.assertIn("LabNotifications.unlocked(getContext())&&LabNotifications.granted(getContext())", grid)
        self.assertIn('action==0x351015&&noticeCount>0&&bound!=null&&onCover()&&canRevealNotices()', grid)
        self.assertIn('launch.accept(item);', grid)

    def test_grid_clock_respects_battery_visibility_and_compacts_two_items(self):
        clock = (SRC / "GridClockFace.java").read_text()
        self.assertIn("CoverWidget.batteryMode(c)!=2", clock)
        self.assertIn("enabled&&CoverWidget.inlineBattery", clock)
        self.assertIn("gap.setVisibility(inline?View.VISIBLE:View.GONE)", clock)
        self.assertIn("spacer.setVisibility(View.GONE)", clock)
        self.assertIn('if(sample){battery.setText("84%")', clock)

    def test_scrub_count_is_an_independent_optional_button(self):
        settings = (SRC / "MainActivity.java").read_text()
        scrub = settings.split("private void scrubFeelSettings(){", 1)[1].split("private void showCoverReturnTrace", 1)[0]
        self.assertIn("GlanceSlot.NOTICE_BUTTON_LABEL", scrub)
        self.assertIn("prefs.getBoolean(GlanceSlot.DIRECT_NOTICES,false)", scrub)
        self.assertIn("putBoolean(GlanceSlot.DIRECT_NOTICES,noticeButton[0])", scrub)
        self.assertNotIn("putBoolean(SliverLab.WIDGET_NOTICES", scrub)
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        self.assertIn("if(GlanceSlot.DIRECT_NOTICES.equals(key))post(this::drawCoverSecondary)", overlay)
        self.assertIn("else if(target>0){settleSwipe();showNotices(null);}", overlay)
