from pathlib import Path
import unittest

SRC = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"

class InnerSettingsRouting(unittest.TestCase):
    def test_experimental_inner_launcher_is_directly_on_settings_home(self):
        main = (SRC / "MainActivity.java").read_text()
        studio = main.split("private void buildCoverDashboard", 1)[1].split("private SettingsFind.Item", 1)[0]
        self.assertIn('"Change layout"', studio)
        self.assertIn('"Direct Cover setup"', studio)
        landing = studio.split('settingsSection(host,"OTHER SURFACES");', 1)[1]
        self.assertIn('"Inner screen launcher"', landing)
        self.assertIn("Experimental", landing)
        self.assertIn("InnerHomeSettings.class", landing)
        self.assertNotIn("SETTINGS_LABS", main)

if __name__ == "__main__":
    unittest.main()
