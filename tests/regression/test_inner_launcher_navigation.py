from java_source import java_file
import unittest
class InnerLauncherNavigation(unittest.TestCase):
    def test_shared_launcher_and_responsive_composition(self):
        host=java_file('SliverInnerHome.java').read_text()
        overlay=java_file('DirectCoverOverlay.java').read_text()
        self.assertIn('new DirectCoverOverlay(this.surface',host)
        self.assertIn('InnerHomeComposition.heroTop(width,height)',overlay)
        self.assertIn('InnerHomeComposition.inlineMedia(',overlay)
        self.assertIn('rail.useSide(left)',overlay)
        self.assertNotIn('DirectCoverStartup',host)
    def test_inner_preferences_and_widget_hosts_are_isolated(self):
        profile=java_file('InnerSurface.java').read_text()
        self.assertIn('return "inner_home_pins"',profile)
        self.assertIn('return PREFIX+name',profile)
        self.assertIn('InnerSurface.requested(this)', java_file('WidgetSettings.java').read_text())
        grid=java_file('CoverGridWidgets.java').read_text()
        self.assertIn('sliver_inner_grid_widgets',grid)
        self.assertIn('InnerSurface.WIDGET_HOST',grid)
    def test_private_notification_surface_guard(self):
        s=java_file('SliverInnerHome.java').read_text()
        overlay=java_file('DirectCoverOverlay.java').read_text()
        self.assertIn('FLAG_SECURE',s)
        self.assertIn('LabNotifications.fresh(this, statusBarNotification)',s)
        self.assertIn('getPackageName().equals(pendingIntent.getCreatorPackage())',s)
        self.assertIn('this::surfaceAvailable',overlay)
        self.assertIn('InnerSurface.live(ctx)',overlay)
    def test_system_status_bar_only_hides_on_home(self):
        host=java_file('SliverInnerHome.java').read_text()
        self.assertIn('directCoverOverlay.showingHomeSurface()',host)
        self.assertIn('inner_home_hide_status_bar',host)
        self.assertIn('insetsController.show(WindowInsets.Type.statusBars())',host)
if __name__=='__main__':
    unittest.main()
