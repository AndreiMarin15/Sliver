from pathlib import Path
import unittest

SRC = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"


class GridHomeGestures(unittest.TestCase):
    def test_no_persistent_navigation_buttons(self):
        s = (SRC / "DirectCoverGrid.java").read_text()
        self.assertNotIn("refreshTabs", s)
        self.assertIn("drawerSearch.setVisibility(visible?VISIBLE:GONE)", s)
        self.assertIn("startDragAndDrop", s)
        self.assertIn("postDelayed(longHome,ViewConfiguration.getLongPressTimeout())", s)
        self.assertIn("!widgetTouch&&!scrolls", s)
        self.assertIn("drawerEdgesAtDown=GridHomeGesture.drawerEdges", s)
        self.assertIn("drawer.canScrollVertically(1),drawerScrollState", s)
        self.assertIn("!GridHomeGesture.canDismiss(drawerEdgesAtDown,dy)", s)
        self.assertIn("drawer.setFastScrollEnabled(false)", s)
        self.assertNotIn("SectionIndexer", s)
        self.assertIn("drawer.setVerticalScrollBarEnabled(false)", s)
        self.assertNotIn("CoverFrost.bind(drawerSurface", s)
        self.assertIn("CoverFrost.bind(findBar", s)
        self.assertIn("caption.topMargin=dp(4)", s)
        self.assertIn("CoverGridPolicy.PIN_ORDER", s)

    def test_home_menu_and_binding_fallback(self):
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        self.assertIn('"Edit Home"', overlay)
        self.assertIn('"Add widgets"', overlay)
        self.assertIn('"Sliver Settings"', overlay)
        self.assertIn("CoverGridWidgetSettings.EXTRA_ADD", overlay)
        self.assertIn("Manage widgets", (SRC / "DirectCoverService.java").read_text())

    def test_drawer_dismissal_leaves_grid_and_search_interactive(self):
        s = (SRC / "DirectCoverGrid.java").read_text()
        self.assertIn("drawering&&!editing&&!inside(drawerSurface,x,y)&&!inside(findBar,x,y)", s)
        self.assertIn("SliverPress.control(findBar,true", s)
        self.assertIn("outsideTap=active&&outsideDrawer(x,y)", s)
        self.assertIn("GridHomeGesture.keepOutsideTap(dx,dy,slop,e.getPointerCount()", s)
        self.assertIn("outsideTap&&action==MotionEvent.ACTION_UP&&onCover()", s)
        self.assertIn("CoverHaptics.tick(this);closeApps();return true;", s)

    def test_grid_drawer_has_discoverable_home_and_recovery(self):
        s = (SRC / "DirectCoverGrid.java").read_text()
        self.assertIn('Tap here to go Home', s)
        self.assertIn("heading.setClickable(goHome);heading.setFocusable(goHome)", s)
        self.assertIn("GridDrawerState.resolve(!apps.isEmpty(),loading,failed)", s)
        self.assertIn("canRetry?v->{if(onCover())retryApps.run();}:null", s)
        self.assertIn("if(onCover()){enterEdit();openApps();}", s)

    def test_finder_reuses_now_bar_coordinates_without_a_second_bottom_row(self):
        grid = (SRC / "DirectCoverGrid.java").read_text()
        overlay = (SRC / "DirectCoverOverlay.java").read_text()
        self.assertNotIn("addView(findBar", grid)
        self.assertIn("View finder=gridHome.finder()", overlay)
        self.assertIn("Gravity.LEFT|Gravity.BOTTOM", overlay)
        self.assertIn("int left=mediaLeftPx-getPaddingLeft(),bottom=mediaBottomPx-getPaddingBottom()", overlay)
        self.assertIn("gridHome.safeBottom(Math.max(cameraGap,Math.max(reserve,finderReserve)))", overlay)
        self.assertIn("drawerSearch.setMinHeight(dp(48))", grid)

    def test_workspace_keeps_edit_targets_out_of_normal_home(self):
        grid = (SRC / "DirectCoverGrid.java").read_text()
        self.assertIn("homeScroll.setFillViewport(true)", grid)
        self.assertIn("workspaceSpace.setVisibility(editing?GONE:VISIBLE)", grid)
        self.assertIn("if(editing)addEmptyTile", grid)
        self.assertIn("if(lastKey!=null)acceptDrop(slot", grid)
        self.assertIn("editAction(\"Settings\",openSettings)", grid)
