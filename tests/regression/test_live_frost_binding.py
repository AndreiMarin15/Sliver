from java_source import java_file
import unittest



class LiveFrostBinding(unittest.TestCase):
    def test_reads_and_reacts_to_same_preference_as_settings(self):
        setup = java_file("DirectCoverSetup.java").read_text()
        binder = java_file("CoverFrost.java").read_text()
        self.assertIn("prefs.edit().putInt(CoverPanelOpacity.KEY,n).apply()", setup)
        self.assertIn("DirectCoverWallpaper.apply(this,preview,previewColors)", setup)
        self.assertIn("CoverFrost.surface(sample,frost", setup)
        self.assertIn("prefs.getInt(CoverPanelOpacity.KEY,CoverPanelOpacity.DEFAULT)", binder)
        self.assertIn("prefs.registerOnSharedPreferenceChangeListener(this)", binder)
        self.assertIn("prefs.unregisterOnSharedPreferenceChangeListener(this)", binder)
        self.assertIn("CoverPanelOpacity.KEY.equals(key)", binder)
        self.assertIn("target.removeCallbacks(repaint);target.post(repaint)", binder)
        self.assertNotIn("postDelayed",binder)

    def test_frost_surfaces_subscribe_without_recreating_content(self):
        for cls, surfaces in {
            "DirectCoverGrid": ["findBar", "holder"],
            "DirectCoverOverlay": ["sheet", "searchChrome", "status", "list"],
            "DirectCoverQuickSettings": ["surface"],
            "DirectNotificationPopup": ["surface"],
            "CoverGridWidgetSettings": ["shell"],
        }.items():
            s = java_file((cls + ".java")).read_text()
            for view in surfaces:
                self.assertIn("CoverFrost.bind("+view, s)
