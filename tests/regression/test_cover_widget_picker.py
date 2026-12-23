from pathlib import Path
import unittest

SRC = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"

class CoverWidgetPickerTest(unittest.TestCase):
    def test_opening_preview_does_not_request_widget(self):
        settings = (SRC / "CoverGridWidgetSettings.java").read_text()
        self.assertIn('nativeWidget==0?()->bind(preview):()->addNative(nativeWidget)', settings)
        preview = settings.split("private void drawPreview", 1)[1].split("private void showLayoutSample", 1)[0]
        self.assertIn("CoverGridWidgets.preview(", preview)
        for write in ("bind(", "allocateAppWidgetId(", "startListening(", "sendBroadcast("):
            self.assertNotIn(write, preview)
        self.assertIn("widgetsSettings", (SRC / "DirectCoverGrid.java").read_text())

    def test_preview_sources_are_read_only_and_have_honest_fallback(self):
        widgets = (SRC / "CoverGridWidgets.java").read_text()
        preview = widgets.split("static Preview preview", 1)[1]
        self.assertIn("SDK_INT>=35", preview)
        sources = [preview.index(name) for name in (
            "manager.getWidgetPreview(", "p.loadPreviewImage(", "p.previewLayout",
            "didn’t supply a usable preview")]
        self.assertEqual(sources, sorted(sources))
        self.assertIn("sample.draw(canvas)", preview)
        self.assertNotIn("addView(sample", preview)
        for write in ("allocateAppWidgetId(", "bindAppWidgetIdIfAllowed(", "sendBroadcast("):
            self.assertNotIn(write, preview)

    def test_cover_config_uses_platform_policy_and_clear_fallback(self):
        settings = (SRC / "CoverGridWidgetSettings.java").read_text()
        self.assertIn("DirectCoverDisplay.current(this)", settings)
        self.assertIn("FLAG_SECURE", settings)
        self.assertIn("isActivityStartAllowedOnDisplay(this,id,intent)", settings)
        self.assertIn("options.setLaunchDisplayId(id)", settings)
        self.assertIn("launchOptions(configure)", settings)
        self.assertIn("Unfold to add this widget", settings)
        self.assertIn("cancelAllocation();finish();return;", settings)

    def test_search_and_filters_keep_provider_enrollment_explicit(self):
        settings = (SRC / "CoverGridWidgetSettings.java").read_text()
        self.assertIn('{"All","Sliver","Compact","Tall"}', settings)
        self.assertIn('"Search widgets"', settings)
        card = settings.split("private void addProviderCard", 1)[1].split("private void drawPreview", 1)[0]
        self.assertIn("selected=p.provider.flattenToString();draw()", card)
        self.assertNotIn("bind(p)", card)
