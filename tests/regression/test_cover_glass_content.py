from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"


class CoverGlassContentIntegration(unittest.TestCase):
    def test_notification_shapes_keep_card_alpha(self):
        popup = (ROOT / "DirectNotificationPopup.java").read_text()
        self.assertIn("card.setBackground(shape(glass(CoverGlassContent.Role.CARD)", popup)
        self.assertIn("d.setColor(color);", popup)
        self.assertNotIn("color|0xff000000", popup)

    def test_nested_material_does_not_replace_main_frost(self):
        for name in ("DirectNotificationPopup", "DirectCoverQuickSettings"):
            with self.subTest(surface=name):
                self.assertIn("CoverFrost.bind(surface", (ROOT / (name + ".java")).read_text())
        picker = (ROOT / "CoverGridWidgetSettings.java").read_text()
        self.assertIn("CoverFrost.bind(shell", picker)
        self.assertIn("ui.panelContent(ui.raised,CoverGlassContent.Role.CARD)", picker)
