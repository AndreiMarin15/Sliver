import unittest
from pathlib import Path

SRC = Path(__file__).resolve().parents[2] / "app/src/main/java/me/arc/sliver"


class SearchCoverFrost(unittest.TestCase):
    def test_only_bounds_are_frosted_and_scrub_resets(self):
        s = (SRC / "DirectCoverOverlay.java").read_text()
        self.assertIn("CoverFrost.bind(searchChrome", s)
        self.assertIn("CoverFrost.bind(status", s)
        self.assertIn("searching&&!rows.isEmpty()", s)
        self.assertIn("CoverFrost.bind(list", s)
        self.assertIn("list.setClipToOutline(visible)", s)
        self.assertIn("clearSearch.action", s)
        self.assertIn("CoverFrost.unbind(status)", s)

    def test_grid_host_updates_native_player_through_existing_callback(self):
        s = (SRC / "DirectCoverOverlay.java").read_text()
        body = s.split("void updateMedia(){", 1)[1].split("private void playerButton", 1)[0]
        self.assertIn("if(gridHome!=null)gridHome.updateNativeMedia()", body)
        self.assertNotIn("postDelayed", body)
