from java_source import java_file
from pathlib import Path
import unittest
from xml.etree import ElementTree as ET
ROOT=Path(__file__).resolve().parents[2]
A="{http://schemas.android.com/apk/res/android}"
class InnerHomeIsolation(unittest.TestCase):
    def test_manifest_keeps_separate_home_candidate(self):
        app=ET.parse(ROOT/"app/src/main/AndroidManifest.xml").getroot().find("application")
        candidates=[]
        for activity in app.findall("activity"):
            categories={c.get(A+"name") for c in activity.findall("./intent-filter/category")}
            if "android.intent.category.HOME" in categories:
                candidates.append(activity.get(A+"name"))
                self.assertIn("android.intent.category.DEFAULT",categories)
                self.assertNotIn("android.intent.category.SECONDARY_HOME",categories)
        self.assertEqual(candidates,[".SliverInnerHome"])
        direct=next(v for v in app.findall("service") if v.get(A+"name")==".DirectCoverService")
        self.assertEqual(direct.get(A+"exported"),"false")
    def test_home_request_is_explicit_and_not_a_cover_requirement(self):
        settings=java_file("InnerHomeSettings.java").read_text()
        cover=java_file("DirectCoverService.java").read_text()
        home=java_file("SliverInnerHome.java").read_text()
        self.assertIn("Choose Sliver as default",settings)
        self.assertIn("roles.createRequestRoleIntent(RoleManager.ROLE_HOME)",settings)
        self.assertNotIn("ROLE_HOME",cover)
        self.assertNotIn("DirectCoverStartup",home)
        self.assertNotIn("postDelayed",home)
if __name__=="__main__":
    unittest.main()
