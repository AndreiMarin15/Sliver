from pathlib import Path
import unittest

SRC = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"

class AppLongPressNotificationsTest(unittest.TestCase):
    def test_long_press_uses_secure_sheet_and_falls_back_to_app_menu(self):
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        press = overlay.split("private void showActions(Entry e){",1)[1].split("private void changeGridPin",1)[0]
        self.assertIn("DirectNotificationPopup.hasAppPressAlerts(ctx,pkg)", press)
        self.assertIn("showNotices(pkg,-1,e)", press)
        self.assertIn("showAppOptions(e);", press)
        sheet = overlay.split("private boolean showNotices(",1)[1].split("private void layoutNotices",1)[0]
        self.assertLess(sheet.index("actions.privacy(true)"),sheet.index("popup.fromAppPress"))
        self.assertIn("()->showAppOptions(appPress)", sheet)

    def test_recent_alerts_use_existing_actions_and_sheet_stays_after_last_alert(self):
        popup = (SRC / "DirectNotificationPopup.java").read_text()
        self.assertIn("appPress=true;showLimit=2", popup)
        self.assertIn("!appPress&&DirectNoticePolicy.shouldCloseEmpty", popup)
        self.assertIn("appShortcut!=null&&hit(appShortcut,x,y)", popup)
        self.assertIn("addActions(card,notice)", popup)
        self.assertIn("LabNotifications.fresh(getContext(),shown)", popup)
        self.assertIn("n.visibility!=Notification.VISIBILITY_SECRET&&!WidgetMediaNotice.isMedia(n)", popup)

    def test_wallpaper_hold_cannot_steal_a_real_grid_tile_press(self):
        grid = (SRC / "DirectCoverGrid.java").read_text()
        self.assertNotIn("getRawX()", grid)
        self.assertIn("getLocationInWindow(origin);view.getLocationInWindow(targetOrigin)", grid)
        self.assertIn("tracking&&!tileOwnsHold", grid)
        self.assertIn("tileOwnsHold=true;removeWallpaperHold();", grid)
        self.assertIn("details.accept(item);return true;", grid)
        self.assertIn("held=false;swipeActive=false;tileOwnsHold=false;", grid)

    def test_app_sheet_uses_the_pressed_app_title_and_live_notification_source(self):
        popup = (SRC / "DirectNotificationPopup.java").read_text()
        self.assertIn("sheetTitle.setText(appLabel);", popup)
        eligibility = popup.split("static boolean hasAppPressAlerts", 1)[1].split("private void exitIfStillEmpty", 1)[0]
        self.assertIn("LabNotifications.readVisible(c)", eligibility)
        self.assertIn("appPressVisible(n,packageName)&&!summary(n)", eligibility)
