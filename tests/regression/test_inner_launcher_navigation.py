from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[2]/"app/src/main/java/me/arc/sliver"
class InnerLauncherNavigation(unittest.TestCase):
    def test_shared_launcher_and_responsive_composition(self):
        host=(ROOT/'SliverInnerHome.java').read_text()
        overlay=(ROOT/'DirectCoverOverlay.java').read_text()
        self.assertIn('new DirectCoverOverlay(this.surface',host)
        self.assertIn('InnerHomeComposition.heroTop(width,height)',overlay)
        self.assertIn('InnerHomeComposition.inlineMedia(',overlay)
        self.assertIn('rail.useSide(left)',overlay)
        self.assertNotIn('DirectCoverStartup',host)
    def test_inner_preferences_and_widget_hosts_are_isolated(self):
        profile=(ROOT/'InnerSurface.java').read_text()
        self.assertIn('return "inner_home_pins"',profile)
        self.assertIn('return PREFIX+name',profile)
        self.assertIn('InnerSurface.requested(this)', (ROOT/'WidgetSettings.java').read_text())
        grid=(ROOT/'CoverGridWidgets.java').read_text()
        self.assertIn('sliver_inner_grid_widgets',grid)
        self.assertIn('InnerSurface.WIDGET_HOST',grid)
    def test_private_notification_surface_guard(self):
        s=(ROOT/'SliverInnerHome.java').read_text()
        overlay=(ROOT/'DirectCoverOverlay.java').read_text()
        self.assertIn('FLAG_SECURE',s)
        self.assertIn('LabNotifications.fresh(this, statusBarNotification)',s)
        self.assertIn('getPackageName().equals(pendingIntent.getCreatorPackage())',s)
        self.assertIn('this::surfaceAvailable',overlay)
        self.assertIn('InnerSurface.live(ctx)',overlay)
    def test_system_status_bar_only_hides_on_home(self):
        host=(ROOT/'SliverInnerHome.java').read_text()
        self.assertIn('directCoverOverlay.showingHomeSurface()',host)
        self.assertIn('inner_home_hide_status_bar',host)
        self.assertIn('insetsController.show(WindowInsets.Type.statusBars())',host)
if __name__=='__main__':
    unittest.main()
