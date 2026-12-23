from java_source import java_file
import unittest


class InnerSettingsRouting(unittest.TestCase):
    def test_experimental_inner_launcher_is_directly_on_settings_home(self):
        main = java_file("MainActivity.java").read_text()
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
