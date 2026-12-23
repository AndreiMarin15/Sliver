from pathlib import Path
import unittest

SRC = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"

class CoverGridHostTest(unittest.TestCase):
    def test_grid_is_opt_in_and_uses_existing_cover_window(self):
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        self.assertIn("prefs.getBoolean(CoverGridPolicy.ENABLED,false)", overlay)
        self.assertIn("!safeStart&&!closed&&page==HOME&&!searching&&folder<0", overlay)
        self.assertIn("gridHome.setHomeVisible(show)", overlay)
        self.assertIn("new DirectCoverGrid(ctx,palette", overlay)
        self.assertIn("if(e!=null)go(e);", overlay)

    def test_host_never_uses_a_timer_and_stops_when_hidden(self):
        grid = (SRC / "DirectCoverGrid.java").read_text()
        host = grid.split("private void refreshWidgets(){", 1)[1]
        self.assertNotIn("postDelayed", host)
        self.assertIn("if(!active||drawering||!isAttachedToWindow())return", grid)
        self.assertIn("!InnerSurface.live(getContext())", grid)
        self.assertIn("drawer.setSelection(0);stopHost();", grid)
        hide = grid.split("void setHomeVisible(boolean value){", 1)[1].split("void refreshAppearance", 1)[0]
        self.assertIn("if(value){refreshWidgets();", hide)
        self.assertIn("else{removeCallbacks(longHome);", hide)
        self.assertIn("stopHost();", hide)
        self.assertIn("host.stopListening()", grid)

    def test_grid_keeps_appearance_and_guards_remote_widget_touch(self):
        grid = (SRC / "DirectCoverGrid.java").read_text()
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        self.assertIn("AppIconSize.initial(appearance)", grid)
        self.assertIn('appearance.getBoolean("direct_cover_favorite_names"', grid)
        self.assertIn("SliverFonts.apply", grid)
        self.assertIn("iconSource.coverRowDrawable", overlay)
        self.assertIn("ACTION_POINTER_UP)&&!InnerSurface.live(getContext())", grid)
        self.assertIn("cancel.setAction(android.view.MotionEvent.ACTION_CANCEL)", grid)

    def test_binding_uses_android_consent_and_owns_only_its_ids(self):
        settings = (SRC / "CoverGridWidgetSettings.java").read_text()
        self.assertIn("bindAppWidgetIdIfAllowed", settings)
        self.assertIn("AppWidgetManager.ACTION_APPWIDGET_BIND", settings)
        self.assertIn("startAppWidgetConfigureActivityForResult", settings)
        self.assertIn("if(returned!=pending)", settings)
        self.assertIn("if(pending>0)deleteId(pending)", settings)
        self.assertNotIn("deleteHost()", settings)

    def test_grid_shares_clock_and_camera_safe_now_bar(self):
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        grid = (SRC / "DirectCoverGrid.java").read_text()
        slot = (SRC / "CoverBottomSlot.java").read_text()
        clock = (SRC / "GridClockFace.java").read_text()
        widget = (SRC / "GridNativeWidget.java").read_text()
        self.assertNotIn("CoverGridPolicy.ENABLED", slot)
        self.assertIn("addView(gridHome,indexOfChild(inlinePlayer()?rail:media)", overlay)
        self.assertIn("(!gridShowing()||gridHome.bottomSlotVisible())", overlay)
        self.assertIn("active&&!drawering&&!editing", grid)
        self.assertIn("gridHome.safeBottom(Math.max(cameraGap,Math.max(reserve,finderReserve)))", overlay)
        self.assertLess(overlay.index("if(mediaPress){"), overlay.index("if(gridShowing())return super.dispatchTouchEvent(e)"))
        self.assertIn("GridClockFace.create(getContext(),palette,false)", grid)
        self.assertIn("GridClockFace.create(getContext(),palette,preview)", widget)
        self.assertIn("CoverWidget.CLOCK_SKIN", clock)
        self.assertIn("CoverClockStyle.layout(style)", clock)

if __name__ == "__main__":
    unittest.main()
