"""Guard the source-set and package boundaries used by the Android build."""
from pathlib import Path
import re
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[2]
MAIN = ROOT / "app/src/main/java"
TEST = ROOT / "app/src/test/java"

class JavaPackages(unittest.TestCase):
    def test_packages_match_source_paths(self):
        for source_set in (MAIN, TEST):
            for file in source_set.rglob("*.java"):
                with self.subTest(file=file):
                    package = ".".join(file.relative_to(source_set).parent.parts)
                    self.assertRegex(file.read_text(), r"(?m)^package " + re.escape(package) + r";")

    def test_android_entry_points_keep_existing_package(self):
        manifest = ET.parse(ROOT / "app/src/main/AndroidManifest.xml").getroot()
        attribute = "{http://schemas.android.com/apk/res/android}name"
        package = manifest.attrib["package"]
        self.assertEqual(package, "me.arc.sliver")
        for component in manifest.findall("application/*"):
            if component.tag not in {"activity", "receiver", "service", "provider"}:
                continue
            name = component.attrib[attribute]
            qualified = package + name if name.startswith(".") else name
            self.assertTrue((MAIN / (qualified.replace(".", "/") + ".java")).is_file(), qualified)
